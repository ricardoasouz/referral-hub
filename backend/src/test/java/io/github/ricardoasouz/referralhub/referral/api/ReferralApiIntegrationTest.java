package io.github.ricardoasouz.referralhub.referral.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import com.jayway.jsonpath.JsonPath;

import io.github.ricardoasouz.referralhub.IntegrationTestSupport;

class ReferralApiIntegrationTest extends IntegrationTestSupport {

    @Test
    void jsonIntakeIsIdempotentPerMessageId() throws Exception {
        String body = jsonReferral("GP1187-2026-000001", "SOON");

        String response = mockMvc.perform(post("/api/referrals").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/referrals/")))
                .andExpect(jsonPath("$.status").value("RECEIVED"))
                .andExpect(jsonPath("$.channel").value("JSON_API"))
                .andExpect(jsonPath("$.version").value(0))
                .andExpect(jsonPath("$.history", hasSize(1)))
                .andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(response, "$.id");

        // The practice system retries the same message: no second referral.
        mockMvc.perform(post("/api/referrals").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(header().string("Idempotent-Replay", "true"))
                .andExpect(jsonPath("$.id").value(id));

        assertThat(jdbcTemplate.queryForObject("select count(*) from referral", Integer.class)).isEqualTo(1);
    }

    @Test
    void xmlIntakeUsesTheSameModel() throws Exception {
        mockMvc.perform(post("/api/referrals")
                        .contentType(MediaType.APPLICATION_XML)
                        .content(readResource("messages/referral-valid.xml")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.channel").value("XML_GATEWAY"))
                .andExpect(jsonPath("$.specialty").value("CARDIOLOGY"))
                .andExpect(jsonPath("$.patientName").value("Aoife Byrne"));
    }

    @Test
    void invalidXmlIsRejectedWithLineNumbers() throws Exception {
        mockMvc.perform(post("/api/referrals")
                        .contentType(MediaType.APPLICATION_XML)
                        .content(readResource("messages/referral-invalid.xml")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.type").value(endsWith("/invalid-xml")))
                .andExpect(jsonPath("$.errors[0].line").isNumber())
                // Every schema error in one response, as documented in docs/api.md: the bad date (two errors)
                // and the missing <referrer> block on line 9.
                .andExpect(jsonPath("$.errors", hasSize(3)))
                .andExpect(jsonPath("$.errors[2].line").value(9))
                .andExpect(jsonPath("$.errors[2].message", containsString("referrer")));

        assertThat(jdbcTemplate.queryForObject("select count(*) from referral", Integer.class)).isZero();
    }

    @Test
    void invalidJsonFieldsAreAllReported() throws Exception {
        String body = """
                {
                  "messageId": "bad id",
                  "patient": {"name": "", "dateOfBirth": "2999-01-01", "healthIdentifier": "X1"},
                  "referrer": {"name": "Dr Maeve Keane", "practiceCode": "GP1187"},
                  "specialty": "DERMATOLOGY",
                  "requestedPriority": "SOON",
                  "clinicalSummary": "Synthetic test data."
                }
                """;

        mockMvc.perform(post("/api/referrals").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.type").value(endsWith("/validation")))
                .andExpect(jsonPath("$.errors[*].field",
                        hasItems("messageId", "patient.name", "patient.dateOfBirth", "patient.healthIdentifier")));
    }

    @Test
    void referralMovesThroughTheWholePathway() throws Exception {
        String id = createReferral("GP1187-2026-000002");

        act(id, "triage", """
                {"priority": "URGENT", "note": "Needs dermatoscopy", "clinician": "Dr Kelly", "version": 0}
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("TRIAGED"))
                .andExpect(jsonPath("$.priority").value("URGENT"))
                .andExpect(jsonPath("$.version").value(1));

        act(id, "schedule", """
                {"appointmentDate": "%s", "clinician": "Dr Kelly", "version": 1}
                """.formatted(LocalDate.now().plusDays(10)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SCHEDULED"))
                .andExpect(jsonPath("$.version").value(2));

        act(id, "complete", """
                {"clinician": "Dr Kelly", "version": 2}
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.history", hasSize(4)))
                .andExpect(jsonPath("$.history[1].changedBy").value("Dr Kelly"));
    }

    @Test
    void staleVersionIsRejected() throws Exception {
        String id = createReferral("GP1187-2026-000003");

        act(id, "triage", """
                {"priority": "SOON", "clinician": "Dr Kelly", "version": 7}
                """)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.type").value(endsWith("/stale-version")));
    }

    @Test
    void actionsOutOfOrderAreRejected() throws Exception {
        String id = createReferral("GP1187-2026-000004");

        act(id, "complete", """
                {"clinician": "Dr Kelly", "version": 0}
                """)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.type").value(endsWith("/invalid-transition")));
    }

    @Test
    void unknownReferralReturns404() throws Exception {
        mockMvc.perform(get("/api/referrals/{id}", UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.type").value(endsWith("/not-found")));
    }

    @Test
    void worklistFiltersByStatusAndStatsCountByStatus() throws Exception {
        String triaged = createReferral("GP1187-2026-000005");
        createReferral("GP1187-2026-000006");
        act(triaged, "triage", """
                {"priority": "SOON", "clinician": "Dr Kelly", "version": 0}
                """).andExpect(status().isOk());

        mockMvc.perform(get("/api/referrals").param("status", "TRIAGED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].id").value(triaged))
                .andExpect(jsonPath("$.items[0].maskedHealthIdentifier").value(startsWith("****")));

        mockMvc.perform(get("/api/referrals/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.byStatus.TRIAGED").value(1))
                .andExpect(jsonPath("$.byStatus.RECEIVED").value(1))
                .andExpect(jsonPath("$.overdue").value(0));
    }

    @Test
    void everyResponseCarriesACorrelationId() throws Exception {
        mockMvc.perform(get("/api/referrals").header("X-Correlation-Id", "test-123"))
                .andExpect(header().string("X-Correlation-Id", "test-123"));

        // An unsafe incoming id is replaced by a generated UUID instead of reaching the logs.
        mockMvc.perform(get("/api/referrals").header("X-Correlation-Id", "not allowed\nnew log line"))
                .andExpect(header().string("X-Correlation-Id", matchesPattern("[0-9a-f-]{36}")));
    }

    private ResultActions act(String id, String action, String body) throws Exception {
        return mockMvc.perform(post("/api/referrals/{id}/{action}", id, action)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }
}

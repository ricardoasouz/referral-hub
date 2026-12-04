package io.github.ricardoasouz.referralhub;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import com.jayway.jsonpath.JsonPath;

import io.github.ricardoasouz.referralhub.referral.NewReferral;
import io.github.ricardoasouz.referralhub.referral.Patient;
import io.github.ricardoasouz.referralhub.referral.Priority;
import io.github.ricardoasouz.referralhub.referral.Specialty;

/**
 * Base class for integration tests: the full application against PostgreSQL (Testcontainers) and an
 * in-memory Kafka broker. All subclasses share one Spring context, so the containers start once.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@EmbeddedKafka(partitions = 1, bootstrapServersProperty = "spring.kafka.bootstrap-servers")
@TestPropertySource(properties = {
        "referralhub.outbox.scheduling-enabled=false",
        "referralhub.reports.sla-cron=-",
        "referralhub.reports.dir=target/test-reports"
})
public abstract class IntegrationTestSupport {

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected JdbcTemplate jdbcTemplate;

    @BeforeEach
    protected void cleanDatabase() {
        jdbcTemplate.execute("TRUNCATE referral_status_change, gp_notification, outbox_event, referral");
    }

    protected static String jsonReferral(String messageId, String priority) {
        return """
                {
                  "messageId": "%s",
                  "patient": {"name": "Niamh Kelly", "dateOfBirth": "1990-07-21", "healthIdentifier": "IHI-3390-1184"},
                  "referrer": {"name": "Dr Maeve Keane", "practiceCode": "GP1187"},
                  "specialty": "DERMATOLOGY",
                  "requestedPriority": "%s",
                  "clinicalSummary": "Changing pigmented lesion on the left forearm. Synthetic test data."
                }
                """.formatted(messageId, priority);
    }

    /** Creates a referral through the JSON API and returns its id. */
    protected String createReferral(String messageId) throws Exception {
        String response = mockMvc.perform(post("/api/referrals")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonReferral(messageId, "ROUTINE")))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.id");
    }

    protected static NewReferral newReferral(String messageId, Priority priority) {
        return new NewReferral(messageId, new Patient("Grace Ryan", LocalDate.of(2001, 12, 3), "IHI-8841-2290"),
                "Dr Sean Walsh", "GP0421", Specialty.ENDOCRINOLOGY, priority, "Synthetic test referral.");
    }

    protected static String readResource(String path) throws IOException {
        try (InputStream in = IntegrationTestSupport.class.getClassLoader().getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalArgumentException("Missing test resource " + path);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}

package io.github.ricardoasouz.referralhub.report;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import io.github.ricardoasouz.referralhub.IntegrationTestSupport;
import io.github.ricardoasouz.referralhub.referral.Channel;
import io.github.ricardoasouz.referralhub.referral.Priority;
import io.github.ricardoasouz.referralhub.referral.Referral;
import io.github.ricardoasouz.referralhub.referral.ReferralRepository;

class SlaReportIntegrationTest extends IntegrationTestSupport {

    @Autowired
    private ReferralRepository referrals;

    @Autowired
    private Clock clock;

    @Test
    void reportListsOnlyOpenReferralsPastTheirTarget() throws Exception {
        Instant thirtyDaysAgo = clock.instant().minus(Duration.ofDays(30));
        Referral overdue = referrals.save(Referral.receive(newReferral("GP0421-2026-000020", Priority.URGENT),
                Channel.JSON_API, thirtyDaysAgo, clock.getZone()));
        Referral withinTarget = referrals.save(Referral.receive(newReferral("GP0421-2026-000021", Priority.ROUTINE),
                Channel.JSON_API, thirtyDaysAgo, clock.getZone()));
        String today = LocalDate.now(clock).toString();

        mockMvc.perform(post("/api/reports/sla-breaches").param("date", today))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.rows").value(1))
                .andExpect(jsonPath("$.downloadUrl").value("/api/reports/sla-breaches/" + today));

        String csv = mockMvc.perform(get("/api/reports/sla-breaches/{date}", today))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(csv)
                .startsWith(SlaBreachRow.HEADER)
                .contains(overdue.getReference() + ",ENDOCRINOLOGY,URGENT,RECEIVED")
                .doesNotContain(withinTarget.getReference());
    }

    @Test
    void missingReportReturns404() throws Exception {
        mockMvc.perform(get("/api/reports/sla-breaches/{date}", "1999-01-01"))
                .andExpect(status().isNotFound());
    }
}

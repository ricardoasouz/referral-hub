package io.github.ricardoasouz.referralhub.referral;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Domain rules, tested without Spring or a database. */
class ReferralTest {

    private static final ZoneId DUBLIN = ZoneId.of("Europe/Dublin");
    private static final Instant RECEIVED_AT = Instant.parse("2026-11-02T09:30:00Z");
    private static final LocalDate RECEIVED_ON = LocalDate.of(2026, 11, 2);

    @Test
    void newReferralIsDueByTheTargetOfTheRequestedPriority() {
        Referral referral = receive(Priority.SOON);

        assertThat(referral.getStatus()).isEqualTo(ReferralStatus.RECEIVED);
        assertThat(referral.getSlaDueDate()).isEqualTo(RECEIVED_ON.plusDays(56));
        assertThat(referral.effectivePriority()).isEqualTo(Priority.SOON);
        assertThat(referral.getReference()).startsWith("RH-").hasSize(11);
    }

    @Test
    void triageRecalculatesTheDueDateFromTheClinicalPriority() {
        Referral referral = receive(Priority.ROUTINE);

        referral.triage(Priority.URGENT, DUBLIN, RECEIVED_AT.plusSeconds(3_600));

        assertThat(referral.getStatus()).isEqualTo(ReferralStatus.TRIAGED);
        assertThat(referral.effectivePriority()).isEqualTo(Priority.URGENT);
        assertThat(referral.getSlaDueDate()).isEqualTo(RECEIVED_ON.plusDays(14));
    }

    @Test
    void fullPathwayEndsCompleted() {
        Referral referral = receive(Priority.SOON);

        referral.triage(Priority.SOON, DUBLIN, RECEIVED_AT);
        referral.schedule(LocalDate.of(2026, 12, 1), RECEIVED_AT);
        referral.complete(RECEIVED_AT);

        assertThat(referral.getStatus()).isEqualTo(ReferralStatus.COMPLETED);
        assertThat(referral.getAppointmentDate()).isEqualTo(LocalDate.of(2026, 12, 1));
    }

    @Test
    void cannotScheduleBeforeTriage() {
        Referral referral = receive(Priority.SOON);

        assertThatThrownBy(() -> referral.schedule(LocalDate.of(2026, 12, 1), RECEIVED_AT))
                .isInstanceOf(InvalidTransitionException.class)
                .hasMessageContaining("schedule")
                .hasMessageContaining("RECEIVED");
        assertThat(referral.getStatus()).isEqualTo(ReferralStatus.RECEIVED);
    }

    @Test
    void onlyOpenReferralsCanBeOverdue() {
        Referral open = receive(Priority.URGENT);
        Referral rejected = receive(Priority.URGENT);
        rejected.reject("Duplicate of an existing referral", RECEIVED_AT);
        LocalDate wellPastTarget = RECEIVED_ON.plusDays(60);

        assertThat(open.isOverdue(wellPastTarget)).isTrue();
        assertThat(rejected.isOverdue(wellPastTarget)).isFalse();
    }

    @ParameterizedTest(name = "{0} -> {1} allowed: {2}")
    @CsvSource({
            "RECEIVED, TRIAGED, true",
            "RECEIVED, REJECTED, true",
            "RECEIVED, SCHEDULED, false",
            "TRIAGED, SCHEDULED, true",
            "TRIAGED, REJECTED, true",
            "TRIAGED, COMPLETED, false",
            "SCHEDULED, COMPLETED, true",
            "SCHEDULED, REJECTED, false",
            "COMPLETED, TRIAGED, false",
            "REJECTED, TRIAGED, false"
    })
    void transitionRules(ReferralStatus from, ReferralStatus to, boolean allowed) {
        assertThat(from.canMoveTo(to)).isEqualTo(allowed);
    }

    @Test
    void healthIdentifierIsMaskedToTheLastFourCharacters() {
        assertThat(HealthIdentifiers.mask("IHI-4821-7730")).isEqualTo("****7730");
        assertThat(HealthIdentifiers.mask("123")).isEqualTo("****");
    }

    private static Referral receive(Priority priority) {
        NewReferral data = new NewReferral("GP0421-TEST-1", new Patient("Aoife Byrne", LocalDate.of(1984, 3, 12),
                "IHI-4821-7730"), "Dr Sean Walsh", "GP0421", Specialty.CARDIOLOGY, priority, "Synthetic test referral.");
        return Referral.receive(data, Channel.JSON_API, RECEIVED_AT, DUBLIN);
    }
}

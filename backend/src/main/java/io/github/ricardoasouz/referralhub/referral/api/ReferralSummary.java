package io.github.ricardoasouz.referralhub.referral.api;

import java.time.LocalDate;
import java.util.UUID;

import io.github.ricardoasouz.referralhub.referral.Channel;
import io.github.ricardoasouz.referralhub.referral.Priority;
import io.github.ricardoasouz.referralhub.referral.ReferralStatus;
import io.github.ricardoasouz.referralhub.referral.Specialty;

/** One worklist row. The health identifier is masked; the full value is only on the detail view. */
public record ReferralSummary(
        UUID id,
        String reference,
        String patientName,
        String maskedHealthIdentifier,
        Specialty specialty,
        Priority priority,
        ReferralStatus status,
        Channel channel,
        LocalDate receivedOn,
        LocalDate slaDueDate,
        long daysWaiting,
        boolean overdue) {
}

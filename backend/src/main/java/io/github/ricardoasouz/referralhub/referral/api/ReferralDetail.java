package io.github.ricardoasouz.referralhub.referral.api;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import io.github.ricardoasouz.referralhub.referral.Channel;
import io.github.ricardoasouz.referralhub.referral.Priority;
import io.github.ricardoasouz.referralhub.referral.ReferralStatus;
import io.github.ricardoasouz.referralhub.referral.Specialty;

/**
 * Full view of one referral. {@code priority} is the effective priority (triaged if set, otherwise
 * requested). Send {@code version} back with the next action for optimistic locking.
 */
public record ReferralDetail(
        UUID id,
        String reference,
        String messageId,
        Channel channel,
        ReferralStatus status,
        String patientName,
        LocalDate patientDateOfBirth,
        String healthIdentifier,
        String referrerName,
        String referrerPracticeCode,
        Specialty specialty,
        Priority requestedPriority,
        Priority triagedPriority,
        Priority priority,
        String clinicalSummary,
        LocalDate receivedOn,
        LocalDate slaDueDate,
        long daysWaiting,
        boolean overdue,
        LocalDate appointmentDate,
        String rejectionReason,
        long version,
        List<StatusChangeView> history,
        List<NotificationView> notifications) {
}

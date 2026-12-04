package io.github.ricardoasouz.referralhub.referral;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;

import io.github.ricardoasouz.referralhub.notification.GpNotification;
import io.github.ricardoasouz.referralhub.referral.api.NotificationView;
import io.github.ricardoasouz.referralhub.referral.api.ReferralDetail;
import io.github.ricardoasouz.referralhub.referral.api.ReferralSummary;
import io.github.ricardoasouz.referralhub.referral.api.StatusChangeView;

/** Maps entities to API views. Entities never leave the service layer. */
final class ReferralViews {

    private ReferralViews() {
    }

    static ReferralSummary summary(Referral referral, LocalDate today, ZoneId zone) {
        LocalDate receivedOn = referral.receivedOn(zone);
        return new ReferralSummary(
                referral.getId(),
                referral.getReference(),
                referral.getPatient().getName(),
                HealthIdentifiers.mask(referral.getPatient().getHealthIdentifier()),
                referral.getSpecialty(),
                referral.effectivePriority(),
                referral.getStatus(),
                referral.getChannel(),
                receivedOn,
                referral.getSlaDueDate(),
                daysWaiting(referral, receivedOn, today, zone),
                referral.isOverdue(today));
    }

    static ReferralDetail detail(Referral referral, List<StatusChange> history, List<GpNotification> notifications,
                                 LocalDate today, ZoneId zone) {
        LocalDate receivedOn = referral.receivedOn(zone);
        return new ReferralDetail(
                referral.getId(),
                referral.getReference(),
                referral.getMessageId(),
                referral.getChannel(),
                referral.getStatus(),
                referral.getPatient().getName(),
                referral.getPatient().getDateOfBirth(),
                referral.getPatient().getHealthIdentifier(),
                referral.getReferrerName(),
                referral.getReferrerPracticeCode(),
                referral.getSpecialty(),
                referral.getRequestedPriority(),
                referral.getTriagedPriority(),
                referral.effectivePriority(),
                referral.getClinicalSummary(),
                receivedOn,
                referral.getSlaDueDate(),
                daysWaiting(referral, receivedOn, today, zone),
                referral.isOverdue(today),
                referral.getAppointmentDate(),
                referral.getRejectionReason(),
                referral.getVersion(),
                history.stream()
                        .map(change -> new StatusChangeView(change.getFromStatus(), change.getToStatus(),
                                change.getChangedAt(), change.getChangedBy(), change.getNote()))
                        .toList(),
                notifications.stream()
                        .map(notification -> new NotificationView(notification.getEventType(),
                                notification.getMessage(), notification.getReceivedAt()))
                        .toList());
    }

    /** Open referrals keep waiting until today; closed ones stopped waiting at their last status change. */
    private static long daysWaiting(Referral referral, LocalDate receivedOn, LocalDate today, ZoneId zone) {
        LocalDate end = referral.getStatus().isOpen() ? today : LocalDate.ofInstant(referral.getUpdatedAt(), zone);
        return Math.max(0, ChronoUnit.DAYS.between(receivedOn, end));
    }
}

package io.github.ricardoasouz.referralhub.events;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Event published to the {@code referral-events} topic (key: referral id, value: this record as JSON).
 *
 * <p>This is a public contract, so status and priority travel as plain strings rather than the
 * producer's enums, and the record holds no patient data. Consumers must ignore unknown fields and
 * deduplicate on {@code eventId}, because delivery is at-least-once.
 */
public record ReferralEventMessage(
        UUID eventId,
        String type,
        UUID referralId,
        String reference,
        String status,
        String priority,
        LocalDate appointmentDate,
        String referrerPracticeCode,
        Instant occurredAt,
        String correlationId) {

    public static final String RECEIVED = "ReferralReceived";
    public static final String TRIAGED = "ReferralTriaged";
    public static final String SCHEDULED = "ReferralScheduled";
    public static final String COMPLETED = "ReferralCompleted";
    public static final String REJECTED = "ReferralRejected";
}

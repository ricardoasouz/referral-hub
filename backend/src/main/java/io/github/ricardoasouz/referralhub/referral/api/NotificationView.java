package io.github.ricardoasouz.referralhub.referral.api;

import java.time.Instant;

/** A notification the referring GP practice received through the Kafka event stream. */
public record NotificationView(String eventType, String message, Instant receivedAt) {
}

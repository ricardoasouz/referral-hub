package io.github.ricardoasouz.referralhub.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Application settings under the {@code referralhub} prefix (see application.yml).
 * Scheduling switches and cron expressions are read directly by {@code @Scheduled} placeholders.
 */
@ConfigurationProperties(prefix = "referralhub")
public record ReferralHubProperties(String timeZone, Kafka kafka, Outbox outbox, Reports reports) {

    public record Kafka(String topic, String deadLetterTopic, String notificationGroup) {
    }

    public record Outbox(int batchSize) {
    }

    public record Reports(String dir) {
    }
}

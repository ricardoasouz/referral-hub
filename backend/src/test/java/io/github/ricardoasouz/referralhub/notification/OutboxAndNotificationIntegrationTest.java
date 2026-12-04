package io.github.ricardoasouz.referralhub.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.KafkaTemplate;

import io.github.ricardoasouz.referralhub.IntegrationTestSupport;
import io.github.ricardoasouz.referralhub.config.ReferralHubProperties;
import io.github.ricardoasouz.referralhub.outbox.OutboxPublisher;
import io.micrometer.core.instrument.MeterRegistry;

/** End to end through Kafka: outbox row -> relay -> topic -> consumer -> GP notification. */
class OutboxAndNotificationIntegrationTest extends IntegrationTestSupport {

    private static final Duration TIMEOUT = Duration.ofSeconds(20);

    @Autowired
    private OutboxPublisher outboxPublisher;

    @Autowired
    private KafkaTemplate<String, String> kafkaTemplate;

    @Autowired
    private ReferralHubProperties properties;

    @Autowired
    private MeterRegistry meterRegistry;

    @Test
    void statusChangesReachTheGpThroughKafka() throws Exception {
        UUID referralId = UUID.fromString(createReferral("GP1187-2026-000010"));

        assertThat(outboxPublisher.publishPending()).isEqualTo(1);

        await().atMost(TIMEOUT).untilAsserted(() ->
                assertThat(notificationsFor(referralId)).isEqualTo(1));
        assertThat(jdbcTemplate.queryForObject(
                "select event_type from gp_notification where referral_id = ?", String.class, referralId))
                .isEqualTo("ReferralReceived");
        assertThat(jdbcTemplate.queryForObject(
                "select count(*) from outbox_event where published_at is null", Integer.class)).isZero();
    }

    @Test
    void aRedeliveredEventIsProcessedOnlyOnce() throws Exception {
        UUID referralId = UUID.fromString(createReferral("GP1187-2026-000011"));
        String payload = jdbcTemplate.queryForObject(
                "select payload from outbox_event where aggregate_id = ?", String.class, referralId);
        double duplicatesBefore = meterRegistry.counter("referralhub.notifications.duplicates").count();

        // Simulate at-least-once delivery: the same event arrives twice.
        String topic = properties.kafka().topic();
        kafkaTemplate.send(topic, referralId.toString(), payload).get(10, TimeUnit.SECONDS);
        kafkaTemplate.send(topic, referralId.toString(), payload).get(10, TimeUnit.SECONDS);

        await().atMost(TIMEOUT).untilAsserted(() ->
                assertThat(meterRegistry.counter("referralhub.notifications.duplicates").count())
                        .isGreaterThanOrEqualTo(duplicatesBefore + 1));
        assertThat(notificationsFor(referralId)).isEqualTo(1);
    }

    private Integer notificationsFor(UUID referralId) {
        return jdbcTemplate.queryForObject(
                "select count(*) from gp_notification where referral_id = ?", Integer.class, referralId);
    }
}

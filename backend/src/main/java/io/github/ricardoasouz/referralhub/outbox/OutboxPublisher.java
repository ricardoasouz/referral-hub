package io.github.ricardoasouz.referralhub.outbox;

import java.time.Clock;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import io.github.ricardoasouz.referralhub.config.ReferralHubProperties;

/**
 * Relays pending outbox events to Kafka.
 *
 * <p>Delivery is at-least-once: if the commit fails after Kafka accepted an event, the event is sent again
 * on the next run. Consumers therefore deduplicate on the event id.
 */
@Component
public class OutboxPublisher {

    private static final Logger log = LoggerFactory.getLogger(OutboxPublisher.class);
    private static final long SEND_TIMEOUT_SECONDS = 10;

    private final OutboxEventRepository repository;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ReferralHubProperties properties;
    private final Clock clock;

    public OutboxPublisher(OutboxEventRepository repository, KafkaTemplate<String, String> kafkaTemplate,
                           ReferralHubProperties properties, Clock clock) {
        this.repository = repository;
        this.kafkaTemplate = kafkaTemplate;
        this.properties = properties;
        this.clock = clock;
    }

    /**
     * Publishes the oldest pending events and returns how many were sent. Stops at the first failure,
     * so later events for the same referral are never published before earlier ones.
     */
    @Transactional
    public int publishPending() {
        List<OutboxEvent> batch = repository.lockNextBatch(properties.outbox().batchSize());
        int published = 0;
        for (OutboxEvent event : batch) {
            try {
                // Key = referral id: all events of one referral go to the same partition, in order.
                kafkaTemplate.send(properties.kafka().topic(), event.getAggregateId().toString(), event.getPayload())
                        .get(SEND_TIMEOUT_SECONDS, TimeUnit.SECONDS);
                event.markPublished(clock.instant());
                published++;
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                event.markFailed("Interrupted while publishing");
                break;
            } catch (ExecutionException | TimeoutException | RuntimeException e) {
                Throwable cause = e instanceof ExecutionException && e.getCause() != null ? e.getCause() : e;
                event.markFailed(cause.toString());
                log.warn("Outbox event {} ({}) could not be published, will retry: {}",
                        event.getId(), event.getEventType(), cause.toString());
                break;
            }
        }
        if (published > 0) {
            log.debug("Published {} outbox event(s)", published);
        }
        return published;
    }
}

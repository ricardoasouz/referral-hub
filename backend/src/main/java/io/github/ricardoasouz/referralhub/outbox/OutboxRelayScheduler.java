package io.github.ricardoasouz.referralhub.outbox;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Polls the outbox. Disabled with referralhub.outbox.scheduling-enabled=false (the tests do this). */
@Component
@ConditionalOnProperty(prefix = "referralhub.outbox", name = "scheduling-enabled", havingValue = "true",
        matchIfMissing = true)
public class OutboxRelayScheduler {

    private final OutboxPublisher publisher;

    public OutboxRelayScheduler(OutboxPublisher publisher) {
        this.publisher = publisher;
    }

    @Scheduled(fixedDelayString = "${referralhub.outbox.poll-interval-ms:1000}")
    public void relay() {
        publisher.publishPending();
    }
}

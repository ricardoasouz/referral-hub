package io.github.ricardoasouz.referralhub.outbox;

import org.springframework.stereotype.Component;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.binder.MeterBinder;

/**
 * Exposes the outbox backlog as {@code referralhub_outbox_pending} in Prometheus. A backlog that keeps
 * growing means events are not reaching Kafka (see docs/runbook.md). The gauge runs a COUNT on each scrape,
 * which is cheap thanks to the partial index on pending rows.
 */
@Component
public class OutboxMetrics implements MeterBinder {

    private final OutboxEventRepository repository;

    public OutboxMetrics(OutboxEventRepository repository) {
        this.repository = repository;
    }

    @Override
    public void bindTo(MeterRegistry registry) {
        Gauge.builder("referralhub.outbox.pending", repository, OutboxEventRepository::countByPublishedAtIsNull)
                .description("Outbox events not yet published to Kafka")
                .register(registry);
    }
}

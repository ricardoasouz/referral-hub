package io.github.ricardoasouz.referralhub.notification;

import java.time.Clock;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import io.github.ricardoasouz.referralhub.events.ReferralEventMessage;
import io.github.ricardoasouz.referralhub.web.CorrelationIdFilter;
import io.micrometer.core.instrument.MeterRegistry;

/**
 * Consumes referral events and notifies the referring practice.
 *
 * <p>Idempotent consumer: the outbox delivers at-least-once, so the same event can arrive twice.
 * The event id is checked first and is also unique in the database.
 */
@Component
public class GpNotificationListener {

    private static final Logger log = LoggerFactory.getLogger(GpNotificationListener.class);

    private final GpNotificationRepository notifications;
    private final ObjectMapper objectMapper;
    private final MeterRegistry meterRegistry;
    private final Clock clock;

    public GpNotificationListener(GpNotificationRepository notifications, ObjectMapper objectMapper,
                                  MeterRegistry meterRegistry, Clock clock) {
        this.notifications = notifications;
        this.objectMapper = objectMapper;
        this.meterRegistry = meterRegistry;
        this.clock = clock;
    }

    @KafkaListener(topics = "${referralhub.kafka.topic}", groupId = "${referralhub.kafka.notification-group}")
    @Transactional
    public void onReferralEvent(String payload) {
        ReferralEventMessage event = parse(payload);
        if (event.correlationId() != null) {
            // Same correlation id as the HTTP request that caused the event: one id across the async hop.
            MDC.put(CorrelationIdFilter.MDC_KEY, event.correlationId());
        }
        try {
            if (notifications.existsByEventId(event.eventId())) {
                log.info("Event {} was already processed; ignoring the duplicate delivery", event.eventId());
                meterRegistry.counter("referralhub.notifications.duplicates").increment();
                return;
            }
            notifications.save(new GpNotification(event.eventId(), event.referralId(), event.type(),
                    describe(event), clock.instant()));
            meterRegistry.counter("referralhub.notifications.sent", "type", event.type()).increment();
            log.info("Notified practice {} about referral {} ({})", event.referrerPracticeCode(),
                    event.reference(), event.type());
        } finally {
            MDC.remove(CorrelationIdFilter.MDC_KEY);
        }
    }

    private ReferralEventMessage parse(String payload) {
        try {
            ReferralEventMessage event = objectMapper.readValue(payload, ReferralEventMessage.class);
            if (event.eventId() == null || event.referralId() == null || event.type() == null) {
                throw new MalformedEventException("Event is missing eventId, referralId or type");
            }
            return event;
        } catch (JsonProcessingException e) {
            throw new MalformedEventException("Event payload is not valid JSON: " + e.getOriginalMessage());
        }
    }

    static String describe(ReferralEventMessage event) {
        return switch (event.type()) {
            case ReferralEventMessage.RECEIVED -> "Referral " + event.reference() + " was received by the hospital.";
            case ReferralEventMessage.TRIAGED ->
                    "Referral " + event.reference() + " was triaged with priority " + event.priority() + ".";
            case ReferralEventMessage.SCHEDULED ->
                    "An appointment for referral " + event.reference() + " was booked for " + event.appointmentDate() + ".";
            case ReferralEventMessage.COMPLETED -> "Referral " + event.reference() + " was completed.";
            case ReferralEventMessage.REJECTED ->
                    "Referral " + event.reference() + " was not accepted. A letter with the reason will follow.";
            default -> "Referral " + event.reference() + ": " + event.type() + ".";
        };
    }
}

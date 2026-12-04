package io.github.ricardoasouz.referralhub.outbox;

import java.time.Instant;
import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Records an event in the outbox table. MANDATORY propagation makes the guarantee explicit: the event is
 * only ever written inside the caller's transaction, so it commits (or rolls back) with the change it describes.
 */
@Component
public class OutboxWriter {

    private final OutboxEventRepository repository;
    private final ObjectMapper objectMapper;

    public OutboxWriter(OutboxEventRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void append(UUID eventId, UUID aggregateId, String eventType, Object payload, Instant createdAt) {
        repository.save(new OutboxEvent(eventId, aggregateId, eventType, toJson(eventId, payload), createdAt));
    }

    private String toJson(UUID eventId, Object payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Could not serialise event " + eventId, e);
        }
    }
}

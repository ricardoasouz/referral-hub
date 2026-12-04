package io.github.ricardoasouz.referralhub.notification;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * A message sent to the referring GP practice. In a real deployment the consumer would be a separate
 * service calling the practice's messaging system; here it stores the message so the UI can show it.
 */
@Entity
@Table(name = "gp_notification")
public class GpNotification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_id", nullable = false, unique = true)
    private UUID eventId;

    @Column(name = "referral_id", nullable = false)
    private UUID referralId;

    @Column(name = "event_type", nullable = false, length = 64)
    private String eventType;

    @Column(nullable = false, length = 500)
    private String message;

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt;

    protected GpNotification() {
        // for JPA
    }

    public GpNotification(UUID eventId, UUID referralId, String eventType, String message, Instant receivedAt) {
        this.eventId = eventId;
        this.referralId = referralId;
        this.eventType = eventType;
        this.message = message;
        this.receivedAt = receivedAt;
    }

    public Long getId() {
        return id;
    }

    public UUID getEventId() {
        return eventId;
    }

    public UUID getReferralId() {
        return referralId;
    }

    public String getEventType() {
        return eventType;
    }

    public String getMessage() {
        return message;
    }

    public Instant getReceivedAt() {
        return receivedAt;
    }
}

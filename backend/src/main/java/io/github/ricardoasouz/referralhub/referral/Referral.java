package io.github.ricardoasouz.referralhub.referral;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Locale;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/**
 * A referral from a GP practice to a hospital outpatient clinic.
 *
 * <p>Status changes go through the methods below, which enforce the rules in {@link ReferralStatus}.
 * The {@link Version} field gives optimistic locking: two clinicians editing the same referral
 * cannot silently overwrite each other.
 */
@Entity
@Table(name = "referral")
public class Referral {

    @Id
    private UUID id;

    @Column(nullable = false, unique = true, length = 20)
    private String reference;

    @Column(name = "message_id", nullable = false, unique = true, length = 64)
    private String messageId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private Channel channel;

    @Embedded
    private Patient patient;

    @Column(name = "referrer_name", nullable = false, length = 120)
    private String referrerName;

    @Column(name = "referrer_practice_code", nullable = false, length = 16)
    private String referrerPracticeCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private Specialty specialty;

    @Enumerated(EnumType.STRING)
    @Column(name = "requested_priority", nullable = false, length = 16)
    private Priority requestedPriority;

    @Enumerated(EnumType.STRING)
    @Column(name = "triaged_priority", length = 16)
    private Priority triagedPriority;

    @Column(name = "clinical_summary", nullable = false, length = 4000)
    private String clinicalSummary;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private ReferralStatus status;

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt;

    @Column(name = "sla_due_date", nullable = false)
    private LocalDate slaDueDate;

    @Column(name = "appointment_date")
    private LocalDate appointmentDate;

    @Column(name = "rejection_reason", length = 500)
    private String rejectionReason;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    /** Null until first saved, so Spring Data knows the entity is new and calls persist, not merge. */
    @Version
    private Long version;

    protected Referral() {
        // for JPA
    }

    private Referral(NewReferral data, Channel channel, Instant receivedAt, ZoneId zone) {
        this.id = UUID.randomUUID();
        this.reference = "RH-" + id.toString().substring(0, 8).toUpperCase(Locale.ROOT);
        this.messageId = data.messageId();
        this.channel = channel;
        this.patient = data.patient();
        this.referrerName = data.referrerName();
        this.referrerPracticeCode = data.referrerPracticeCode();
        this.specialty = data.specialty();
        this.requestedPriority = data.requestedPriority();
        this.clinicalSummary = data.clinicalSummary();
        this.status = ReferralStatus.RECEIVED;
        this.receivedAt = receivedAt;
        this.slaDueDate = data.requestedPriority().dueDate(LocalDate.ofInstant(receivedAt, zone));
        this.updatedAt = receivedAt;
    }

    /** A new referral is due by the target of the GP's requested priority until a clinician triages it. */
    public static Referral receive(NewReferral data, Channel channel, Instant receivedAt, ZoneId zone) {
        return new Referral(data, channel, receivedAt, zone);
    }

    /** A clinician confirms or changes the priority; the due date is recalculated from the date received. */
    public void triage(Priority priority, ZoneId zone, Instant now) {
        moveTo(ReferralStatus.TRIAGED, "triage", now);
        this.triagedPriority = priority;
        this.slaDueDate = priority.dueDate(receivedOn(zone));
    }

    public void schedule(LocalDate appointmentDate, Instant now) {
        moveTo(ReferralStatus.SCHEDULED, "schedule", now);
        this.appointmentDate = appointmentDate;
    }

    public void complete(Instant now) {
        moveTo(ReferralStatus.COMPLETED, "complete", now);
    }

    public void reject(String reason, Instant now) {
        moveTo(ReferralStatus.REJECTED, "reject", now);
        this.rejectionReason = reason;
    }

    private void moveTo(ReferralStatus target, String action, Instant now) {
        if (!status.canMoveTo(target)) {
            throw new InvalidTransitionException(reference, status, action);
        }
        this.status = target;
        this.updatedAt = now;
    }

    public Priority effectivePriority() {
        return triagedPriority != null ? triagedPriority : requestedPriority;
    }

    public LocalDate receivedOn(ZoneId zone) {
        return LocalDate.ofInstant(receivedAt, zone);
    }

    /** Only open referrals can breach the target; scheduled, completed and rejected ones cannot. */
    public boolean isOverdue(LocalDate today) {
        return status.isOpen() && slaDueDate.isBefore(today);
    }

    public UUID getId() {
        return id;
    }

    public String getReference() {
        return reference;
    }

    public String getMessageId() {
        return messageId;
    }

    public Channel getChannel() {
        return channel;
    }

    public Patient getPatient() {
        return patient;
    }

    public String getReferrerName() {
        return referrerName;
    }

    public String getReferrerPracticeCode() {
        return referrerPracticeCode;
    }

    public Specialty getSpecialty() {
        return specialty;
    }

    public Priority getRequestedPriority() {
        return requestedPriority;
    }

    public Priority getTriagedPriority() {
        return triagedPriority;
    }

    public String getClinicalSummary() {
        return clinicalSummary;
    }

    public ReferralStatus getStatus() {
        return status;
    }

    public Instant getReceivedAt() {
        return receivedAt;
    }

    public LocalDate getSlaDueDate() {
        return slaDueDate;
    }

    public LocalDate getAppointmentDate() {
        return appointmentDate;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Long getVersion() {
        return version;
    }
}

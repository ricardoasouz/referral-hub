package io.github.ricardoasouz.referralhub.referral;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import io.github.ricardoasouz.referralhub.events.ReferralEventMessage;
import io.github.ricardoasouz.referralhub.notification.GpNotificationRepository;
import io.github.ricardoasouz.referralhub.outbox.OutboxWriter;
import io.github.ricardoasouz.referralhub.referral.api.PageResponse;
import io.github.ricardoasouz.referralhub.referral.api.ReferralDetail;
import io.github.ricardoasouz.referralhub.referral.api.ReferralStats;
import io.github.ricardoasouz.referralhub.referral.api.ReferralSummary;
import io.github.ricardoasouz.referralhub.web.CorrelationIdFilter;
import io.micrometer.core.instrument.MeterRegistry;

/**
 * Use cases for referrals. Each public method is one transaction: the referral change, its audit
 * row and its outbox event are committed together or not at all.
 */
@Service
@Transactional
public class ReferralService {

    private static final Logger log = LoggerFactory.getLogger(ReferralService.class);
    private static final int MAX_PAGE_SIZE = 100;

    private final ReferralRepository referrals;
    private final StatusChangeRepository statusChanges;
    private final GpNotificationRepository notifications;
    private final OutboxWriter outbox;
    private final MeterRegistry meterRegistry;
    private final Clock clock;

    public ReferralService(ReferralRepository referrals, StatusChangeRepository statusChanges,
                           GpNotificationRepository notifications, OutboxWriter outbox,
                           MeterRegistry meterRegistry, Clock clock) {
        this.referrals = referrals;
        this.statusChanges = statusChanges;
        this.notifications = notifications;
        this.outbox = outbox;
        this.meterRegistry = meterRegistry;
        this.clock = clock;
    }

    /**
     * Registers a referral. Sending systems retry on timeouts, so a message id that was already
     * received returns the existing referral instead of creating a duplicate.
     */
    public ReceiveResult receive(NewReferral data, Channel channel) {
        Optional<Referral> existing = referrals.findByMessageId(data.messageId());
        if (existing.isPresent()) {
            log.info("Message {} was already received as {}; returning it", data.messageId(),
                    existing.get().getReference());
            return new ReceiveResult(detail(existing.get()), false);
        }

        Instant now = clock.instant();
        Referral referral = referrals.saveAndFlush(Referral.receive(data, channel, now, clock.getZone()));
        statusChanges.save(new StatusChange(referral.getId(), null, ReferralStatus.RECEIVED, now,
                "intake:" + channel.name(), null));
        publish(referral, ReferralEventMessage.RECEIVED, now);
        meterRegistry.counter("referralhub.referrals.received", "channel", channel.name()).increment();
        log.info("Referral {} received via {}", referral.getReference(), channel);
        return new ReceiveResult(detail(referral), true);
    }

    public ReferralDetail triage(UUID id, long expectedVersion, Priority priority, String note, String clinician) {
        Referral referral = load(id, expectedVersion);
        ReferralStatus from = referral.getStatus();
        Instant now = clock.instant();
        referral.triage(priority, clock.getZone(), now);
        return recordTransition(referral, from, clinician, note, ReferralEventMessage.TRIAGED, now);
    }

    public ReferralDetail schedule(UUID id, long expectedVersion, LocalDate appointmentDate, String clinician) {
        Referral referral = load(id, expectedVersion);
        ReferralStatus from = referral.getStatus();
        Instant now = clock.instant();
        referral.schedule(appointmentDate, now);
        return recordTransition(referral, from, clinician, "Appointment on " + appointmentDate,
                ReferralEventMessage.SCHEDULED, now);
    }

    public ReferralDetail complete(UUID id, long expectedVersion, String clinician) {
        Referral referral = load(id, expectedVersion);
        ReferralStatus from = referral.getStatus();
        Instant now = clock.instant();
        referral.complete(now);
        return recordTransition(referral, from, clinician, null, ReferralEventMessage.COMPLETED, now);
    }

    public ReferralDetail reject(UUID id, long expectedVersion, String reason, String clinician) {
        Referral referral = load(id, expectedVersion);
        ReferralStatus from = referral.getStatus();
        Instant now = clock.instant();
        referral.reject(reason, now);
        return recordTransition(referral, from, clinician, reason, ReferralEventMessage.REJECTED, now);
    }

    @Transactional(readOnly = true)
    public ReferralDetail get(UUID id) {
        return detail(find(id));
    }

    /** Worklist: the referral closest to (or furthest past) its due date comes first. */
    @Transactional(readOnly = true)
    public PageResponse<ReferralSummary> search(ReferralFilter filter, int page, int size) {
        LocalDate today = LocalDate.now(clock);
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, MAX_PAGE_SIZE),
                Sort.by(Sort.Order.asc("slaDueDate"), Sort.Order.asc("receivedAt")));
        Page<ReferralSummary> result = referrals.findAll(filter.toSpecification(today), pageable)
                .map(referral -> ReferralViews.summary(referral, today, clock.getZone()));
        return PageResponse.of(result);
    }

    @Transactional(readOnly = true)
    public ReferralStats stats() {
        Map<ReferralStatus, Long> byStatus = new EnumMap<>(ReferralStatus.class);
        for (ReferralStatus status : ReferralStatus.values()) {
            byStatus.put(status, 0L);
        }
        referrals.countByStatus().forEach(count -> byStatus.put(count.getStatus(), count.getTotal()));
        long overdue = referrals.countOverdue(ReferralStatus.OPEN, LocalDate.now(clock));
        return new ReferralStats(byStatus, overdue);
    }

    private ReferralDetail recordTransition(Referral referral, ReferralStatus from, String clinician, String note,
                                            String eventType, Instant now) {
        // Flush now so the @Version increment (and any concurrent-update conflict) happens inside this
        // method, and the response carries the new version for the client's next request.
        referrals.flush();
        statusChanges.save(new StatusChange(referral.getId(), from, referral.getStatus(), now, clinician, note));
        publish(referral, eventType, now);
        meterRegistry.counter("referralhub.referrals.transitions", "to", referral.getStatus().name()).increment();
        log.info("Referral {} moved {} -> {} by {}", referral.getReference(), from, referral.getStatus(), clinician);
        return detail(referral);
    }

    /** Events carry no patient data: the GP practice looks the patient up by referral reference. */
    private void publish(Referral referral, String eventType, Instant now) {
        UUID eventId = UUID.randomUUID();
        ReferralEventMessage message = new ReferralEventMessage(
                eventId,
                eventType,
                referral.getId(),
                referral.getReference(),
                referral.getStatus().name(),
                referral.effectivePriority().name(),
                referral.getAppointmentDate(),
                referral.getReferrerPracticeCode(),
                now,
                MDC.get(CorrelationIdFilter.MDC_KEY));
        outbox.append(eventId, referral.getId(), eventType, message, now);
    }

    private Referral find(UUID id) {
        return referrals.findById(id).orElseThrow(() -> new ReferralNotFoundException(id));
    }

    /** Rejects the request if the client's copy is out of date (optimistic locking at the API level). */
    private Referral load(UUID id, long expectedVersion) {
        Referral referral = find(id);
        long currentVersion = referral.getVersion();
        if (currentVersion != expectedVersion) {
            throw new StaleReferralException(referral.getReference(), expectedVersion, currentVersion);
        }
        return referral;
    }

    private ReferralDetail detail(Referral referral) {
        return ReferralViews.detail(referral,
                statusChanges.findByReferralIdOrderByChangedAtAscIdAsc(referral.getId()),
                notifications.findByReferralIdOrderByReceivedAtAsc(referral.getId()),
                LocalDate.now(clock),
                clock.getZone());
    }
}

package io.github.ricardoasouz.referralhub.notification;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface GpNotificationRepository extends JpaRepository<GpNotification, Long> {

    boolean existsByEventId(UUID eventId);

    List<GpNotification> findByReferralIdOrderByReceivedAtAsc(UUID referralId);
}

package io.github.ricardoasouz.referralhub.referral;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface StatusChangeRepository extends JpaRepository<StatusChange, Long> {

    List<StatusChange> findByReferralIdOrderByChangedAtAscIdAsc(UUID referralId);
}

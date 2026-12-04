package io.github.ricardoasouz.referralhub.referral;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReferralRepository extends JpaRepository<Referral, UUID>, JpaSpecificationExecutor<Referral> {

    Optional<Referral> findByMessageId(String messageId);

    @Query("select r.status as status, count(r) as total from Referral r group by r.status")
    List<StatusCount> countByStatus();

    @Query("select count(r) from Referral r where r.status in :statuses and r.slaDueDate < :today")
    long countOverdue(@Param("statuses") Collection<ReferralStatus> statuses, @Param("today") LocalDate today);

    interface StatusCount {
        ReferralStatus getStatus();

        Long getTotal();
    }
}

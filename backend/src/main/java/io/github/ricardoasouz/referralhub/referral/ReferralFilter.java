package io.github.ricardoasouz.referralhub.referral;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.criteria.Predicate;

import org.springframework.data.jpa.domain.Specification;

/** Worklist filters. Every field is optional; null means "any". */
public record ReferralFilter(ReferralStatus status, Priority priority, Specialty specialty, boolean overdueOnly) {

    Specification<Referral> toSpecification(LocalDate today) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (specialty != null) {
                predicates.add(cb.equal(root.get("specialty"), specialty));
            }
            if (priority != null) {
                // The triaged priority wins once a clinician has set it.
                predicates.add(cb.equal(
                        cb.coalesce(root.<Priority>get("triagedPriority"), root.<Priority>get("requestedPriority")),
                        priority));
            }
            if (overdueOnly) {
                predicates.add(root.get("status").in(ReferralStatus.OPEN));
                predicates.add(cb.lessThan(root.<LocalDate>get("slaDueDate"), today));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}

package io.github.ricardoasouz.referralhub.referral;

import java.util.Set;

/**
 * Lifecycle of a referral.
 *
 * <pre>
 * RECEIVED --triage--> TRIAGED --schedule--> SCHEDULED --complete--> COMPLETED
 *     |                   |
 *     +------reject-------+------------------> REJECTED
 * </pre>
 */
public enum ReferralStatus {
    RECEIVED,
    TRIAGED,
    SCHEDULED,
    COMPLETED,
    REJECTED;

    /** Statuses that still count against the waiting-time target. */
    public static final Set<ReferralStatus> OPEN = Set.of(RECEIVED, TRIAGED);

    public boolean isOpen() {
        return OPEN.contains(this);
    }

    public boolean canMoveTo(ReferralStatus target) {
        return switch (this) {
            case RECEIVED -> target == TRIAGED || target == REJECTED;
            case TRIAGED -> target == SCHEDULED || target == REJECTED;
            case SCHEDULED -> target == COMPLETED;
            case COMPLETED, REJECTED -> false;
        };
    }
}

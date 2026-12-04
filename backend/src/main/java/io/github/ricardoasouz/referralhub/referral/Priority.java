package io.github.ricardoasouz.referralhub.referral;

import java.time.LocalDate;

/**
 * Clinical priority and its waiting-time target in calendar days.
 * The targets are illustrative values for this demo, not clinical guidance.
 */
public enum Priority {
    URGENT(14),
    SOON(56),
    ROUTINE(182);

    private final int targetDays;

    Priority(int targetDays) {
        this.targetDays = targetDays;
    }

    public int targetDays() {
        return targetDays;
    }

    public LocalDate dueDate(LocalDate receivedOn) {
        return receivedOn.plusDays(targetDays);
    }
}

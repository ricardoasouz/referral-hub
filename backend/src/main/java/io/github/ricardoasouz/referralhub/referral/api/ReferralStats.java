package io.github.ricardoasouz.referralhub.referral.api;

import java.util.Map;

import io.github.ricardoasouz.referralhub.referral.ReferralStatus;

/** Counts for the worklist header tiles. */
public record ReferralStats(Map<ReferralStatus, Long> byStatus, long overdue) {
}

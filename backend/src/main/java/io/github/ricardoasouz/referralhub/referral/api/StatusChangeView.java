package io.github.ricardoasouz.referralhub.referral.api;

import java.time.Instant;

import io.github.ricardoasouz.referralhub.referral.ReferralStatus;

public record StatusChangeView(
        ReferralStatus fromStatus,
        ReferralStatus toStatus,
        Instant changedAt,
        String changedBy,
        String note) {
}

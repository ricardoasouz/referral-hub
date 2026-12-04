package io.github.ricardoasouz.referralhub.referral;

import io.github.ricardoasouz.referralhub.referral.api.ReferralDetail;

/**
 * Outcome of an intake request.
 *
 * @param referral the referral, new or existing
 * @param created  false when the message id had already been received (an idempotent replay)
 */
public record ReceiveResult(ReferralDetail referral, boolean created) {
}

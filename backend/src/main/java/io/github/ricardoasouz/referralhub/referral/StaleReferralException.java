package io.github.ricardoasouz.referralhub.referral;

/** The client acted on an old copy of the referral: someone else changed it in the meantime. */
public class StaleReferralException extends RuntimeException {

    public StaleReferralException(String reference, long expectedVersion, long actualVersion) {
        super("Referral " + reference + " has changed since you loaded it (your version " + expectedVersion
                + ", current version " + actualVersion + "). Reload and try again.");
    }
}

package io.github.ricardoasouz.referralhub.referral;

/** An action that the referral's current status does not allow, for example completing an untriaged referral. */
public class InvalidTransitionException extends RuntimeException {

    public InvalidTransitionException(String reference, ReferralStatus current, String action) {
        super("Cannot " + action + " referral " + reference + " while it is " + current + ".");
    }
}

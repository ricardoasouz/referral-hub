package io.github.ricardoasouz.referralhub.referral;

/** Display helpers for patient health identifiers. */
public final class HealthIdentifiers {

    private HealthIdentifiers() {
    }

    /**
     * Keeps only the last four characters, enough for staff to match a record on a worklist
     * without showing the full identifier on screen.
     */
    public static String mask(String identifier) {
        if (identifier == null || identifier.length() <= 4) {
            return "****";
        }
        return "****" + identifier.substring(identifier.length() - 4);
    }
}

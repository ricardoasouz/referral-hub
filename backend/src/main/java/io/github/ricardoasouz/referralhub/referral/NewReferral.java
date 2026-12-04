package io.github.ricardoasouz.referralhub.referral;

/** A validated incoming referral, independent of the channel (JSON or XML) it arrived on. */
public record NewReferral(
        String messageId,
        Patient patient,
        String referrerName,
        String referrerPracticeCode,
        Specialty specialty,
        Priority requestedPriority,
        String clinicalSummary) {
}

package io.github.ricardoasouz.referralhub.referral.api;

import java.time.LocalDate;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import io.github.ricardoasouz.referralhub.referral.NewReferral;
import io.github.ricardoasouz.referralhub.referral.Patient;
import io.github.ricardoasouz.referralhub.referral.Priority;
import io.github.ricardoasouz.referralhub.referral.Specialty;

/**
 * Intake payload. The JSON API binds it directly; the XML gateway builds it from a validated
 * XML message. Both channels then run the same Bean Validation rules below.
 */
public record CreateReferralRequest(
        @NotBlank
        @Size(max = 64)
        @Pattern(regexp = "[A-Za-z0-9._-]+", message = "may only contain letters, digits, '.', '_' and '-'")
        String messageId,

        @NotNull @Valid PatientData patient,

        @NotNull @Valid ReferrerData referrer,

        @NotNull Specialty specialty,

        @NotNull Priority requestedPriority,

        @NotBlank @Size(max = 4000) String clinicalSummary) {

    public NewReferral toNewReferral() {
        return new NewReferral(
                messageId.trim(),
                new Patient(patient.name().trim(), patient.dateOfBirth(), patient.healthIdentifier().trim()),
                referrer.name().trim(),
                referrer.practiceCode().trim(),
                specialty,
                requestedPriority,
                clinicalSummary.trim());
    }

    public record PatientData(
            @NotBlank @Size(max = 120) String name,

            @NotNull @Past LocalDate dateOfBirth,

            @NotBlank
            @Pattern(regexp = "[A-Za-z0-9-]{4,32}", message = "must be 4 to 32 letters, digits or '-'")
            String healthIdentifier) {
    }

    public record ReferrerData(
            @NotBlank @Size(max = 120) String name,

            @NotBlank
            @Pattern(regexp = "[A-Z0-9]{3,16}", message = "must be 3 to 16 upper-case letters or digits")
            String practiceCode) {
    }
}

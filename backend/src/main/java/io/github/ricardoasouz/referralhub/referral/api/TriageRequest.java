package io.github.ricardoasouz.referralhub.referral.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import io.github.ricardoasouz.referralhub.referral.Priority;

/** {@code version} is the version the clinician was looking at; a mismatch returns 409. */
public record TriageRequest(
        @NotNull Priority priority,
        @Size(max = 1000) String note,
        @NotBlank @Size(max = 120) String clinician,
        @NotNull Long version) {
}

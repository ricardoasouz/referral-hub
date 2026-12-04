package io.github.ricardoasouz.referralhub.referral.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RejectRequest(
        @NotBlank @Size(max = 500) String reason,
        @NotBlank @Size(max = 120) String clinician,
        @NotNull Long version) {
}

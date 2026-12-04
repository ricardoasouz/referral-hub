package io.github.ricardoasouz.referralhub.referral.api;

import java.time.LocalDate;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ScheduleRequest(
        @NotNull @FutureOrPresent LocalDate appointmentDate,
        @NotBlank @Size(max = 120) String clinician,
        @NotNull Long version) {
}

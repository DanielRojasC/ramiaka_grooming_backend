package com.ramiaka.grooming.discharge.controller.dto;

import jakarta.validation.constraints.NotBlank;
import org.jspecify.annotations.Nullable;

public record RegisterDischargeRequest(
        @NotBlank String version, @Nullable Boolean ownerAccepted) {}

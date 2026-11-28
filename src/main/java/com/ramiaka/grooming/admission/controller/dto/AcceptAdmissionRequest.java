package com.ramiaka.grooming.admission.controller.dto;

import com.ramiaka.grooming.admission.model.admission.enums.AcceptanceRelationship;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AcceptAdmissionRequest(
        @NotBlank String version,
        @NotBlank @Size(max = 120) String acceptedByName,
        @NotNull AcceptanceRelationship relationship,
        @AssertTrue(message = "Debe aceptar el ingreso") boolean accepted,
        boolean authSevereMatsShave,
        boolean authParasiteProtocol,
        boolean authVetEmergency,
        boolean authSuspendIfAggressive) {}

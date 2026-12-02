package com.ramiaka.grooming.admission.controller.dto;

import jakarta.validation.constraints.NotBlank;

public record VoidAdmissionRequest(@NotBlank String version) {}

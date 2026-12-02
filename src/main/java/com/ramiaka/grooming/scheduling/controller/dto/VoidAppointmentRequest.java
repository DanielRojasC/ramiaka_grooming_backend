package com.ramiaka.grooming.scheduling.controller.dto;

import jakarta.validation.constraints.NotBlank;

public record VoidAppointmentRequest(@NotBlank String version) {}

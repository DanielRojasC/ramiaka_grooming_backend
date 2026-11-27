package com.ramiaka.grooming.shared.web.dto;

import jakarta.validation.constraints.NotBlank;

/** Body of state-transition actions on resources protected by an opaque {@code version} (API contract §6). */
public record VersionRequest(@NotBlank String version) {}

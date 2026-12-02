package com.ramiaka.grooming.grooming.controller.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;
import org.springframework.web.multipart.MultipartFile;

/** Multipart form for {@code POST /grooming-sessions/{id}/finish}. {@code file} is optional. */
public record FinishGroomingSessionForm(
        @Nullable MultipartFile file,
        @NotBlank String version,
        @Nullable Boolean completeRemainingSteps,
        @Size(max = 200) @Nullable String caption,
        @Size(max = 4000) @Nullable String notes) {

    public boolean completeRemainingStepsOrDefault() {
        return completeRemainingSteps == null || Boolean.TRUE.equals(completeRemainingSteps);
    }
}

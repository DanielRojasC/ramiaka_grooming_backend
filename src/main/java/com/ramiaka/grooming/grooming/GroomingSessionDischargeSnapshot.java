package com.ramiaka.grooming.grooming;

import java.time.Instant;
import org.jspecify.annotations.Nullable;

public record GroomingSessionDischargeSnapshot(
        Long id,
        Long admissionId,
        Long appointmentId,
        Long petId,
        @Nullable Instant finishedAt) {}

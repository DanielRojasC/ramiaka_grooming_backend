package com.ramiaka.grooming.scheduling.controller.dto;

import java.time.Instant;
import org.jspecify.annotations.Nullable;

public record LinkedGroomingSessionSummary(
        Long id,
        String status,
        String statusName,
        Instant startedAt,
        @Nullable Instant finishedAt,
        long completedSteps,
        long totalSteps) {}

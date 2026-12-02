package com.ramiaka.grooming.admission;

import java.time.Instant;
import org.jspecify.annotations.Nullable;

/**
 * Published when an admission is soft-voided (ADR 0012). Grooming listens synchronously and
 * deletes the linked session + checklist when present.
 */
public record AdmissionVoided(
        long admissionId,
        long petId,
        @Nullable Long appointmentId,
        @Nullable Long groomingSessionId,
        Instant voidedAt) {}

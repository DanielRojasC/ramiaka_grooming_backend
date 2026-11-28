package com.ramiaka.grooming.admission;

import java.time.Instant;

/** Published when an admission transitions REGISTERED → ACCEPTED (same TX). */
public record AdmissionAccepted(
        long admissionId, long petId, long clientId, long appointmentId, long serviceCategoryId, Instant acceptedAt) {}

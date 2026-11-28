package com.ramiaka.grooming.admission;

import java.time.Instant;

public record AdmissionRegistered(
        long admissionId,
        long petId,
        long clientId,
        long appointmentId,
        long serviceCategoryId,
        Instant registeredAt) {}

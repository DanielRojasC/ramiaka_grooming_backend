package com.ramiaka.grooming.admission;

import java.time.Instant;

public record AdmissionDischargeContext(Long id, Long clientId, Long petId, Instant receivedAt) {}

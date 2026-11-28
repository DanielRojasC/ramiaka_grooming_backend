package com.ramiaka.grooming.scheduling;

import java.time.Instant;

public record WalkInAppointmentCommand(long clientId, long petId, long serviceCategoryId, Instant receivedAt) {}

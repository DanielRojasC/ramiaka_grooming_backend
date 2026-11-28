package com.ramiaka.grooming.scheduling;

public record AppointmentSnapshot(long id, long clientId, long petId, long serviceCategoryId, String statusName) {}

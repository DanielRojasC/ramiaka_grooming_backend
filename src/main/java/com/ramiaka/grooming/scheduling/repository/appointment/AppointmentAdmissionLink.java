package com.ramiaka.grooming.scheduling.repository.appointment;

import java.time.Instant;

public interface AppointmentAdmissionLink {

    Long getId();

    String getStatusName();

    Instant getReceivedAt();
}

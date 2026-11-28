package com.ramiaka.grooming.scheduling.repository.appointment;

import java.time.Instant;

public interface AppointmentDischargeLink {

    Long getId();

    String getStatusName();

    Instant getDeliveredAt();
}

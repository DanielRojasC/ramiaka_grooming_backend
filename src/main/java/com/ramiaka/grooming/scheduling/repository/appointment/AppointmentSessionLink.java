package com.ramiaka.grooming.scheduling.repository.appointment;

import java.time.Instant;
import org.jspecify.annotations.Nullable;

public interface AppointmentSessionLink {

    Long getId();

    String getStatusName();

    Instant getStartedAt();

    @Nullable
    Instant getFinishedAt();

    long getCompletedSteps();

    long getTotalSteps();
}

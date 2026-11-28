package com.ramiaka.grooming.scheduling.repository.appointment;

import org.jspecify.annotations.Nullable;

/** Projection of linked intake / attention / discharge ids and statuses by appointment. */
public interface AppointmentLinkRow {

    Long getAppointmentId();

    @Nullable
    Long getAdmissionId();

    @Nullable
    Long getGroomingSessionId();

    @Nullable
    String getGroomingSessionStatusName();

    @Nullable
    Long getDischargeId();

    @Nullable
    String getDischargeStatusName();
}

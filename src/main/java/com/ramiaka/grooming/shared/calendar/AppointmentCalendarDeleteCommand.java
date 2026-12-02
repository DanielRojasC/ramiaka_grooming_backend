package com.ramiaka.grooming.shared.calendar;

import org.jspecify.annotations.Nullable;

/** Payload for deleting a Google Calendar event tied to an appointment. */
public record AppointmentCalendarDeleteCommand(
        long actorUserId, long appointmentId, @Nullable String existingEventId) {}

package com.ramiaka.grooming.shared.calendar;

import java.time.LocalDate;
import java.time.LocalTime;
import org.jspecify.annotations.Nullable;

/** Payload for creating or updating a Google Calendar event for an appointment. */
public record AppointmentCalendarUpsertCommand(
        long actorUserId,
        long appointmentId,
        @Nullable String existingEventId,
        String title,
        LocalDate scheduledDate,
        LocalTime startTime,
        LocalTime endTime,
        @Nullable String description) {}

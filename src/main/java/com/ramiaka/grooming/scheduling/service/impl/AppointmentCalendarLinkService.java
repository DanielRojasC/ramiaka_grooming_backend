package com.ramiaka.grooming.scheduling.service.impl;

import com.ramiaka.grooming.scheduling.AppointmentCalendarLinkApi;
import com.ramiaka.grooming.scheduling.exception.enums.SchedulingError;
import com.ramiaka.grooming.scheduling.model.appointment.enums.AppointmentStatus;
import com.ramiaka.grooming.scheduling.repository.appointment.AppointmentRepository;
import com.ramiaka.grooming.shared.error.exception.BusinessRuleException;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Calendar link persistence for after-commit Google sync. Uses {@link Propagation#REQUIRES_NEW}
 * because callers run inside {@code TransactionSynchronization#afterCommit}, where the outer TX's
 * synchronizations are still active — plain {@code REQUIRED} can flush without a durable commit.
 */
@Service
public class AppointmentCalendarLinkService implements AppointmentCalendarLinkApi {

    private final AppointmentRepository appointments;

    public AppointmentCalendarLinkService(AppointmentRepository appointments) {
        this.appointments = appointments;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
    public @Nullable AppointmentCalendarLinkState findCalendarLinkState(long appointmentId) {
        return appointments
                .findByIdWithStatus(appointmentId)
                .map(appointment -> new AppointmentCalendarLinkState(
                        appointment.getId(),
                        appointment.getGoogleCalendarEventId(),
                        isCalendarDeleteStatus(appointment.apiStatus())))
                .orElse(null);
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean attachGoogleCalendarEventId(long appointmentId, String eventId) {
        var appointment = appointments
                .findByIdWithStatus(appointmentId)
                .orElseThrow(() -> new BusinessRuleException(SchedulingError.APPOINTMENT_NOT_FOUND));
        // Race: cancel/no-show may have won; do not keep a calendar link on those statuses.
        if (isCalendarDeleteStatus(appointment.apiStatus())) {
            appointment.clearGoogleCalendarEventId();
            appointments.saveAndFlush(appointment);
            return false;
        }
        appointment.attachGoogleCalendarEventId(eventId);
        appointments.saveAndFlush(appointment);
        return true;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void clearGoogleCalendarEventId(long appointmentId) {
        var appointment = appointments.findById(appointmentId).orElse(null);
        if (appointment == null) {
            return;
        }
        appointment.clearGoogleCalendarEventId();
        appointments.saveAndFlush(appointment);
    }

    private static boolean isCalendarDeleteStatus(AppointmentStatus status) {
        return status == AppointmentStatus.CANCELLED
                || status == AppointmentStatus.NO_SHOW
                || status == AppointmentStatus.VOIDED;
    }
}

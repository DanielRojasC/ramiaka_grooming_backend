package com.ramiaka.grooming.shared.calendar;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnMissingBean(AppointmentCalendarSyncPort.class)
public class NoOpAppointmentCalendarSyncPort implements AppointmentCalendarSyncPort {

    @Override
    public boolean isConnected(long userId) {
        return false;
    }

    @Override
    public void upsertAppointmentEvent(AppointmentCalendarUpsertCommand command) {
        // no-op
    }

    @Override
    public void deleteAppointmentEvent(AppointmentCalendarDeleteCommand command) {
        // no-op
    }
}

package com.ramiaka.grooming.scheduling.model.appointment.enums;

import java.util.Locale;

/** API status mapped to {@code config.status.name} on {@code business.appointment} (MVP). */
public enum AppointmentStatus {
    NOT_STARTED("SIN INICIAR"),
    IN_PROGRESS("EN PROGRESO"),
    COMPLETED("FINALIZADO");

    private final String dbName;

    AppointmentStatus(String dbName) {
        this.dbName = dbName;
    }

    public String dbName() {
        return dbName;
    }

    public static AppointmentStatus fromDbName(String name) {
        var normalized = name.strip().toUpperCase(Locale.ROOT);
        for (var status : values()) {
            if (status.dbName.equalsIgnoreCase(normalized)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Unknown appointment status name: " + name);
    }
}

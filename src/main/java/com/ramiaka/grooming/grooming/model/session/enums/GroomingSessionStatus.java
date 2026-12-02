package com.ramiaka.grooming.grooming.model.session.enums;

import java.util.Locale;

/** API status mapped to {@code config.status.name} for {@code business.attention}. */
public enum GroomingSessionStatus {
    ADMITTED("SIN INICIAR"),
    IN_PROGRESS("EN PROGRESO"),
    FINISHED("FINALIZADO"),
    /** Defensive mapping; void of REGISTERED deletes the row instead of leaving CANCELADO (ADR 0012). */
    CANCELLED("CANCELADO");

    private final String dbName;

    GroomingSessionStatus(String dbName) {
        this.dbName = dbName;
    }

    public String dbName() {
        return dbName;
    }

    public static GroomingSessionStatus fromDbName(String name) {
        var normalized = name.strip().toUpperCase(Locale.ROOT);
        for (var status : values()) {
            if (status.dbName.equalsIgnoreCase(normalized)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Unknown grooming session status name: " + name);
    }
}

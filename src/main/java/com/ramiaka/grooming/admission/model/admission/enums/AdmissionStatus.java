package com.ramiaka.grooming.admission.model.admission.enums;

import java.util.Locale;

/** API status mapped to {@code config.status.name} (ADR 0006). */
public enum AdmissionStatus {
    DRAFT("SIN INICIAR"),
    REGISTERED("EN PROGRESO"),
    ACCEPTED("FINALIZADO"),
    /** Soft-void (ADR 0012); BD {@code CANCELADO}. */
    VOIDED("CANCELADO");

    private final String dbName;

    AdmissionStatus(String dbName) {
        this.dbName = dbName;
    }

    public String dbName() {
        return dbName;
    }

    public static AdmissionStatus fromDbName(String name) {
        var normalized = name.strip().toUpperCase(Locale.ROOT);
        for (var status : values()) {
            if (status.dbName.equalsIgnoreCase(normalized)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Unknown admission status name: " + name);
    }
}

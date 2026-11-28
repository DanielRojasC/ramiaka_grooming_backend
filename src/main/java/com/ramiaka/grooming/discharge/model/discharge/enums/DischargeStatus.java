package com.ramiaka.grooming.discharge.model.discharge.enums;

import java.util.Locale;

/** API status mapped to {@code config.status.name} (ADR 0009). */
public enum DischargeStatus {
    DRAFT("SIN INICIAR"),
    DELIVERED("FINALIZADO");

    private final String dbName;

    DischargeStatus(String dbName) {
        this.dbName = dbName;
    }

    public String dbName() {
        return dbName;
    }

    public static DischargeStatus fromDbName(String name) {
        var normalized = name.strip().toUpperCase(Locale.ROOT);
        for (var status : values()) {
            if (status.dbName.equalsIgnoreCase(normalized)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Unknown discharge status name: " + name);
    }
}

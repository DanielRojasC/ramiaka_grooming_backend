package com.ramiaka.grooming.grooming.model.checklist.enums;

import java.util.Locale;

/** API status for a checklist item, derived from BD flags + {@code config.status.name}. */
public enum ChecklistItemStatus {
    PENDING,
    IN_PROGRESS,
    COMPLETED,
    SKIPPED;

    public static ChecklistItemStatus from(boolean done, boolean skipped, String statusName) {
        if (skipped) {
            return SKIPPED;
        }
        if (done) {
            return COMPLETED;
        }
        var normalized = statusName.strip().toUpperCase(Locale.ROOT);
        if ("FINALIZADO".equals(normalized)) {
            return COMPLETED;
        }
        if ("EN PROGRESO".equals(normalized)) {
            return IN_PROGRESS;
        }
        return PENDING;
    }
}

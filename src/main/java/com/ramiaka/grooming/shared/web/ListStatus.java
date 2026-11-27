package com.ramiaka.grooming.shared.web;

import org.jspecify.annotations.Nullable;

/** Record-state filter shared by list endpoints (contract §4: {@code status=ACTIVE|INACTIVE|ALL}). */
public enum ListStatus {
    ACTIVE,
    INACTIVE,
    ALL;

    /** Value for the {@code active} column filter, or {@code null} when no filter applies. */
    public @Nullable Boolean activeFilter() {
        return switch (this) {
            case ACTIVE -> Boolean.TRUE;
            case INACTIVE -> Boolean.FALSE;
            case ALL -> null;
        };
    }
}

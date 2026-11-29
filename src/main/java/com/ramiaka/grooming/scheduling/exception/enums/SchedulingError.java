package com.ramiaka.grooming.scheduling.exception.enums;

import com.ramiaka.grooming.shared.error.ErrorCode;
import org.springframework.http.HttpStatus;

public enum SchedulingError implements ErrorCode {
    APPOINTMENT_NOT_FOUND(HttpStatus.UNPROCESSABLE_CONTENT, "La cita indicada no existe."),
    APPOINTMENT_PET_MISMATCH(
            HttpStatus.UNPROCESSABLE_CONTENT, "La cita no corresponde a la mascota o al cliente del ingreso."),
    CATALOG_ENTRY_NOT_FOUND(HttpStatus.UNPROCESSABLE_CONTENT, "La entrada de catálogo no existe o está inactiva."),
    APPOINTMENT_OVERLAP(HttpStatus.CONFLICT, "La cita se cruza con otra programada."),
    INVALID_STATUS_TRANSITION(HttpStatus.UNPROCESSABLE_CONTENT, "Esta cita no admite esa acción en su estado actual.");

    private final HttpStatus status;
    private final String message;

    SchedulingError(HttpStatus status, String message) {
        this.status = status;
        this.message = message;
    }

    @Override
    public HttpStatus status() {
        return status;
    }

    @Override
    public String message() {
        return message;
    }
}

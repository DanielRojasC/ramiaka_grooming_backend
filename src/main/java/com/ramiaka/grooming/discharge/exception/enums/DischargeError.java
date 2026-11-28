package com.ramiaka.grooming.discharge.exception.enums;

import com.ramiaka.grooming.shared.error.ErrorCode;
import org.springframework.http.HttpStatus;

public enum DischargeError implements ErrorCode {
    DISCHARGE_NOT_FOUND(HttpStatus.NOT_FOUND, "El egreso no existe."),
    DISCHARGE_ALREADY_EXISTS(HttpStatus.CONFLICT, "Ya existe un egreso para esta atención."),
    INVALID_STATUS_TRANSITION(HttpStatus.UNPROCESSABLE_CONTENT, "El egreso no admite esta acción en su estado actual."),
    CATALOG_ENTRY_NOT_FOUND(HttpStatus.UNPROCESSABLE_CONTENT, "La entrada de catálogo no existe o está inactiva."),
    DISCHARGE_BEFORE_ADMISSION(
            HttpStatus.UNPROCESSABLE_CONTENT, "La fecha de egreso no puede ser anterior a la del ingreso.");

    private final HttpStatus status;
    private final String message;

    DischargeError(HttpStatus status, String message) {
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

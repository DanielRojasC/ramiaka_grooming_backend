package com.ramiaka.grooming.admission.exception.enums;

import com.ramiaka.grooming.shared.error.ErrorCode;
import org.springframework.http.HttpStatus;

public enum AdmissionError implements ErrorCode {
    ADMISSION_NOT_FOUND(HttpStatus.NOT_FOUND, "El ingreso no existe."),
    PET_HAS_ACTIVE_SESSION(HttpStatus.CONFLICT, "La mascota ya tiene un ingreso o atención activa."),
    APPOINTMENT_HAS_SESSION(HttpStatus.CONFLICT, "La cita ya tiene una atención asociada."),
    INVALID_STATUS_TRANSITION(
            HttpStatus.UNPROCESSABLE_CONTENT, "El ingreso no admite esta acción en su estado actual."),
    CATALOG_ENTRY_NOT_FOUND(HttpStatus.UNPROCESSABLE_CONTENT, "La entrada de catálogo no existe o está inactiva."),
    SERVICE_CATEGORY_INACTIVE(HttpStatus.UNPROCESSABLE_CONTENT, "La categoría de servicio está inactiva."),
    APPOINTMENT_NOT_FOUND(HttpStatus.UNPROCESSABLE_CONTENT, "La cita indicada no existe."),
    APPOINTMENT_PET_MISMATCH(
            HttpStatus.UNPROCESSABLE_CONTENT, "La cita no corresponde a la mascota o al cliente del ingreso."),
    APPOINTMENT_REQUIRED(HttpStatus.UNPROCESSABLE_CONTENT, "El ingreso debe estar vinculado a una cita."),
    SESSION_STEPS_EMPTY(
            HttpStatus.UNPROCESSABLE_CONTENT,
            "La categoría de servicio no tiene pasos activos para armar el checklist.");

    private final HttpStatus status;
    private final String message;

    AdmissionError(HttpStatus status, String message) {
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

package com.ramiaka.grooming.grooming.exception.enums;

import com.ramiaka.grooming.shared.error.ErrorCode;
import org.springframework.http.HttpStatus;

public enum GroomingError implements ErrorCode {
    PET_HAS_ACTIVE_SESSION(HttpStatus.CONFLICT, "La mascota ya tiene un ingreso o atención activa."),
    APPOINTMENT_HAS_SESSION(HttpStatus.CONFLICT, "La cita ya tiene una atención asociada."),
    SESSION_STEPS_EMPTY(
            HttpStatus.UNPROCESSABLE_CONTENT,
            "La categoría de servicio no tiene pasos activos para armar el checklist."),
    CATALOG_ENTRY_NOT_FOUND(HttpStatus.UNPROCESSABLE_CONTENT, "La entrada de catálogo no existe o está inactiva."),
    GROOMING_SESSION_NOT_FOUND(HttpStatus.NOT_FOUND, "La atención no existe."),
    CHECKLIST_ITEM_NOT_FOUND(HttpStatus.NOT_FOUND, "El paso del checklist no existe."),
    SKIP_REQUIRES_NOTE(HttpStatus.UNPROCESSABLE_CONTENT, "Para omitir un paso debes registrar una observación."),
    INVALID_STATUS_TRANSITION(
            HttpStatus.UNPROCESSABLE_CONTENT, "La atención ya está finalizada o no admite esta transición."),
    CHECKLIST_INCOMPLETE(
            HttpStatus.UNPROCESSABLE_CONTENT,
            "Hay pasos pendientes. Complétalos, omítelos o finaliza marcando el resto como hechos."),
    PHOTO_TYPE_NOT_FOUND(HttpStatus.UNPROCESSABLE_CONTENT, "El tipo de fotografía no existe o está inactivo."),
    SESSION_NOT_FINISHED(HttpStatus.UNPROCESSABLE_CONTENT, "La atención debe estar finalizada para crear el egreso.");

    private final HttpStatus status;
    private final String message;

    GroomingError(HttpStatus status, String message) {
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

package com.ramiaka.grooming.shared.error.enums;

import com.ramiaka.grooming.shared.error.ErrorCode;
import org.springframework.http.HttpStatus;

public enum CommonError implements ErrorCode {
    VALIDATION_FAILED(HttpStatus.BAD_REQUEST, "Revisa los campos marcados."),
    MALFORMED_REQUEST(HttpStatus.BAD_REQUEST, "La solicitud no es válida."),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "Debes iniciar sesión."),
    TOKEN_EXPIRED(HttpStatus.UNAUTHORIZED, "Tu sesión expiró. Vuelve a iniciar sesión."),
    FORBIDDEN(HttpStatus.FORBIDDEN, "No tienes permiso para esta acción."),
    NOT_FOUND(HttpStatus.NOT_FOUND, "El recurso solicitado no existe."),
    CONCURRENT_MODIFICATION(HttpStatus.CONFLICT, "Este registro cambió en otro dispositivo."),
    DATA_CONFLICT(HttpStatus.CONFLICT, "La operación entra en conflicto con datos existentes."),
    FILE_TOO_LARGE(HttpStatus.CONTENT_TOO_LARGE, "El archivo supera el tamaño permitido."),
    UNSUPPORTED_MEDIA_TYPE(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "El tipo de archivo no está permitido."),
    IDEMPOTENCY_KEY_REUSED(HttpStatus.UNPROCESSABLE_CONTENT, "La clave de idempotencia ya se usó con otra solicitud."),
    RATE_LIMITED(HttpStatus.TOO_MANY_REQUESTS, "Demasiadas solicitudes. Intenta de nuevo en un momento."),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "Ocurrió un error inesperado.");

    private final HttpStatus status;
    private final String message;

    CommonError(HttpStatus status, String message) {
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

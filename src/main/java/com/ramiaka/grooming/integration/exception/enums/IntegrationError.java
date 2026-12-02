package com.ramiaka.grooming.integration.exception.enums;

import com.ramiaka.grooming.shared.error.ErrorCode;
import org.springframework.http.HttpStatus;

public enum IntegrationError implements ErrorCode {
    GOOGLE_CALENDAR_NOT_CONFIGURED(
            HttpStatus.SERVICE_UNAVAILABLE, "Google Calendar no está configurado en el servidor."),
    GOOGLE_OAUTH_FAILED(HttpStatus.UNPROCESSABLE_CONTENT, "No se pudo conectar Google Calendar.");

    private final HttpStatus status;
    private final String message;

    IntegrationError(HttpStatus status, String message) {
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

package com.ramiaka.grooming.auth.exception.enums;

import com.ramiaka.grooming.shared.error.ErrorCode;
import org.springframework.http.HttpStatus;

public enum AuthError implements ErrorCode {
    INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "Correo o contraseña incorrectos."),
    ACCOUNT_LOCKED(HttpStatus.LOCKED, "La cuenta está bloqueada temporalmente. Intenta más tarde."),
    SESSION_REVOKED(HttpStatus.UNAUTHORIZED, "La sesión ya no es válida. Vuelve a iniciar sesión."),
    TOKEN_EXPIRED(HttpStatus.UNAUTHORIZED, "Tu sesión expiró. Vuelve a iniciar sesión."),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "Debes iniciar sesión."),
    FORBIDDEN(HttpStatus.FORBIDDEN, "No tienes permiso para esta acción."),
    WEAK_PASSWORD(HttpStatus.BAD_REQUEST, "La contraseña no cumple la política de seguridad."),
    INVALID_RESET_TOKEN(HttpStatus.BAD_REQUEST, "El enlace de restablecimiento no es válido o expiró.");

    private final HttpStatus status;
    private final String message;

    AuthError(HttpStatus status, String message) {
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

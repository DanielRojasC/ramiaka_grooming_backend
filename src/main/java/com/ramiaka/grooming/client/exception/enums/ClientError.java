package com.ramiaka.grooming.client.exception.enums;

import com.ramiaka.grooming.shared.error.ErrorCode;
import org.springframework.http.HttpStatus;

public enum ClientError implements ErrorCode {
    CLIENT_NOT_FOUND(HttpStatus.NOT_FOUND, "El cliente no existe."),
    CLIENT_DOCUMENT_EXISTS(HttpStatus.CONFLICT, "Ya existe un cliente con ese documento."),
    POSSIBLE_DUPLICATE_CLIENT(HttpStatus.CONFLICT, "Ya existe un cliente con datos similares."),
    CATALOG_ENTRY_NOT_FOUND(HttpStatus.UNPROCESSABLE_CONTENT, "La entrada de catálogo no existe o está inactiva.");

    private final HttpStatus status;
    private final String message;

    ClientError(HttpStatus status, String message) {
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

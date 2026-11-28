package com.ramiaka.grooming.catalog.exception.enums;

import com.ramiaka.grooming.shared.error.ErrorCode;
import org.springframework.http.HttpStatus;

public enum CatalogError implements ErrorCode {
    SPECIES_NOT_FOUND(HttpStatus.NOT_FOUND, "La especie no existe."),
    CATALOG_ENTRY_NOT_FOUND(HttpStatus.UNPROCESSABLE_CONTENT, "La entrada de catálogo no existe o está inactiva."),
    SERVICE_CATEGORY_INACTIVE(HttpStatus.UNPROCESSABLE_CONTENT, "La categoría de servicio está inactiva.");

    private final HttpStatus status;
    private final String message;

    CatalogError(HttpStatus status, String message) {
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

package com.ramiaka.grooming.pet.exception.enums;

import com.ramiaka.grooming.shared.error.ErrorCode;
import org.springframework.http.HttpStatus;

public enum PetError implements ErrorCode {
    PET_NOT_FOUND(HttpStatus.NOT_FOUND, "La mascota no existe."),
    PET_PROFILE_PHOTO_NOT_FOUND(HttpStatus.NOT_FOUND, "La mascota no tiene foto de perfil."),
    PET_INACTIVE(HttpStatus.UNPROCESSABLE_CONTENT, "La mascota está inactiva."),
    CATALOG_ENTRY_NOT_FOUND(HttpStatus.UNPROCESSABLE_CONTENT, "La entrada de catálogo no existe o está inactiva."),
    BREED_SPECIES_MISMATCH(HttpStatus.UNPROCESSABLE_CONTENT, "La raza no pertenece a la especie indicada.");

    private final HttpStatus status;
    private final String message;

    PetError(HttpStatus status, String message) {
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

package com.ramiaka.grooming.catalog.controller.dto;

import com.ramiaka.grooming.catalog.model.documenttype.DocumentType;

public record DocumentTypeResponse(Long id, String code, String name, boolean active) {

    public static DocumentTypeResponse from(DocumentType documentType) {
        return new DocumentTypeResponse(
                documentType.getId(), documentType.getCode(), documentType.getName(), documentType.isActive());
    }
}

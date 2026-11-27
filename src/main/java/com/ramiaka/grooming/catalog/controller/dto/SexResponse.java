package com.ramiaka.grooming.catalog.controller.dto;

import com.ramiaka.grooming.catalog.model.sex.Sex;

public record SexResponse(Long id, String name, boolean active) {

    public static SexResponse from(Sex sex) {
        return new SexResponse(sex.getId(), sex.getName(), sex.isActive());
    }
}

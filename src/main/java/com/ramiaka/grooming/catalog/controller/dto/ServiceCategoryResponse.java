package com.ramiaka.grooming.catalog.controller.dto;

import com.ramiaka.grooming.catalog.model.offeringcategory.OfferingCategory;

public record ServiceCategoryResponse(Long id, String name, boolean active) {

    public static ServiceCategoryResponse from(OfferingCategory category) {
        return new ServiceCategoryResponse(category.getId(), category.getName(), category.isActive());
    }
}

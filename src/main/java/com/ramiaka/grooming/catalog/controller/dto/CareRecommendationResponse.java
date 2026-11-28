package com.ramiaka.grooming.catalog.controller.dto;

import com.ramiaka.grooming.catalog.model.carerecommendation.CareRecommendation;

public record CareRecommendationResponse(Long id, String name, boolean active) {

    public static CareRecommendationResponse from(CareRecommendation recommendation) {
        return new CareRecommendationResponse(
                recommendation.getId(), recommendation.getName(), recommendation.isActive());
    }
}

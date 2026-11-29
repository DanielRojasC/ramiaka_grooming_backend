package com.ramiaka.grooming.catalog.service;

import com.ramiaka.grooming.catalog.CatalogApi;
import com.ramiaka.grooming.catalog.controller.dto.AgeUnitResponse;
import com.ramiaka.grooming.catalog.controller.dto.BreedResponse;
import com.ramiaka.grooming.catalog.controller.dto.CancellationReasonResponse;
import com.ramiaka.grooming.catalog.controller.dto.CareRecommendationResponse;
import com.ramiaka.grooming.catalog.controller.dto.CoatTypeResponse;
import com.ramiaka.grooming.catalog.controller.dto.DocumentTypeResponse;
import com.ramiaka.grooming.catalog.controller.dto.PetSizeResponse;
import com.ramiaka.grooming.catalog.controller.dto.ServiceCategoryResponse;
import com.ramiaka.grooming.catalog.controller.dto.SexResponse;
import com.ramiaka.grooming.catalog.controller.dto.SpeciesResponse;
import com.ramiaka.grooming.catalog.controller.dto.TriageDecisionResponse;
import java.util.List;

public interface CatalogService extends CatalogApi {

    List<DocumentTypeResponse> listDocumentTypes();

    List<SpeciesResponse> listSpecies();

    List<BreedResponse> listBreeds(long speciesId);

    List<PetSizeResponse> listPetSizes();

    List<CoatTypeResponse> listCoatTypes();

    List<SexResponse> listSexes();

    List<AgeUnitResponse> listAgeUnits();

    List<TriageDecisionResponse> listTriageDecisions();

    List<ServiceCategoryResponse> listServiceCategories();

    List<CareRecommendationResponse> listCareRecommendations();

    List<CancellationReasonResponse> listCancellationReasons();
}

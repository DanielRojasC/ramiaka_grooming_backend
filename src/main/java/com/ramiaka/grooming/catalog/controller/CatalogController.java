package com.ramiaka.grooming.catalog.controller;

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
import com.ramiaka.grooming.catalog.service.CatalogService;
import com.ramiaka.grooming.shared.web.ApiPaths;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiPaths.CATALOGS)
@Tag(name = "Catálogos", description = "Listados de referencia activos")
public class CatalogController {

    private final CatalogService catalogs;

    public CatalogController(CatalogService catalogs) {
        this.catalogs = catalogs;
    }

    @GetMapping("/document-types")
    @Operation(summary = "Tipos de documento activos")
    public List<DocumentTypeResponse> documentTypes() {
        return catalogs.listDocumentTypes();
    }

    @GetMapping("/species")
    @Operation(summary = "Especies activas")
    public List<SpeciesResponse> species() {
        return catalogs.listSpecies();
    }

    @GetMapping("/species/{id}/breeds")
    @Operation(summary = "Razas activas de una especie")
    public List<BreedResponse> breeds(@PathVariable("id") long speciesId) {
        return catalogs.listBreeds(speciesId);
    }

    @GetMapping("/pet-sizes")
    @Operation(summary = "Tamaños de mascota activos")
    public List<PetSizeResponse> petSizes() {
        return catalogs.listPetSizes();
    }

    @GetMapping("/coat-types")
    @Operation(summary = "Tipos de pelaje activos")
    public List<CoatTypeResponse> coatTypes() {
        return catalogs.listCoatTypes();
    }

    @GetMapping("/sexes")
    @Operation(summary = "Sexos activos")
    public List<SexResponse> sexes() {
        return catalogs.listSexes();
    }

    @GetMapping("/age-units")
    @Operation(summary = "Unidades de edad activas")
    public List<AgeUnitResponse> ageUnits() {
        return catalogs.listAgeUnits();
    }

    @GetMapping("/triage-decisions")
    @Operation(summary = "Decisiones operativas de triage activas")
    public List<TriageDecisionResponse> triageDecisions() {
        return catalogs.listTriageDecisions();
    }

    @GetMapping("/service-categories")
    @Operation(summary = "Categorías de servicio activas")
    public List<ServiceCategoryResponse> serviceCategories() {
        return catalogs.listServiceCategories();
    }

    @GetMapping("/care-recommendations")
    @Operation(summary = "Recomendaciones de cuidado activas")
    public List<CareRecommendationResponse> careRecommendations() {
        return catalogs.listCareRecommendations();
    }

    @GetMapping("/cancellation-reasons")
    @Operation(summary = "Motivos de cancelación de cita activos")
    public List<CancellationReasonResponse> cancellationReasons() {
        return catalogs.listCancellationReasons();
    }
}

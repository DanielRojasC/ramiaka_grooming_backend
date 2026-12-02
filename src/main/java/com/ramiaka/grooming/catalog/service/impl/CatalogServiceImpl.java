package com.ramiaka.grooming.catalog.service.impl;

import com.ramiaka.grooming.catalog.OfferingCategorySnapshot;
import com.ramiaka.grooming.catalog.OfferingStepSnapshot;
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
import com.ramiaka.grooming.catalog.exception.enums.CatalogError;
import com.ramiaka.grooming.catalog.repository.ageunit.AgeUnitRepository;
import com.ramiaka.grooming.catalog.repository.breed.BreedRepository;
import com.ramiaka.grooming.catalog.repository.cancellationreason.CancellationReasonRepository;
import com.ramiaka.grooming.catalog.repository.carerecommendation.CareRecommendationRepository;
import com.ramiaka.grooming.catalog.repository.coattype.CoatTypeRepository;
import com.ramiaka.grooming.catalog.repository.documenttype.DocumentTypeRepository;
import com.ramiaka.grooming.catalog.repository.offeringcategory.OfferingCategoryRepository;
import com.ramiaka.grooming.catalog.repository.offeringstep.OfferingStepRepository;
import com.ramiaka.grooming.catalog.repository.petsize.PetSizeRepository;
import com.ramiaka.grooming.catalog.repository.sex.SexRepository;
import com.ramiaka.grooming.catalog.repository.species.SpeciesRepository;
import com.ramiaka.grooming.catalog.repository.triagedecision.TriageDecisionRepository;
import com.ramiaka.grooming.catalog.service.CatalogService;
import com.ramiaka.grooming.shared.error.exception.BusinessRuleException;
import com.ramiaka.grooming.shared.error.exception.NotFoundException;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CatalogServiceImpl implements CatalogService {

    /** Read-mostly catalogs; no write APIs today — in-process cache, process lifetime. */
    private final ConcurrentHashMap<String, Object> listCache = new ConcurrentHashMap<>();

    private final DocumentTypeRepository documentTypes;
    private final SpeciesRepository species;
    private final BreedRepository breeds;
    private final PetSizeRepository petSizes;
    private final CoatTypeRepository coatTypes;
    private final SexRepository sexes;
    private final AgeUnitRepository ageUnits;
    private final TriageDecisionRepository triageDecisions;
    private final OfferingCategoryRepository offeringCategories;
    private final OfferingStepRepository offeringSteps;
    private final CareRecommendationRepository careRecommendations;
    private final CancellationReasonRepository cancellationReasons;

    public CatalogServiceImpl(
            DocumentTypeRepository documentTypes,
            SpeciesRepository species,
            BreedRepository breeds,
            PetSizeRepository petSizes,
            CoatTypeRepository coatTypes,
            SexRepository sexes,
            AgeUnitRepository ageUnits,
            TriageDecisionRepository triageDecisions,
            OfferingCategoryRepository offeringCategories,
            OfferingStepRepository offeringSteps,
            CareRecommendationRepository careRecommendations,
            CancellationReasonRepository cancellationReasons) {
        this.documentTypes = documentTypes;
        this.species = species;
        this.breeds = breeds;
        this.petSizes = petSizes;
        this.coatTypes = coatTypes;
        this.sexes = sexes;
        this.ageUnits = ageUnits;
        this.triageDecisions = triageDecisions;
        this.offeringCategories = offeringCategories;
        this.offeringSteps = offeringSteps;
        this.careRecommendations = careRecommendations;
        this.cancellationReasons = cancellationReasons;
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<DocumentTypeResponse> listDocumentTypes() {
        return cachedList("documentTypes", () -> documentTypes.findByActiveTrue().stream()
                .map(DocumentTypeResponse::from)
                .toList());
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<SpeciesResponse> listSpecies() {
        return cachedList("species", () -> species.findByActiveTrue().stream()
                .map(SpeciesResponse::from)
                .toList());
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<BreedResponse> listBreeds(long speciesId) {
        if (!species.existsById(speciesId)) {
            throw new NotFoundException(CatalogError.SPECIES_NOT_FOUND);
        }
        return cachedList("breeds:" + speciesId, () -> breeds.findBySpeciesIdAndActiveTrue(speciesId).stream()
                .map(BreedResponse::from)
                .toList());
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<PetSizeResponse> listPetSizes() {
        return cachedList("petSizes", () -> petSizes.findByActiveTrue().stream()
                .map(PetSizeResponse::from)
                .toList());
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<CoatTypeResponse> listCoatTypes() {
        return cachedList("coatTypes", () -> coatTypes.findByActiveTrue().stream()
                .map(CoatTypeResponse::from)
                .toList());
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<SexResponse> listSexes() {
        return cachedList(
                "sexes",
                () -> sexes.findByActiveTrue().stream().map(SexResponse::from).toList());
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<AgeUnitResponse> listAgeUnits() {
        return cachedList("ageUnits", () -> ageUnits.findByActiveTrue().stream()
                .map(AgeUnitResponse::from)
                .toList());
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<TriageDecisionResponse> listTriageDecisions() {
        return cachedList("triageDecisions", () -> triageDecisions.findByActiveTrueOrderByIdAsc().stream()
                .map(TriageDecisionResponse::from)
                .toList());
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<ServiceCategoryResponse> listServiceCategories() {
        return cachedList("serviceCategories", () -> offeringCategories.findByActiveTrueOrderByIdAsc().stream()
                .map(ServiceCategoryResponse::from)
                .toList());
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<CareRecommendationResponse> listCareRecommendations() {
        return cachedList("careRecommendations", () -> careRecommendations.findByActiveTrueOrderByIdAsc().stream()
                .map(CareRecommendationResponse::from)
                .toList());
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<CancellationReasonResponse> listCancellationReasons() {
        return cachedList("cancellationReasons", () -> cancellationReasons.findByActiveTrueOrderByIdAsc().stream()
                .map(CancellationReasonResponse::from)
                .toList());
    }

    @SuppressWarnings("unchecked")
    private <T> List<T> cachedList(String key, Supplier<List<T>> loader) {
        return (List<T>) listCache.computeIfAbsent(key, ignored -> loader.get());
    }

    @Override
    public OfferingCategorySnapshot requireActiveCategory(long categoryId) {
        var category = offeringCategories
                .findById(categoryId)
                .orElseThrow(() -> new BusinessRuleException(CatalogError.CATALOG_ENTRY_NOT_FOUND));
        if (!category.isActive()) {
            throw new BusinessRuleException(CatalogError.SERVICE_CATEGORY_INACTIVE);
        }
        return new OfferingCategorySnapshot(category.getId(), category.getName(), category.isActive());
    }

    @Override
    public Optional<OfferingCategorySnapshot> findCategoryById(long categoryId) {
        return offeringCategories
                .findById(categoryId)
                .map(category ->
                        new OfferingCategorySnapshot(category.getId(), category.getName(), category.isActive()));
    }

    @Override
    public Map<Long, OfferingCategorySnapshot> findCategoriesByIds(Collection<Long> categoryIds) {
        if (categoryIds == null || categoryIds.isEmpty()) {
            return Map.of();
        }
        return offeringCategories.findAllById(categoryIds).stream()
                .map(category ->
                        new OfferingCategorySnapshot(category.getId(), category.getName(), category.isActive()))
                .collect(Collectors.toMap(OfferingCategorySnapshot::id, c -> c, (a, b) -> a));
    }

    @Override
    public List<OfferingStepSnapshot> listActiveStepsByCategoryId(long categoryId) {
        return offeringSteps.findByCategory_IdAndActiveTrueOrderByIdAsc(categoryId).stream()
                .map(step -> new OfferingStepSnapshot(step.getId(), categoryId, step.getName(), step.isActive()))
                .toList();
    }

    @Override
    public List<OfferingStepSnapshot> findStepsByIds(Collection<Long> stepIds) {
        if (stepIds == null || stepIds.isEmpty()) {
            return List.of();
        }
        return offeringSteps.findAllById(stepIds).stream()
                .map(step -> new OfferingStepSnapshot(
                        step.getId(), step.getCategory().getId(), step.getName(), step.isActive()))
                .toList();
    }
}

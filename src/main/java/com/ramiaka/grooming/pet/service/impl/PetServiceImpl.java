package com.ramiaka.grooming.pet.service.impl;

import com.ramiaka.grooming.audit.AuditAction;
import com.ramiaka.grooming.audit.AuditRecorder;
import com.ramiaka.grooming.catalog.model.ageunit.AgeUnit;
import com.ramiaka.grooming.catalog.model.breed.Breed;
import com.ramiaka.grooming.catalog.model.coattype.CoatType;
import com.ramiaka.grooming.catalog.model.petsize.PetSize;
import com.ramiaka.grooming.catalog.model.sex.Sex;
import com.ramiaka.grooming.catalog.model.species.Species;
import com.ramiaka.grooming.catalog.repository.ageunit.AgeUnitRepository;
import com.ramiaka.grooming.catalog.repository.breed.BreedRepository;
import com.ramiaka.grooming.catalog.repository.coattype.CoatTypeRepository;
import com.ramiaka.grooming.catalog.repository.petsize.PetSizeRepository;
import com.ramiaka.grooming.catalog.repository.sex.SexRepository;
import com.ramiaka.grooming.catalog.repository.species.SpeciesRepository;
import com.ramiaka.grooming.client.ClientApi;
import com.ramiaka.grooming.client.ClientContact;
import com.ramiaka.grooming.pet.NewPetCommand;
import com.ramiaka.grooming.pet.PetSnapshot;
import com.ramiaka.grooming.pet.controller.dto.CreatePetRequest;
import com.ramiaka.grooming.pet.controller.dto.PetDetailResponse;
import com.ramiaka.grooming.pet.controller.dto.PetProfilePhotoResponse;
import com.ramiaka.grooming.pet.controller.dto.PetProfilePhotoThumbnailResponse;
import com.ramiaka.grooming.pet.controller.dto.PetSummaryResponse;
import com.ramiaka.grooming.pet.controller.dto.UpdatePetRequest;
import com.ramiaka.grooming.pet.exception.enums.PetError;
import com.ramiaka.grooming.pet.model.pet.Pet;
import com.ramiaka.grooming.pet.model.pet.PetListing;
import com.ramiaka.grooming.pet.model.pet.PetProfilePhoto;
import com.ramiaka.grooming.pet.repository.pet.PetListingRepository;
import com.ramiaka.grooming.pet.repository.pet.PetRepository;
import com.ramiaka.grooming.pet.repository.pet.PetSpecifications;
import com.ramiaka.grooming.pet.service.PetService;
import com.ramiaka.grooming.shared.error.exception.BusinessRuleException;
import com.ramiaka.grooming.shared.error.exception.NotFoundException;
import com.ramiaka.grooming.shared.idempotency.IdempotencyService;
import com.ramiaka.grooming.shared.web.ListStatus;
import com.ramiaka.grooming.shared.web.PageRequests;
import com.ramiaka.grooming.shared.web.SearchTerm;
import com.ramiaka.grooming.shared.web.VersionParam;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class PetServiceImpl implements PetService {

    private static final String ENTITY = "Pet";
    private static final String CREATE_SCOPE = "pet.create";
    private static final Sort DEFAULT_SORT = Sort.by(Sort.Order.asc("name"));
    private static final Set<String> TEXT_SORTS = Set.of("name");

    private final PetRepository pets;
    private final PetListingRepository listings;
    private final SpeciesRepository species;
    private final BreedRepository breeds;
    private final SexRepository sexes;
    private final PetSizeRepository sizes;
    private final CoatTypeRepository coatTypes;
    private final AgeUnitRepository ageUnits;
    private final AuditRecorder audit;
    private final ClientApi clientApi;
    private final IdempotencyService idempotency;
    private final PetProfilePhotoThumbnailCache thumbnails;

    public PetServiceImpl(
            PetRepository pets,
            PetListingRepository listings,
            SpeciesRepository species,
            BreedRepository breeds,
            SexRepository sexes,
            PetSizeRepository sizes,
            CoatTypeRepository coatTypes,
            AgeUnitRepository ageUnits,
            AuditRecorder audit,
            ClientApi clientApi,
            IdempotencyService idempotency,
            PetProfilePhotoThumbnailCache thumbnails) {
        this.pets = pets;
        this.listings = listings;
        this.species = species;
        this.breeds = breeds;
        this.sexes = sexes;
        this.sizes = sizes;
        this.coatTypes = coatTypes;
        this.ageUnits = ageUnits;
        this.audit = audit;
        this.clientApi = clientApi;
        this.idempotency = idempotency;
        this.thumbnails = thumbnails;
    }

    @Override
    @Transactional
    public List<PetSnapshot> createForClient(long clientId, List<NewPetCommand> commands) {
        var created = new ArrayList<PetSnapshot>(commands.size());
        for (var command : commands) {
            created.add(createOne(clientId, command));
        }
        return List.copyOf(created);
    }

    @Override
    public PetSnapshot requireActive(long petId) {
        var pet = pets.findById(petId).orElseThrow(() -> new NotFoundException(PetError.PET_NOT_FOUND));
        if (!pet.isActive()) {
            throw new BusinessRuleException(PetError.PET_INACTIVE);
        }
        return toSnapshot(pet);
    }

    @Override
    public Map<Long, PetSnapshot> findSnapshotsByIds(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Map.of();
        }
        var result = new java.util.HashMap<Long, PetSnapshot>();
        for (var pet : pets.findAllById(ids)) {
            result.put(pet.getId(), toSnapshot(pet));
        }
        return Map.copyOf(result);
    }

    @Override
    public List<Long> findIdsMatchingName(String term) {
        return pets.findAll(PetSpecifications.nameContains(term)).stream()
                .map(Pet::getId)
                .toList();
    }

    @Override
    public Page<PetSummaryResponse> list(
            @Nullable String query, ListStatus status, @Nullable Long clientId, Pageable pageable) {
        var term = SearchTerm.parse(query);
        var ownerIds = term == null ? List.<Long>of() : clientApi.findIdsMatching(term);
        var stablePage = PageRequests.withStableSort(pageable, DEFAULT_SORT, TEXT_SORTS);
        var page = listings.findAll(PetSpecifications.of(term, ownerIds, status.activeFilter(), clientId), stablePage);

        var owners = clientApi.findContactsByIds(page.getContent().stream()
                .map(PetListing::getClientId)
                .distinct()
                .toList());
        return page.map(pet -> PetSummaryResponse.from(
                pet, Objects.requireNonNull(owners.get(pet.getClientId()), "owner of pet " + pet.getId())));
    }

    @Override
    public PetDetailResponse get(Long id) {
        return toDetail(requirePet(id));
    }

    @Override
    public PetProfilePhotoResponse getProfilePhoto(Long id) {
        var stored = pets.findProfilePhotoUrlById(id);
        if (stored.isEmpty() && !pets.existsById(id)) {
            throw new NotFoundException(PetError.PET_NOT_FOUND);
        }
        var value = stored.orElse(null);
        var version = PetProfilePhoto.versionOf(value);
        var image = PetProfilePhoto.decode(value)
                .orElseThrow(() -> new NotFoundException(PetError.PET_PROFILE_PHOTO_NOT_FOUND));
        return new PetProfilePhotoResponse(image.content(), image.mediaType(), Objects.requireNonNull(version));
    }

    @Override
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public PetProfilePhotoThumbnailResponse getProfilePhotoThumbnail(PetProfilePhotoResponse photo) {
        return thumbnails.thumbnailOf(new PetProfilePhoto.Image(photo.mediaType(), photo.content()));
    }

    @Override
    @Transactional
    public PetDetailResponse create(CreatePetRequest request, UUID idempotencyKey) {
        return idempotency.execute(CREATE_SCOPE, idempotencyKey, request, () -> doCreate(request));
    }

    private PetDetailResponse doCreate(CreatePetRequest request) {
        var owner = clientApi.requireExisting(request.clientId());
        var created = createForClient(owner.id(), List.of(toPetCommand(request)));
        return toDetail(requirePet(created.getFirst().id()), owner);
    }

    @Override
    @Transactional
    public PetDetailResponse update(Long id, UpdatePetRequest request) {
        var expected = VersionParam.parse(request.version());
        var pet = pets.findByIdForUpdate(id).orElseThrow(() -> new NotFoundException(PetError.PET_NOT_FOUND));
        pet.verifyVersion(expected);

        var specie = resolveSpecies(pet, request.specieId());
        var breed = resolveOptionalCatalog(breeds, request.breedId(), pet.getBreedId(), pet.getBreed());
        if (breed != null && !breed.getSpecies().getId().equals(specie.getId())) {
            throw new BusinessRuleException(PetError.BREED_SPECIES_MISMATCH);
        }
        var sex = resolveOptionalCatalog(sexes, request.sexId(), pet.getSexId(), pet.getSex());
        var size = resolveOptionalCatalog(sizes, request.sizeId(), pet.getSizeId(), pet.getSize());
        var coatType = resolveOptionalCatalog(coatTypes, request.coatTypeId(), pet.getCoatTypeId(), pet.getCoatType());
        var ageUnit = resolveOptionalCatalog(ageUnits, request.ageUnitId(), pet.getAgeUnitId(), pet.getAgeUnit());

        var changed = pet.update(specie, toEditable(request, breed, sex, size, coatType, ageUnit));
        if (changed.isEmpty()) {
            return toDetail(pet);
        }

        pets.flush();
        audit.record(AuditAction.UPDATED, ENTITY, pet.getId(), Map.of("changedFields", List.copyOf(changed)));
        return toDetail(pet);
    }

    @Override
    @Transactional
    public PetDetailResponse deactivate(Long id, String version) {
        return changeActivation(id, version, false);
    }

    @Override
    @Transactional
    public PetDetailResponse reactivate(Long id, String version) {
        return changeActivation(id, version, true);
    }

    private PetDetailResponse changeActivation(Long id, String version, boolean activate) {
        var expected = VersionParam.parse(version);
        var pet = pets.findByIdForUpdate(id).orElseThrow(() -> new NotFoundException(PetError.PET_NOT_FOUND));
        if (pet.isActive() == activate) {
            return toDetail(pet);
        }

        pet.verifyVersion(expected);
        if (activate) {
            pet.reactivate();
        } else {
            pet.deactivate();
        }
        pets.flush();
        audit.record(activate ? AuditAction.REACTIVATED : AuditAction.DEACTIVATED, ENTITY, pet.getId(), Map.of());
        return toDetail(pet);
    }

    private PetSnapshot createOne(long clientId, NewPetCommand command) {
        var specie = requireActive(species, command.specieId());
        var breed = requireOptionalActive(breeds, command.breedId());
        if (breed != null && !breed.getSpecies().getId().equals(command.specieId())) {
            throw new BusinessRuleException(PetError.BREED_SPECIES_MISMATCH);
        }
        var sex = requireOptionalActive(sexes, command.sexId());
        var size = requireOptionalActive(sizes, command.sizeId());
        var coatType = requireOptionalActive(coatTypes, command.coatTypeId());
        var ageUnit = requireOptionalActive(ageUnits, command.ageUnitId());

        var pet = pets.save(
                Pet.registerForClient(clientId, specie, toEditable(command, breed, sex, size, coatType, ageUnit)));
        pets.flush();

        audit.record(
                AuditAction.CREATED,
                ENTITY,
                pet.getId(),
                Map.of("clientId", clientId, "name", pet.getName(), "specieId", pet.getSpecieId()));

        return toSnapshot(pet);
    }

    private static Pet.Editable toEditable(
            NewPetCommand command,
            @Nullable Breed breed,
            @Nullable Sex sex,
            @Nullable PetSize size,
            @Nullable CoatType coatType,
            @Nullable AgeUnit ageUnit) {
        return new Pet.Editable(
                command.name(),
                breed,
                sex,
                size,
                coatType,
                command.birthDate(),
                command.ageValue(),
                ageUnit,
                command.weightKg(),
                command.color(),
                command.vaccinationComplete(),
                command.dewormingComplete(),
                command.hasBittenBefore(),
                command.requiresMuzzle(),
                command.sterilized(),
                command.allergies(),
                command.preexistingConditions(),
                command.currentMedications(),
                command.manipulationPaws(),
                command.manipulationEars(),
                command.manipulationMuzzle(),
                command.manipulationTail(),
                command.manipulationBelly(),
                command.manipulationBack(),
                command.manipulationNotes(),
                command.bathReaction(),
                command.dryerNoiseReaction(),
                command.toolsReaction(),
                command.groomingBehaviorNotes(),
                command.growls(),
                command.showsTeeth(),
                command.bites(),
                command.airSnaps(),
                command.guardsBodyArea(),
                command.fearBasedDefense(),
                command.aggressionNotes(),
                command.isPuppy(),
                command.isSenior(),
                command.isBrachycephalic(),
                command.hasEpilepsy(),
                command.hasHeartCondition(),
                command.dogAggressive(),
                command.separationAnxiety(),
                command.specialConditionsNotes(),
                command.dogSocialization(),
                command.socializationNotes(),
                command.allowPhotos(),
                command.profilePhotoUrl(),
                command.notes());
    }

    private static Pet.Editable toEditable(
            UpdatePetRequest request,
            @Nullable Breed breed,
            @Nullable Sex sex,
            @Nullable PetSize size,
            @Nullable CoatType coatType,
            @Nullable AgeUnit ageUnit) {
        return new Pet.Editable(
                request.name(),
                breed,
                sex,
                size,
                coatType,
                request.birthDate(),
                request.ageValue(),
                ageUnit,
                request.weightKg(),
                request.color(),
                request.vaccinationComplete(),
                request.dewormingComplete(),
                request.hasBittenBefore(),
                request.requiresMuzzle(),
                request.sterilized(),
                request.allergies(),
                request.preexistingConditions(),
                request.currentMedications(),
                request.manipulationPaws(),
                request.manipulationEars(),
                request.manipulationMuzzle(),
                request.manipulationTail(),
                request.manipulationBelly(),
                request.manipulationBack(),
                request.manipulationNotes(),
                request.bathReaction(),
                request.dryerNoiseReaction(),
                request.toolsReaction(),
                request.groomingBehaviorNotes(),
                request.growls(),
                request.showsTeeth(),
                request.bites(),
                request.airSnaps(),
                request.guardsBodyArea(),
                request.fearBasedDefense(),
                request.aggressionNotes(),
                request.isPuppy(),
                request.isSenior(),
                request.isBrachycephalic(),
                request.hasEpilepsy(),
                request.hasHeartCondition(),
                request.dogAggressive(),
                request.separationAnxiety(),
                request.specialConditionsNotes(),
                request.dogSocialization(),
                request.socializationNotes(),
                request.allowPhotos(),
                request.profilePhotoUrl(),
                request.notes());
    }

    private Pet requirePet(Long id) {
        return pets.findById(id).orElseThrow(() -> new NotFoundException(PetError.PET_NOT_FOUND));
    }

    private PetDetailResponse toDetail(Pet pet) {
        return toDetail(pet, requireOwner(pet.getClientId()));
    }

    private PetDetailResponse toDetail(Pet pet, ClientContact owner) {
        return PetDetailResponse.from(pet, owner);
    }

    private ClientContact requireOwner(Long clientId) {
        return clientApi.requireExisting(clientId);
    }

    private static NewPetCommand toPetCommand(CreatePetRequest request) {
        return new NewPetCommand(
                request.name(),
                request.specieId(),
                request.breedId(),
                request.sexId(),
                request.sizeId(),
                request.coatTypeId(),
                request.birthDate(),
                request.ageValue(),
                request.ageUnitId(),
                request.weightKg(),
                request.color(),
                request.vaccinationComplete(),
                request.dewormingComplete(),
                request.hasBittenBefore(),
                request.requiresMuzzle(),
                request.sterilized(),
                request.allergies(),
                request.preexistingConditions(),
                request.currentMedications(),
                request.manipulationPaws(),
                request.manipulationEars(),
                request.manipulationMuzzle(),
                request.manipulationTail(),
                request.manipulationBelly(),
                request.manipulationBack(),
                request.manipulationNotes(),
                request.bathReaction(),
                request.dryerNoiseReaction(),
                request.toolsReaction(),
                request.groomingBehaviorNotes(),
                request.growls(),
                request.showsTeeth(),
                request.bites(),
                request.airSnaps(),
                request.guardsBodyArea(),
                request.fearBasedDefense(),
                request.aggressionNotes(),
                request.isPuppy(),
                request.isSenior(),
                request.isBrachycephalic(),
                request.hasEpilepsy(),
                request.hasHeartCondition(),
                request.dogAggressive(),
                request.separationAnxiety(),
                request.specialConditionsNotes(),
                request.dogSocialization(),
                request.socializationNotes(),
                request.allowPhotos(),
                request.profilePhotoUrl(),
                request.notes());
    }

    private Species resolveSpecies(Pet pet, Long requestedId) {
        if (pet.getSpecieId().equals(requestedId)) {
            return pet.getSpecies();
        }
        return requireActive(species, requestedId);
    }

    private static <T> @Nullable T resolveOptionalCatalog(
            JpaRepository<T, Long> repository,
            @Nullable Long requestedId,
            @Nullable Long currentId,
            @Nullable T current) {
        if (requestedId == null) {
            return null;
        }
        if (requestedId.equals(currentId)) {
            return current;
        }
        return requireActive(repository, requestedId);
    }

    private static <T> T requireActive(JpaRepository<T, Long> repository, Long id) {
        return repository
                .findById(id)
                .filter(PetServiceImpl::isActiveCatalog)
                .orElseThrow(() -> new BusinessRuleException(PetError.CATALOG_ENTRY_NOT_FOUND));
    }

    private static <T> @Nullable T requireOptionalActive(JpaRepository<T, Long> repository, @Nullable Long id) {
        if (id == null) {
            return null;
        }
        return requireActive(repository, id);
    }

    private static boolean isActiveCatalog(Object entity) {
        return switch (entity) {
            case Species s -> s.isActive();
            case Breed b -> b.isActive();
            case Sex s -> s.isActive();
            case PetSize s -> s.isActive();
            case CoatType c -> c.isActive();
            case AgeUnit a -> a.isActive();
            default -> true;
        };
    }

    private static PetSnapshot toSnapshot(Pet pet) {
        return new PetSnapshot(
                pet.getId(),
                pet.getClientId(),
                pet.getName(),
                pet.getSpecieId(),
                pet.getBreedId(),
                pet.isActive(),
                pet.getProfilePhotoUrl());
    }
}

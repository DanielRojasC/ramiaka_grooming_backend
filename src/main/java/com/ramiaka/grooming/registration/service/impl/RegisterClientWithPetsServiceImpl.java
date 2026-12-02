package com.ramiaka.grooming.registration.service.impl;

import com.ramiaka.grooming.client.ClientApi;
import com.ramiaka.grooming.client.NewClientCommand;
import com.ramiaka.grooming.pet.NewPetCommand;
import com.ramiaka.grooming.pet.PetApi;
import com.ramiaka.grooming.registration.controller.dto.ClientWithPetsResponse;
import com.ramiaka.grooming.registration.controller.dto.RegisterClientWithPetsRequest;
import com.ramiaka.grooming.registration.controller.dto.RegisterPetRequest;
import com.ramiaka.grooming.registration.service.RegisterClientWithPetsService;
import com.ramiaka.grooming.shared.idempotency.IdempotencyService;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RegisterClientWithPetsServiceImpl implements RegisterClientWithPetsService {

    private static final String IDEMPOTENCY_SCOPE = "registration.client-with-pets";

    private final ClientApi clients;
    private final PetApi pets;
    private final IdempotencyService idempotency;

    public RegisterClientWithPetsServiceImpl(ClientApi clients, PetApi pets, IdempotencyService idempotency) {
        this.clients = clients;
        this.pets = pets;
        this.idempotency = idempotency;
    }

    @Override
    @Transactional
    public ClientWithPetsResponse register(RegisterClientWithPetsRequest request, UUID idempotencyKey) {
        return idempotency.execute(IDEMPOTENCY_SCOPE, idempotencyKey, request, () -> doRegister(request));
    }

    private ClientWithPetsResponse doRegister(RegisterClientWithPetsRequest request) {
        var client = clients.create(toClientCommand(request));
        var createdPets = pets.createForClient(
                client.id(),
                request.pets().stream()
                        .map(RegisterClientWithPetsServiceImpl::toPetCommand)
                        .toList());
        return ClientWithPetsResponse.from(client, createdPets);
    }

    private static NewClientCommand toClientCommand(RegisterClientWithPetsRequest request) {
        return new NewClientCommand(
                request.firstName(),
                request.lastName(),
                request.documentTypeId(),
                request.documentNumber(),
                request.primaryPhone(),
                request.secondaryPhone(),
                request.email(),
                request.address(),
                request.neighborhood(),
                request.city(),
                request.notes(),
                request.confirmDuplicate());
    }

    private static NewPetCommand toPetCommand(RegisterPetRequest pet) {
        return new NewPetCommand(
                pet.name(),
                pet.specieId(),
                pet.breedId(),
                pet.sexId(),
                pet.sizeId(),
                pet.coatTypeId(),
                pet.birthDate(),
                pet.ageValue(),
                pet.ageUnitId(),
                pet.weightKg(),
                pet.color(),
                pet.vaccinationComplete(),
                pet.dewormingComplete(),
                pet.hasBittenBefore(),
                pet.requiresMuzzle(),
                pet.sterilized(),
                pet.allergies(),
                pet.preexistingConditions(),
                pet.currentMedications(),
                pet.manipulationPaws(),
                pet.manipulationEars(),
                pet.manipulationMuzzle(),
                pet.manipulationTail(),
                pet.manipulationBelly(),
                pet.manipulationBack(),
                pet.manipulationNotes(),
                pet.bathReaction(),
                pet.dryerNoiseReaction(),
                pet.toolsReaction(),
                pet.groomingBehaviorNotes(),
                pet.growls(),
                pet.showsTeeth(),
                pet.bites(),
                pet.airSnaps(),
                pet.guardsBodyArea(),
                pet.fearBasedDefense(),
                pet.aggressionNotes(),
                pet.isPuppy(),
                pet.isSenior(),
                pet.isBrachycephalic(),
                pet.hasEpilepsy(),
                pet.hasHeartCondition(),
                pet.dogAggressive(),
                pet.separationAnxiety(),
                pet.specialConditionsNotes(),
                pet.dogSocialization(),
                pet.socializationNotes(),
                pet.allowPhotos(),
                pet.profilePhotoUrl(),
                pet.notes());
    }
}

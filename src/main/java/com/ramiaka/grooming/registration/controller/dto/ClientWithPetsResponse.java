package com.ramiaka.grooming.registration.controller.dto;

import com.ramiaka.grooming.client.ClientSnapshot;
import com.ramiaka.grooming.pet.PetSnapshot;
import java.util.List;
import org.jspecify.annotations.Nullable;

public record ClientWithPetsResponse(
        Long id,
        String firstName,
        String lastName,
        Long documentTypeId,
        String documentNumber,
        String primaryPhone,
        @Nullable String secondaryPhone,
        @Nullable String email,
        String address,
        @Nullable String neighborhood,
        String city,
        @Nullable String notes,
        boolean active,
        List<RegisteredPetResponse> pets) {

    public static ClientWithPetsResponse from(ClientSnapshot client, List<PetSnapshot> pets) {
        return new ClientWithPetsResponse(
                client.id(),
                client.firstName(),
                client.lastName(),
                client.documentTypeId(),
                client.documentNumber(),
                client.primaryPhone(),
                client.secondaryPhone(),
                client.email(),
                client.address(),
                client.neighborhood(),
                client.city(),
                client.notes(),
                client.active(),
                pets.stream().map(RegisteredPetResponse::from).toList());
    }
}

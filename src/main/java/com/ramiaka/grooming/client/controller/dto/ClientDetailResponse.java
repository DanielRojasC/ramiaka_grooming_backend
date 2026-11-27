package com.ramiaka.grooming.client.controller.dto;

import com.ramiaka.grooming.client.model.client.Client;
import org.jspecify.annotations.Nullable;

/** Full editable view of a client; {@code version} is the opaque concurrency token (API contract §6). */
public record ClientDetailResponse(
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
        String version) {

    public static ClientDetailResponse from(Client client) {
        return new ClientDetailResponse(
                client.getId(),
                client.getFirstName(),
                client.getLastName(),
                client.getDocumentTypeId(),
                client.getDocumentNumber(),
                client.getPrimaryPhone(),
                client.getSecondaryPhone(),
                client.getEmail(),
                client.getAddress(),
                client.getNeighborhood(),
                client.getCity(),
                client.getNotes(),
                client.isActive(),
                client.versionToken());
    }
}

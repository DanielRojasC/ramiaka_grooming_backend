package com.ramiaka.grooming.client.controller.dto;

import com.ramiaka.grooming.client.model.client.Client;
import org.jspecify.annotations.Nullable;

/** Listing view of a client: identification and call data only (no document, address, notes or second phone). */
public record ClientSummaryResponse(
        Long id,
        String firstName,
        String lastName,
        String fullName,
        String primaryPhone,
        @Nullable String email,
        @Nullable String neighborhood,
        String city,
        boolean active,
        String version) {

    public static ClientSummaryResponse from(Client client) {
        return new ClientSummaryResponse(
                client.getId(),
                client.getFirstName(),
                client.getLastName(),
                client.fullName(),
                client.getPrimaryPhone(),
                client.getEmail(),
                client.getNeighborhood(),
                client.getCity(),
                client.isActive(),
                client.versionToken());
    }
}

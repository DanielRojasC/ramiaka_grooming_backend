package com.ramiaka.grooming.registration.controller;

import com.ramiaka.grooming.registration.controller.dto.ClientWithPetsResponse;
import com.ramiaka.grooming.registration.controller.dto.RegisterClientWithPetsRequest;
import com.ramiaka.grooming.registration.service.RegisterClientWithPetsService;
import com.ramiaka.grooming.shared.web.ApiHeaders;
import com.ramiaka.grooming.shared.web.ApiPaths;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiPaths.CLIENTS)
@Tag(name = "Clientes", description = "Alta de propietarios y mascotas")
public class RegistrationController {

    private final RegisterClientWithPetsService registration;

    public RegistrationController(RegisterClientWithPetsService registration) {
        this.registration = registration;
    }

    @PostMapping
    @Operation(summary = "Registra un cliente con una o más mascotas (atómico)")
    public ResponseEntity<ClientWithPetsResponse> register(
            @RequestHeader(ApiHeaders.IDEMPOTENCY_KEY) UUID idempotencyKey,
            @Valid @RequestBody RegisterClientWithPetsRequest request) {
        var created = registration.register(request, idempotencyKey);
        return ResponseEntity.created(URI.create(ApiPaths.CLIENTS + "/" + created.id()))
                .body(created);
    }
}

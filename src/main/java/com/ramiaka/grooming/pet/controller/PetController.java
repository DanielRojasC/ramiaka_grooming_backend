package com.ramiaka.grooming.pet.controller;

import com.ramiaka.grooming.pet.controller.dto.CreatePetRequest;
import com.ramiaka.grooming.pet.controller.dto.PetDetailResponse;
import com.ramiaka.grooming.pet.controller.dto.PetSummaryResponse;
import com.ramiaka.grooming.pet.controller.dto.UpdatePetRequest;
import com.ramiaka.grooming.pet.service.PetService;
import com.ramiaka.grooming.shared.web.ApiHeaders;
import com.ramiaka.grooming.shared.web.ApiPaths;
import com.ramiaka.grooming.shared.web.ListStatus;
import com.ramiaka.grooming.shared.web.PageRequests;
import com.ramiaka.grooming.shared.web.dto.VersionRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.Set;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiPaths.PETS)
@Tag(name = "Mascotas", description = "Consulta y edición de mascotas")
public class PetController {

    private static final Set<String> SORTABLE = Set.of("name", "createdAt");

    private final PetService pets;

    public PetController(PetService pets) {
        this.pets = pets;
    }

    @GetMapping
    @Operation(summary = "Lista paginada de mascotas con búsqueda libre")
    public PagedModel<PetSummaryResponse> list(
            @RequestParam(required = false) @Nullable String q,
            @RequestParam(defaultValue = "ACTIVE") ListStatus status,
            @RequestParam(required = false) @Nullable Long clientId,
            @ParameterObject Pageable pageable) {
        return new PagedModel<>(pets.list(q, status, clientId, PageRequests.sanitize(pageable, SORTABLE)));
    }

    @PostMapping
    @Operation(summary = "Registra una mascota para un propietario existente")
    public ResponseEntity<PetDetailResponse> create(
            @Valid @RequestBody CreatePetRequest request,
            @RequestHeader(ApiHeaders.IDEMPOTENCY_KEY) UUID idempotencyKey) {
        var created = pets.create(request, idempotencyKey);
        return ResponseEntity.created(URI.create(ApiPaths.PETS + "/" + created.id()))
                .body(created);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detalle de una mascota (activa o inactiva)")
    public PetDetailResponse get(@PathVariable Long id) {
        return pets.get(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Edita una mascota (reemplazo completo con control de versión)")
    public PetDetailResponse update(@PathVariable Long id, @Valid @RequestBody UpdatePetRequest request) {
        return pets.update(id, request);
    }

    @PostMapping("/{id}/deactivate")
    @Operation(summary = "Desactiva una mascota (idempotente; no borra su historial)")
    public PetDetailResponse deactivate(@PathVariable Long id, @Valid @RequestBody VersionRequest request) {
        return pets.deactivate(id, request.version());
    }

    @PostMapping("/{id}/reactivate")
    @Operation(summary = "Reactiva una mascota (idempotente)")
    public PetDetailResponse reactivate(@PathVariable Long id, @Valid @RequestBody VersionRequest request) {
        return pets.reactivate(id, request.version());
    }
}

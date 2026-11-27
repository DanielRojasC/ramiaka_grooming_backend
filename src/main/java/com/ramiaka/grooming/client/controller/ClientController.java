package com.ramiaka.grooming.client.controller;

import com.ramiaka.grooming.client.controller.dto.ClientDetailResponse;
import com.ramiaka.grooming.client.controller.dto.ClientSummaryResponse;
import com.ramiaka.grooming.client.controller.dto.UpdateClientRequest;
import com.ramiaka.grooming.client.service.ClientService;
import com.ramiaka.grooming.shared.web.ApiPaths;
import com.ramiaka.grooming.shared.web.ListStatus;
import com.ramiaka.grooming.shared.web.PageRequests;
import com.ramiaka.grooming.shared.web.dto.VersionRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.Set;
import org.jspecify.annotations.Nullable;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiPaths.CLIENTS)
@Tag(name = "Clientes", description = "Consulta y edición de propietarios")
public class ClientController {

    private static final Set<String> SORTABLE = Set.of("lastName", "firstName", "createdAt");

    private final ClientService clients;

    public ClientController(ClientService clients) {
        this.clients = clients;
    }

    @GetMapping
    @Operation(summary = "Lista paginada de propietarios con búsqueda libre")
    public PagedModel<ClientSummaryResponse> list(
            @RequestParam(required = false) @Nullable String q,
            @RequestParam(defaultValue = "ACTIVE") ListStatus status,
            @ParameterObject Pageable pageable) {
        return new PagedModel<>(clients.list(q, status, PageRequests.sanitize(pageable, SORTABLE)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detalle de un propietario (activo o inactivo)")
    public ClientDetailResponse get(@PathVariable Long id) {
        return clients.get(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Edita un propietario (reemplazo completo con control de versión)")
    public ClientDetailResponse update(@PathVariable Long id, @Valid @RequestBody UpdateClientRequest request) {
        return clients.update(id, request);
    }

    @PostMapping("/{id}/deactivate")
    @Operation(summary = "Desactiva un propietario (idempotente; no toca sus mascotas)")
    public ClientDetailResponse deactivate(@PathVariable Long id, @Valid @RequestBody VersionRequest request) {
        return clients.deactivate(id, request.version());
    }

    @PostMapping("/{id}/reactivate")
    @Operation(summary = "Reactiva un propietario (idempotente)")
    public ClientDetailResponse reactivate(@PathVariable Long id, @Valid @RequestBody VersionRequest request) {
        return clients.reactivate(id, request.version());
    }
}

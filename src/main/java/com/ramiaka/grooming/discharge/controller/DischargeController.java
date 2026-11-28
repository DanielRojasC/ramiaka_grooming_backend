package com.ramiaka.grooming.discharge.controller;

import com.ramiaka.grooming.discharge.controller.dto.CreateDischargeRequest;
import com.ramiaka.grooming.discharge.controller.dto.DischargeDetailResponse;
import com.ramiaka.grooming.discharge.controller.dto.DischargeSummaryResponse;
import com.ramiaka.grooming.discharge.controller.dto.RegisterDischargeRequest;
import com.ramiaka.grooming.discharge.controller.dto.UpdateDischargeRequest;
import com.ramiaka.grooming.discharge.model.discharge.enums.DischargeListStatus;
import com.ramiaka.grooming.discharge.service.DischargeService;
import com.ramiaka.grooming.shared.web.ApiHeaders;
import com.ramiaka.grooming.shared.web.ApiPaths;
import com.ramiaka.grooming.shared.web.PageRequests;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.Set;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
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
@RequestMapping(ApiPaths.DISCHARGES)
@Tag(name = "Egresos", description = "Formato de egreso y entrega de mascota")
public class DischargeController {

    private static final Set<String> SORTABLE = Set.of("deliveredAt", "createdAt");

    private final DischargeService discharges;

    public DischargeController(DischargeService discharges) {
        this.discharges = discharges;
    }

    @PostMapping
    @Operation(summary = "Crea un borrador de egreso desde una atención finalizada")
    public ResponseEntity<DischargeDetailResponse> create(
            @Valid @RequestBody CreateDischargeRequest request,
            @RequestHeader(ApiHeaders.IDEMPOTENCY_KEY) UUID idempotencyKey) {
        var created = discharges.create(request, idempotencyKey);
        return ResponseEntity.created(URI.create(ApiPaths.DISCHARGES + "/" + created.id()))
                .body(created);
    }

    @GetMapping
    @Operation(summary = "Lista paginada de egresos")
    public PagedModel<DischargeSummaryResponse> list(
            @RequestParam(defaultValue = "ALL") DischargeListStatus status,
            @RequestParam(required = false) @Nullable Long groomingSessionId,
            @RequestParam(required = false) @Nullable Long petId,
            @ParameterObject @PageableDefault(sort = "deliveredAt", direction = Sort.Direction.DESC)
                    Pageable pageable) {
        return new PagedModel<>(
                discharges.list(status, groomingSessionId, petId, PageRequests.sanitize(pageable, SORTABLE)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detalle de un egreso")
    public DischargeDetailResponse get(@PathVariable Long id) {
        return discharges.get(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Edita un borrador de egreso")
    public DischargeDetailResponse update(@PathVariable Long id, @Valid @RequestBody UpdateDischargeRequest request) {
        return discharges.update(id, request);
    }

    @PostMapping("/{id}/register")
    @Operation(summary = "Registra el egreso (DRAFT → DELIVERED)")
    public DischargeDetailResponse register(
            @PathVariable Long id,
            @Valid @RequestBody RegisterDischargeRequest request,
            @RequestHeader(ApiHeaders.IDEMPOTENCY_KEY) UUID idempotencyKey) {
        return discharges.register(id, request, idempotencyKey);
    }
}

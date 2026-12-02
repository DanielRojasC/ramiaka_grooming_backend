package com.ramiaka.grooming.grooming.controller;

import com.ramiaka.grooming.grooming.controller.dto.FinishGroomingSessionForm;
import com.ramiaka.grooming.grooming.controller.dto.GroomingSessionDetailResponse;
import com.ramiaka.grooming.grooming.controller.dto.GroomingSessionSummaryResponse;
import com.ramiaka.grooming.grooming.controller.dto.SessionChecklistItemResponse;
import com.ramiaka.grooming.grooming.controller.dto.UpdateChecklistItemRequest;
import com.ramiaka.grooming.grooming.service.GroomingSessionService;
import com.ramiaka.grooming.shared.web.ApiHeaders;
import com.ramiaka.grooming.shared.web.ApiPaths;
import com.ramiaka.grooming.shared.web.PageRequests;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.Set;
import java.util.UUID;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiPaths.GROOMING_SESSIONS)
@Tag(name = "Atenciones", description = "Sesión en curso y checklist de procedimientos")
public class GroomingSessionController {

    private static final Set<String> SORTABLE = Set.of("startedAt", "id");

    private final GroomingSessionService sessions;

    public GroomingSessionController(GroomingSessionService sessions) {
        this.sessions = sessions;
    }

    @GetMapping
    @Operation(summary = "Lista paginada de sesiones (hub En atención)")
    public PagedModel<GroomingSessionSummaryResponse> list(
            @RequestParam(defaultValue = "true") boolean active,
            @ParameterObject @PageableDefault(sort = "startedAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return new PagedModel<>(sessions.list(active, PageRequests.sanitize(pageable, SORTABLE)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detalle de una sesión de grooming con checklist")
    public GroomingSessionDetailResponse get(@PathVariable Long id) {
        return sessions.get(id);
    }

    @PutMapping("/{id}/checklist/{itemId}")
    @Operation(summary = "Actualiza un paso del checklist (hecho / omitido / notas)")
    public SessionChecklistItemResponse updateChecklistItem(
            @PathVariable Long id, @PathVariable Long itemId, @Valid @RequestBody UpdateChecklistItemRequest request) {
        return sessions.updateChecklistItem(id, itemId, request);
    }

    @PostMapping(path = "/{id}/finish", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Finaliza la sesión y completa pasos pendientes; la foto después es opcional")
    public GroomingSessionDetailResponse finish(
            @PathVariable Long id,
            @Valid @ModelAttribute FinishGroomingSessionForm form,
            @RequestHeader(ApiHeaders.IDEMPOTENCY_KEY) UUID idempotencyKey) {
        return sessions.finish(id, form, idempotencyKey);
    }
}

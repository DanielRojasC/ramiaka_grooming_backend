package com.ramiaka.grooming.admission.controller;

import com.ramiaka.grooming.admission.controller.dto.AcceptAdmissionRequest;
import com.ramiaka.grooming.admission.controller.dto.AdmissionDetailResponse;
import com.ramiaka.grooming.admission.controller.dto.AdmissionSummaryResponse;
import com.ramiaka.grooming.admission.controller.dto.AssessmentDetailResponse;
import com.ramiaka.grooming.admission.controller.dto.CreateAdmissionRequest;
import com.ramiaka.grooming.admission.controller.dto.RegisterAdmissionRequest;
import com.ramiaka.grooming.admission.controller.dto.UpdateAdmissionRequest;
import com.ramiaka.grooming.admission.controller.dto.UpdateAssessmentRequest;
import com.ramiaka.grooming.admission.controller.dto.VoidAdmissionRequest;
import com.ramiaka.grooming.admission.model.admission.enums.AdmissionListStatus;
import com.ramiaka.grooming.admission.service.AdmissionService;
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
@RequestMapping(ApiPaths.ADMISSIONS)
@Tag(name = "Ingresos", description = "Asistente de ingreso y evaluación inicial")
public class AdmissionController {

    private static final Set<String> SORTABLE = Set.of("receivedAt", "createdAt");

    private final AdmissionService admissions;

    public AdmissionController(AdmissionService admissions) {
        this.admissions = admissions;
    }

    @PostMapping
    @Operation(summary = "Crea un borrador de ingreso")
    public ResponseEntity<AdmissionDetailResponse> create(
            @Valid @RequestBody CreateAdmissionRequest request,
            @RequestHeader(ApiHeaders.IDEMPOTENCY_KEY) UUID idempotencyKey) {
        var created = admissions.create(request, idempotencyKey);
        return ResponseEntity.created(URI.create(ApiPaths.ADMISSIONS + "/" + created.id()))
                .body(created);
    }

    @GetMapping
    @Operation(summary = "Lista paginada de ingresos")
    public PagedModel<AdmissionSummaryResponse> list(
            @RequestParam(required = false) @Nullable String q,
            @RequestParam(defaultValue = "ALL") AdmissionListStatus status,
            @RequestParam(required = false) @Nullable Long petId,
            @ParameterObject @PageableDefault(sort = "receivedAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return new PagedModel<>(admissions.list(q, status, petId, PageRequests.sanitize(pageable, SORTABLE)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detalle de un ingreso")
    public AdmissionDetailResponse get(@PathVariable Long id) {
        return admissions.get(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Autoguarda o edita un borrador de ingreso")
    public AdmissionDetailResponse update(@PathVariable Long id, @Valid @RequestBody UpdateAdmissionRequest request) {
        return admissions.update(id, request);
    }

    @PostMapping("/{id}/register")
    @Operation(summary = "Registra un ingreso (DRAFT → REGISTERED)")
    public AdmissionDetailResponse register(
            @PathVariable Long id,
            @Valid @RequestBody RegisterAdmissionRequest request,
            @RequestHeader(ApiHeaders.IDEMPOTENCY_KEY) UUID idempotencyKey) {
        return admissions.register(id, request, idempotencyKey);
    }

    @PostMapping("/{id}/acceptance")
    @Operation(summary = "Aceptación por casilla (REGISTERED → ACCEPTED)")
    public AdmissionDetailResponse accept(
            @PathVariable Long id,
            @Valid @RequestBody AcceptAdmissionRequest request,
            @RequestHeader(ApiHeaders.IDEMPOTENCY_KEY) UUID idempotencyKey) {
        return admissions.accept(id, request, idempotencyKey);
    }

    @PostMapping("/{id}/void")
    @Operation(summary = "Anula un ingreso (DRAFT|REGISTERED → VOIDED)")
    public AdmissionDetailResponse voidAdmission(
            @PathVariable Long id,
            @Valid @RequestBody VoidAdmissionRequest request,
            @RequestHeader(ApiHeaders.IDEMPOTENCY_KEY) UUID idempotencyKey) {
        return admissions.voidAdmission(id, request, idempotencyKey);
    }

    @GetMapping("/{id}/assessment")
    @Operation(summary = "Proyección de evaluación del ingreso")
    public AssessmentDetailResponse getAssessment(@PathVariable Long id) {
        return admissions.getAssessment(id);
    }

    @PutMapping("/{id}/assessment")
    @Operation(summary = "Actualiza el subconjunto de evaluación en borrador")
    public AssessmentDetailResponse updateAssessment(
            @PathVariable Long id, @Valid @RequestBody UpdateAssessmentRequest request) {
        return admissions.updateAssessment(id, request);
    }
}

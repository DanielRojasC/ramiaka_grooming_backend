package com.ramiaka.grooming.scheduling.controller;

import com.ramiaka.grooming.scheduling.controller.dto.AppointmentDetailResponse;
import com.ramiaka.grooming.scheduling.controller.dto.AppointmentSummaryResponse;
import com.ramiaka.grooming.scheduling.controller.dto.CancelAppointmentRequest;
import com.ramiaka.grooming.scheduling.controller.dto.CreateAppointmentRequest;
import com.ramiaka.grooming.scheduling.controller.dto.NoShowAppointmentRequest;
import com.ramiaka.grooming.scheduling.controller.dto.UpdateAppointmentRequest;
import com.ramiaka.grooming.scheduling.controller.dto.VoidAppointmentRequest;
import com.ramiaka.grooming.scheduling.model.appointment.enums.AppointmentListStatus;
import com.ramiaka.grooming.scheduling.service.SchedulingService;
import com.ramiaka.grooming.shared.web.ApiHeaders;
import com.ramiaka.grooming.shared.web.ApiPaths;
import com.ramiaka.grooming.shared.web.PageRequests;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.format.annotation.DateTimeFormat;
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
@RequestMapping(ApiPaths.APPOINTMENTS)
@Tag(name = "Citas", description = "Agenda CRUD y consulta del ciclo ingreso → atención → egreso")
public class AppointmentController {

    private static final Set<String> SORTABLE = Set.of("scheduledDate", "startTime", "id");

    private final SchedulingService scheduling;

    public AppointmentController(SchedulingService scheduling) {
        this.scheduling = scheduling;
    }

    @GetMapping
    @Operation(summary = "Lista paginada de citas (Agenda / hub Citas)")
    public PagedModel<AppointmentSummaryResponse> list(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) @Nullable LocalDate dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) @Nullable LocalDate dateTo,
            @RequestParam(defaultValue = "ACTIVE") AppointmentListStatus status,
            @RequestParam(required = false) @Nullable String q,
            @RequestParam(required = false) @Nullable Long serviceCategoryId,
            @ParameterObject
                    @PageableDefault(
                            sort = {"scheduledDate", "startTime"},
                            direction = Sort.Direction.DESC)
                    Pageable pageable) {
        return new PagedModel<>(scheduling.list(
                dateFrom, dateTo, status, q, serviceCategoryId, PageRequests.sanitize(pageable, SORTABLE)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detalle de una cita con vínculos y acciones")
    public AppointmentDetailResponse get(@PathVariable Long id) {
        return scheduling.get(id);
    }

    @PostMapping
    @Operation(summary = "Crea una cita programada")
    public ResponseEntity<AppointmentDetailResponse> create(
            @Valid @RequestBody CreateAppointmentRequest request,
            @RequestHeader(ApiHeaders.IDEMPOTENCY_KEY) UUID idempotencyKey) {
        var created = scheduling.create(request, idempotencyKey);
        return ResponseEntity.created(URI.create(ApiPaths.APPOINTMENTS + "/" + created.id()))
                .body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Edita o reprograma una cita sin iniciar")
    public AppointmentDetailResponse update(
            @PathVariable Long id, @Valid @RequestBody UpdateAppointmentRequest request) {
        return scheduling.update(id, request);
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "Cancela una cita sin iniciar")
    public AppointmentDetailResponse cancel(
            @PathVariable Long id, @Valid @RequestBody CancelAppointmentRequest request) {
        return scheduling.cancel(id, request);
    }

    @PostMapping("/{id}/no-show")
    @Operation(summary = "Marca no asistió en una cita sin iniciar")
    public AppointmentDetailResponse noShow(
            @PathVariable Long id, @Valid @RequestBody NoShowAppointmentRequest request) {
        return scheduling.markNoShow(id, request);
    }

    @PostMapping("/{id}/void")
    @Operation(summary = "Elimina (soft-void) una cita cancelada o no asistió")
    public AppointmentDetailResponse voidAppointment(
            @PathVariable Long id, @Valid @RequestBody VoidAppointmentRequest request) {
        return scheduling.voidAppointment(id, request);
    }
}

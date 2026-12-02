package com.ramiaka.grooming.scheduling.service;

import com.ramiaka.grooming.scheduling.SchedulingApi;
import com.ramiaka.grooming.scheduling.controller.dto.AppointmentDetailResponse;
import com.ramiaka.grooming.scheduling.controller.dto.AppointmentSummaryResponse;
import com.ramiaka.grooming.scheduling.controller.dto.CancelAppointmentRequest;
import com.ramiaka.grooming.scheduling.controller.dto.CreateAppointmentRequest;
import com.ramiaka.grooming.scheduling.controller.dto.NoShowAppointmentRequest;
import com.ramiaka.grooming.scheduling.controller.dto.UpdateAppointmentRequest;
import com.ramiaka.grooming.scheduling.controller.dto.VoidAppointmentRequest;
import com.ramiaka.grooming.scheduling.model.appointment.enums.AppointmentListStatus;
import java.time.LocalDate;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface SchedulingService extends SchedulingApi {

    Page<AppointmentSummaryResponse> list(
            @Nullable LocalDate dateFrom,
            @Nullable LocalDate dateTo,
            AppointmentListStatus status,
            @Nullable String query,
            @Nullable Long serviceCategoryId,
            Pageable pageable);

    AppointmentDetailResponse get(long id);

    AppointmentDetailResponse create(CreateAppointmentRequest request, UUID idempotencyKey);

    AppointmentDetailResponse update(long id, UpdateAppointmentRequest request);

    AppointmentDetailResponse cancel(long id, CancelAppointmentRequest request);

    AppointmentDetailResponse markNoShow(long id, NoShowAppointmentRequest request);

    AppointmentDetailResponse voidAppointment(long id, VoidAppointmentRequest request);
}

package com.ramiaka.grooming.scheduling.service;

import com.ramiaka.grooming.scheduling.SchedulingApi;
import com.ramiaka.grooming.scheduling.controller.dto.AppointmentDetailResponse;
import com.ramiaka.grooming.scheduling.controller.dto.AppointmentSummaryResponse;
import com.ramiaka.grooming.scheduling.model.appointment.enums.AppointmentListStatus;
import java.time.LocalDate;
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
}

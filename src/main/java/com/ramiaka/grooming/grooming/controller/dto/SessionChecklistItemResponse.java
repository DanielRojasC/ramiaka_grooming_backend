package com.ramiaka.grooming.grooming.controller.dto;

import com.ramiaka.grooming.grooming.model.checklist.SessionChecklistItem;
import com.ramiaka.grooming.grooming.model.checklist.enums.ChecklistItemStatus;
import java.time.Instant;
import org.jspecify.annotations.Nullable;

public record SessionChecklistItemResponse(
        Long id,
        Long serviceStepId,
        String stepName,
        ChecklistItemStatus status,
        String statusName,
        boolean done,
        boolean skipped,
        @Nullable String notes,
        @Nullable Instant startedAt,
        @Nullable Instant completedAt,
        String version) {

    public static SessionChecklistItemResponse from(SessionChecklistItem item, String stepName) {
        return new SessionChecklistItemResponse(
                item.getId(),
                item.getServiceStepId(),
                stepName,
                item.apiStatus(),
                item.requireStatus().getName(),
                item.isDone(),
                item.isSkipped(),
                item.getNotes(),
                item.getStartedAt(),
                item.getCompletedAt(),
                item.versionToken());
    }
}

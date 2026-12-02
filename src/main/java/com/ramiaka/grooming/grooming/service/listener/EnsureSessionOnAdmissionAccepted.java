package com.ramiaka.grooming.grooming.service.listener;

import com.ramiaka.grooming.admission.AdmissionAccepted;
import com.ramiaka.grooming.audit.AuditAction;
import com.ramiaka.grooming.audit.AuditRecorder;
import com.ramiaka.grooming.catalog.CatalogApi;
import com.ramiaka.grooming.catalog.repository.status.StatusRepository;
import com.ramiaka.grooming.grooming.exception.enums.GroomingError;
import com.ramiaka.grooming.grooming.model.checklist.SessionChecklistItem;
import com.ramiaka.grooming.grooming.model.session.GroomingSession;
import com.ramiaka.grooming.grooming.model.session.enums.GroomingSessionStatus;
import com.ramiaka.grooming.grooming.repository.checklist.SessionChecklistItemRepository;
import com.ramiaka.grooming.grooming.repository.session.GroomingSessionRepository;
import com.ramiaka.grooming.shared.error.exception.BusinessRuleException;
import com.ramiaka.grooming.shared.error.exception.ConflictException;
import java.util.Map;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Ensures a grooming session exists and is {@code EN PROGRESO} when an admission is accepted.
 * Opens the session + checklist if register never did (legacy gap); otherwise promotes {@code SIN
 * INICIAR} → {@code EN PROGRESO}. Leaves {@code FINALIZADO} alone.
 */
@Component
public class EnsureSessionOnAdmissionAccepted {

    private static final String STATUS_NOT_STARTED = "SIN INICIAR";
    private static final String STATUS_IN_PROGRESS = "EN PROGRESO";
    private static final String STATUS_FINISHED = "FINALIZADO";
    private static final String STATUS_CANCELLED = "CANCELADO";
    private static final String ENTITY = "GroomingSession";

    private final GroomingSessionRepository sessions;
    private final SessionChecklistItemRepository checklistItems;
    private final StatusRepository statuses;
    private final CatalogApi catalogs;
    private final AuditRecorder audit;

    public EnsureSessionOnAdmissionAccepted(
            GroomingSessionRepository sessions,
            SessionChecklistItemRepository checklistItems,
            StatusRepository statuses,
            CatalogApi catalogs,
            AuditRecorder audit) {
        this.sessions = sessions;
        this.checklistItems = checklistItems;
        this.statuses = statuses;
        this.catalogs = catalogs;
        this.audit = audit;
    }

    @EventListener
    @Transactional
    public void onAdmissionAccepted(AdmissionAccepted event) {
        var existing = sessions.findByAdmissionId(event.admissionId());
        if (existing.isPresent()) {
            promoteIfAdmitted(existing.get());
            return;
        }
        openInProgress(event);
    }

    private void promoteIfAdmitted(GroomingSession session) {
        if (session.apiStatus() != GroomingSessionStatus.ADMITTED) {
            return;
        }
        var inProgress = statuses.findByNameIgnoreCase(STATUS_IN_PROGRESS)
                .orElseThrow(() -> new BusinessRuleException(GroomingError.CATALOG_ENTRY_NOT_FOUND));
        if (session.markInProgress(inProgress)) {
            sessions.flush();
            audit.record(
                    AuditAction.STATUS_CHANGED,
                    ENTITY,
                    session.getId(),
                    Map.of(
                            "admissionId",
                            session.getAdmissionId(),
                            "from",
                            GroomingSessionStatus.ADMITTED.name(),
                            "to",
                            GroomingSessionStatus.IN_PROGRESS.name(),
                            "reason",
                            "admissionAccepted"));
        }
    }

    private void openInProgress(AdmissionAccepted event) {
        if (sessions.existsByAppointmentId(event.appointmentId())) {
            throw new ConflictException(GroomingError.APPOINTMENT_HAS_SESSION);
        }
        if (sessions.existsActiveForPet(event.petId(), STATUS_FINISHED, STATUS_CANCELLED)) {
            throw new ConflictException(GroomingError.PET_HAS_ACTIVE_SESSION);
        }

        var steps = catalogs.listActiveStepsByCategoryId(event.serviceCategoryId());
        if (steps.isEmpty()) {
            throw new BusinessRuleException(GroomingError.SESSION_STEPS_EMPTY);
        }

        var inProgress = statuses.findByNameIgnoreCase(STATUS_IN_PROGRESS)
                .orElseThrow(() -> new BusinessRuleException(GroomingError.CATALOG_ENTRY_NOT_FOUND));
        var notStarted = statuses.findByNameIgnoreCase(STATUS_NOT_STARTED)
                .orElseThrow(() -> new BusinessRuleException(GroomingError.CATALOG_ENTRY_NOT_FOUND));

        var session = sessions.save(GroomingSession.open(
                event.appointmentId(),
                event.admissionId(),
                event.petId(),
                event.serviceCategoryId(),
                inProgress,
                event.acceptedAt()));

        for (var step : steps) {
            checklistItems.save(SessionChecklistItem.pending(session, step.id(), notStarted));
        }
        sessions.flush();

        audit.record(
                AuditAction.CREATED,
                ENTITY,
                session.getId(),
                Map.of(
                        "admissionId",
                        event.admissionId(),
                        "appointmentId",
                        event.appointmentId(),
                        "petId",
                        event.petId(),
                        "serviceCategoryId",
                        event.serviceCategoryId(),
                        "checklistItems",
                        steps.size(),
                        "reason",
                        "admissionAcceptedMissingSession"));
    }
}

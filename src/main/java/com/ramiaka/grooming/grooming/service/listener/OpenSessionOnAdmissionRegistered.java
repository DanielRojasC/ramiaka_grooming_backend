package com.ramiaka.grooming.grooming.service.listener;

import com.ramiaka.grooming.admission.AdmissionRegistered;
import com.ramiaka.grooming.audit.AuditAction;
import com.ramiaka.grooming.audit.AuditRecorder;
import com.ramiaka.grooming.catalog.CatalogApi;
import com.ramiaka.grooming.catalog.repository.status.StatusRepository;
import com.ramiaka.grooming.grooming.exception.enums.GroomingError;
import com.ramiaka.grooming.grooming.model.checklist.SessionChecklistItem;
import com.ramiaka.grooming.grooming.model.session.GroomingSession;
import com.ramiaka.grooming.grooming.repository.checklist.SessionChecklistItemRepository;
import com.ramiaka.grooming.grooming.repository.session.GroomingSessionRepository;
import com.ramiaka.grooming.shared.error.exception.BusinessRuleException;
import com.ramiaka.grooming.shared.error.exception.ConflictException;
import java.util.Map;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Opens a grooming session and expands the checklist when an admission is registered.
 * Runs synchronously in the same transaction as {@code AdmissionServiceImpl.doRegister}.
 */
@Component
public class OpenSessionOnAdmissionRegistered {

    private static final String STATUS_NOT_STARTED = "SIN INICIAR";
    private static final String STATUS_FINISHED = "FINALIZADO";
    private static final String STATUS_CANCELLED = "CANCELADO";
    private static final String ENTITY = "GroomingSession";

    private final GroomingSessionRepository sessions;
    private final SessionChecklistItemRepository checklistItems;
    private final StatusRepository statuses;
    private final CatalogApi catalogs;
    private final AuditRecorder audit;

    public OpenSessionOnAdmissionRegistered(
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
    public void onAdmissionRegistered(AdmissionRegistered event) {
        if (sessions.existsByAppointmentId(event.appointmentId())
                || sessions.existsByAdmissionId(event.admissionId())) {
            throw new ConflictException(GroomingError.APPOINTMENT_HAS_SESSION);
        }
        if (sessions.existsActiveForPet(event.petId(), STATUS_FINISHED, STATUS_CANCELLED)) {
            throw new ConflictException(GroomingError.PET_HAS_ACTIVE_SESSION);
        }

        var steps = catalogs.listActiveStepsByCategoryId(event.serviceCategoryId());
        if (steps.isEmpty()) {
            throw new BusinessRuleException(GroomingError.SESSION_STEPS_EMPTY);
        }

        var status = statuses.findByNameIgnoreCase(STATUS_NOT_STARTED)
                .orElseThrow(() -> new BusinessRuleException(GroomingError.CATALOG_ENTRY_NOT_FOUND));

        var session = sessions.save(GroomingSession.open(
                event.appointmentId(),
                event.admissionId(),
                event.petId(),
                event.serviceCategoryId(),
                status,
                event.registeredAt()));

        for (var step : steps) {
            checklistItems.save(SessionChecklistItem.pending(session, step.id(), status));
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
                        steps.size()));
    }
}

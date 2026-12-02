package com.ramiaka.grooming.grooming.service.listener;

import com.ramiaka.grooming.admission.AdmissionVoided;
import com.ramiaka.grooming.audit.AuditAction;
import com.ramiaka.grooming.audit.AuditRecorder;
import com.ramiaka.grooming.grooming.repository.checklist.SessionChecklistItemRepository;
import com.ramiaka.grooming.grooming.repository.session.GroomingSessionRepository;
import java.util.HashMap;
import java.util.Map;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Deletes {@code attention_checklist} + {@code attention} when an admission is voided (ADR 0012).
 * Runs synchronously in the same transaction as {@code AdmissionServiceImpl.doVoid}.
 */
@Component
public class DeleteSessionOnAdmissionVoided {

    private static final String ENTITY = "GroomingSession";

    private final GroomingSessionRepository sessions;
    private final SessionChecklistItemRepository checklistItems;
    private final AuditRecorder audit;

    public DeleteSessionOnAdmissionVoided(
            GroomingSessionRepository sessions, SessionChecklistItemRepository checklistItems, AuditRecorder audit) {
        this.sessions = sessions;
        this.checklistItems = checklistItems;
        this.audit = audit;
    }

    @EventListener
    @Transactional
    public void onAdmissionVoided(AdmissionVoided event) {
        var existing = sessions.findByAdmissionId(event.admissionId());
        if (existing.isEmpty()) {
            return;
        }
        var session = existing.get();
        var sessionId = session.getId();
        checklistItems.deleteBySessionId(sessionId);
        sessions.delete(session);
        sessions.flush();

        var metadata = new HashMap<String, Object>();
        metadata.put("admissionId", event.admissionId());
        metadata.put("reason", "admissionVoided");
        if (event.appointmentId() != null) {
            metadata.put("appointmentId", event.appointmentId());
        }
        audit.record(AuditAction.VOIDED, ENTITY, sessionId, Map.copyOf(metadata));
    }
}

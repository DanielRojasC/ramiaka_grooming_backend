package com.ramiaka.grooming.grooming.service.impl;

import com.ramiaka.grooming.audit.AuditAction;
import com.ramiaka.grooming.audit.AuditRecorder;
import com.ramiaka.grooming.catalog.CatalogApi;
import com.ramiaka.grooming.catalog.OfferingCategorySnapshot;
import com.ramiaka.grooming.catalog.OfferingStepSnapshot;
import com.ramiaka.grooming.catalog.model.phototype.PhotoType;
import com.ramiaka.grooming.catalog.repository.phototype.PhotoTypeRepository;
import com.ramiaka.grooming.catalog.repository.status.StatusRepository;
import com.ramiaka.grooming.client.ClientApi;
import com.ramiaka.grooming.client.ClientContact;
import com.ramiaka.grooming.grooming.GroomingSessionDischargeSnapshot;
import com.ramiaka.grooming.grooming.controller.dto.FinishGroomingSessionForm;
import com.ramiaka.grooming.grooming.controller.dto.GroomingSessionDetailResponse;
import com.ramiaka.grooming.grooming.controller.dto.GroomingSessionSummaryResponse;
import com.ramiaka.grooming.grooming.controller.dto.SessionChecklistItemResponse;
import com.ramiaka.grooming.grooming.controller.dto.UpdateChecklistItemRequest;
import com.ramiaka.grooming.grooming.exception.enums.GroomingError;
import com.ramiaka.grooming.grooming.model.checklist.SessionChecklistItem;
import com.ramiaka.grooming.grooming.model.photo.SessionPhoto;
import com.ramiaka.grooming.grooming.model.session.GroomingSession;
import com.ramiaka.grooming.grooming.model.session.enums.GroomingSessionStatus;
import com.ramiaka.grooming.grooming.repository.checklist.ChecklistProgressRow;
import com.ramiaka.grooming.grooming.repository.checklist.SessionChecklistItemRepository;
import com.ramiaka.grooming.grooming.repository.photo.SessionPhotoRepository;
import com.ramiaka.grooming.grooming.repository.session.GroomingSessionRepository;
import com.ramiaka.grooming.grooming.service.GroomingSessionService;
import com.ramiaka.grooming.pet.PetApi;
import com.ramiaka.grooming.pet.PetSnapshot;
import com.ramiaka.grooming.shared.error.enums.CommonError;
import com.ramiaka.grooming.shared.error.exception.BusinessRuleException;
import com.ramiaka.grooming.shared.error.exception.NotFoundException;
import com.ramiaka.grooming.shared.idempotency.IdempotencyService;
import com.ramiaka.grooming.shared.security.CurrentUser;
import com.ramiaka.grooming.shared.storage.LocalUploadStorage;
import com.ramiaka.grooming.shared.web.PageRequests;
import com.ramiaka.grooming.shared.web.VersionParam;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class GroomingSessionServiceImpl implements GroomingSessionService {

    private static final Logger log = LoggerFactory.getLogger(GroomingSessionServiceImpl.class);

    private static final String STATUS_NOT_STARTED = "SIN INICIAR";
    private static final String STATUS_FINISHED = "FINALIZADO";
    private static final String STATUS_CANCELLED = "CANCELADO";
    private static final String PHOTO_TYPE_AFTER = "DESPUES";
    private static final String ENTITY_ITEM = "SessionChecklistItem";
    private static final String ENTITY_SESSION = "GroomingSession";
    private static final String ENTITY_PHOTO = "SessionPhoto";
    private static final String FINISH_SCOPE = "grooming-session-finish";
    private static final long MAX_FILE_BYTES = 10L * 1024 * 1024;
    private static final Sort DEFAULT_LIST_SORT = Sort.by(Sort.Order.desc("startedAt"), Sort.Order.asc("id"));
    private static final Set<String> TEXT_SORTS = Set.of();

    private final GroomingSessionRepository sessions;
    private final SessionChecklistItemRepository checklistItems;
    private final SessionPhotoRepository photos;
    private final StatusRepository statuses;
    private final PhotoTypeRepository photoTypes;
    private final CatalogApi catalogs;
    private final PetApi pets;
    private final ClientApi clients;
    private final AuditRecorder audit;
    private final Clock clock;
    private final IdempotencyService idempotency;
    private final LocalUploadStorage uploads;
    private final CurrentUser currentUser;

    public GroomingSessionServiceImpl(
            GroomingSessionRepository sessions,
            SessionChecklistItemRepository checklistItems,
            SessionPhotoRepository photos,
            StatusRepository statuses,
            PhotoTypeRepository photoTypes,
            CatalogApi catalogs,
            PetApi pets,
            ClientApi clients,
            AuditRecorder audit,
            Clock clock,
            IdempotencyService idempotency,
            LocalUploadStorage uploads,
            CurrentUser currentUser) {
        this.sessions = sessions;
        this.checklistItems = checklistItems;
        this.photos = photos;
        this.statuses = statuses;
        this.photoTypes = photoTypes;
        this.catalogs = catalogs;
        this.pets = pets;
        this.clients = clients;
        this.audit = audit;
        this.clock = clock;
        this.idempotency = idempotency;
        this.uploads = uploads;
        this.currentUser = currentUser;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<GroomingSessionSummaryResponse> list(boolean active, Pageable pageable) {
        var stablePage = PageRequests.withStableSort(pageable, DEFAULT_LIST_SORT, TEXT_SORTS);
        var page = sessions.findByActive(active, STATUS_FINISHED, STATUS_CANCELLED, stablePage);
        var content = page.getContent();
        if (content.isEmpty()) {
            return new PageImpl<>(List.of(), page.getPageable(), page.getTotalElements());
        }

        var sessionIds = content.stream().map(GroomingSession::getId).toList();
        var petIds = content.stream().map(GroomingSession::getPetId).collect(Collectors.toSet());
        var petSnapshots = this.pets.findSnapshotsByIds(petIds);
        var clientIds =
                petSnapshots.values().stream().map(PetSnapshot::clientId).collect(Collectors.toSet());
        var contacts = clientIds.isEmpty() ? Map.<Long, ClientContact>of() : clients.findContactsByIds(clientIds);

        var progressBySession = new HashMap<Long, ChecklistProgressRow>();
        for (var row : checklistItems.countProgressBySessionIds(sessionIds)) {
            progressBySession.put(row.getSessionId(), row);
        }

        var categoryIds = content.stream()
                .map(GroomingSession::getServiceCategoryId)
                .collect(Collectors.toCollection(HashSet::new));
        var categoryNames = new HashMap<Long, String>();
        catalogs.findCategoriesByIds(categoryIds).forEach((id, cat) -> categoryNames.put(id, cat.name()));

        return page.map(session -> {
            var pet = petSnapshots.get(session.getPetId());
            String petName = pet != null ? pet.name() : "";
            long clientId = pet != null ? pet.clientId() : 0L;
            String clientName = "";
            if (clientId > 0) {
                var contact = contacts.get(clientId);
                if (contact != null) {
                    clientName = contact.fullName();
                }
            }
            var progress = progressBySession.get(session.getId());
            long total = progress == null ? 0L : progress.getTotalSteps();
            long completed = progress == null ? 0L : progress.getCompletedSteps();
            return GroomingSessionSummaryResponse.from(
                    session,
                    petName,
                    clientId,
                    clientName,
                    categoryNames.get(session.getServiceCategoryId()),
                    completed,
                    total);
        });
    }

    @Override
    @Transactional(readOnly = true)
    public GroomingSessionDetailResponse get(Long id) {
        var session = sessions.findByIdWithStatus(id)
                .orElseThrow(() -> new NotFoundException(GroomingError.GROOMING_SESSION_NOT_FOUND));
        return toDetail(session);
    }

    @Override
    @Transactional(readOnly = true)
    public GroomingSessionDischargeSnapshot requireSession(long sessionId) {
        var session = sessions.findByIdWithStatus(sessionId)
                .orElseThrow(() -> new NotFoundException(GroomingError.GROOMING_SESSION_NOT_FOUND));
        return toDischargeSnapshot(session);
    }

    @Override
    @Transactional(readOnly = true)
    public GroomingSessionDischargeSnapshot requireFinishedForDischarge(long sessionId) {
        var session = sessions.findByIdWithStatus(sessionId)
                .orElseThrow(() -> new NotFoundException(GroomingError.GROOMING_SESSION_NOT_FOUND));
        if (session.apiStatus() != GroomingSessionStatus.FINISHED) {
            throw new BusinessRuleException(GroomingError.SESSION_NOT_FINISHED);
        }
        return toDischargeSnapshot(session);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Long, Long> admissionIdsBySessionIds(Collection<Long> sessionIds) {
        if (sessionIds == null || sessionIds.isEmpty()) {
            return Map.of();
        }
        var result = new HashMap<Long, Long>();
        for (var row : sessions.findAdmissionIdsByIds(sessionIds)) {
            if (row.getId() != null && row.getAdmissionId() != null) {
                result.put(row.getId(), row.getAdmissionId());
            }
        }
        return result;
    }

    private static GroomingSessionDischargeSnapshot toDischargeSnapshot(GroomingSession session) {
        return new GroomingSessionDischargeSnapshot(
                session.getId(),
                session.getAdmissionId(),
                session.getAppointmentId(),
                session.getPetId(),
                session.getFinishedAt());
    }

    @Override
    @Transactional
    public SessionChecklistItemResponse updateChecklistItem(
            Long sessionId, Long itemId, UpdateChecklistItemRequest request) {
        var session = sessions.findByIdWithStatus(sessionId)
                .orElseThrow(() -> new NotFoundException(GroomingError.GROOMING_SESSION_NOT_FOUND));
        var sessionStatus = session.apiStatus();
        if (sessionStatus == GroomingSessionStatus.FINISHED || sessionStatus == GroomingSessionStatus.CANCELLED) {
            throw new BusinessRuleException(GroomingError.INVALID_STATUS_TRANSITION);
        }

        var expected = VersionParam.parse(request.version());
        var item = checklistItems
                .findByIdForUpdate(itemId)
                .orElseThrow(() -> new NotFoundException(GroomingError.CHECKLIST_ITEM_NOT_FOUND));

        if (!Objects.equals(item.requireSession().getId(), sessionId)) {
            throw new NotFoundException(GroomingError.CHECKLIST_ITEM_NOT_FOUND);
        }

        item.verifyVersion(expected);

        boolean done = Boolean.TRUE.equals(request.done());
        boolean skipped = Boolean.TRUE.equals(request.skipped());
        if (skipped) {
            var note = request.notes() == null ? "" : request.notes().strip();
            if (note.isEmpty()) {
                throw new BusinessRuleException(GroomingError.SKIP_REQUIRES_NOTE);
            }
        }

        var pending = statuses.findByNameIgnoreCase(STATUS_NOT_STARTED)
                .orElseThrow(() -> new BusinessRuleException(GroomingError.CATALOG_ENTRY_NOT_FOUND));
        var finished = statuses.findByNameIgnoreCase(STATUS_FINISHED)
                .orElseThrow(() -> new BusinessRuleException(GroomingError.CATALOG_ENTRY_NOT_FOUND));

        var changed = item.applyUpdate(done, skipped, request.notes(), pending, finished, clock.instant());
        if (changed) {
            checklistItems.flush();
            audit.record(
                    AuditAction.UPDATED,
                    ENTITY_ITEM,
                    item.getId(),
                    Map.of("sessionId", sessionId, "done", item.isDone(), "skipped", item.isSkipped()));
        }

        var stepName = stepName(item.getServiceStepId());
        return SessionChecklistItemResponse.from(item, stepName);
    }

    @Override
    @Transactional
    public GroomingSessionDetailResponse finish(Long id, FinishGroomingSessionForm form, UUID idempotencyKey) {
        var fileBytes = readFileBytes(form.file());
        var fingerprint = new FinishFingerprint(
                form.version(),
                form.completeRemainingStepsOrDefault(),
                sha256(fileBytes == null ? new byte[0] : fileBytes),
                form.caption() == null ? "" : form.caption(),
                form.notes() == null ? "" : form.notes());
        return idempotency.execute(
                FINISH_SCOPE + ":" + id, idempotencyKey, fingerprint, () -> executeFinish(id, form, fileBytes));
    }

    private GroomingSessionDetailResponse executeFinish(
            Long id, FinishGroomingSessionForm form, @Nullable byte[] fileBytes) {
        var expected = VersionParam.parse(form.version());
        var session = sessions.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException(GroomingError.GROOMING_SESSION_NOT_FOUND));

        var status = session.apiStatus();
        if (status == GroomingSessionStatus.FINISHED || status == GroomingSessionStatus.CANCELLED) {
            throw new BusinessRuleException(GroomingError.INVALID_STATUS_TRANSITION);
        }
        session.verifyVersion(expected);

        var finishedStatus = statuses.findByNameIgnoreCase(STATUS_FINISHED)
                .orElseThrow(() -> new BusinessRuleException(GroomingError.CATALOG_ENTRY_NOT_FOUND));
        var pendingStatus = statuses.findByNameIgnoreCase(STATUS_NOT_STARTED)
                .orElseThrow(() -> new BusinessRuleException(GroomingError.CATALOG_ENTRY_NOT_FOUND));
        boolean hasFile = fileBytes != null && fileBytes.length > 0;
        @Nullable PhotoType afterType = null;
        if (hasFile) {
            afterType = photoTypes
                    .findByNameIgnoreCase(PHOTO_TYPE_AFTER)
                    .filter(type -> type.isActive())
                    .orElseThrow(() -> new BusinessRuleException(GroomingError.PHOTO_TYPE_NOT_FOUND));
        }

        var now = clock.instant();
        var items = checklistItems.findBySessionIdOrdered(session.getId());
        boolean completeRemaining = form.completeRemainingStepsOrDefault();

        if (!completeRemaining) {
            boolean incomplete = items.stream().anyMatch(item -> !item.isDone() && !item.isSkipped());
            if (incomplete) {
                throw new BusinessRuleException(GroomingError.CHECKLIST_INCOMPLETE);
            }
        } else {
            for (var item : items) {
                if (!item.isSkipped() && !item.isDone()) {
                    var changed = item.applyUpdate(true, false, item.getNotes(), pendingStatus, finishedStatus, now);
                    if (changed) {
                        audit.record(
                                AuditAction.UPDATED,
                                ENTITY_ITEM,
                                item.getId(),
                                Map.of("sessionId", session.getId(), "done", true, "bulkFinish", true));
                    }
                }
            }
        }

        @Nullable String storedPath = null;
        try {
            if (hasFile) {
                var bytes = Objects.requireNonNull(fileBytes);
                var header = bytes.length >= 8 ? java.util.Arrays.copyOf(bytes, 8) : bytes;
                LocalUploadStorage.requireJpegOrPng(header, declaredContentType(form.file()));
                var extension = LocalUploadStorage.extensionFor(header);
                storedPath = uploads.store(
                        "grooming-sessions/" + session.getId(), "after", extension, new ByteArrayInputStream(bytes));
            }

            session.finish(finishedStatus, now, form.notes());
            @Nullable SessionPhoto photo = null;
            if (storedPath != null) {
                photo = SessionPhoto.after(
                        session,
                        Objects.requireNonNull(afterType),
                        storedPath,
                        now,
                        currentUser.findId().orElse(null),
                        form.caption());
                photos.save(photo);
            }
            sessions.flush();
            checklistItems.flush();

            if (photo != null) {
                audit.record(
                        AuditAction.UPDATED,
                        ENTITY_SESSION,
                        session.getId(),
                        Map.of("status", STATUS_FINISHED, "photoUrl", photo.getPhotoUrl()));
                audit.record(
                        AuditAction.CREATED,
                        ENTITY_PHOTO,
                        photo.getId(),
                        Map.of("sessionId", session.getId(), "photoType", PHOTO_TYPE_AFTER));
            } else {
                audit.record(AuditAction.UPDATED, ENTITY_SESSION, session.getId(), Map.of("status", STATUS_FINISHED));
            }

            return toDetail(session);
        } catch (RuntimeException | IOException ex) {
            if (storedPath != null) {
                uploads.deleteQuietly(storedPath);
            }
            if (ex instanceof RuntimeException runtime) {
                throw runtime;
            }
            log.error("Could not store after photo for grooming session {}", id, ex);
            throw new BusinessRuleException(CommonError.INTERNAL_ERROR);
        }
    }

    /**
     * Returns image bytes when a non-empty file is attached. A missing part, a null file, an empty
     * part, or zero bytes means the session finishes without a photo.
     */
    private static @Nullable byte[] readFileBytes(@Nullable MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return null;
        }
        if (file.getSize() > MAX_FILE_BYTES) {
            throw new BusinessRuleException(CommonError.FILE_TOO_LARGE);
        }
        try {
            var bytes = file.getBytes();
            if (bytes.length == 0) {
                return null;
            }
            if (bytes.length > MAX_FILE_BYTES) {
                throw new BusinessRuleException(CommonError.FILE_TOO_LARGE);
            }
            return bytes;
        } catch (IOException ex) {
            throw new BusinessRuleException(CommonError.INTERNAL_ERROR);
        }
    }

    private static String declaredContentType(@Nullable MultipartFile file) {
        if (file == null || file.getContentType() == null) {
            return "";
        }
        return file.getContentType();
    }

    private static String sha256(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 not available", ex);
        }
    }

    private GroomingSessionDetailResponse toDetail(GroomingSession session) {
        var pet = pets.findSnapshotsByIds(Set.of(session.getPetId())).get(session.getPetId());
        String petName = pet != null ? pet.name() : "";
        @Nullable String profilePhotoUrl = pet != null ? pet.profilePhotoUrl() : null;
        long clientId = pet != null ? pet.clientId() : 0L;
        String clientName = "";
        if (clientId > 0) {
            ClientContact contact = clients.findContactsByIds(Set.of(clientId)).get(clientId);
            if (contact != null) {
                clientName = contact.fullName();
            }
        }

        String categoryName = catalogs.findCategoryById(session.getServiceCategoryId())
                .map(OfferingCategorySnapshot::name)
                .orElse(null);

        var items = checklistItems.findBySessionIdOrdered(session.getId());
        var stepNames = stepNames(
                items.stream().map(SessionChecklistItem::getServiceStepId).toList());
        var checklist = items.stream()
                .map(item ->
                        SessionChecklistItemResponse.from(item, stepNames.getOrDefault(item.getServiceStepId(), "")))
                .toList();

        return GroomingSessionDetailResponse.from(
                session, petName, profilePhotoUrl, clientId, clientName, categoryName, checklist);
    }

    private String stepName(long stepId) {
        return stepNames(List.of(stepId)).getOrDefault(stepId, "");
    }

    private Map<Long, String> stepNames(List<Long> stepIds) {
        if (stepIds.isEmpty()) {
            return Map.of();
        }
        return catalogs.findStepsByIds(stepIds).stream()
                .collect(Collectors.toMap(OfferingStepSnapshot::id, OfferingStepSnapshot::name, (a, b) -> a));
    }

    private record FinishFingerprint(
            String version, boolean completeRemainingSteps, String fileSha256, String caption, String notes) {}
}

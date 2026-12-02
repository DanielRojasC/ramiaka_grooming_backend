package com.ramiaka.grooming.admission.service.impl;

import com.ramiaka.grooming.admission.AdmissionAccepted;
import com.ramiaka.grooming.admission.AdmissionDischargeContext;
import com.ramiaka.grooming.admission.AdmissionRegistered;
import com.ramiaka.grooming.admission.AdmissionVoided;
import com.ramiaka.grooming.admission.controller.dto.AcceptAdmissionRequest;
import com.ramiaka.grooming.admission.controller.dto.AdmissionDetailResponse;
import com.ramiaka.grooming.admission.controller.dto.AdmissionSummaryResponse;
import com.ramiaka.grooming.admission.controller.dto.AssessmentDetailResponse;
import com.ramiaka.grooming.admission.controller.dto.CreateAdmissionRequest;
import com.ramiaka.grooming.admission.controller.dto.RegisterAdmissionRequest;
import com.ramiaka.grooming.admission.controller.dto.UpdateAdmissionRequest;
import com.ramiaka.grooming.admission.controller.dto.UpdateAssessmentRequest;
import com.ramiaka.grooming.admission.controller.dto.VoidAdmissionRequest;
import com.ramiaka.grooming.admission.exception.enums.AdmissionError;
import com.ramiaka.grooming.admission.model.admission.Admission;
import com.ramiaka.grooming.admission.model.admission.enums.AdmissionListStatus;
import com.ramiaka.grooming.admission.model.admission.enums.AdmissionStatus;
import com.ramiaka.grooming.admission.repository.admission.AdmissionRepository;
import com.ramiaka.grooming.admission.repository.admission.AdmissionSpecifications;
import com.ramiaka.grooming.admission.service.AdmissionService;
import com.ramiaka.grooming.audit.AuditAction;
import com.ramiaka.grooming.audit.AuditRecorder;
import com.ramiaka.grooming.catalog.CatalogApi;
import com.ramiaka.grooming.catalog.model.status.Status;
import com.ramiaka.grooming.catalog.model.triagedecision.TriageDecision;
import com.ramiaka.grooming.catalog.repository.status.StatusRepository;
import com.ramiaka.grooming.catalog.repository.triagedecision.TriageDecisionRepository;
import com.ramiaka.grooming.client.ClientApi;
import com.ramiaka.grooming.client.ClientContact;
import com.ramiaka.grooming.pet.PetApi;
import com.ramiaka.grooming.pet.PetSnapshot;
import com.ramiaka.grooming.scheduling.SchedulingApi;
import com.ramiaka.grooming.scheduling.WalkInAppointmentCommand;
import com.ramiaka.grooming.shared.error.exception.BusinessRuleException;
import com.ramiaka.grooming.shared.error.exception.ConflictException;
import com.ramiaka.grooming.shared.error.exception.InvalidRequestException;
import com.ramiaka.grooming.shared.error.exception.NotFoundException;
import com.ramiaka.grooming.shared.idempotency.IdempotencyService;
import com.ramiaka.grooming.shared.security.CurrentUser;
import com.ramiaka.grooming.shared.web.PageRequests;
import com.ramiaka.grooming.shared.web.SearchTerm;
import com.ramiaka.grooming.shared.web.VersionParam;
import jakarta.persistence.EntityManager;
import java.time.Clock;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AdmissionServiceImpl implements AdmissionService {

    private static final String ENTITY = "Admission";
    private static final String CREATE_SCOPE = "admission.create";
    private static final String REGISTER_SCOPE = "admission.register";
    private static final String ACCEPT_SCOPE = "admission.accept";
    private static final String VOID_SCOPE = "admission.void";
    private static final Sort DEFAULT_SORT = Sort.by(Sort.Order.desc("receivedAt"));
    private static final Set<String> TEXT_SORTS = Set.of();

    private final AdmissionRepository admissions;
    private final StatusRepository statuses;
    private final TriageDecisionRepository triageDecisions;
    private final PetApi pets;
    private final ClientApi clients;
    private final CatalogApi catalogs;
    private final SchedulingApi scheduling;
    private final IdempotencyService idempotency;
    private final AuditRecorder audit;
    private final CurrentUser currentUser;
    private final Clock clock;
    private final EntityManager entityManager;
    private final ApplicationEventPublisher events;

    public AdmissionServiceImpl(
            AdmissionRepository admissions,
            StatusRepository statuses,
            TriageDecisionRepository triageDecisions,
            PetApi pets,
            ClientApi clients,
            CatalogApi catalogs,
            SchedulingApi scheduling,
            IdempotencyService idempotency,
            AuditRecorder audit,
            CurrentUser currentUser,
            Clock clock,
            EntityManager entityManager,
            ApplicationEventPublisher events) {
        this.admissions = admissions;
        this.statuses = statuses;
        this.triageDecisions = triageDecisions;
        this.pets = pets;
        this.clients = clients;
        this.catalogs = catalogs;
        this.scheduling = scheduling;
        this.idempotency = idempotency;
        this.audit = audit;
        this.currentUser = currentUser;
        this.clock = clock;
        this.entityManager = entityManager;
        this.events = events;
    }

    @Override
    @Transactional
    public AdmissionDetailResponse create(CreateAdmissionRequest request, UUID idempotencyKey) {
        return idempotency.execute(CREATE_SCOPE, idempotencyKey, request, () -> doCreate(request));
    }

    private AdmissionDetailResponse doCreate(CreateAdmissionRequest request) {
        requireXorAppointmentOrCategory(request);

        var pet = pets.requireActive(request.petId());
        var now = clock.instant();
        var receivedAt = request.receivedAt() != null ? request.receivedAt() : now;

        long appointmentId;
        long serviceCategoryId;
        if (request.serviceCategoryId() != null) {
            catalogs.requireActiveCategory(request.serviceCategoryId());
            var walkIn = scheduling.createWalkIn(
                    new WalkInAppointmentCommand(pet.clientId(), pet.id(), request.serviceCategoryId(), receivedAt));
            appointmentId = walkIn.id();
            serviceCategoryId = walkIn.serviceCategoryId();
        } else {
            var appointment = scheduling.requireForAdmission(request.appointmentId(), pet.id(), pet.clientId());
            appointmentId = appointment.id();
            serviceCategoryId = appointment.serviceCategoryId();
        }

        var draftStatus = requireStatus(AdmissionStatus.DRAFT);
        var triage = requireDefaultTriageDecision();

        var admission = admissions.save(Admission.draft(
                pet.clientId(),
                pet.id(),
                appointmentId,
                currentUser.findId().orElse(null),
                receivedAt,
                draftStatus,
                triage,
                now));
        admissions.flush();

        audit.record(
                AuditAction.CREATED,
                ENTITY,
                admission.getId(),
                Map.of(
                        "petId",
                        pet.id(),
                        "clientId",
                        pet.clientId(),
                        "appointmentId",
                        appointmentId,
                        "serviceCategoryId",
                        serviceCategoryId,
                        "status",
                        AdmissionStatus.DRAFT.name()));

        return toDetail(admission, Map.of(pet.id(), pet), Map.of(), serviceCategoryId, null);
    }

    @Override
    public Page<AdmissionSummaryResponse> list(
            @Nullable String query, AdmissionListStatus status, @Nullable Long petId, Pageable pageable) {
        var term = SearchTerm.parse(query);
        Collection<Long> petIdsFromName = null;
        Collection<Long> clientIdsFromName = null;
        if (term != null) {
            petIdsFromName = pets.findIdsMatchingName(term);
            clientIdsFromName = clients.findIdsMatching(term);
        }
        var stablePage = PageRequests.withStableSort(pageable, DEFAULT_SORT, TEXT_SORTS);
        var page = admissions.findAll(
                AdmissionSpecifications.of(status, petId, petIdsFromName, clientIdsFromName), stablePage);

        var petIds = page.getContent().stream().map(Admission::getPetId).collect(Collectors.toSet());
        var clientIds = page.getContent().stream().map(Admission::getClientId).collect(Collectors.toSet());
        var petMap = pets.findSnapshotsByIds(petIds);
        var clientMap = clients.findContactsByIds(clientIds);

        return page.map(admission -> AdmissionSummaryResponse.from(
                admission, petName(petMap, admission.getPetId()), clientName(clientMap, admission.getClientId())));
    }

    @Override
    public AdmissionDetailResponse get(Long id) {
        return toDetail(requireAdmission(id), Map.of(), Map.of(), null, null);
    }

    @Override
    public AdmissionDischargeContext requireForDischarge(long admissionId) {
        var admission = requireAdmission(admissionId);
        return new AdmissionDischargeContext(
                admission.getId(), admission.getClientId(), admission.getPetId(), admission.getReceivedAt());
    }

    @Override
    @Transactional
    public AdmissionDetailResponse update(Long id, UpdateAdmissionRequest request) {
        var expected = VersionParam.parse(request.version());
        var admission = admissions
                .findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException(AdmissionError.ADMISSION_NOT_FOUND));
        admission.verifyVersion(expected);
        admission.requireDraft();

        Long effectiveAppointmentId = admission.getAppointmentId();
        if (request.appointmentId() != null) {
            if (effectiveAppointmentId == null || !request.appointmentId().equals(effectiveAppointmentId)) {
                scheduling.requireForAdmission(request.appointmentId(), admission.getPetId(), admission.getClientId());
            }
            effectiveAppointmentId = request.appointmentId();
        }

        var triage = resolveTriageDecision(request.triageDecisionId(), admission);
        var changed = admission.updateDraft(
                effectiveAppointmentId,
                request.receivedAt(),
                request.estimatedExitAt(),
                request.generalState(),
                blankToNull(request.behaviorNotes()),
                request.requiresMuzzleToday(),
                request.aggressiveRisk(),
                triage,
                clock.instant(),
                blankToNull(request.triageRestrictionsNotes()),
                request.heartRateBpm(),
                request.respiratoryRateRpm(),
                blankToNull(request.mucousColor()),
                request.temperatureC(),
                request.eyesFinding(),
                blankToNull(request.eyesNotes()),
                request.earsFinding(),
                blankToNull(request.earsNotes()),
                request.mouthFinding(),
                blankToNull(request.mouthNotes()),
                request.nailsPadsFinding(),
                blankToNull(request.nailsPadsNotes()),
                request.skinCoatFinding(),
                blankToNull(request.skinCoatNotes()),
                request.hasFleas(),
                request.hasTicks(),
                request.parasitesNone(),
                blankToNull(request.specificFindings()),
                blankToNull(request.findingsBodyLocation()),
                request.vaccinationUpToDate(),
                request.dewormingUpToDate(),
                blankToNull(request.styleInstructions()),
                request.authSevereMatsShave(),
                request.authParasiteProtocol(),
                request.authVetEmergency(),
                request.authSuspendIfAggressive(),
                blankToNull(request.notes()),
                request.fasLevel(),
                request.tableHandling(),
                request.stressToday(),
                blankToNull(request.stressNotes()),
                request.coatIssueToday(),
                blankToNull(request.coatNotes()),
                request.painToday(),
                blankToNull(request.painNotes()),
                request.sessionRiskLevel(),
                blankToNull(request.handlingNotes()));

        if (changed.isEmpty()) {
            return toDetail(admission, Map.of(), Map.of(), null, null);
        }

        admissions.flush();
        audit.record(AuditAction.UPDATED, ENTITY, admission.getId(), Map.of("changedFields", List.copyOf(changed)));
        return toDetail(admission, Map.of(), Map.of(), null, null);
    }

    @Override
    @Transactional
    public AdmissionDetailResponse register(Long id, RegisterAdmissionRequest request, UUID idempotencyKey) {
        return idempotency.execute(REGISTER_SCOPE + ":" + id, idempotencyKey, request, () -> doRegister(id, request));
    }

    private AdmissionDetailResponse doRegister(Long id, RegisterAdmissionRequest request) {
        var expected = VersionParam.parse(request.version());
        var admission = admissions
                .findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException(AdmissionError.ADMISSION_NOT_FOUND));
        admission.verifyVersion(expected);
        admission.requireDraft();

        pets.requireActive(admission.getPetId());
        assertNoActiveAdmission(admission.getPetId(), admission.getId());

        var appointmentId = admission.getAppointmentId();
        if (appointmentId == null) {
            throw new BusinessRuleException(AdmissionError.APPOINTMENT_REQUIRED);
        }

        var appointment = scheduling.requireForAdmission(appointmentId, admission.getPetId(), admission.getClientId());

        admission.register(
                requireStatus(AdmissionStatus.REGISTERED), currentUser.findId().orElse(null));
        admissions.flush();

        scheduling.markInProgress(appointmentId);

        var registeredAt = clock.instant();
        events.publishEvent(new AdmissionRegistered(
                admission.getId(),
                admission.getPetId(),
                admission.getClientId(),
                appointmentId,
                appointment.serviceCategoryId(),
                registeredAt));

        var groomingSessionId = requireGroomingSessionId(admission.getId());

        var metadata = new HashMap<String, Object>();
        metadata.put("from", AdmissionStatus.DRAFT.name());
        metadata.put("to", AdmissionStatus.REGISTERED.name());
        metadata.put("appointmentId", appointmentId);
        metadata.put("groomingSessionId", groomingSessionId);
        audit.record(AuditAction.STATUS_CHANGED, ENTITY, admission.getId(), metadata);

        return toDetail(admission, Map.of(), Map.of(), appointment.serviceCategoryId(), groomingSessionId);
    }

    @Override
    @Transactional
    public AdmissionDetailResponse accept(Long id, AcceptAdmissionRequest request, UUID idempotencyKey) {
        return idempotency.execute(ACCEPT_SCOPE + ":" + id, idempotencyKey, request, () -> doAccept(id, request));
    }

    private AdmissionDetailResponse doAccept(Long id, AcceptAdmissionRequest request) {
        var expected = VersionParam.parse(request.version());
        var admission = admissions
                .findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException(AdmissionError.ADMISSION_NOT_FOUND));
        admission.verifyVersion(expected);
        admission.requireRegistered();

        var appointmentId = admission.getAppointmentId();
        if (appointmentId == null) {
            throw new BusinessRuleException(AdmissionError.APPOINTMENT_REQUIRED);
        }
        var appointment = scheduling.requireForAdmission(appointmentId, admission.getPetId(), admission.getClientId());

        var name = request.acceptedByName().strip();
        var acceptedAt = clock.instant();
        admission.applyOperationalAuthorizations(
                request.authSevereMatsShave(),
                request.authParasiteProtocol(),
                request.authVetEmergency(),
                request.authSuspendIfAggressive());
        admission.accept(requireStatus(AdmissionStatus.ACCEPTED), acceptedAt, name, request.relationship());
        admissions.flush();

        events.publishEvent(new AdmissionAccepted(
                admission.getId(),
                admission.getPetId(),
                admission.getClientId(),
                appointmentId,
                appointment.serviceCategoryId(),
                acceptedAt));

        var groomingSessionId = requireGroomingSessionId(admission.getId());

        audit.record(
                AuditAction.ACCEPTANCE_RECORDED,
                ENTITY,
                admission.getId(),
                Map.of(
                        "relationship",
                        request.relationship().name(),
                        "acceptedByNameLength",
                        name.length(),
                        "groomingSessionId",
                        groomingSessionId));
        return toDetail(admission, Map.of(), Map.of(), appointment.serviceCategoryId(), groomingSessionId);
    }

    @Override
    @Transactional
    public AdmissionDetailResponse voidAdmission(Long id, VoidAdmissionRequest request, UUID idempotencyKey) {
        return idempotency.execute(VOID_SCOPE + ":" + id, idempotencyKey, request, () -> doVoid(id, request));
    }

    private AdmissionDetailResponse doVoid(Long id, VoidAdmissionRequest request) {
        var expected = VersionParam.parse(request.version());
        var admission = admissions
                .findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException(AdmissionError.ADMISSION_NOT_FOUND));

        // Already VOIDED: idempotent 200; skip version conflict (ADR 0012 / contract).
        if (admission.apiStatus() == AdmissionStatus.VOIDED) {
            return toDetail(admission, Map.of(), Map.of(), null, null);
        }

        admission.verifyVersion(expected);
        var from = admission.apiStatus();
        var sessionIdBefore = findGroomingSessionId(admission.getId());
        admission.voidAdmission(requireStatus(AdmissionStatus.VOIDED));
        admissions.flush();

        var voidedAt = clock.instant();
        events.publishEvent(new AdmissionVoided(
                admission.getId(), admission.getPetId(), admission.getAppointmentId(), sessionIdBefore, voidedAt));

        if (from == AdmissionStatus.REGISTERED && admission.getAppointmentId() != null) {
            scheduling.revertToNotStarted(admission.getAppointmentId());
        }

        var metadata = new HashMap<String, Object>();
        metadata.put("from", from.name());
        metadata.put("to", AdmissionStatus.VOIDED.name());
        if (admission.getAppointmentId() != null) {
            metadata.put("appointmentId", admission.getAppointmentId());
        }
        if (sessionIdBefore != null) {
            metadata.put("groomingSessionId", sessionIdBefore);
        }
        audit.record(AuditAction.VOIDED, ENTITY, admission.getId(), metadata);

        return toDetail(admission, Map.of(), Map.of(), null, null);
    }

    @Override
    public AssessmentDetailResponse getAssessment(Long id) {
        return AssessmentDetailResponse.from(requireAdmission(id));
    }

    @Override
    @Transactional
    public AssessmentDetailResponse updateAssessment(Long id, UpdateAssessmentRequest request) {
        var expected = VersionParam.parse(request.version());
        var admission = admissions
                .findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException(AdmissionError.ADMISSION_NOT_FOUND));
        admission.verifyVersion(expected);
        admission.requireDraft();

        var triage = resolveTriageDecision(request.triageDecisionId(), admission);
        var changed = admission.updateAssessmentSubset(
                triage,
                clock.instant(),
                blankToNull(request.triageRestrictionsNotes()),
                blankToNull(request.behaviorNotes()),
                request.generalState(),
                request.requiresMuzzleToday(),
                request.aggressiveRisk(),
                request.fasLevel(),
                request.tableHandling(),
                request.stressToday(),
                blankToNull(request.stressNotes()),
                request.coatIssueToday(),
                blankToNull(request.coatNotes()),
                request.painToday(),
                blankToNull(request.painNotes()),
                request.sessionRiskLevel(),
                blankToNull(request.handlingNotes()),
                request.heartRateBpm(),
                request.respiratoryRateRpm(),
                blankToNull(request.mucousColor()),
                request.temperatureC(),
                request.eyesFinding(),
                blankToNull(request.eyesNotes()),
                request.earsFinding(),
                blankToNull(request.earsNotes()),
                request.mouthFinding(),
                blankToNull(request.mouthNotes()),
                request.nailsPadsFinding(),
                blankToNull(request.nailsPadsNotes()),
                request.skinCoatFinding(),
                blankToNull(request.skinCoatNotes()),
                request.hasFleas(),
                request.hasTicks(),
                request.parasitesNone(),
                blankToNull(request.specificFindings()),
                blankToNull(request.findingsBodyLocation()),
                request.vaccinationUpToDate(),
                request.dewormingUpToDate());

        if (!changed.isEmpty()) {
            admissions.flush();
            audit.record(AuditAction.UPDATED, ENTITY, admission.getId(), Map.of("changedFields", List.copyOf(changed)));
        }
        return AssessmentDetailResponse.from(admission);
    }

    private static void requireXorAppointmentOrCategory(CreateAdmissionRequest request) {
        boolean hasAppointment = request.appointmentId() != null;
        boolean hasCategory = request.serviceCategoryId() != null;
        if (hasAppointment == hasCategory) {
            if (!hasAppointment) {
                throw new InvalidRequestException(
                        "serviceCategoryId",
                        "REQUIRED",
                        "Indica la categoría de servicio o una cita (exactamente uno).");
            }
            throw new InvalidRequestException(
                    "appointmentId",
                    "MUTUALLY_EXCLUSIVE",
                    "Envía exactamente uno de appointmentId o serviceCategoryId.");
        }
    }

    private Admission requireAdmission(Long id) {
        return admissions
                .findByIdWithGraph(id)
                .orElseThrow(() -> new NotFoundException(AdmissionError.ADMISSION_NOT_FOUND));
    }

    private Status requireStatus(AdmissionStatus apiStatus) {
        return statuses.findByNameIgnoreCase(apiStatus.dbName())
                .orElseThrow(() -> new BusinessRuleException(AdmissionError.CATALOG_ENTRY_NOT_FOUND));
    }

    private TriageDecision requireDefaultTriageDecision() {
        return triageDecisions
                .findFirstByNameIgnoreCaseAndActiveTrueOrderByIdAsc("APTO")
                .or(() -> triageDecisions.findFirstByActiveTrueOrderByIdAsc())
                .orElseThrow(() -> new BusinessRuleException(AdmissionError.CATALOG_ENTRY_NOT_FOUND));
    }

    private TriageDecision resolveTriageDecision(Long requestedId, Admission admission) {
        var current = admission.requireTriageDecision();
        if (current.getId().equals(requestedId)) {
            return current;
        }
        return triageDecisions
                .findById(requestedId)
                .filter(TriageDecision::isActive)
                .orElseThrow(() -> new BusinessRuleException(AdmissionError.CATALOG_ENTRY_NOT_FOUND));
    }

    private void assertNoActiveAdmission(Long petId, @Nullable Long excludeId) {
        if (admissions.existsActiveForPet(
                petId, AdmissionStatus.ACCEPTED.dbName(), AdmissionStatus.VOIDED.dbName(), excludeId)) {
            throw new ConflictException(AdmissionError.PET_HAS_ACTIVE_SESSION);
        }
    }

    private @Nullable Long findGroomingSessionId(long intakeId) {
        @SuppressWarnings("unchecked")
        var results = entityManager
                .createNativeQuery("select id from business.attention where intake_id = :id")
                .setParameter("id", intakeId)
                .getResultList();
        if (results.isEmpty()) {
            return null;
        }
        return ((Number) results.getFirst()).longValue();
    }

    private long requireGroomingSessionId(long intakeId) {
        var id = findGroomingSessionId(intakeId);
        if (id == null) {
            throw new BusinessRuleException(AdmissionError.SESSION_STEPS_EMPTY);
        }
        return id;
    }

    private AdmissionDetailResponse toDetail(
            Admission admission,
            Map<Long, PetSnapshot> petCache,
            Map<Long, ClientContact> clientCache,
            @Nullable Long serviceCategoryIdOverride,
            @Nullable Long groomingSessionIdOverride) {
        var petMap = petCache.containsKey(admission.getPetId())
                ? petCache
                : pets.findSnapshotsByIds(Set.of(admission.getPetId()));
        var clientMap = clientCache.containsKey(admission.getClientId())
                ? clientCache
                : clients.findContactsByIds(Set.of(admission.getClientId()));

        Long serviceCategoryId = serviceCategoryIdOverride;
        if (serviceCategoryId == null && admission.getAppointmentId() != null) {
            serviceCategoryId = scheduling
                    .requireForAdmission(admission.getAppointmentId(), admission.getPetId(), admission.getClientId())
                    .serviceCategoryId();
        }

        Long groomingSessionId = groomingSessionIdOverride;
        if (groomingSessionId == null
                && (admission.apiStatus() == AdmissionStatus.REGISTERED
                        || admission.apiStatus() == AdmissionStatus.ACCEPTED)) {
            groomingSessionId = findGroomingSessionId(admission.getId());
        }

        return AdmissionDetailResponse.from(
                admission,
                petName(petMap, admission.getPetId()),
                profilePhotoUrl(petMap, admission.getPetId()),
                clientName(clientMap, admission.getClientId()),
                serviceCategoryId,
                groomingSessionId);
    }

    private static String petName(Map<Long, PetSnapshot> pets, Long petId) {
        var pet = pets.get(petId);
        return pet != null ? pet.name() : "";
    }

    private static @Nullable String profilePhotoUrl(Map<Long, PetSnapshot> pets, Long petId) {
        var pet = pets.get(petId);
        return pet != null ? pet.profilePhotoUrl() : null;
    }

    private static String clientName(Map<Long, ClientContact> clients, Long clientId) {
        var client = clients.get(clientId);
        return client != null ? client.fullName() : "";
    }

    private static @Nullable String blankToNull(@Nullable String value) {
        if (value == null) {
            return null;
        }
        var trimmed = value.strip();
        return trimmed.isEmpty() ? null : trimmed;
    }
}

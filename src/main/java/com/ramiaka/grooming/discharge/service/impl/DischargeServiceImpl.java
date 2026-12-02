package com.ramiaka.grooming.discharge.service.impl;

import com.ramiaka.grooming.admission.AdmissionApi;
import com.ramiaka.grooming.audit.AuditAction;
import com.ramiaka.grooming.audit.AuditRecorder;
import com.ramiaka.grooming.catalog.model.carerecommendation.CareRecommendation;
import com.ramiaka.grooming.catalog.repository.carerecommendation.CareRecommendationRepository;
import com.ramiaka.grooming.catalog.repository.status.StatusRepository;
import com.ramiaka.grooming.client.ClientApi;
import com.ramiaka.grooming.client.ClientContact;
import com.ramiaka.grooming.discharge.controller.dto.CreateDischargeRequest;
import com.ramiaka.grooming.discharge.controller.dto.DischargeDetailResponse;
import com.ramiaka.grooming.discharge.controller.dto.DischargeSummaryResponse;
import com.ramiaka.grooming.discharge.controller.dto.RegisterDischargeRequest;
import com.ramiaka.grooming.discharge.controller.dto.UpdateDischargeRequest;
import com.ramiaka.grooming.discharge.exception.enums.DischargeError;
import com.ramiaka.grooming.discharge.model.discharge.Discharge;
import com.ramiaka.grooming.discharge.model.discharge.enums.DischargeListStatus;
import com.ramiaka.grooming.discharge.model.discharge.enums.DischargeStatus;
import com.ramiaka.grooming.discharge.repository.discharge.DischargeRepository;
import com.ramiaka.grooming.discharge.repository.discharge.DischargeSpecifications;
import com.ramiaka.grooming.discharge.service.DischargeService;
import com.ramiaka.grooming.grooming.GroomingApi;
import com.ramiaka.grooming.grooming.GroomingSessionDischargeSnapshot;
import com.ramiaka.grooming.pet.PetApi;
import com.ramiaka.grooming.pet.PetSnapshot;
import com.ramiaka.grooming.scheduling.SchedulingApi;
import com.ramiaka.grooming.shared.error.ConflictItem;
import com.ramiaka.grooming.shared.error.exception.BusinessRuleException;
import com.ramiaka.grooming.shared.error.exception.ConflictException;
import com.ramiaka.grooming.shared.error.exception.NotFoundException;
import com.ramiaka.grooming.shared.idempotency.IdempotencyService;
import com.ramiaka.grooming.shared.security.CurrentUser;
import com.ramiaka.grooming.shared.web.PageRequests;
import com.ramiaka.grooming.shared.web.VersionParam;
import java.time.Clock;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class DischargeServiceImpl implements DischargeService {

    private static final String ENTITY = "Discharge";
    private static final String CREATE_SCOPE = "discharge.create";
    private static final String REGISTER_SCOPE = "discharge.register";
    private static final Sort DEFAULT_SORT = Sort.by(Sort.Order.desc("deliveredAt"));
    private static final Set<String> TEXT_SORTS = Set.of();

    private final DischargeRepository discharges;
    private final StatusRepository statuses;
    private final CareRecommendationRepository careRecommendations;
    private final GroomingApi grooming;
    private final AdmissionApi admissions;
    private final SchedulingApi scheduling;
    private final PetApi pets;
    private final ClientApi clients;
    private final IdempotencyService idempotency;
    private final AuditRecorder audit;
    private final CurrentUser currentUser;
    private final Clock clock;

    public DischargeServiceImpl(
            DischargeRepository discharges,
            StatusRepository statuses,
            CareRecommendationRepository careRecommendations,
            GroomingApi grooming,
            AdmissionApi admissions,
            SchedulingApi scheduling,
            PetApi pets,
            ClientApi clients,
            IdempotencyService idempotency,
            AuditRecorder audit,
            CurrentUser currentUser,
            Clock clock) {
        this.discharges = discharges;
        this.statuses = statuses;
        this.careRecommendations = careRecommendations;
        this.grooming = grooming;
        this.admissions = admissions;
        this.scheduling = scheduling;
        this.pets = pets;
        this.clients = clients;
        this.idempotency = idempotency;
        this.audit = audit;
        this.currentUser = currentUser;
        this.clock = clock;
    }

    @Override
    @Transactional
    public DischargeDetailResponse create(CreateDischargeRequest request, UUID idempotencyKey) {
        return idempotency.execute(CREATE_SCOPE, idempotencyKey, request, () -> doCreate(request));
    }

    private DischargeDetailResponse doCreate(CreateDischargeRequest request) {
        var session = grooming.requireFinishedForDischarge(request.groomingSessionId());
        var existing = discharges.findByGroomingSessionId(session.id());
        if (existing.isPresent()) {
            var discharge = existing.get();
            throw new ConflictException(
                    DischargeError.DISCHARGE_ALREADY_EXISTS,
                    List.of(new ConflictItem(discharge.getId(), "Egreso #" + discharge.getId())));
        }

        var draftStatus = requireStatus(DischargeStatus.DRAFT);
        var now = clock.instant();
        var discharge = discharges.save(Discharge.draft(
                session.id(),
                session.appointmentId(),
                session.petId(),
                currentUser.findId().orElse(null),
                draftStatus,
                now));
        discharges.flush();

        audit.record(
                AuditAction.CREATED,
                ENTITY,
                discharge.getId(),
                Map.of(
                        "groomingSessionId",
                        session.id(),
                        "admissionId",
                        session.admissionId(),
                        "petId",
                        session.petId(),
                        "status",
                        DischargeStatus.DRAFT.name()));

        return toDetail(discharge, session);
    }

    @Override
    public Page<DischargeSummaryResponse> list(
            DischargeListStatus status, @Nullable Long groomingSessionId, @Nullable Long petId, Pageable pageable) {
        var stablePage = PageRequests.withStableSort(pageable, DEFAULT_SORT, TEXT_SORTS);
        var page = discharges.findAll(DischargeSpecifications.of(status, groomingSessionId, petId), stablePage);
        if (page.isEmpty()) {
            return page.map(d -> DischargeSummaryResponse.from(d, 0L, "", 0L, ""));
        }

        var petIds = page.getContent().stream().map(Discharge::getPetId).collect(Collectors.toSet());
        var petMap = pets.findSnapshotsByIds(petIds);
        var clientIds = petMap.values().stream().map(PetSnapshot::clientId).collect(Collectors.toSet());
        var clientMap = clients.findContactsByIds(clientIds);

        var admissionBySession = new HashMap<Long, Long>();
        for (var discharge : page.getContent()) {
            admissionBySession.computeIfAbsent(discharge.getGroomingSessionId(), id -> grooming.requireSession(id)
                    .admissionId());
        }

        return page.map(discharge -> {
            var pet = petMap.get(discharge.getPetId());
            long clientId = pet != null ? pet.clientId() : 0L;
            return DischargeSummaryResponse.from(
                    discharge,
                    admissionBySession.getOrDefault(discharge.getGroomingSessionId(), 0L),
                    pet != null ? pet.name() : "",
                    clientId,
                    clientName(clientMap, clientId));
        });
    }

    @Override
    public DischargeDetailResponse get(Long id) {
        return toDetail(requireDischarge(id), null);
    }

    @Override
    @Transactional
    public DischargeDetailResponse update(Long id, UpdateDischargeRequest request) {
        var expected = VersionParam.parse(request.version());
        var discharge = discharges
                .findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException(DischargeError.DISCHARGE_NOT_FOUND));
        discharge.verifyVersion(expected);

        var care = resolveCareRecommendation(request.careRecommendationId(), discharge.getCareRecommendation());
        var changed = discharge.updateDraft(
                request.deliveredAt(),
                request.receivedByName(),
                request.receivedByDocument(),
                request.sessionBehavior(),
                request.behaviorNotes(),
                request.sensitiveDrying(),
                request.sensitiveNailTrim(),
                request.sensitivePaws(),
                request.sensitiveFaceEars(),
                request.findingsDuringService(),
                request.brushingFrequency(),
                request.nextAppointmentSuggested(),
                request.vetSuggestion(),
                request.vetSuggestionReason(),
                request.otherObservations(),
                care,
                request.finalStyleNotes(),
                request.notes());
        if (changed) {
            discharges.flush();
            audit.record(
                    AuditAction.UPDATED,
                    ENTITY,
                    discharge.getId(),
                    Map.of("status", discharge.apiStatus().name()));
        }
        return toDetail(discharge, null);
    }

    @Override
    @Transactional
    public DischargeDetailResponse register(Long id, RegisterDischargeRequest request, UUID idempotencyKey) {
        return idempotency.execute(
                REGISTER_SCOPE, idempotencyKey, Map.of("id", id, "body", request), () -> doRegister(id, request));
    }

    private DischargeDetailResponse doRegister(Long id, RegisterDischargeRequest request) {
        var expected = VersionParam.parse(request.version());
        var discharge = discharges
                .findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException(DischargeError.DISCHARGE_NOT_FOUND));
        discharge.verifyVersion(expected);

        var session = grooming.requireSession(discharge.getGroomingSessionId());
        var admission = admissions.requireForDischarge(session.admissionId());
        var now = clock.instant();
        if (now.isBefore(admission.receivedAt())) {
            throw new BusinessRuleException(DischargeError.DISCHARGE_BEFORE_ADMISSION);
        }

        var deliveredStatus = requireStatus(DischargeStatus.DELIVERED);
        var ownerAccepted = Boolean.TRUE.equals(request.ownerAccepted());
        var changed = discharge.register(deliveredStatus, now, ownerAccepted, now);
        if (changed) {
            discharges.flush();
            scheduling.complete(discharge.getAppointmentId());
            audit.record(
                    AuditAction.STATUS_CHANGED,
                    ENTITY,
                    discharge.getId(),
                    Map.of(
                            "status",
                            DischargeStatus.DELIVERED.name(),
                            "ownerAccepted",
                            ownerAccepted,
                            "groomingSessionId",
                            discharge.getGroomingSessionId(),
                            "appointmentId",
                            discharge.getAppointmentId()));
        }
        return toDetail(discharge, session);
    }

    private Discharge requireDischarge(Long id) {
        return discharges
                .findByIdWithGraph(id)
                .orElseThrow(() -> new NotFoundException(DischargeError.DISCHARGE_NOT_FOUND));
    }

    private com.ramiaka.grooming.catalog.model.status.Status requireStatus(DischargeStatus apiStatus) {
        return statuses.findByNameIgnoreCase(apiStatus.dbName())
                .orElseThrow(() -> new BusinessRuleException(DischargeError.CATALOG_ENTRY_NOT_FOUND));
    }

    private @Nullable CareRecommendation resolveCareRecommendation(
            @Nullable Long requestedId, @Nullable CareRecommendation current) {
        if (requestedId == null) {
            return null;
        }
        if (current != null && Objects.equals(current.getId(), requestedId)) {
            return current;
        }
        var care = careRecommendations
                .findById(requestedId)
                .orElseThrow(() -> new BusinessRuleException(DischargeError.CATALOG_ENTRY_NOT_FOUND));
        if (!care.isActive()) {
            throw new BusinessRuleException(DischargeError.CATALOG_ENTRY_NOT_FOUND);
        }
        return care;
    }

    private DischargeDetailResponse toDetail(
            Discharge discharge, @Nullable GroomingSessionDischargeSnapshot sessionCache) {
        var session = sessionCache != null ? sessionCache : grooming.requireSession(discharge.getGroomingSessionId());
        var petMap = pets.findSnapshotsByIds(Set.of(discharge.getPetId()));
        var pet = petMap.get(discharge.getPetId());
        long clientId = pet != null ? pet.clientId() : 0L;
        var clientMap = clientId > 0 ? clients.findContactsByIds(Set.of(clientId)) : Map.<Long, ClientContact>of();
        return DischargeDetailResponse.from(
                discharge,
                session.admissionId(),
                pet != null ? pet.name() : "",
                pet != null ? pet.profilePhotoUrl() : null,
                clientId,
                clientName(clientMap, clientId));
    }

    private static String clientName(Map<Long, ClientContact> clients, long clientId) {
        var client = clients.get(clientId);
        return client != null ? client.fullName() : "";
    }
}

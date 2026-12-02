package com.ramiaka.grooming.scheduling.service.impl;

import com.ramiaka.grooming.audit.AuditAction;
import com.ramiaka.grooming.audit.AuditRecorder;
import com.ramiaka.grooming.catalog.CatalogApi;
import com.ramiaka.grooming.catalog.repository.cancellationreason.CancellationReasonRepository;
import com.ramiaka.grooming.catalog.repository.status.StatusRepository;
import com.ramiaka.grooming.client.ClientApi;
import com.ramiaka.grooming.client.ClientContact;
import com.ramiaka.grooming.pet.PetApi;
import com.ramiaka.grooming.pet.PetSnapshot;
import com.ramiaka.grooming.scheduling.AppointmentSnapshot;
import com.ramiaka.grooming.scheduling.WalkInAppointmentCommand;
import com.ramiaka.grooming.scheduling.controller.dto.AppointmentDetailResponse;
import com.ramiaka.grooming.scheduling.controller.dto.AppointmentSummaryResponse;
import com.ramiaka.grooming.scheduling.controller.dto.CancelAppointmentRequest;
import com.ramiaka.grooming.scheduling.controller.dto.CreateAppointmentRequest;
import com.ramiaka.grooming.scheduling.controller.dto.LinkedAdmissionSummary;
import com.ramiaka.grooming.scheduling.controller.dto.LinkedDischargeSummary;
import com.ramiaka.grooming.scheduling.controller.dto.LinkedGroomingSessionSummary;
import com.ramiaka.grooming.scheduling.controller.dto.NoShowAppointmentRequest;
import com.ramiaka.grooming.scheduling.controller.dto.UpdateAppointmentRequest;
import com.ramiaka.grooming.scheduling.controller.dto.VoidAppointmentRequest;
import com.ramiaka.grooming.scheduling.exception.enums.SchedulingError;
import com.ramiaka.grooming.scheduling.model.appointment.Appointment;
import com.ramiaka.grooming.scheduling.model.appointment.enums.AppointmentListStatus;
import com.ramiaka.grooming.scheduling.model.appointment.enums.AppointmentStatus;
import com.ramiaka.grooming.scheduling.repository.appointment.AppointmentAdmissionLink;
import com.ramiaka.grooming.scheduling.repository.appointment.AppointmentDischargeLink;
import com.ramiaka.grooming.scheduling.repository.appointment.AppointmentLinkRow;
import com.ramiaka.grooming.scheduling.repository.appointment.AppointmentRepository;
import com.ramiaka.grooming.scheduling.repository.appointment.AppointmentSessionLink;
import com.ramiaka.grooming.scheduling.repository.appointment.AppointmentSpecifications;
import com.ramiaka.grooming.scheduling.service.SchedulingService;
import com.ramiaka.grooming.shared.calendar.AppointmentCalendarDeleteCommand;
import com.ramiaka.grooming.shared.calendar.AppointmentCalendarSyncPort;
import com.ramiaka.grooming.shared.calendar.AppointmentCalendarUpsertCommand;
import com.ramiaka.grooming.shared.error.ConflictItem;
import com.ramiaka.grooming.shared.error.enums.CommonError;
import com.ramiaka.grooming.shared.error.exception.BusinessRuleException;
import com.ramiaka.grooming.shared.error.exception.ConflictException;
import com.ramiaka.grooming.shared.error.exception.InvalidRequestException;
import com.ramiaka.grooming.shared.error.exception.NotFoundException;
import com.ramiaka.grooming.shared.idempotency.IdempotencyService;
import com.ramiaka.grooming.shared.security.CurrentUser;
import com.ramiaka.grooming.shared.web.PageRequests;
import com.ramiaka.grooming.shared.web.SearchTerm;
import com.ramiaka.grooming.shared.web.VersionParam;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
@Transactional(readOnly = true)
public class SchedulingServiceImpl implements SchedulingService {

    private static final Logger log = LoggerFactory.getLogger(SchedulingServiceImpl.class);
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("America/Bogota");
    private static final String WALK_IN_NOTES = "Walk-in (sin cita previa)";
    private static final String STATUS_NOT_STARTED = "SIN INICIAR";
    private static final String STATUS_IN_PROGRESS = "EN PROGRESO";
    private static final String STATUS_COMPLETED = "FINALIZADO";
    private static final String STATUS_CANCELLED = "CANCELADO";
    private static final String STATUS_NO_SHOW = "NO ASISTIÓ";
    private static final String STATUS_VOIDED = "ELIMINADO";
    private static final String CREATE_SCOPE = "appointment:create";
    private static final String ENTITY = "Appointment";
    private static final String CALENDAR_CONNECT_NOTICE =
            "Conecta Google Calendar en tu cuenta para sincronizar las citas.";
    private static final Sort DEFAULT_SORT =
            Sort.by(Sort.Order.desc("scheduledDate"), Sort.Order.desc("startTime"), Sort.Order.asc("id"));
    private static final Set<String> TEXT_SORTS = Set.of();

    private final AppointmentRepository appointments;
    private final StatusRepository statuses;
    private final CancellationReasonRepository cancellationReasons;
    private final PetApi pets;
    private final ClientApi clients;
    private final CatalogApi catalog;
    private final IdempotencyService idempotency;
    private final AppointmentCalendarSyncPort calendarSync;
    private final CurrentUser currentUser;
    private final AuditRecorder audit;

    public SchedulingServiceImpl(
            AppointmentRepository appointments,
            StatusRepository statuses,
            CancellationReasonRepository cancellationReasons,
            PetApi pets,
            ClientApi clients,
            CatalogApi catalog,
            IdempotencyService idempotency,
            AppointmentCalendarSyncPort calendarSync,
            CurrentUser currentUser,
            AuditRecorder audit) {
        this.appointments = appointments;
        this.statuses = statuses;
        this.cancellationReasons = cancellationReasons;
        this.pets = pets;
        this.clients = clients;
        this.catalog = catalog;
        this.idempotency = idempotency;
        this.calendarSync = calendarSync;
        this.currentUser = currentUser;
        this.audit = audit;
    }

    @Override
    @Transactional
    public AppointmentSnapshot createWalkIn(WalkInAppointmentCommand command) {
        var status = requireStatus(STATUS_NOT_STARTED);
        var local = command.receivedAt().atZone(BUSINESS_ZONE);
        var appointment = appointments.save(Appointment.walkIn(
                command.clientId(),
                command.petId(),
                command.serviceCategoryId(),
                status,
                local.toLocalDate(),
                local.toLocalTime(),
                WALK_IN_NOTES));
        appointments.flush();
        return toSnapshot(appointment);
    }

    @Override
    public AppointmentSnapshot requireForAdmission(long appointmentId, long petId, long clientId) {
        var appointment = appointments
                .findByIdWithStatus(appointmentId)
                .orElseThrow(() -> new BusinessRuleException(SchedulingError.APPOINTMENT_NOT_FOUND));
        if (!appointment.getPetId().equals(petId) || !appointment.getClientId().equals(clientId)) {
            throw new BusinessRuleException(SchedulingError.APPOINTMENT_PET_MISMATCH);
        }
        return toSnapshot(appointment);
    }

    @Override
    public AppointmentSnapshot requireAdmittable(long appointmentId, long petId, long clientId) {
        var appointment = appointments
                .findByIdWithStatus(appointmentId)
                .orElseThrow(() -> new BusinessRuleException(SchedulingError.APPOINTMENT_NOT_FOUND));
        if (!appointment.getPetId().equals(petId) || !appointment.getClientId().equals(clientId)) {
            throw new BusinessRuleException(SchedulingError.APPOINTMENT_PET_MISMATCH);
        }
        if (appointment.apiStatus() != AppointmentStatus.NOT_STARTED) {
            throw new BusinessRuleException(SchedulingError.INVALID_STATUS_TRANSITION);
        }
        return toSnapshot(appointment);
    }

    @Override
    @Transactional
    public void markInProgress(long appointmentId) {
        var appointment = appointments
                .findById(appointmentId)
                .orElseThrow(() -> new BusinessRuleException(SchedulingError.APPOINTMENT_NOT_FOUND));
        appointment.markInProgress(requireStatus(STATUS_IN_PROGRESS));
        appointments.flush();
    }

    @Override
    @Transactional
    public void revertToNotStarted(long appointmentId) {
        var appointment = appointments
                .findById(appointmentId)
                .orElseThrow(() -> new BusinessRuleException(SchedulingError.APPOINTMENT_NOT_FOUND));
        if (appointment.revertToNotStarted(requireStatus(STATUS_NOT_STARTED))) {
            appointments.flush();
        }
    }

    @Override
    @Transactional
    public void complete(long appointmentId) {
        var appointment = appointments
                .findById(appointmentId)
                .orElseThrow(() -> new BusinessRuleException(SchedulingError.APPOINTMENT_NOT_FOUND));
        if (appointment.markCompleted(requireStatus(STATUS_COMPLETED))) {
            appointments.flush();
        }
    }

    @Override
    @Transactional
    public AppointmentDetailResponse create(CreateAppointmentRequest request, UUID idempotencyKey) {
        return idempotency.execute(CREATE_SCOPE, idempotencyKey, request, () -> doCreate(request));
    }

    @Override
    @Transactional
    public AppointmentDetailResponse update(long id, UpdateAppointmentRequest request) {
        var appointment =
                appointments.findByIdWithStatus(id).orElseThrow(() -> new NotFoundException(CommonError.NOT_FOUND));
        appointment.verifyVersion(VersionParam.parse(request.version()));
        validateTimeWindow(request.startTime(), request.endTime());
        catalog.requireActiveCategory(request.serviceCategoryId());
        assertNoOverlap(
                request.scheduledDate(),
                request.startTime(),
                resolveWindowEnd(request.startTime(), request.endTime(), request.estimatedDurationMin()),
                appointment.getId(),
                Boolean.TRUE.equals(request.allowOverlap()));
        appointment.reschedule(
                request.serviceCategoryId(),
                request.scheduledDate(),
                request.startTime(),
                request.endTime(),
                request.estimatedDurationMin(),
                blankToNull(request.notes()));
        appointments.flush();
        var detail = get(appointment.getId());
        scheduleUpsertSync(detail);
        return withConnectNoticeIfNeeded(detail);
    }

    @Override
    @Transactional
    public AppointmentDetailResponse cancel(long id, CancelAppointmentRequest request) {
        var appointment =
                appointments.findByIdWithStatus(id).orElseThrow(() -> new NotFoundException(CommonError.NOT_FOUND));
        appointment.verifyVersion(VersionParam.parse(request.version()));
        Long reasonId = null;
        if (request.cancellationReasonId() != null) {
            var reason = cancellationReasons
                    .findById(request.cancellationReasonId())
                    .orElseThrow(() -> new BusinessRuleException(SchedulingError.CATALOG_ENTRY_NOT_FOUND));
            if (!reason.isActive()) {
                throw new BusinessRuleException(SchedulingError.CATALOG_ENTRY_NOT_FOUND);
            }
            reasonId = reason.getId();
        }
        var eventId = appointment.getGoogleCalendarEventId();
        appointment.cancel(requireStatus(STATUS_CANCELLED), reasonId, blankToNull(request.cancellationNotes()));
        appointments.flush();
        scheduleDeleteSync(appointment.getId(), eventId);
        return get(appointment.getId());
    }

    @Override
    @Transactional
    public AppointmentDetailResponse markNoShow(long id, NoShowAppointmentRequest request) {
        var appointment =
                appointments.findByIdWithStatus(id).orElseThrow(() -> new NotFoundException(CommonError.NOT_FOUND));
        appointment.verifyVersion(VersionParam.parse(request.version()));
        var eventId = appointment.getGoogleCalendarEventId();
        appointment.markNoShow(requireStatus(STATUS_NO_SHOW), blankToNull(request.notes()));
        appointments.flush();
        scheduleDeleteSync(appointment.getId(), eventId);
        return get(appointment.getId());
    }

    @Override
    @Transactional
    public AppointmentDetailResponse voidAppointment(long id, VoidAppointmentRequest request) {
        var appointment =
                appointments.findByIdWithStatus(id).orElseThrow(() -> new NotFoundException(CommonError.NOT_FOUND));
        // Already VOIDED: idempotent 200; skip version conflict (ADR 0018).
        if (appointment.apiStatus() == AppointmentStatus.VOIDED) {
            return get(appointment.getId());
        }
        appointment.verifyVersion(VersionParam.parse(request.version()));
        var from = appointment.apiStatus();
        var eventId = appointment.getGoogleCalendarEventId();
        appointment.voidAppointment(requireStatus(STATUS_VOIDED));
        appointments.flush();
        scheduleDeleteSync(appointment.getId(), eventId);
        var metadata = new HashMap<String, Object>();
        metadata.put("from", from.name());
        metadata.put("to", AppointmentStatus.VOIDED.name());
        audit.record(AuditAction.VOIDED, ENTITY, appointment.getId(), metadata);
        return get(appointment.getId());
    }

    @Override
    public Page<AppointmentSummaryResponse> list(
            @Nullable LocalDate dateFrom,
            @Nullable LocalDate dateTo,
            AppointmentListStatus status,
            @Nullable String query,
            @Nullable Long serviceCategoryId,
            Pageable pageable) {
        var range = resolveDateRange(dateFrom, dateTo);
        var term = SearchTerm.parse(query);
        Collection<Long> petIdsFromName = null;
        Collection<Long> clientIdsFromName = null;
        if (term != null) {
            petIdsFromName = pets.findIdsMatchingName(term);
            clientIdsFromName = clients.findIdsMatching(term);
        }
        var stablePage = PageRequests.withStableSort(pageable, DEFAULT_SORT, TEXT_SORTS);
        var page = appointments.findAll(
                AppointmentSpecifications.of(
                        range.from(), range.to(), status, serviceCategoryId, petIdsFromName, clientIdsFromName),
                stablePage);

        var petIds = page.getContent().stream().map(Appointment::getPetId).collect(Collectors.toSet());
        var clientIds = page.getContent().stream().map(Appointment::getClientId).collect(Collectors.toSet());
        var categoryIds = page.getContent().stream()
                .map(Appointment::getServiceCategoryId)
                .collect(Collectors.toSet());
        var appointmentIds = page.getContent().stream().map(Appointment::getId).collect(Collectors.toSet());

        var petMap = pets.findSnapshotsByIds(petIds);
        var clientMap = clients.findContactsByIds(clientIds);
        var categoryNames = categoryNames(categoryIds);
        var links = linksByAppointmentId(appointmentIds);

        return page.map(appointment -> {
            var link = links.get(appointment.getId());
            var sessionStatusName = link == null ? null : link.getGroomingSessionStatusName();
            var dischargeStatusName = link == null ? null : link.getDischargeStatusName();
            return AppointmentSummaryResponse.from(
                    appointment,
                    petName(petMap, appointment.getPetId()),
                    clientName(clientMap, appointment.getClientId()),
                    categoryNames.get(appointment.getServiceCategoryId()),
                    link == null ? null : link.getAdmissionId(),
                    link == null ? null : link.getGroomingSessionId(),
                    sessionStatusName == null ? null : mapSessionStatus(sessionStatusName),
                    sessionStatusName,
                    link == null ? null : link.getDischargeId(),
                    dischargeStatusName == null ? null : mapDischargeStatus(dischargeStatusName),
                    dischargeStatusName);
        });
    }

    @Override
    public AppointmentDetailResponse get(long id) {
        var appointment =
                appointments.findByIdWithStatus(id).orElseThrow(() -> new NotFoundException(CommonError.NOT_FOUND));
        var petMap = pets.findSnapshotsByIds(Set.of(appointment.getPetId()));
        var clientMap = clients.findContactsByIds(Set.of(appointment.getClientId()));
        var categoryName = catalog.findCategoryById(appointment.getServiceCategoryId())
                .map(c -> c.name())
                .orElse(null);

        var admission =
                appointments.findAdmissionLink(id).map(this::toAdmissionSummary).orElse(null);
        var session =
                appointments.findSessionLink(id).map(this::toSessionSummary).orElse(null);
        var discharge =
                appointments.findDischargeLink(id).map(this::toDischargeSummary).orElse(null);

        return AppointmentDetailResponse.from(
                appointment,
                petName(petMap, appointment.getPetId()),
                clientName(clientMap, appointment.getClientId()),
                categoryName,
                admission,
                session,
                discharge);
    }

    private AppointmentDetailResponse doCreate(CreateAppointmentRequest request) {
        validateTimeWindow(request.startTime(), request.endTime());
        var pet = pets.requireActive(request.petId());
        if (!pet.clientId().equals(request.clientId())) {
            throw new BusinessRuleException(SchedulingError.APPOINTMENT_PET_MISMATCH);
        }
        catalog.requireActiveCategory(request.serviceCategoryId());
        assertNoOverlap(
                request.scheduledDate(),
                request.startTime(),
                resolveWindowEnd(request.startTime(), request.endTime(), request.estimatedDurationMin()),
                null,
                Boolean.TRUE.equals(request.allowOverlap()));
        var appointment = appointments.save(Appointment.schedule(
                request.clientId(),
                request.petId(),
                request.serviceCategoryId(),
                requireStatus(STATUS_NOT_STARTED),
                request.scheduledDate(),
                request.startTime(),
                request.endTime(),
                request.estimatedDurationMin(),
                blankToNull(request.notes())));
        appointments.flush();
        var detail = get(appointment.getId());
        scheduleUpsertSync(detail);
        return withConnectNoticeIfNeeded(detail);
    }

    private AppointmentDetailResponse withConnectNoticeIfNeeded(AppointmentDetailResponse detail) {
        var userId = currentUser.findId().orElse(null);
        if (userId == null || calendarSync.isConnected(userId)) {
            return detail;
        }
        return detail.withCalendarSyncNotice(CALENDAR_CONNECT_NOTICE);
    }

    private void scheduleUpsertSync(AppointmentDetailResponse detail) {
        var userId = currentUser.findId().orElse(null);
        if (userId == null || !calendarSync.isConnected(userId)) {
            return;
        }
        var end = detail.endTime() != null
                ? detail.endTime()
                : resolveWindowEnd(detail.startTime(), null, detail.estimatedDurationMin());
        var command = new AppointmentCalendarUpsertCommand(
                userId,
                detail.id(),
                detail.googleCalendarEventId(),
                detail.petName() + " · "
                        + (detail.serviceCategoryName() != null ? detail.serviceCategoryName() : "Cita"),
                detail.scheduledDate(),
                detail.startTime(),
                end,
                detail.notes());
        runAfterCommit(() -> {
            try {
                calendarSync.upsertAppointmentEvent(command);
            } catch (RuntimeException ex) {
                log.warn("Calendar upsert scheduling failed for appointmentId={}: {}", detail.id(), ex.getMessage());
            }
        });
    }

    private void scheduleDeleteSync(long appointmentId, @Nullable String eventId) {
        var userId = currentUser.findId().orElse(null);
        if (userId == null) {
            return;
        }
        // Always schedule after commit: port re-reads google_calendar_event_id from BD when
        // the captured id is null (create sync may still be attaching it, or a prior race).
        var command = new AppointmentCalendarDeleteCommand(userId, appointmentId, eventId);
        runAfterCommit(() -> {
            try {
                calendarSync.deleteAppointmentEvent(command);
            } catch (RuntimeException ex) {
                log.warn("Calendar delete scheduling failed for appointmentId={}: {}", appointmentId, ex.getMessage());
            }
        });
    }

    private static void runAfterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    // Leave the afterCommit callback before opening REQUIRES_NEW work so the
                    // completed TX's synchronizations are not still bound to this thread.
                    Thread.startVirtualThread(action);
                }
            });
        } else {
            Thread.startVirtualThread(action);
        }
    }

    private void assertNoOverlap(
            LocalDate date, LocalTime start, LocalTime end, @Nullable Long excludeId, boolean allowOverlap) {
        if (allowOverlap) {
            return;
        }
        var statusNames = Appointment.conflictingStatuses().stream()
                .map(s -> s.dbName().toLowerCase(Locale.ROOT))
                .toList();
        var conflicts = new ArrayList<ConflictItem>();
        for (var other : appointments.findByScheduledDateAndStatusNames(date, statusNames)) {
            if (excludeId != null && excludeId.equals(other.getId())) {
                continue;
            }
            if (Appointment.windowsOverlap(start, end, other.windowStart(), other.windowEnd())) {
                var petMap = pets.findSnapshotsByIds(Set.of(other.getPetId()));
                var label = petName(petMap, other.getPetId()) + " · "
                        + other.getStartTime().toString().substring(0, 5) + "–"
                        + other.windowEnd().toString().substring(0, 5);
                conflicts.add(new ConflictItem(other.getId(), label));
            }
        }
        if (!conflicts.isEmpty()) {
            throw new ConflictException(SchedulingError.APPOINTMENT_OVERLAP, conflicts);
        }
    }

    private static void validateTimeWindow(LocalTime start, @Nullable LocalTime end) {
        if (end != null && !end.isAfter(start)) {
            throw new InvalidRequestException(
                    "endTime", "INVALID_RANGE", "La hora de fin debe ser posterior a la de inicio.");
        }
    }

    private static LocalTime resolveWindowEnd(
            LocalTime start, @Nullable LocalTime end, @Nullable Short estimatedDurationMin) {
        if (end != null) {
            return end;
        }
        var minutes = estimatedDurationMin != null && estimatedDurationMin > 0 ? estimatedDurationMin.intValue() : 60;
        return start.plusMinutes(minutes);
    }

    private com.ramiaka.grooming.catalog.model.status.Status requireStatus(String name) {
        return statuses.findByNameIgnoreCase(name)
                .orElseThrow(() -> new BusinessRuleException(SchedulingError.CATALOG_ENTRY_NOT_FOUND));
    }

    private DateRange resolveDateRange(@Nullable LocalDate dateFrom, @Nullable LocalDate dateTo) {
        var today = LocalDate.now(BUSINESS_ZONE);
        var from = dateFrom != null ? dateFrom : (dateTo != null ? dateTo : today);
        var to = dateTo != null ? dateTo : (dateFrom != null ? dateFrom : today);
        if (from.isAfter(to)) {
            throw new InvalidRequestException(
                    "dateFrom", "INVALID_RANGE", "La fecha inicial no puede ser posterior a la final.");
        }
        return new DateRange(from, to);
    }

    private Map<Long, AppointmentLinkRow> linksByAppointmentId(Collection<Long> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        return appointments.findLinksByAppointmentIds(ids).stream()
                .collect(Collectors.toMap(AppointmentLinkRow::getAppointmentId, Function.identity()));
    }

    private Map<Long, String> categoryNames(Collection<Long> ids) {
        return catalog.findCategoriesByIds(ids).entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, e -> e.getValue().name(), (a, b) -> a));
    }

    private LinkedAdmissionSummary toAdmissionSummary(AppointmentAdmissionLink link) {
        return new LinkedAdmissionSummary(
                link.getId(), mapAdmissionStatus(link.getStatusName()), link.getStatusName(), link.getReceivedAt());
    }

    private LinkedGroomingSessionSummary toSessionSummary(AppointmentSessionLink link) {
        return new LinkedGroomingSessionSummary(
                link.getId(),
                mapSessionStatus(link.getStatusName()),
                link.getStatusName(),
                link.getStartedAt(),
                link.getFinishedAt(),
                link.getCompletedSteps(),
                link.getTotalSteps());
    }

    private LinkedDischargeSummary toDischargeSummary(AppointmentDischargeLink link) {
        return new LinkedDischargeSummary(
                link.getId(), mapDischargeStatus(link.getStatusName()), link.getStatusName(), link.getDeliveredAt());
    }

    private static String mapAdmissionStatus(String dbName) {
        return switch (dbName.strip().toUpperCase(Locale.ROOT)) {
            case "SIN INICIAR" -> "DRAFT";
            case "EN PROGRESO" -> "REGISTERED";
            case "FINALIZADO" -> "ACCEPTED";
            default -> dbName.strip().toUpperCase(Locale.ROOT).replace(' ', '_');
        };
    }

    private static String mapSessionStatus(String dbName) {
        return switch (dbName.strip().toUpperCase(Locale.ROOT)) {
            case "SIN INICIAR" -> "ADMITTED";
            case "EN PROGRESO" -> "IN_PROGRESS";
            case "FINALIZADO" -> "FINISHED";
            default -> dbName.strip().toUpperCase(Locale.ROOT).replace(' ', '_');
        };
    }

    private static String mapDischargeStatus(String dbName) {
        return switch (dbName.strip().toUpperCase(Locale.ROOT)) {
            case "SIN INICIAR" -> "DRAFT";
            case "FINALIZADO" -> "DELIVERED";
            default -> dbName.strip().toUpperCase(Locale.ROOT).replace(' ', '_');
        };
    }

    private static String petName(Map<Long, PetSnapshot> pets, Long petId) {
        var pet = pets.get(petId);
        return pet == null ? "#" + petId : pet.name();
    }

    private static String clientName(Map<Long, ClientContact> clients, Long clientId) {
        var client = clients.get(clientId);
        return client == null ? "#" + clientId : client.fullName();
    }

    private static AppointmentSnapshot toSnapshot(Appointment appointment) {
        return new AppointmentSnapshot(
                appointment.getId(),
                appointment.getClientId(),
                appointment.getPetId(),
                appointment.getServiceCategoryId(),
                appointment.requireStatus().getName());
    }

    private static @Nullable String blankToNull(@Nullable String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.strip();
    }

    private record DateRange(LocalDate from, LocalDate to) {}
}

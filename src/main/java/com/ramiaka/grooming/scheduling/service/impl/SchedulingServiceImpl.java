package com.ramiaka.grooming.scheduling.service.impl;

import com.ramiaka.grooming.catalog.CatalogApi;
import com.ramiaka.grooming.catalog.repository.status.StatusRepository;
import com.ramiaka.grooming.client.ClientApi;
import com.ramiaka.grooming.client.ClientContact;
import com.ramiaka.grooming.pet.PetApi;
import com.ramiaka.grooming.pet.PetSnapshot;
import com.ramiaka.grooming.scheduling.AppointmentSnapshot;
import com.ramiaka.grooming.scheduling.WalkInAppointmentCommand;
import com.ramiaka.grooming.scheduling.controller.dto.AppointmentDetailResponse;
import com.ramiaka.grooming.scheduling.controller.dto.AppointmentSummaryResponse;
import com.ramiaka.grooming.scheduling.controller.dto.LinkedAdmissionSummary;
import com.ramiaka.grooming.scheduling.controller.dto.LinkedDischargeSummary;
import com.ramiaka.grooming.scheduling.controller.dto.LinkedGroomingSessionSummary;
import com.ramiaka.grooming.scheduling.exception.enums.SchedulingError;
import com.ramiaka.grooming.scheduling.model.appointment.Appointment;
import com.ramiaka.grooming.scheduling.model.appointment.enums.AppointmentListStatus;
import com.ramiaka.grooming.scheduling.repository.appointment.AppointmentAdmissionLink;
import com.ramiaka.grooming.scheduling.repository.appointment.AppointmentDischargeLink;
import com.ramiaka.grooming.scheduling.repository.appointment.AppointmentLinkRow;
import com.ramiaka.grooming.scheduling.repository.appointment.AppointmentRepository;
import com.ramiaka.grooming.scheduling.repository.appointment.AppointmentSessionLink;
import com.ramiaka.grooming.scheduling.repository.appointment.AppointmentSpecifications;
import com.ramiaka.grooming.scheduling.service.SchedulingService;
import com.ramiaka.grooming.shared.error.enums.CommonError;
import com.ramiaka.grooming.shared.error.exception.BusinessRuleException;
import com.ramiaka.grooming.shared.error.exception.InvalidRequestException;
import com.ramiaka.grooming.shared.error.exception.NotFoundException;
import com.ramiaka.grooming.shared.web.PageRequests;
import com.ramiaka.grooming.shared.web.SearchTerm;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Collection;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class SchedulingServiceImpl implements SchedulingService {

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("America/Bogota");
    private static final String WALK_IN_NOTES = "Walk-in (sin cita previa)";
    private static final String STATUS_NOT_STARTED = "SIN INICIAR";
    private static final String STATUS_IN_PROGRESS = "EN PROGRESO";
    private static final String STATUS_COMPLETED = "FINALIZADO";
    private static final Sort DEFAULT_SORT =
            Sort.by(Sort.Order.desc("scheduledDate"), Sort.Order.desc("startTime"), Sort.Order.asc("id"));
    private static final Set<String> TEXT_SORTS = Set.of();

    private final AppointmentRepository appointments;
    private final StatusRepository statuses;
    private final PetApi pets;
    private final ClientApi clients;
    private final CatalogApi catalog;

    public SchedulingServiceImpl(
            AppointmentRepository appointments,
            StatusRepository statuses,
            PetApi pets,
            ClientApi clients,
            CatalogApi catalog) {
        this.appointments = appointments;
        this.statuses = statuses;
        this.pets = pets;
        this.clients = clients;
        this.catalog = catalog;
    }

    @Override
    @Transactional
    public AppointmentSnapshot createWalkIn(WalkInAppointmentCommand command) {
        var status = statuses.findByNameIgnoreCase(STATUS_NOT_STARTED)
                .orElseThrow(() -> new BusinessRuleException(SchedulingError.CATALOG_ENTRY_NOT_FOUND));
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
                .findById(appointmentId)
                .orElseThrow(() -> new BusinessRuleException(SchedulingError.APPOINTMENT_NOT_FOUND));
        if (!appointment.getPetId().equals(petId) || !appointment.getClientId().equals(clientId)) {
            throw new BusinessRuleException(SchedulingError.APPOINTMENT_PET_MISMATCH);
        }
        return toSnapshot(appointment);
    }

    @Override
    @Transactional
    public void markInProgress(long appointmentId) {
        var appointment = appointments
                .findById(appointmentId)
                .orElseThrow(() -> new BusinessRuleException(SchedulingError.APPOINTMENT_NOT_FOUND));
        var status = statuses.findByNameIgnoreCase(STATUS_IN_PROGRESS)
                .orElseThrow(() -> new BusinessRuleException(SchedulingError.CATALOG_ENTRY_NOT_FOUND));
        appointment.markInProgress(status);
        appointments.flush();
    }

    @Override
    @Transactional
    public void complete(long appointmentId) {
        var appointment = appointments
                .findById(appointmentId)
                .orElseThrow(() -> new BusinessRuleException(SchedulingError.APPOINTMENT_NOT_FOUND));
        var status = statuses.findByNameIgnoreCase(STATUS_COMPLETED)
                .orElseThrow(() -> new BusinessRuleException(SchedulingError.CATALOG_ENTRY_NOT_FOUND));
        if (appointment.markCompleted(status)) {
            appointments.flush();
        }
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
        return ids.stream()
                .map(id -> catalog.findCategoryById(id).orElse(null))
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(c -> c.id(), c -> c.name(), (a, b) -> a));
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

    private record DateRange(LocalDate from, LocalDate to) {}
}

package com.ramiaka.grooming.scheduling.repository.appointment;

import com.ramiaka.grooming.scheduling.model.appointment.Appointment;
import com.ramiaka.grooming.scheduling.model.appointment.enums.AppointmentListStatus;
import com.ramiaka.grooming.scheduling.model.appointment.enums.AppointmentStatus;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Locale;
import org.jspecify.annotations.Nullable;
import org.springframework.data.jpa.domain.Specification;

public final class AppointmentSpecifications {

    private AppointmentSpecifications() {}

    public static Specification<Appointment> of(
            LocalDate dateFrom,
            LocalDate dateTo,
            AppointmentListStatus statusFilter,
            @Nullable Long serviceCategoryId,
            @Nullable Collection<Long> petIdsFromName,
            @Nullable Collection<Long> clientIdsFromName) {
        return (root, query, cb) -> {
            var predicates = new ArrayList<jakarta.persistence.criteria.Predicate>();
            predicates.add(cb.greaterThanOrEqualTo(root.get("scheduledDate"), dateFrom));
            predicates.add(cb.lessThanOrEqualTo(root.get("scheduledDate"), dateTo));
            var statusName = cb.lower(root.get("status").get("name"));
            switch (statusFilter) {
                case ACTIVE ->
                    predicates.add(cb.or(
                            cb.equal(
                                    statusName,
                                    AppointmentStatus.NOT_STARTED.dbName().toLowerCase(Locale.ROOT)),
                            cb.equal(
                                    statusName,
                                    AppointmentStatus.IN_PROGRESS.dbName().toLowerCase(Locale.ROOT))));
                case ALL ->
                    predicates.add(cb.notEqual(
                            statusName, AppointmentStatus.VOIDED.dbName().toLowerCase(Locale.ROOT)));
                default -> {
                    var apiStatus = AppointmentStatus.valueOf(statusFilter.name());
                    predicates.add(cb.equal(statusName, apiStatus.dbName().toLowerCase(Locale.ROOT)));
                }
            }
            if (serviceCategoryId != null) {
                predicates.add(cb.equal(root.get("serviceCategoryId"), serviceCategoryId));
            }
            if (petIdsFromName != null || clientIdsFromName != null) {
                var orParts = new ArrayList<jakarta.persistence.criteria.Predicate>();
                if (petIdsFromName != null && !petIdsFromName.isEmpty()) {
                    orParts.add(root.get("petId").in(petIdsFromName));
                }
                if (clientIdsFromName != null && !clientIdsFromName.isEmpty()) {
                    orParts.add(root.get("clientId").in(clientIdsFromName));
                }
                if (orParts.isEmpty()) {
                    predicates.add(cb.disjunction());
                } else {
                    predicates.add(cb.or(orParts.toArray(jakarta.persistence.criteria.Predicate[]::new)));
                }
            }
            return cb.and(predicates.toArray(jakarta.persistence.criteria.Predicate[]::new));
        };
    }
}

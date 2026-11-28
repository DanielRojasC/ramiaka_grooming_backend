package com.ramiaka.grooming.scheduling.repository.appointment;

import com.ramiaka.grooming.scheduling.model.appointment.Appointment;
import com.ramiaka.grooming.scheduling.model.appointment.enums.AppointmentListStatus;
import com.ramiaka.grooming.scheduling.model.appointment.enums.AppointmentStatus;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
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
            if (statusFilter != AppointmentListStatus.ALL) {
                var apiStatus = AppointmentStatus.valueOf(statusFilter.name());
                predicates.add(cb.equal(
                        cb.lower(root.get("status").get("name")),
                        apiStatus.dbName().toLowerCase()));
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

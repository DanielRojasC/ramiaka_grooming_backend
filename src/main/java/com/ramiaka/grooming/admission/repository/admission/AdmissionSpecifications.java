package com.ramiaka.grooming.admission.repository.admission;

import com.ramiaka.grooming.admission.model.admission.Admission;
import com.ramiaka.grooming.admission.model.admission.enums.AdmissionListStatus;
import com.ramiaka.grooming.admission.model.admission.enums.AdmissionStatus;
import java.util.ArrayList;
import java.util.Collection;
import org.jspecify.annotations.Nullable;
import org.springframework.data.jpa.domain.Specification;

public final class AdmissionSpecifications {

    private AdmissionSpecifications() {}

    public static Specification<Admission> of(
            AdmissionListStatus statusFilter,
            @Nullable Long petId,
            @Nullable Collection<Long> petIdsFromName,
            @Nullable Collection<Long> clientIdsFromName) {
        return (root, query, cb) -> {
            var predicates = new ArrayList<jakarta.persistence.criteria.Predicate>();
            if (statusFilter == AdmissionListStatus.PENDING) {
                var statusName = cb.lower(root.get("status").get("name"));
                predicates.add(statusName.in(
                        AdmissionStatus.DRAFT.dbName().toLowerCase(),
                        AdmissionStatus.REGISTERED.dbName().toLowerCase()));
            } else if (statusFilter != AdmissionListStatus.ALL) {
                var apiStatus = AdmissionStatus.valueOf(statusFilter.name());
                predicates.add(cb.equal(
                        cb.lower(root.get("status").get("name")),
                        apiStatus.dbName().toLowerCase()));
            } else {
                // ALL excludes VOIDED/CANCELADO (ADR 0012); no VOIDED list filter in MVP.
                predicates.add(cb.notEqual(
                        cb.lower(root.get("status").get("name")),
                        AdmissionStatus.VOIDED.dbName().toLowerCase()));
            }
            if (petId != null) {
                predicates.add(cb.equal(root.get("petId"), petId));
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

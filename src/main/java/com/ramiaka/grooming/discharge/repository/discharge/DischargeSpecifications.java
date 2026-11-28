package com.ramiaka.grooming.discharge.repository.discharge;

import com.ramiaka.grooming.discharge.model.discharge.Discharge;
import com.ramiaka.grooming.discharge.model.discharge.enums.DischargeListStatus;
import com.ramiaka.grooming.discharge.model.discharge.enums.DischargeStatus;
import jakarta.persistence.criteria.JoinType;
import org.jspecify.annotations.Nullable;
import org.springframework.data.jpa.domain.Specification;

public final class DischargeSpecifications {

    private DischargeSpecifications() {}

    public static Specification<Discharge> of(
            DischargeListStatus status, @Nullable Long groomingSessionId, @Nullable Long petId) {
        return (root, query, cb) -> {
            root.fetch("status", JoinType.LEFT);
            if (query != null) {
                query.distinct(true);
            }
            var predicates = cb.conjunction();
            if (status == DischargeListStatus.DRAFT) {
                predicates = cb.and(
                        predicates, cb.equal(cb.upper(root.get("status").get("name")), DischargeStatus.DRAFT.dbName()));
            } else if (status == DischargeListStatus.DELIVERED) {
                predicates = cb.and(
                        predicates,
                        cb.equal(cb.upper(root.get("status").get("name")), DischargeStatus.DELIVERED.dbName()));
            }
            if (groomingSessionId != null) {
                predicates = cb.and(predicates, cb.equal(root.get("groomingSessionId"), groomingSessionId));
            }
            if (petId != null) {
                predicates = cb.and(predicates, cb.equal(root.get("petId"), petId));
            }
            return predicates;
        };
    }
}

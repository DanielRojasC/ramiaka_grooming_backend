package com.ramiaka.grooming.pet.repository.pet;

import com.ramiaka.grooming.pet.model.pet.Pet;
import com.ramiaka.grooming.shared.persistence.LikePatterns;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.Collection;
import org.jspecify.annotations.Nullable;
import org.springframework.data.jpa.domain.Specification;

/**
 * Composable filters for the pet listing. Generic so they apply to {@link Pet} and to its read-only listing view, which
 * share the attribute names {@code name}, {@code species}, {@code breed}, {@code active} and {@code clientId}.
 */
public final class PetSpecifications {

    private PetSpecifications() {}

    /**
     * @param term trimmed search text, or {@code null} for no text filter
     * @param ownerIds clients whose own data matches {@code term}; ignored when empty or when {@code term} is null
     */
    public static <T> Specification<T> of(
            @Nullable String term, Collection<Long> ownerIds, @Nullable Boolean active, @Nullable Long clientId) {
        Specification<T> spec = (root, query, cb) -> cb.conjunction();
        if (term != null) {
            spec = spec.and(matching(term, ownerIds));
        }
        if (active != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("active"), active));
        }
        if (clientId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("clientId"), clientId));
        }
        return spec;
    }

    /** Case-insensitive "contains" over pet name only (for admission listing search). */
    public static Specification<Pet> nameContains(String term) {
        return (root, query, cb) -> contains(cb, root.get("name"), LikePatterns.contains(term));
    }

    /** Case-insensitive "contains" over pet name, species name and breed name, or owner among {@code ownerIds}. */
    static <T> Specification<T> matching(String term, Collection<Long> ownerIds) {
        return (root, query, cb) -> {
            var like = LikePatterns.contains(term);
            var species = root.join("species", JoinType.LEFT);
            var breed = root.join("breed", JoinType.LEFT);
            var predicates = new ArrayList<Predicate>();
            predicates.add(contains(cb, root.<String>get("name"), like));
            predicates.add(contains(cb, species.<String>get("name"), like));
            predicates.add(contains(cb, breed.<String>get("name"), like));
            if (!ownerIds.isEmpty()) {
                predicates.add(root.get("clientId").in(ownerIds));
            }
            return cb.or(predicates.toArray(Predicate[]::new));
        };
    }

    private static Predicate contains(CriteriaBuilder cb, Expression<String> column, String pattern) {
        return cb.like(cb.lower(column), pattern, LikePatterns.ESCAPE);
    }
}

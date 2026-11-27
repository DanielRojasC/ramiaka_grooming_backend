package com.ramiaka.grooming.client.repository.client;

import com.ramiaka.grooming.client.model.client.Client;
import com.ramiaka.grooming.shared.persistence.LikePatterns;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import org.jspecify.annotations.Nullable;
import org.springframework.data.jpa.domain.Specification;

/** Composable filters for the client listing. The matching rules live here and nowhere else. */
public final class ClientSpecifications {

    private ClientSpecifications() {}

    /** Optional {@code term} and optional {@code active} flag, combined with AND. */
    public static Specification<Client> of(@Nullable String term, @Nullable Boolean active) {
        Specification<Client> spec = (root, query, cb) -> cb.conjunction();
        if (term != null) {
            spec = spec.and(matching(term));
        }
        if (active != null) {
            spec = spec.and(withActive(active));
        }
        return spec;
    }

    public static Specification<Client> withActive(boolean active) {
        return (root, query, cb) -> cb.equal(root.get("active"), active);
    }

    /**
     * Case-insensitive "contains" over first name, last name, full name, primary and secondary phone (ignoring
     * spaces, hyphens and parentheses) and email.
     */
    public static Specification<Client> matching(String term) {
        return (root, query, cb) -> {
            var like = LikePatterns.contains(term);
            var predicates = new ArrayList<Predicate>();
            var firstName = root.<String>get("firstName");
            var lastName = root.<String>get("lastName");
            var fullName = cb.concat(cb.concat(firstName, " "), lastName);
            predicates.add(contains(cb, firstName, like));
            predicates.add(contains(cb, lastName, like));
            predicates.add(contains(cb, fullName, like));
            predicates.add(contains(cb, root.<String>get("email"), like));
            if (!LikePatterns.stripPhoneFormatting(term).isEmpty()) {
                var phoneLike = LikePatterns.phone(term);
                predicates.add(contains(cb, withoutPhoneFormatting(cb, root.get("primaryPhone")), phoneLike));
                predicates.add(contains(cb, withoutPhoneFormatting(cb, root.get("secondaryPhone")), phoneLike));
            }
            return cb.or(predicates.toArray(Predicate[]::new));
        };
    }

    private static Predicate contains(CriteriaBuilder cb, Expression<String> column, String pattern) {
        return cb.like(cb.lower(column), pattern, LikePatterns.ESCAPE);
    }

    private static Expression<String> withoutPhoneFormatting(CriteriaBuilder cb, Expression<String> column) {
        Expression<String> result = column;
        for (var formatting : new String[] {" ", "-", "(", ")"}) {
            result = cb.function("replace", String.class, result, cb.literal(formatting), cb.literal(""));
        }
        return result;
    }
}

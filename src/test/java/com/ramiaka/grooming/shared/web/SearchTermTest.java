package com.ramiaka.grooming.shared.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ramiaka.grooming.shared.error.FieldErrorResponse;
import com.ramiaka.grooming.shared.error.exception.InvalidRequestException;
import org.junit.jupiter.api.Test;

class SearchTermTest {

    @Test
    void absentEmptyOrBlankMeansNoFilter() {
        assertThat(SearchTerm.parse(null)).isNull();
        assertThat(SearchTerm.parse("")).isNull();
        assertThat(SearchTerm.parse("   ")).isNull();
    }

    @Test
    void trimsTheTerm() {
        assertThat(SearchTerm.parse("  ana ")).isEqualTo("ana");
    }

    @Test
    void acceptsBoundaryLengths() {
        assertThat(SearchTerm.parse("ab")).isEqualTo("ab");
        assertThat(SearchTerm.parse("x".repeat(100))).hasSize(100);
    }

    @Test
    void rejectsSingleCharacterAfterTrimming() {
        assertThatThrownBy(() -> SearchTerm.parse(" a "))
                .isInstanceOfSatisfying(InvalidRequestException.class, e -> assertThat(e.errors())
                        .extracting(FieldErrorResponse::field, FieldErrorResponse::code)
                        .containsExactly(org.assertj.core.groups.Tuple.tuple("q", "INVALID_LENGTH")));
    }

    @Test
    void rejectsTermLongerThan100() {
        assertThatThrownBy(() -> SearchTerm.parse("x".repeat(101))).isInstanceOf(InvalidRequestException.class);
    }
}

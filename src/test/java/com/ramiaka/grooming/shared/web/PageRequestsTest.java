package com.ramiaka.grooming.shared.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

class PageRequestsTest {

    private static final Set<String> SORTABLE = Set.of("lastName", "createdAt");
    private static final Sort DEFAULT_SORT = Sort.by("lastName");

    @Test
    void sanitizeDropsPropertiesOutsideWhitelistAndCapsSize() {
        var requested = PageRequest.of(2, 1000, Sort.by("documentNumber"));

        var safe = PageRequests.sanitize(requested, SORTABLE);

        assertThat(safe.getSort().isSorted()).isFalse();
        assertThat(safe.getPageSize()).isEqualTo(100);
        assertThat(safe.getPageNumber()).isEqualTo(2);
    }

    @Test
    void stableSortAppliesDefaultAndIdTieBreaker() {
        var stable = PageRequests.withStableSort(PageRequest.of(0, 20), DEFAULT_SORT, Set.of("lastName"));

        assertThat(stable.getSort().toList())
                .extracting(Sort.Order::getProperty, Sort.Order::isAscending, Sort.Order::isIgnoreCase)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple("lastName", true, true),
                        org.assertj.core.groups.Tuple.tuple("id", true, false));
    }

    @Test
    void stableSortKeepsRequestedDirectionAndOnlyIgnoresCaseOnText() {
        var requested = PageRequest.of(0, 20, Sort.by(Sort.Order.desc("createdAt")));

        var stable = PageRequests.withStableSort(requested, DEFAULT_SORT, Set.of("lastName"));

        assertThat(stable.getSort().toList())
                .extracting(Sort.Order::getProperty, Sort.Order::isAscending, Sort.Order::isIgnoreCase)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple("createdAt", false, false),
                        org.assertj.core.groups.Tuple.tuple("id", true, false));
    }
}

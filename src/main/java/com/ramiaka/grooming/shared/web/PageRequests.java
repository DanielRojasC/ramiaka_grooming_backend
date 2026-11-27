package com.ramiaka.grooming.shared.web;

import java.util.ArrayList;
import java.util.Set;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

public final class PageRequests {

    private static final int MAX_PAGE_SIZE = 100;
    private static final String TIE_BREAKER = "id";

    private PageRequests() {}

    public static Pageable sanitize(Pageable pageable, Set<String> sortable) {
        var safeSort = Sort.by(pageable.getSort().stream()
                .filter(order -> sortable.contains(order.getProperty()))
                .toList());
        return PageRequest.of(pageable.getPageNumber(), Math.min(pageable.getPageSize(), MAX_PAGE_SIZE), safeSort);
    }

    /**
     * Completes a {@link #sanitize sanitized} page request for a stable listing: applies {@code defaultSort} when
     * nothing is left, makes {@code textProperties} sort case-insensitively and always ends with {@code id asc}.
     */
    public static Pageable withStableSort(Pageable pageable, Sort defaultSort, Set<String> textProperties) {
        var base = pageable.getSort().isSorted() ? pageable.getSort() : defaultSort;
        var orders = new ArrayList<Sort.Order>();
        for (var order : base) {
            orders.add(textProperties.contains(order.getProperty()) ? order.ignoreCase() : order);
        }
        if (orders.stream().noneMatch(order -> order.getProperty().equals(TIE_BREAKER))) {
            orders.add(Sort.Order.asc(TIE_BREAKER));
        }
        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), Sort.by(orders));
    }
}

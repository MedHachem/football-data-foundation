package com.afrifootball.datafoundation.web;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

/**
 * Stable JSON pagination envelope for the API, independent of Spring Data's internal
 * {@link Page} representation (which Jackson can serialize but isn't meant to be
 * serialized directly - its shape isn't considered part of any public contract and has
 * changed across Spring Data versions).
 */
public record PageResponse<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) {
    /**
     * Hard cap applied by every paginated endpoint in this API, regardless of what a
     * client requests - see {@link #capPageSize}. Not relied on via
     * {@code spring.data.web.pageable.max-page-size} alone: that property did not reliably
     * clamp page size in this application (confirmed by {@code ApiSecurityAndProductionReadinessIT}
     * before this constant existed - a request for size=99999 came back as Spring Data's
     * own built-in default of 2000, not a configured value), so the cap is enforced
     * explicitly at the controller boundary instead.
     */
    public static final int MAX_PAGE_SIZE = 100;

    public static <T> PageResponse<T> from(Page<T> page) {
        return new PageResponse<>(page.getContent(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages(), page.isFirst(), page.isLast());
    }

    public static Pageable capPageSize(Pageable pageable) {
        if (pageable.getPageSize() <= MAX_PAGE_SIZE) {
            return pageable;
        }
        return PageRequest.of(pageable.getPageNumber(), MAX_PAGE_SIZE, pageable.getSort());
    }
}

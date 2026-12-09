package com.streamhub.common.dto;

import org.springframework.data.domain.Page;

import java.util.List;

/**
 * A small, stable JSON shape for one page of results.
 * (Returning Spring's Page directly works, but its JSON is large and Spring warns it may change.)
 */
public record PageResponse<T>(
        List<T> content,
        int page,            // 0-based page number
        int size,            // page size that was asked for
        long totalElements,  // rows across all pages
        int totalPages,
        boolean first,
        boolean last
) {
    public static <T> PageResponse<T> from(Page<T> page) {
        return new PageResponse<>(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isFirst(),
                page.isLast());
    }
}

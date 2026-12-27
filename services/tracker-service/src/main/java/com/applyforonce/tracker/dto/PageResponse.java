package com.applyforonce.tracker.dto;

import java.util.List;

import org.springframework.data.domain.Page;

public record PageResponse<T>(List<T> items, int page, int totalPages, long totalItems) {

    public static <T> PageResponse<T> from(Page<T> page) {
        return new PageResponse<>(
            page.getContent(), page.getNumber(), page.getTotalPages(), page.getTotalElements());
    }
}

package com.quanta.donglinyin.common;

import com.quanta.donglinyin.common.error.BusinessException;
import org.springframework.data.domain.PageRequest;

public record Pagination(int page, int size) {
    public static Pagination of(String pageValue, String sizeValue) {
        int page = parse(pageValue, 1, "page");
        int size = parse(sizeValue, 10, "size");
        if (page < 1) page = 1;
        if (size < 1) size = 10;
        if (size > 50) size = 50;
        return new Pagination(page, size);
    }

    private static int parse(String value, int defaultValue, String field) {
        if (value == null || value.isBlank()) return defaultValue;
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException ex) {
            throw BusinessException.badRequest("VALIDATION_FAILED", field + " 必须是整数");
        }
    }

    public PageRequest toPageRequest() {
        return PageRequest.of(page - 1, size);
    }
}

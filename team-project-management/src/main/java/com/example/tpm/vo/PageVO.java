package com.example.tpm.vo;

import java.util.List;

public record PageVO<T>(
        List<T> records,
        long total,
        long page,
        long size,
        long pages
) {

    public static <T> PageVO<T> of(List<T> records, long total, long page, long size) {
        long pages = size <= 0 ? 0 : (total + size - 1) / size;
        return new PageVO<>(records, total, page, size, pages);
    }
}

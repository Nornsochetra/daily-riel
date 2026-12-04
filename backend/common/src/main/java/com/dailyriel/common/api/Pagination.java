package com.dailyriel.common.api;

import java.util.List;
import java.util.function.Function;
import org.springframework.data.domain.Page;

public record Pagination<T>(List<T> content, int page, int size, long totalElements, int totalPages) {
    public static <T> Pagination<T> of(Page<T> page) {
        return new Pagination<>(page.getContent(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages());
    }

    public static <S, T> Pagination<T> of(Page<S> page, Function<S,T> mapper) {
        return of(page.map(mapper));
    }
}

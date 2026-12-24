package org.dogworld.shared;

import java.util.List;
import java.util.function.Function;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

/** One page of a list, the same shape for every list endpoint. */
public record PageOf<T>(List<T> items, int page, int size, long total) {

    /** Most rows one page may ask for. */
    public static final int MAX_SIZE = 100;

    public static <E, T> PageOf<T> of(Page<E> page, Function<E, T> map) {
        return new PageOf<>(page.getContent().stream().map(map).toList(), page.getNumber(), page.getSize(),
                page.getTotalElements());
    }

    /** A safe page request: negative pages become 0, sizes are kept between 1 and {@link #MAX_SIZE}. */
    public static PageRequest request(int page, int size, Sort sort) {
        return PageRequest.of(Math.max(0, page), Math.clamp(size, 1, MAX_SIZE), sort);
    }
}

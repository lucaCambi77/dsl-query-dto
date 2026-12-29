package org.example.query.service;

import java.util.function.Function;

/**
 * The interval a date filter value stands for, from start (inclusive) to end (exclusive): a whole
 * day for "yyyy-MM-dd", a whole second for "yyyy-MM-dd HH:mm:ss".
 */
record DateRange<T>(T start, T end) {

    <R> DateRange<R> map(Function<T, R> mapper) {
        return new DateRange<>(mapper.apply(start), mapper.apply(end));
    }
}

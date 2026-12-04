package com.arismggr.pomodorofocus.util;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

/** Converts between epoch milliseconds and local calendar days. */
public final class Days {
    private Days() {
    }

    public static long startOfDay(LocalDate day) {
        return day.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }

    public static LocalDate dateOf(long epochMs) {
        return Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()).toLocalDate();
    }

    /** The part of [startMs, endMs) that falls on the given day, in milliseconds. */
    public static long overlapWithDay(long startMs, long endMs, LocalDate day) {
        long from = Math.max(startMs, startOfDay(day));
        long to = Math.min(endMs, startOfDay(day.plusDays(1)));
        return Math.max(0, to - from);
    }
}

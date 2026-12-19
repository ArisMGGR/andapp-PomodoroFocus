package com.arismggr.pomodorofocus.util;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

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

    /**
     * Splits [startMs, endMs) at each midnight into {start, end} parts. Parts shorter than minMs are
     * left out, e.g. the few seconds of a timer stopped just after midnight, unless every part is
     * that short: then all are kept, so the session is not lost.
     */
    public static List<long[]> splitAtMidnight(long startMs, long endMs, long minMs) {
        List<long[]> all = new ArrayList<>();
        List<long[]> longEnough = new ArrayList<>();
        long from = startMs;
        while (from < endMs) {
            long to = Math.min(endMs, startOfDay(dateOf(from).plusDays(1)));
            long[] part = {from, to};
            all.add(part);
            if (to - from >= minMs) {
                longEnough.add(part);
            }
            from = to;
        }
        return longEnough.isEmpty() ? all : longEnough;
    }
}

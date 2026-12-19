package com.arismggr.pomodorofocus.util;

import static org.junit.Assert.assertEquals;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import org.junit.Test;

public class DaysTest {

    private static long at(LocalDate day, int hour, int minute) {
        return LocalDateTime.of(day, java.time.LocalTime.of(hour, minute))
                .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }

    @Test
    public void startOfDayRoundTripsThroughDateOf() {
        LocalDate day = LocalDate.of(2026, 3, 29);
        assertEquals(day, Days.dateOf(Days.startOfDay(day)));
        assertEquals(day.minusDays(1), Days.dateOf(Days.startOfDay(day) - 1));
    }

    @Test
    public void overlapCountsOnlyThePartOnTheDay() {
        LocalDate day = LocalDate.of(2026, 12, 4);
        long start = at(day.minusDays(1), 23, 30);
        long end = at(day, 0, 45);
        assertEquals(45 * 60_000L, Days.overlapWithDay(start, end, day));
        assertEquals(30 * 60_000L, Days.overlapWithDay(start, end, day.minusDays(1)));
        assertEquals(0, Days.overlapWithDay(start, end, day.plusDays(1)));
    }

    private static void assertParts(List<long[]> parts, long... startsAndEnds) {
        assertEquals(startsAndEnds.length / 2, parts.size());
        for (int i = 0; i < parts.size(); i++) {
            assertEquals(startsAndEnds[2 * i], parts.get(i)[0]);
            assertEquals(startsAndEnds[2 * i + 1], parts.get(i)[1]);
        }
    }

    @Test
    public void splitsAtEachMidnight() {
        LocalDate day = LocalDate.of(2026, 12, 4);
        long start = at(day, 22, 0);
        long end = at(day.plusDays(2), 1, 0);
        long first = at(day.plusDays(1), 0, 0);
        long second = at(day.plusDays(2), 0, 0);
        assertParts(Days.splitAtMidnight(start, end, 60_000), start, first, first, second, second, end);
        assertParts(Days.splitAtMidnight(start, first, 60_000), start, first);
    }

    @Test
    public void splitLeavesOutPartsUnderTheMinimum() {
        LocalDate day = LocalDate.of(2026, 12, 4);
        long midnight = at(day, 0, 0);
        long evening = at(day.minusDays(1), 22, 0);
        assertParts(Days.splitAtMidnight(evening, midnight + 59_999, 60_000), evening, midnight);
        assertParts(Days.splitAtMidnight(evening, midnight + 60_000, 60_000),
                evening, midnight, midnight, midnight + 60_000);
        assertParts(Days.splitAtMidnight(midnight - 30_000, at(day, 1, 0), 60_000), midnight, at(day, 1, 0));
    }

    @Test
    public void splitKeepsShortPartsWhenThereIsNothingElse() {
        long midnight = at(LocalDate.of(2026, 12, 4), 0, 0);
        assertParts(Days.splitAtMidnight(midnight - 40_000, midnight + 40_000, 60_000),
                midnight - 40_000, midnight, midnight, midnight + 40_000);
    }

    @Test
    public void overlapIsNeverNegative() {
        LocalDate day = LocalDate.of(2026, 12, 4);
        assertEquals(0, Days.overlapWithDay(at(day, 10, 0), at(day, 9, 0), day));
    }
}

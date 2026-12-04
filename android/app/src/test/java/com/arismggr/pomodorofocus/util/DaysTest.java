package com.arismggr.pomodorofocus.util;

import static org.junit.Assert.assertEquals;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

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

    @Test
    public void overlapIsNeverNegative() {
        LocalDate day = LocalDate.of(2026, 12, 4);
        assertEquals(0, Days.overlapWithDay(at(day, 10, 0), at(day, 9, 0), day));
    }
}

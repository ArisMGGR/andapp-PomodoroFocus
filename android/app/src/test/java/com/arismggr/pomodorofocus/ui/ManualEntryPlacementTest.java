package com.arismggr.pomodorofocus.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;

import org.junit.Test;

/** A manual entry without a start time must never end in the future (F-001). */
public class ManualEntryPlacementTest {

    private static final ZoneId ZONE = ZoneId.of("Europe/Bucharest");

    private static long at(LocalDate day, int hour, int minute) {
        return LocalDateTime.of(day, LocalTime.of(hour, minute)).atZone(ZONE).toInstant().toEpochMilli();
    }

    @Test
    public void todayLongerThanDaySoFarEndsNowAndStartsYesterday() {
        LocalDate today = LocalDate.of(2026, 12, 4);
        long now = at(today, 0, 30) + 15_000;
        long start = ManualEntryDialog.placeWithoutStart(today, 120, now, ZONE);
        long end = start + 120 * 60_000L;
        assertTrue("ends in the future", end <= now);
        assertEquals(at(today, 0, 30), end);
        assertEquals(at(today.minusDays(1), 22, 30), start);
    }

    @Test
    public void todayShortSessionEndsAtCurrentMinute() {
        LocalDate today = LocalDate.of(2026, 12, 4);
        long now = at(today, 15, 7) + 42_000;
        long start = ManualEntryDialog.placeWithoutStart(today, 60, now, ZONE);
        assertEquals(at(today, 14, 7), start);
    }

    @Test
    public void pastDayEndsAtMidnight() {
        LocalDate today = LocalDate.of(2026, 12, 4);
        LocalDate past = today.minusDays(2);
        long start = ManualEntryDialog.placeWithoutStart(past, 90, at(today, 12, 0), ZONE);
        assertEquals(at(past, 22, 30), start);
    }
}

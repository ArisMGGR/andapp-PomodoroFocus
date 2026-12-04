package com.arismggr.pomodorofocus.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class TimeFormatTest {

    @Test
    public void clockPadsAndClampsNegative() {
        assertEquals("01:02:03", TimeFormat.clock(3_723_000));
        assertEquals("00:00:00", TimeFormat.clock(-5_000));
        assertEquals("25:00:00", TimeFormat.clock(90_000_000));
    }

    @Test
    public void durationDropsZeroParts() {
        assertEquals("0m", TimeFormat.duration(59_999));
        assertEquals("45m", TimeFormat.duration(45 * 60_000));
        assertEquals("2h", TimeFormat.duration(120 * 60_000));
        assertEquals("1h 20m", TimeFormat.duration(80 * 60_000));
        assertEquals("0m", TimeFormat.duration(-1));
    }
}

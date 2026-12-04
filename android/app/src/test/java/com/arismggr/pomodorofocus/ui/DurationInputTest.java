package com.arismggr.pomodorofocus.ui;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** Hours + minutes fields (Ui.readDuration). */
public class DurationInputTest {

    @Test
    public void minutesOverFiftyNineCarryIntoHours() {
        // F-010: 0h 90m used to be saved as 59m.
        assertEquals(90, Ui.toMinutes("0", "90"));
        assertEquals(150, Ui.toMinutes("1", "90"));
    }

    @Test
    public void blanksAndJunkCountAsZero() {
        assertEquals(0, Ui.toMinutes("", ""));
        assertEquals(30, Ui.toMinutes(" ", "30"));
        assertEquals(120, Ui.toMinutes("2", "x"));
    }

    @Test
    public void totalIsCappedAtTwentyFourHours() {
        assertEquals(Ui.MAX_MINUTES, Ui.toMinutes("99", "99"));
        assertEquals(Ui.MAX_MINUTES, Ui.toMinutes("24", "0"));
    }
}

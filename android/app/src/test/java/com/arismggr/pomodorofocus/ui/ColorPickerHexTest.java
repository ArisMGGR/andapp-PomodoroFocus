package com.arismggr.pomodorofocus.ui;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** Hex code handling in the colour picker. */
public class ColorPickerHexTest {

    @Test
    public void pastedCodeKeepsAllSixDigits() {
        // "#FF8800" used to lose its last digit when pasted.
        assertEquals("FF8800", ColorPickerDialog.hexDigits("#FF8800"));
        assertEquals("ff8800", ColorPickerDialog.hexDigits(" ff 88 00\n"));
    }

    @Test
    public void nonHexCharactersAreDropped() {
        assertEquals("", ColorPickerDialog.hexDigits("#xyz-"));
        // Arabic-Indic digits are digits to Java, but not hex codes.
        assertEquals("", ColorPickerDialog.hexDigits("\u0661\u0662"));
    }

    @Test
    public void hexAndColourRoundTrip() {
        assertEquals(0xFFFF8800, ColorPickerDialog.parseHex("ff8800"));
        assertEquals("FF8800", ColorPickerDialog.toHex(0xFFFF8800));
        assertEquals("00000A", ColorPickerDialog.toHex(0xFF00000A));
    }
}

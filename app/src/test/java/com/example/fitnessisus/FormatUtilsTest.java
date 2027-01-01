package com.example.fitnessisus;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class FormatUtilsTest {

    @Test
    public void capitalize_handlesNormalAndEmptyStrings() {
        assertEquals("Chicken breast", FormatUtils.capitalize("chicken breast"));
        assertEquals("", FormatUtils.capitalize(""));
        assertEquals("", FormatUtils.capitalize(null));
    }

    @Test
    public void formatDecimal_roundsCleanly() {
        assertEquals("10", FormatUtils.formatDecimal(10.0));
        assertEquals("12.3", FormatUtils.formatDecimal(12.34));
        assertEquals("0.9", FormatUtils.formatDecimal(0.887));
    }

    @Test
    public void parseNumbers_returnsFallbackOnBadInput() {
        assertEquals(200, FormatUtils.parseInt("200", 0));
        assertEquals(-1, FormatUtils.parseInt("abc", -1));
        assertEquals(-1, FormatUtils.parseInt("", -1));

        assertEquals(65.5, FormatUtils.parseDouble("65.5", -1), 0.001);
        assertEquals(-1.0, FormatUtils.parseDouble(".", -1), 0.001);
        assertEquals(-1.0, FormatUtils.parseDouble("bad", -1), 0.001);
    }

    @Test
    public void safePercentage_clampsLargeAndZeroValues() {
        assertEquals(0, FormatUtils.safePercentage(100, 0));
        assertEquals(50, FormatUtils.safePercentage(500, 1000));
        assertEquals(9999, FormatUtils.safePercentage(50000, 0.001));
    }
}

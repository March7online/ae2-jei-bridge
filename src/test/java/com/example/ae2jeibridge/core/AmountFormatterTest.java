package com.example.ae2jeibridge.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AmountFormatterTest {
    @Test
    void formatsRawNumbersBelowOneThousand() {
        assertEquals("0", AmountFormatter.format(0));
        assertEquals("999", AmountFormatter.format(999));
    }

    @Test
    void formatsThousandsAndMillions() {
        assertEquals("1K", AmountFormatter.format(1000));
        assertEquals("12.3K", AmountFormatter.format(12345));
        assertEquals("999K", AmountFormatter.format(999_000));
        assertEquals("1M", AmountFormatter.format(1_000_000));
    }

    @Test
    void formatsLargeValuesWithoutOverflow() {
        assertEquals("9.2B", AmountFormatter.format(9_223_000_000L));
        assertEquals("9223372T", AmountFormatter.format(Long.MAX_VALUE));
    }
}

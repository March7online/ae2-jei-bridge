package com.example.ae2jeibridge.core;

import java.util.Locale;

/** Compact number formatting per the design spec: raw below 1000, then K/M/B/T suffixes. */
public final class AmountFormatter {
    private static final long THOUSAND = 1_000L;
    private static final long MILLION = 1_000_000L;
    private static final long BILLION = 1_000_000_000L;
    private static final long TRILLION = 1_000_000_000_000L;

    private AmountFormatter() {
    }

    public static String format(long amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("amount must be non-negative");
        }
        if (amount < THOUSAND) {
            return Long.toString(amount);
        }
        if (amount < MILLION) {
            return withSuffix(amount, THOUSAND, "K");
        }
        if (amount < BILLION) {
            return withSuffix(amount, MILLION, "M");
        }
        if (amount < TRILLION) {
            return withSuffix(amount, BILLION, "B");
        }
        return withSuffix(amount, TRILLION, "T");
    }

    private static String withSuffix(long amount, long divisor, String suffix) {
        long whole = amount / divisor;
        long fraction = (amount % divisor) * 10 / divisor;
        if (fraction == 0) {
            return whole + suffix;
        }
        // Drop trailing ".x" once whole part grows; keep one decimal otherwise.
        if (whole >= 100) {
            return whole + suffix;
        }
        return String.format(Locale.ROOT, "%d.%d%s", whole, fraction, suffix);
    }
}

package com.example.bookmanagement.support;

import java.time.DateTimeException;
import java.time.LocalDate;

/**
 * Conversion between Buddhist Era (BE) string dates and proleptic Gregorian LocalDate.
 * BE = CE + 543. Used at the API boundary only; domain code stays in LocalDate.
 */
public final class BuddhistEra {

    public static final int OFFSET = 543;
    private static final String BE_DATE_PATTERN = "\\d{4}-\\d{2}-\\d{2}";

    private BuddhistEra() {}

    /** Parse a BE string (yyyy-MM-dd) into a Gregorian LocalDate. */
    public static LocalDate parse(String beDate) {
        if (beDate == null || !beDate.matches(BE_DATE_PATTERN)) {
            throw new IllegalArgumentException(
                    "must be in yyyy-MM-dd format (Buddhist Era), got: " + beDate);
        }
        String[] parts = beDate.split("-");
        int gregorianYear = Integer.parseInt(parts[0]) - OFFSET;
        try {
            return LocalDate.of(
                    gregorianYear, Integer.parseInt(parts[1]), Integer.parseInt(parts[2]));
        } catch (DateTimeException e) {
            throw new IllegalArgumentException("not a valid calendar date: " + beDate);
        }
    }

    /** Format a Gregorian LocalDate as a BE string (yyyy-MM-dd). */
    public static String format(LocalDate gregorian) {
        return "%04d-%02d-%02d".formatted(
                gregorian.getYear() + OFFSET,
                gregorian.getMonthValue(),
                gregorian.getDayOfMonth());
    }
}

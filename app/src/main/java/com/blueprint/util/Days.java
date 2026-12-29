package com.blueprint.util;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

/** Local-calendar day helpers. A "day" is LocalDate.toEpochDay in the phone's time zone. */
public final class Days {
    private Days() {}

    public static long epochDay(long nowMs) {
        return Instant.ofEpochMilli(nowMs).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay();
    }
}

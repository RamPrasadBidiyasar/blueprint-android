package com.blueprint.util;

public final class Fmt {
    private Fmt() {}

    /** "7:30 PM" from minutes after midnight. */
    public static String clock(int minutesOfDay) {
        int h = minutesOfDay / 60;
        int m = minutesOfDay % 60;
        String suffix = h >= 12 ? "PM" : "AM";
        int h12 = h % 12 == 0 ? 12 : h % 12;
        return h12 + ":" + (m < 10 ? "0" : "") + m + " " + suffix;
    }

    public static String plural(int n, String one, String many) {
        return n + " " + (n == 1 ? one : many);
    }
}

package com.blueprint.sched;

import java.util.Set;

public final class Streak {
    private Streak() {}

    /**
     * Consecutive days with some study, counting back from today. If today has none
     * yet the streak still counts through yesterday, so it does not read zero first thing in the morning.
     *
     * @param activeDays epoch days (LocalDate.toEpochDay) with a lesson or quick check
     */
    public static int count(Set<Long> activeDays, long today) {
        long day = activeDays.contains(today) ? today : today - 1;
        int n = 0;
        while (activeDays.contains(day)) {
            n++;
            day--;
        }
        return n;
    }
}

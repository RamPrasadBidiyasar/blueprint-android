package com.blueprint.sched;

/**
 * What the app remembers about a lesson that has been read. The check answers set its strength,
 * which decides when its questions come back in a quick check.
 */
public final class LessonState {
    /** Days until the questions return, by strength. */
    private static final int[] GAPS = {1, 3, 8, 21, 60};

    /** Epoch day the lesson was first marked as done. */
    public final long doneDay;
    /** 0 = needs another look; higher = answered correctly more times in a row. */
    public final int strength;
    /** Epoch day the questions are due again. */
    public final long due;

    private LessonState(long doneDay, int strength, long due) {
        this.doneDay = doneDay;
        this.strength = strength;
        this.due = due;
    }

    /** State after reading a lesson. An unanswered check counts as not known yet, so it returns tomorrow. */
    public static LessonState read(LessonState prev, boolean knewIt, long today) {
        if (prev != null) return prev.checked(knewIt, today);
        int s = knewIt ? 1 : 0;
        return new LessonState(today, s, today + GAPS[s]);
    }

    /** State after answering this lesson's questions again. */
    public LessonState checked(boolean knewIt, long today) {
        int s = knewIt ? Math.min(strength + 1, GAPS.length - 1) : 0;
        return new LessonState(doneDay, s, today + GAPS[s]);
    }

    public boolean isDue(long today) {
        return due <= today;
    }

    public boolean isShaky() {
        return strength == 0;
    }

    public String encode() {
        return doneDay + "|" + strength + "|" + due;
    }

    /** Returns null when the text is not a valid encoding. */
    public static LessonState decode(String s) {
        if (s == null) return null;
        String[] p = s.split("\\|");
        if (p.length != 3) return null;
        try {
            int strength = Integer.parseInt(p[1]);
            if (strength < 0 || strength >= GAPS.length) return null;
            return new LessonState(Long.parseLong(p[0]), strength, Long.parseLong(p[2]));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}

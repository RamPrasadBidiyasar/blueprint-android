package com.blueprint.data;

import android.content.Context;
import android.content.SharedPreferences;
import com.blueprint.sched.LessonState;
import com.blueprint.util.Days;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Progress and settings, kept in SharedPreferences (a few hundred tiny records). */
public final class Store {
    private static final String LESSON = "l.";
    private static final String LESSONS_READ = "r.";   // lessons marked as done, per day
    private static final String ACTIVE = "a.";         // lessons and quick checks, per day: keeps the streak
    private static final String POSITION = "p.";
    private static final String LAST_OPENED = "lastLesson";
    private static final String GOAL = "lessonsPerDay";
    private static final String THEME = "theme";
    private static final String REMINDER_ON = "reminderOn";
    private static final String REMINDER_MIN = "reminderMin";

    public static final int THEME_AUTO = 0;
    public static final int THEME_LIGHT = 1;
    public static final int THEME_DARK = 2;

    public static final int DEFAULT_GOAL = 2;
    public static final int DEFAULT_REMINDER_MIN = 19 * 60 + 30;

    private final SharedPreferences p;

    public Store(Context c) {
        p = c.getApplicationContext().getSharedPreferences("blueprint", Context.MODE_PRIVATE);
    }

    // ---- lessons ----

    /** State of every lesson that has been read, by lesson id. */
    public Map<String, LessonState> states() {
        Map<String, LessonState> out = new HashMap<>();
        for (Map.Entry<String, ?> e : p.getAll().entrySet()) {
            if (!e.getKey().startsWith(LESSON) || !(e.getValue() instanceof String)) continue;
            LessonState s = LessonState.decode((String) e.getValue());
            if (s != null) out.put(e.getKey().substring(LESSON.length()), s);
        }
        return out;
    }

    public LessonState state(String id) {
        return LessonState.decode(p.getString(LESSON + id, null));
    }

    /** Marks a lesson as done and counts it for today. Reading it again only counts as activity. */
    public void markRead(String id, boolean knewIt, long now) {
        long day = Days.epochDay(now);
        LessonState prev = state(id);
        SharedPreferences.Editor e = p.edit();
        e.putString(LESSON + id, LessonState.read(prev, knewIt, day).encode());
        e.remove(POSITION + id);
        if (prev == null) e.putInt(LESSONS_READ + day, readOn(day) + 1);
        e.putInt(ACTIVE + day, p.getInt(ACTIVE + day, 0) + 1);
        e.apply();
    }

    public void markUnread(String id) {
        LessonState s = state(id);
        if (s == null) return;
        p.edit().remove(LESSON + id).putInt(LESSONS_READ + s.doneDay, Math.max(0, readOn(s.doneDay) - 1)).apply();
    }

    /** Saves the result of asking a lesson's questions again. */
    public void markChecked(String id, boolean knewIt, long now) {
        LessonState s = state(id);
        if (s == null) return;
        long day = Days.epochDay(now);
        p.edit().putString(LESSON + id, s.checked(knewIt, day).encode())
                .putInt(ACTIVE + day, p.getInt(ACTIVE + day, 0) + 1).apply();
    }

    public String lastOpened() {
        return p.getString(LAST_OPENED, null);
    }

    public void setLastOpened(String id) {
        p.edit().putString(LAST_OPENED, id).apply();
    }

    /** How far down the page the reader got, 0 to 100. */
    public int position(String id) {
        return p.getInt(POSITION + id, 0);
    }

    public void setPosition(String id, int percent) {
        p.edit().putInt(POSITION + id, percent).apply();
    }

    // ---- history ----

    public int readOn(long day) {
        return p.getInt(LESSONS_READ + day, 0);
    }

    public Set<Long> activeDays() {
        Set<Long> days = new HashSet<>();
        for (Map.Entry<String, ?> e : p.getAll().entrySet()) {
            if (!e.getKey().startsWith(ACTIVE) || !(e.getValue() instanceof Integer)) continue;
            if ((Integer) e.getValue() <= 0) continue;
            try {
                days.add(Long.parseLong(e.getKey().substring(ACTIVE.length())));
            } catch (NumberFormatException ignored) {
                // not one of ours
            }
        }
        return days;
    }

    public void resetProgress() {
        SharedPreferences.Editor e = p.edit();
        for (String key : p.getAll().keySet()) {
            if (key.startsWith(LESSON) || key.startsWith(LESSONS_READ) || key.startsWith(ACTIVE) || key.startsWith(POSITION)) e.remove(key);
        }
        e.remove(LAST_OPENED);
        e.apply();
    }

    // ---- settings ----

    /** Lessons a day the reader is aiming for. */
    public int goal() {
        return p.getInt(GOAL, DEFAULT_GOAL);
    }

    public void setGoal(int n) {
        p.edit().putInt(GOAL, n).apply();
    }

    /** One of the THEME_ values. Auto follows the phone. */
    public int theme() {
        return p.getInt(THEME, THEME_AUTO);
    }

    public void setTheme(int theme) {
        p.edit().putInt(THEME, theme).apply();
    }

    public boolean reminderOn() {
        return p.getBoolean(REMINDER_ON, true);
    }

    public void setReminderOn(boolean on) {
        p.edit().putBoolean(REMINDER_ON, on).apply();
    }

    public int reminderMinute() {
        return p.getInt(REMINDER_MIN, DEFAULT_REMINDER_MIN);
    }

    public void setReminderMinute(int minuteOfDay) {
        p.edit().putInt(REMINDER_MIN, minuteOfDay).apply();
    }
}

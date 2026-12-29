package com.blueprint.sched;

import com.blueprint.model.Lesson;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** Decides what to show next: the next lesson, and which read lessons a quick check should ask about. */
public final class Plan {
    private Plan() {}

    public static final int QUICK_CHECK_MAX = 5;

    /**
     * The next unread lesson. Carries on after the lesson opened last, so jumping ahead to one topic
     * keeps you there, then wraps round to whatever was skipped. Null when everything is read.
     */
    public static Lesson next(List<Lesson> lessons, Map<String, LessonState> states, String lastOpened) {
        int start = 0;
        for (int i = 0; i < lessons.size(); i++) if (lessons.get(i).id.equals(lastOpened)) start = i;
        for (int i = 0; i < lessons.size(); i++) {
            Lesson l = lessons.get((start + i) % lessons.size());
            if (!states.containsKey(l.id)) return l;
        }
        return null;
    }

    /** Read lessons whose questions are due, weakest first, then longest waiting. */
    public static List<Lesson> quickCheck(List<Lesson> lessons, final Map<String, LessonState> states, long today) {
        List<Lesson> due = new ArrayList<>();
        for (Lesson l : lessons) {
            LessonState s = states.get(l.id);
            if (s != null && s.isDue(today) && !l.questions.isEmpty()) due.add(l);
        }
        Collections.sort(due, new Comparator<Lesson>() {
            @Override
            public int compare(Lesson a, Lesson b) {
                LessonState x = states.get(a.id);
                LessonState y = states.get(b.id);
                return x.strength != y.strength ? Integer.compare(x.strength, y.strength) : Long.compare(x.due, y.due);
            }
        });
        return due.size() > QUICK_CHECK_MAX ? new ArrayList<>(due.subList(0, QUICK_CHECK_MAX)) : due;
    }

    /** Epoch day the course ends at this pace, counting what is left of today's goal. */
    public static long finishDay(int lessonsLeft, int perDay, int doneToday, long today) {
        int left = lessonsLeft - Math.max(0, perDay - doneToday);
        return left <= 0 ? today : today + (left + perDay - 1) / perDay;
    }
}

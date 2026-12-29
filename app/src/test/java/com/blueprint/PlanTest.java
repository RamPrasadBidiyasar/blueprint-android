package com.blueprint;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.blueprint.model.Lesson;
import com.blueprint.model.Lesson.Block;
import com.blueprint.model.Lesson.Question;
import com.blueprint.sched.LessonState;
import com.blueprint.sched.Plan;
import com.blueprint.sched.Streak;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import org.junit.Test;

public class PlanTest {
    private static final long TODAY = 1000;

    private final List<Lesson> lessons = new ArrayList<>();
    private final Map<String, LessonState> states = new HashMap<>();

    public PlanTest() {
        Question q = new Question("?", Arrays.asList("a", "b"), Arrays.asList("", ""), 0);
        for (int i = 0; i < 8; i++) {
            lessons.add(new Lesson("l" + i, 0, i, "L" + i, 5, "", Collections.<Block>emptyList(),
                    Collections.singletonList(q), Collections.<String>emptyList()));
        }
    }

    private void read(int i, boolean knewIt, long day) {
        states.put("l" + i, LessonState.read(null, knewIt, day));
    }

    @Test
    public void nextFollowsTheLastOpenedLessonAndWrapsRound() {
        assertEquals("l0", Plan.next(lessons, states, null).id);
        read(5, true, TODAY);
        assertEquals("l6", Plan.next(lessons, states, "l5").id);
        read(6, true, TODAY);
        read(7, true, TODAY);
        assertEquals("l0", Plan.next(lessons, states, "l7").id);
        for (int i = 0; i < 5; i++) read(i, true, TODAY);
        assertNull(Plan.next(lessons, states, "l7"));
    }

    @Test
    public void strengthGrowsWithRightAnswersAndDropsOnAMiss() {
        LessonState s = LessonState.read(null, true, TODAY);
        assertFalse(s.isShaky());
        assertEquals(TODAY + 3, s.due);
        s = s.checked(true, TODAY + 3);
        assertEquals(TODAY + 11, s.due);
        s = s.checked(false, TODAY + 11);
        assertTrue(s.isShaky());
        assertEquals(TODAY + 12, s.due);
        assertEquals("keeps the day it was read", TODAY, s.doneDay);
        for (int i = 0; i < 10; i++) s = s.checked(true, TODAY);
        assertEquals(TODAY + 60, s.due);
    }

    @Test
    public void unansweredCheckComesBackTomorrow() {
        LessonState s = LessonState.read(null, false, TODAY);
        assertFalse(s.isDue(TODAY));
        assertTrue(s.isDue(TODAY + 1));
    }

    @Test
    public void stateSurvivesSaving() {
        LessonState s = LessonState.read(null, true, TODAY);
        assertEquals(s.encode(), LessonState.decode(s.encode()).encode());
        assertNull(LessonState.decode(null));
        assertNull(LessonState.decode("1|9|2"));
        assertNull(LessonState.decode("junk"));
    }

    @Test
    public void quickCheckAsksWeakestFirstAndAtMostFive() {
        for (int i = 0; i < 7; i++) read(i, i != 6, TODAY - 10);
        List<Lesson> due = Plan.quickCheck(lessons, states, TODAY);
        assertEquals(Plan.QUICK_CHECK_MAX, due.size());
        assertEquals("l6", due.get(0).id);
        assertTrue(Plan.quickCheck(lessons, states, TODAY - 10).isEmpty());
    }

    @Test
    public void finishDateFollowsTheGoal() {
        assertEquals(TODAY + 2, Plan.finishDay(6, 2, 0, TODAY));
        assertEquals(TODAY + 3, Plan.finishDay(6, 2, 2, TODAY));
        assertEquals(TODAY, Plan.finishDay(1, 2, 0, TODAY));
        assertEquals(TODAY + 1, Plan.finishDay(1, 2, 5, TODAY));
    }

    @Test
    public void streakCountsBackFromTodayOrYesterday() {
        assertEquals(3, Streak.count(new HashSet<>(Arrays.asList(998L, 999L, 1000L)), TODAY));
        assertEquals(2, Streak.count(new HashSet<>(Arrays.asList(998L, 999L)), TODAY));
        assertEquals(0, Streak.count(new HashSet<>(Arrays.asList(998L)), TODAY));
    }
}

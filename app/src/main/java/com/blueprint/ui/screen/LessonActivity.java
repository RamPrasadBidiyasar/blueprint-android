package com.blueprint.ui.screen;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.blueprint.data.Course;
import com.blueprint.data.LessonHtml;
import com.blueprint.data.Library;
import com.blueprint.data.Store;
import com.blueprint.model.Card;
import com.blueprint.model.Lesson;
import com.blueprint.model.Module;
import com.blueprint.sched.LessonState;
import com.blueprint.sched.Plan;
import com.blueprint.sched.Streak;
import com.blueprint.ui.UI;
import com.blueprint.ui.widget.BarView;
import com.blueprint.util.Days;
import com.blueprint.util.Fmt;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Reads one lesson, then shows what finishing it changed. */
public class LessonActivity extends ReaderActivity {
    private static final String EXTRA_ID = "id";

    private Store store;
    private Lesson lesson;
    private int right;
    private int wrong;

    public static Intent open(Context c, Lesson l) {
        return new Intent(c, LessonActivity.class).putExtra(EXTRA_ID, l.id);
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        store = new Store(this);
        lesson = Course.lesson(this, getIntent().getStringExtra(EXTRA_ID));
        if (lesson == null) {
            finish();
            return;
        }
        store.setLastOpened(lesson.id);
        List<Card> cards = new ArrayList<>();
        for (String id : lesson.cardIds) cards.add(Library.card(this, id));
        showPage(Course.modules(this).get(lesson.module).title,
                LessonHtml.lesson(lesson, cards, store.state(lesson.id) != null, UI.DARK));
    }

    @Override
    protected int startPosition() {
        return store.position(lesson.id);
    }

    @Override
    protected void onProgress(int percent) {
        store.setPosition(lesson.id, percent);
    }

    @Override
    protected void onAnswer(String lessonId, boolean ok) {
        if (ok) right++;
        else wrong++;
    }

    @Override
    protected void onUndo() {
        store.markUnread(lesson.id);
        finish();
    }

    @Override
    protected void onDone() {
        int before = store.states().size();
        store.markRead(lesson.id, wrong == 0 && right == lesson.questions.size(), System.currentTimeMillis());
        showSummary(before);
    }

    private void showSummary(int before) {
        final List<Lesson> all = Course.lessons(this);
        Map<String, LessonState> states = store.states();
        long today = Days.epochDay(System.currentTimeMillis());
        Module module = Course.modules(this).get(lesson.module);
        int inModule = 0;
        for (Lesson l : module.lessons) if (states.containsKey(l.id)) inModule++;
        boolean moduleDone = inModule == module.lessons.size();
        final Lesson next = Plan.next(all, states, lesson.id);

        LinearLayout root = column();
        LinearLayout body = column();
        body.setGravity(Gravity.CENTER_VERTICAL);
        body.setPadding(dp(24), dp(24), dp(24), 0);
        root.addView(body, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        add(body, UI.label(this, "Lesson " + lesson.number() + " done", UI.GOOD, UI.T3), 0);
        add(body, UI.text(this, next == null ? "You have read the whole course." : moduleDone ? module.title + ": finished." : lesson.title, 36, UI.INK, UI.SERIF), 14);

        final float was = before / (float) all.size();
        final float now = states.size() / (float) all.size();
        final BarView bar = new BarView(this);
        bar.setFraction(was);
        LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(6));
        barLp.topMargin = dp(32);
        body.addView(bar, barLp);
        bar.postDelayed(new Runnable() {
            @Override
            public void run() {
                bar.setFraction(now);
            }
        }, 450);
        add(body, UI.text(this, states.size() + " of " + all.size() + " lessons read", 17, UI.INK, UI.BOLD), 12);

        int todayCount = store.readOn(today);
        int goal = store.goal();
        String pace = todayCount >= goal ? "Today's goal is done." : Fmt.plural(goal - todayCount, "more lesson", "more lessons") + " to reach today's goal.";
        add(body, UI.text(this, pace + " Streak: " + Fmt.plural(Streak.count(store.activeDays(), today), "day", "days") + ".", 16, UI.T2, UI.REG), 8);
        String back = wrong > 0 ? "You missed " + Fmt.plural(wrong, "question", "questions") + ". This lesson comes back tomorrow in a quick check."
                : right == 0 ? "You skipped the check, so it comes back tomorrow as a quick check." : null;
        if (back != null) add(body, UI.text(this, back, 16, UI.T3, UI.REG), 8);

        LinearLayout bottom = column();
        bottom.setPadding(dp(24), dp(8), dp(24), dp(24));
        if (next != null) {
            TextView up = UI.text(this, "Next: " + next.title, 16, UI.T2, UI.REG);
            up.setPadding(0, 0, 0, dp(12));
            bottom.addView(up);
            LinearLayout go = UI.action(this, "Read the next lesson", next.minutes + " min");
            go.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    startActivity(open(LessonActivity.this, next));
                    finish();
                }
            });
            bottom.addView(go);
        }
        TextView home = UI.pill(this, "Stop here for now", false);
        home.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        LinearLayout.LayoutParams homeLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        homeLp.topMargin = dp(10);
        bottom.addView(home, homeLp);
        root.addView(bottom);

        show(root);
        UI.stagger(body, 0, 90);
        UI.fadeRise(bottom, 450);
    }

    private void add(LinearLayout to, View v, float topDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(topDp);
        to.addView(v, lp);
    }
}

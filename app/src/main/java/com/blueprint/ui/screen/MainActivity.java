package com.blueprint.ui.screen;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import com.blueprint.alarm.Reminder;
import com.blueprint.data.Course;
import com.blueprint.data.Store;
import com.blueprint.model.Lesson;
import com.blueprint.model.Module;
import com.blueprint.sched.LessonState;
import com.blueprint.sched.Plan;
import com.blueprint.sched.Streak;
import com.blueprint.ui.BaseActivity;
import com.blueprint.ui.UI;
import com.blueprint.ui.widget.BarView;
import com.blueprint.ui.widget.IconView;
import com.blueprint.util.Days;
import com.blueprint.util.Fmt;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Home: how far you are, the one next step, and the whole syllabus. */
public class MainActivity extends BaseActivity {
    private int scrollY;
    private ScrollView scroll;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Reminder.schedule(this);
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (scroll != null) scrollY = scroll.getScrollY();
    }

    @Override
    protected void onResume() {
        super.onResume();
        build();
    }

    private static LinearLayout.LayoutParams full() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private static LinearLayout.LayoutParams wrap() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private LinearLayout.LayoutParams below(float topDp) {
        LinearLayout.LayoutParams lp = full();
        lp.topMargin = dp(topDp);
        return lp;
    }

    private void build() {
        Store store = new Store(this);
        long today = Days.epochDay(System.currentTimeMillis());
        List<Lesson> all = Course.lessons(this);
        Map<String, LessonState> states = store.states();
        Lesson next = Plan.next(all, states, store.lastOpened());
        List<Lesson> check = Plan.quickCheck(all, states, today);

        LinearLayout root = column();
        root.addView(topBar("Blueprint", false, iconButton(IconView.SLIDERS, "Settings", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, SettingsActivity.class));
            }
        })));
        scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout body = column();
        body.setPadding(dp(24), dp(20), dp(24), dp(24));
        scroll.addView(body, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        progress(body, store, states.size(), all.size(), today);
        if (next != null) body.addView(nextCard(next, store.position(next.id) > 5), below(24));
        if (!check.isEmpty()) body.addView(checkRow(check.size()), below(12));

        body.addView(UI.rule(this, 2, UI.INK), ruleBelow(32));
        LinearLayout lab = UI.label(this, "Syllabus", UI.INK, UI.T3);
        lab.setPadding(0, dp(12), 0, dp(6));
        body.addView(lab);
        for (Module m : Course.modules(this)) body.addView(moduleRow(m, states));

        show(root);
        if (scrollY > 0) {
            scroll.post(new Runnable() {
                @Override
                public void run() {
                    scroll.scrollTo(0, scrollY);
                }
            });
        } else {
            UI.stagger(body, 0, 45);
        }
    }

    private LinearLayout.LayoutParams ruleBelow(float topDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(2));
        lp.topMargin = dp(topDp);
        return lp;
    }

    private void progress(LinearLayout body, Store store, int read, int total, long today) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.BOTTOM);
        TextView number = UI.text(this, String.valueOf(read), 72, UI.INK, UI.SERIF);
        UI.countUp(number, read, 600);
        row.addView(number);
        TextView unit = UI.text(this, "of " + total + " lessons", 22, UI.T3, UI.SERIF);
        unit.setPadding(dp(10), 0, 0, dp(10));
        row.addView(unit);
        body.addView(row, wrap());

        BarView bar = new BarView(this);
        bar.setFraction(read / (float) total);
        LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(6));
        barLp.topMargin = dp(10);
        body.addView(bar, barLp);

        int goal = store.goal();
        int doneToday = store.readOn(today);
        int streak = Streak.count(store.activeDays(), today);
        StringBuilder sb = new StringBuilder("Today: ").append(doneToday).append(" of ").append(goal).append('.');
        if (streak > 0) sb.append(" Streak: ").append(Fmt.plural(streak, "day", "days")).append('.');
        if (read < total) {
            LocalDate end = LocalDate.ofEpochDay(Plan.finishDay(total - read, goal, doneToday, today));
            sb.append(" At this pace you finish on ").append(end.getDayOfMonth()).append(' ')
                    .append(end.getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH)).append('.');
        }
        TextView line = UI.text(this, sb, 16, UI.T2, UI.REG);
        line.setLineSpacing(dp(3), 1f);
        body.addView(line, below(12));
    }

    private View nextCard(final Lesson l, boolean started) {
        LinearLayout c = column();
        c.setBackground(UI.card(this));
        c.setPadding(dp(18), dp(16), dp(18), dp(18));
        c.addView(UI.caption(this, l.number() + " · " + Course.modules(this).get(l.module).title, UI.T3));
        c.addView(UI.text(this, l.title, 27, UI.INK, UI.SERIF), below(10));
        TextView about = UI.text(this, l.summary, 16, UI.T2, UI.REG);
        about.setLineSpacing(dp(3), 1f);
        c.addView(about, below(8));
        LinearLayout go = UI.action(this, started ? "Continue reading" : "Start lesson", l.minutes + " min");
        go.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(LessonActivity.open(MainActivity.this, l));
            }
        });
        c.addView(go, below(18));
        return c;
    }

    private View checkRow(int questions) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setBackground(UI.card(this));
        r.setPadding(dp(18), dp(14), dp(12), dp(14));
        LinearLayout t = column();
        t.addView(UI.text(this, "Quick check", 17, UI.INK, UI.BOLD));
        TextView s = UI.text(this, Fmt.plural(questions, "question", "questions") + " from lessons you have read", 14, UI.T3, UI.REG);
        s.setPadding(0, dp(3), 0, 0);
        t.addView(s);
        r.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        r.addView(new IconView(this, IconView.CHEV_R, UI.T3), new LinearLayout.LayoutParams(dp(24), dp(24)));
        r.setClickable(true);
        UI.pressable(r);
        r.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, QuickCheckActivity.class));
            }
        });
        return r;
    }

    private View moduleRow(final Module m, Map<String, LessonState> states) {
        int read = 0;
        for (Lesson l : m.lessons) if (states.containsKey(l.id)) read++;
        int total = m.lessons.size();
        boolean finished = read == total;

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(14), 0, dp(14));
        row.setClickable(true);
        UI.pressable(row);
        row.setContentDescription(m.title + ", " + read + " of " + total + " lessons read");
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, TopicActivity.class).putExtra(TopicActivity.EXTRA_INDEX, m.index));
            }
        });
        row.addView(UI.text(this, String.valueOf(m.index + 1), 24, read > 0 ? UI.INK : UI.T3, UI.SERIF),
                new LinearLayout.LayoutParams(dp(40), ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout text = column();
        text.addView(UI.text(this, m.title, 17, UI.INK, UI.BOLD));
        BarView bar = new BarView(this);
        bar.setFraction(read / (float) total);
        LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(3));
        barLp.topMargin = dp(9);
        text.addView(bar, barLp);
        row.addView(text, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout end = new LinearLayout(this);
        end.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
        if (finished) end.addView(new IconView(this, IconView.CHECK, UI.GOOD), new LinearLayout.LayoutParams(dp(24), dp(24)));
        else end.addView(UI.text(this, read + "/" + total, 14, UI.T3, UI.MONO));
        row.addView(end, new LinearLayout.LayoutParams(dp(52), ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout wrap = column();
        wrap.addView(row, full());
        wrap.addView(UI.rule(this, 1, UI.LINE));
        return wrap;
    }
}

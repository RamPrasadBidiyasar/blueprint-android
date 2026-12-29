package com.blueprint.ui.screen;

import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import com.blueprint.data.Course;
import com.blueprint.data.Store;
import com.blueprint.model.Lesson;
import com.blueprint.model.Module;
import com.blueprint.sched.LessonState;
import com.blueprint.ui.BaseActivity;
import com.blueprint.ui.UI;
import com.blueprint.ui.widget.IconView;
import java.util.Map;

/** One topic of the syllabus: its lessons, ticked when read. */
public class TopicActivity extends BaseActivity {
    public static final String EXTRA_INDEX = "index";

    @Override
    protected void onResume() {
        super.onResume();
        build();
    }

    private void build() {
        Module m = Course.modules(this).get(getIntent().getIntExtra(EXTRA_INDEX, 0));
        Map<String, LessonState> states = new Store(this).states();
        int read = 0;
        int minutes = 0;
        for (Lesson l : m.lessons) {
            if (states.containsKey(l.id)) read++;
            else minutes += l.minutes;
        }

        LinearLayout root = column();
        root.addView(topBar("", true));
        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout body = column();
        body.setPadding(dp(24), dp(4), dp(24), dp(32));
        scroll.addView(body, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        body.addView(UI.caption(this, "Topic " + (m.index + 1), UI.T3));
        body.addView(UI.text(this, m.title, 42, UI.INK, UI.SERIF), below(8));
        TextView about = UI.text(this, m.about, 17, UI.T2, UI.REG);
        about.setLineSpacing(dp(3), 1f);
        body.addView(about, below(10));
        String status = read == m.lessons.size() ? "All " + read + " lessons read"
                : read + " of " + m.lessons.size() + " read · " + minutes + " min left";
        body.addView(UI.caption(this, status, UI.INK), below(22));
        LinearLayout.LayoutParams ruleLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(2));
        ruleLp.topMargin = dp(10);
        body.addView(UI.rule(this, 2, UI.INK), ruleLp);
        for (Lesson l : m.lessons) body.addView(row(l, states.get(l.id)));

        show(root);
    }

    private LinearLayout.LayoutParams below(float topDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(topDp);
        return lp;
    }

    private View row(final Lesson l, LessonState s) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, dp(16), 0, dp(16));
        row.setClickable(true);
        UI.pressable(row);
        row.setContentDescription(l.title + (s == null ? ", not read" : s.isShaky() ? ", read, worth another look" : ", read"));
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(LessonActivity.open(TopicActivity.this, l));
            }
        });

        FrameLayout box = new FrameLayout(this);
        box.setBackground(s == null ? UI.outline(this, 0, UI.T3, 1.5f, UI.RADIUS) : UI.rr(this, UI.GOOD, UI.RADIUS));
        if (s != null) box.addView(new IconView(this, IconView.CHECK, UI.S1), new FrameLayout.LayoutParams(dp(16), dp(16), Gravity.CENTER));
        LinearLayout.LayoutParams boxLp = new LinearLayout.LayoutParams(dp(22), dp(22));
        boxLp.topMargin = dp(1);
        row.addView(box, boxLp);

        LinearLayout text = column();
        text.setPadding(dp(16), 0, 0, 0);
        text.addView(UI.text(this, l.title, 18, UI.INK, UI.BOLD));
        TextView about = UI.text(this, l.summary, 15, UI.T3, UI.REG);
        about.setLineSpacing(dp(2), 1f);
        about.setPadding(0, dp(4), 0, 0);
        text.addView(about);
        String meta = l.minutes + " min" + (s != null && s.isShaky() ? " · worth another look" : "");
        TextView small = UI.caption(this, meta, s != null && s.isShaky() ? UI.BAD : UI.T3);
        small.setPadding(0, dp(8), 0, 0);
        text.addView(small);
        row.addView(text, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout wrap = column();
        wrap.addView(row, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        wrap.addView(UI.rule(this, 1, UI.LINE));
        return wrap;
    }
}

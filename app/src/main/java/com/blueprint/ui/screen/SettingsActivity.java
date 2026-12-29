package com.blueprint.ui.screen;

import android.app.AlertDialog;
import android.app.NotificationManager;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.TimePicker;
import android.widget.Toast;
import com.blueprint.alarm.Reminder;
import com.blueprint.data.Course;
import com.blueprint.data.Store;
import com.blueprint.model.Lesson;
import com.blueprint.model.Module;
import com.blueprint.sched.LessonState;
import com.blueprint.sched.Streak;
import com.blueprint.ui.BaseActivity;
import com.blueprint.ui.UI;
import com.blueprint.ui.widget.IconView;
import com.blueprint.ui.widget.SwitchView;
import com.blueprint.util.Days;
import com.blueprint.util.Fmt;
import java.util.Map;

public class SettingsActivity extends BaseActivity {
    private static final int[] GOAL_CHOICES = {1, 2, 3};
    private static final String[] THEME_NAMES = {"Auto", "Light", "Dark"};   // in the order of Store.THEME_*

    private Store store;

    @Override
    protected void onResume() {
        super.onResume();
        store = new Store(this);
        build();
    }

    private void build() {
        LinearLayout root = column();
        root.addView(topBar("Settings", true));
        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout body = column();
        body.setPadding(dp(24), dp(16), dp(24), dp(32));
        scroll.addView(body, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        body.addView(section("Daily goal", true));
        body.addView(goalRow());
        body.addView(UI.rule(this, 1, UI.LINE));
        body.addView(reminderRow());
        body.addView(UI.rule(this, 1, UI.LINE));

        body.addView(section("Display", false));
        body.addView(themeRow());
        body.addView(UI.rule(this, 1, UI.LINE));

        body.addView(section("Reliability", false));
        body.addView(notificationsRow());
        body.addView(UI.rule(this, 1, UI.LINE));

        body.addView(section("Data", false));
        body.addView(actionRow("Export progress", "Share a summary as text", UI.INK, true, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                export();
            }
        }));
        body.addView(UI.rule(this, 1, UI.LINE));
        body.addView(actionRow("Reset all progress", "Every lesson goes back to unread", UI.BAD, false, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmReset();
            }
        }));
        body.addView(UI.rule(this, 1, UI.LINE));

        TextView footer = UI.caption(this, "Blueprint 2.1 · " + Course.modules(this).size() + " topics · "
                + Course.lessons(this).size() + " lessons", UI.T3);
        footer.setPadding(0, dp(32), 0, 0);
        body.addView(footer);

        show(root);
        UI.stagger(body, 0, 60);
    }

    // ---- rows ----

    private View goalRow() {
        LinearLayout row = row();
        row.addView(labels("Lessons a day", "About 5 minutes each"), grow());
        LinearLayout chips = new LinearLayout(this);
        for (final int n : GOAL_CHOICES) {
            addChip(chips, String.valueOf(n), n + " lessons a day", store.goal() == n, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    store.setGoal(n);
                    build();
                }
            });
        }
        row.addView(chips);
        return row;
    }

    private View themeRow() {
        LinearLayout row = row();
        row.addView(labels("Theme", "Auto follows your phone"), grow());
        LinearLayout chips = new LinearLayout(this);
        for (int i = 0; i < THEME_NAMES.length; i++) {
            final int theme = i;
            addChip(chips, THEME_NAMES[i], THEME_NAMES[i] + " theme", store.theme() == i, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (store.theme() == theme) return;
                    store.setTheme(theme);
                    recreate();
                }
            });
        }
        row.addView(chips);
        return row;
    }

    private void addChip(LinearLayout chips, String text, String description, boolean on, View.OnClickListener click) {
        TextView chip = UI.text(this, text, 15, on ? UI.ON_ACCENT : UI.INK, UI.BOLD);
        chip.setGravity(Gravity.CENTER);
        chip.setMinWidth(dp(44));
        chip.setPadding(dp(10), 0, dp(10), 0);
        chip.setBackground(on ? UI.rr(this, UI.INK, UI.RADIUS) : UI.card(this));
        chip.setClickable(true);
        chip.setContentDescription(description + (on ? ", selected" : ""));
        chip.setOnClickListener(click);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(40));
        if (chips.getChildCount() > 0) lp.leftMargin = dp(6);
        chips.addView(chip, lp);
    }

    private View reminderRow() {
        LinearLayout row = row();
        LinearLayout text = labels("Daily reminder", Fmt.clock(store.reminderMinute()));
        ((TextView) text.getChildAt(1)).setTypeface(UI.MONO);
        text.setClickable(true);
        text.setContentDescription("Reminder time " + Fmt.clock(store.reminderMinute()) + ". Tap to change.");
        text.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickTime();
            }
        });
        row.addView(text, grow());
        SwitchView sw = new SwitchView(this, store.reminderOn());
        sw.setListener(new SwitchView.Listener() {
            @Override
            public void onChanged(boolean checked) {
                store.setReminderOn(checked);
                Reminder.schedule(SettingsActivity.this);
            }
        });
        row.addView(sw);
        return row;
    }

    private View notificationsRow() {
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        final boolean allowed = nm == null || nm.areNotificationsEnabled();
        LinearLayout row = row();
        row.addView(labels("Notifications", allowed ? "Allowed, reminders can show" : "Blocked, so reminders cannot show"), grow());
        if (allowed) {
            View ok = new View(this);
            ok.setBackgroundColor(UI.GOOD);
            ok.setContentDescription("OK");
            row.addView(ok, new LinearLayout.LayoutParams(dp(10), dp(10)));
        } else {
            TextView fix = UI.text(this, "FIX", 12, UI.ON_ACCENT, UI.MONO);
            fix.setLetterSpacing(0.06f);
            fix.setGravity(Gravity.CENTER);
            fix.setBackground(UI.rr(this, UI.INK, UI.RADIUS));
            fix.setClickable(true);
            fix.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName()));
                }
            });
            row.addView(fix, new LinearLayout.LayoutParams(dp(56), dp(40)));
        }
        return row;
    }

    private View actionRow(String title, String subtitle, int titleColor, boolean chevron, View.OnClickListener click) {
        LinearLayout row = row();
        row.setClickable(true);
        row.setOnClickListener(click);
        LinearLayout l = column();
        l.addView(UI.text(this, title, 16, titleColor, UI.BOLD));
        TextView s = UI.text(this, subtitle, 13, UI.T3, UI.REG);
        s.setPadding(0, dp(3), 0, 0);
        l.addView(s);
        row.addView(l, grow());
        if (chevron) row.addView(new IconView(this, IconView.CHEV_R, UI.T3), new LinearLayout.LayoutParams(dp(24), dp(24)));
        return row;
    }

    // ---- actions ----

    private static int dialogTheme() {
        return UI.DARK ? AlertDialog.THEME_DEVICE_DEFAULT_DARK : AlertDialog.THEME_DEVICE_DEFAULT_LIGHT;
    }

    private void pickTime() {
        int m = store.reminderMinute();
        TimePickerDialog d = new TimePickerDialog(this, dialogTheme(),
                new TimePickerDialog.OnTimeSetListener() {
                    @Override
                    public void onTimeSet(TimePicker view, int hour, int minute) {
                        store.setReminderMinute(hour * 60 + minute);
                        store.setReminderOn(true);
                        Reminder.schedule(SettingsActivity.this);
                        build();
                    }
                }, m / 60, m % 60, false);
        d.show();
    }

    private void confirmReset() {
        new AlertDialog.Builder(this, dialogTheme())
                .setTitle("Reset all progress?")
                .setMessage("Every lesson goes back to unread and your streak starts again. This cannot be undone.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Reset", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        store.resetProgress();
                        Toast.makeText(SettingsActivity.this, "Progress reset", Toast.LENGTH_SHORT).show();
                        build();
                    }
                }).show();
    }

    private void export() {
        Map<String, LessonState> states = store.states();
        long today = Days.epochDay(System.currentTimeMillis());
        StringBuilder sb = new StringBuilder("Blueprint progress\n");
        sb.append(states.size()).append(" of ").append(Course.lessons(this).size()).append(" lessons read\n");
        sb.append("Streak: ").append(Fmt.plural(Streak.count(store.activeDays(), today), "day", "days")).append("\n\n");
        for (Module m : Course.modules(this)) {
            int read = 0;
            for (Lesson l : m.lessons) if (states.containsKey(l.id)) read++;
            sb.append(m.title).append(": ").append(read).append("/").append(m.lessons.size()).append("\n");
        }
        Intent send = new Intent(Intent.ACTION_SEND).setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, sb.toString());
        startActivity(Intent.createChooser(send, "Share progress"));
    }

    // ---- layout helpers ----

    private View section(String title, boolean first) {
        LinearLayout s = column();
        s.setPadding(0, dp(first ? 0 : 28), 0, dp(4));
        s.addView(UI.rule(this, 2, UI.INK));
        LinearLayout lab = UI.label(this, title, UI.INK, UI.T3);
        lab.setPadding(0, dp(12), 0, dp(4));
        s.addView(lab);
        return s;
    }

    private LinearLayout row() {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setMinimumHeight(dp(68));
        return r;
    }

    private LinearLayout.LayoutParams grow() {
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    }

    private LinearLayout labels(String title, String subtitle) {
        LinearLayout l = column();
        l.addView(UI.text(this, title, 16, UI.INK, UI.BOLD));
        TextView s = UI.text(this, subtitle, 13, UI.T3, UI.REG);
        s.setPadding(0, dp(3), 0, 0);
        l.addView(s);
        return l;
    }
}

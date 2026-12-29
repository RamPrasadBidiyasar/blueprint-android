package com.blueprint.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Design tokens and view factories. Mirrors design/DESIGN-SYSTEM.md. */
public final class UI {
    private UI() {}

    // Colours. Set by paint() before a screen is built, so views must read them when they are created.
    /** True while the dark palette is in use. */
    public static boolean DARK;
    public static int BG;          // ground
    public static int S1;          // surface: tiles and figures
    public static int S2;          // sunken
    public static int S3;          // faint rule, progress track
    public static int LINE;        // hairline
    public static int INK;         // titles, and the fill of main buttons
    public static int T2;          // body
    public static int T3;          // muted labels
    public static int ACCENT_P;    // main button while pressed
    public static int ON_ACCENT;   // text on a main button
    public static int THUMB;       // switch thumb when off
    public static int GOOD;
    public static int BAD;
    public static int INFO;

    static {
        paint(false);
    }

    /** Switches between paper (light) and warm charcoal (dark). Keep in step with reader.css. */
    public static void paint(boolean dark) {
        DARK = dark;
        BG = dark ? 0xFF171614 : 0xFFFAF9F6;
        S1 = dark ? 0xFF201F1C : 0xFFFFFFFF;
        S2 = dark ? 0xFF2B2926 : 0xFFEFEDE7;
        S3 = dark ? 0xFF38352F : 0xFFE4E1DA;
        LINE = dark ? 0xFF403D37 : 0xFFD8D4CB;
        INK = dark ? 0xFFECE8DF : 0xFF17171A;
        T2 = dark ? 0xFFD0CBC1 : 0xFF33333A;
        T3 = dark ? 0xFFA39D92 : 0xFF5E5E66;
        ACCENT_P = dark ? 0xFFCFCABF : 0xFF33333A;
        ON_ACCENT = BG;
        THUMB = dark ? T3 : S1;
        GOOD = dark ? 0xFF74C99D : 0xFF1E7B4F;
        BAD = dark ? 0xFFF28B86 : 0xFFBE1E2D;
        INFO = dark ? 0xFF9DAAFF : 0xFF3B4FD8;
    }

    // Type: the phone's own sans (Roboto) for everything that is read, serif for big titles and
    // numbers, mono for labels. Serif and mono are replaced by the bundled faces in load().
    public static Typeface SERIF = Typeface.create("serif", Typeface.NORMAL);
    public static Typeface REG = Typeface.create("sans-serif", Typeface.NORMAL);
    public static Typeface MED = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    public static Typeface BOLD = Typeface.create("sans-serif", Typeface.BOLD);
    public static Typeface MONO = Typeface.create("monospace", Typeface.BOLD);

    public static final float RADIUS = 3f;

    private static boolean fontsLoaded;

    /**
     * Swaps in the bundled fonts: Fraunces and JetBrains Mono. If any
     * face fails to load the system fonts above stay in use, so the app never breaks over type.
     */
    public static synchronized void load(Context c) {
        if (fontsLoaded) return;
        try {
            android.content.res.Resources r = c.getApplicationContext().getResources();
            Typeface serif = r.getFont(com.blueprint.R.font.fraunces);
            Typeface mono = r.getFont(com.blueprint.R.font.jetbrains_mono);
            SERIF = serif;
            MONO = mono;
            fontsLoaded = true;
        } catch (RuntimeException e) {
            // keep the system fonts
        }
    }

    public static int dp(Context c, float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, c.getResources().getDisplayMetrics()));
    }

    public static boolean animationsOn() {
        return ValueAnimator.areAnimatorsEnabled();
    }

    public static TextView text(Context c, CharSequence s, float sp, int color, Typeface tf) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        t.setTypeface(tf);
        t.setIncludeFontPadding(false);
        return t;
    }

    /** Tracked uppercase mono label. */
    public static TextView caption(Context c, String s, int color) {
        TextView t = text(c, s.toUpperCase(), 12, color, MONO);
        t.setLetterSpacing(0.12f);
        return t;
    }

    /** A 6dp square marker followed by a tracked mono label. */
    public static LinearLayout label(Context c, String s, int markerColor, int textColor) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        View square = new View(c);
        square.setBackgroundColor(markerColor);
        row.addView(square, new LinearLayout.LayoutParams(dp(c, 6), dp(c, 6)));
        TextView t = caption(c, s, textColor);
        t.setPadding(dp(c, 8), 0, 0, 0);
        row.addView(t);
        return row;
    }

    public static View rule(Context c, float heightDp, int color) {
        View v = new View(c);
        v.setBackgroundColor(color);
        v.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(c, heightDp))));
        return v;
    }

    /** Two 1dp ink lines, 2dp apart: sits under a screen title. */
    public static LinearLayout doubleRule(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        l.addView(rule(c, 1, INK));
        View gap = new View(c);
        l.addView(gap, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(c, 2)));
        l.addView(rule(c, 1, INK));
        return l;
    }

    public static GradientDrawable rr(Context c, int fill, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(c, radiusDp));
        return g;
    }

    public static GradientDrawable outline(Context c, int fill, int stroke, float strokeDp, float radiusDp) {
        GradientDrawable g = rr(c, fill, radiusDp);
        g.setStroke(Math.max(1, dp(c, strokeDp)), stroke);
        return g;
    }

    public static Drawable press(Drawable normal, Drawable pressed) {
        StateListDrawable s = new StateListDrawable();
        s.addState(new int[]{android.R.attr.state_pressed}, pressed);
        s.addState(new int[]{}, normal);
        return s;
    }

    /** Ink button (primary) or ink-outlined button (secondary), centred label. */
    public static TextView pill(Context c, String label, boolean primary) {
        TextView t = text(c, label, 17, primary ? ON_ACCENT : INK, BOLD);
        t.setGravity(Gravity.CENTER);
        Drawable norm = primary ? rr(c, INK, RADIUS) : outline(c, 0, INK, 1f, RADIUS);
        Drawable pressed = primary ? rr(c, ACCENT_P, RADIUS) : outline(c, S2, INK, 1f, RADIUS);
        t.setBackground(press(norm, pressed));
        t.setClickable(true);
        pressable(t);
        t.setHeight(dp(c, 56));
        t.setPadding(dp(c, 20), 0, dp(c, 20), 0);
        return t;
    }

    /** Primary ink button with the label on the left and a mono count on the right. */
    public static LinearLayout action(Context c, String label, String trailing) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(press(rr(c, INK, RADIUS), rr(c, ACCENT_P, RADIUS)));
        row.setClickable(true);
        pressable(row);
        row.setPadding(dp(c, 20), 0, dp(c, 20), 0);
        row.setMinimumHeight(dp(c, 56));
        TextView l = text(c, label, 17, ON_ACCENT, BOLD);
        row.addView(l, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (trailing != null) {
            TextView r = text(c, trailing.toUpperCase(), 12, LINE, MONO);
            r.setLetterSpacing(0.06f);
            row.addView(r);
        }
        return row;
    }

    /** White tile with a hairline border and 3dp corners. */
    public static GradientDrawable card(Context c) {
        return outline(c, S1, LINE, 1f, RADIUS);
    }

    /** Gentle press feedback: the view shrinks a little while a finger is down and springs back. */
    public static void pressable(final View v) {
        v.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View view, android.view.MotionEvent e) {
                if (!animationsOn()) return false;
                switch (e.getActionMasked()) {
                    case android.view.MotionEvent.ACTION_DOWN:
                        view.animate().scaleX(0.97f).scaleY(0.97f).setDuration(90).setInterpolator(new DecelerateInterpolator()).start();
                        break;
                    case android.view.MotionEvent.ACTION_UP:
                    case android.view.MotionEvent.ACTION_CANCEL:
                        view.animate().scaleX(1f).scaleY(1f).setDuration(260)
                                .setInterpolator(new android.view.animation.OvershootInterpolator(2.2f)).start();
                        break;
                    default:
                        break;
                }
                return false;   // let the click through
            }
        });
    }

    /** Children rise and fade in one after another. */
    public static void stagger(ViewGroup parent, long startMs, long stepMs) {
        int n = parent.getChildCount();
        for (int i = 0; i < n; i++) {
            fadeRise(parent.getChildAt(i), startMs + Math.min(i, 12) * stepMs);
        }
    }

    /** Counts a number up from zero. */
    public static void countUp(final TextView t, final int to, long durationMs) {
        if (!animationsOn() || to <= 0) {
            t.setText(String.valueOf(to));
            return;
        }
        t.setText("0");
        ValueAnimator a = ValueAnimator.ofInt(0, to);
        a.setDuration(durationMs);
        a.setStartDelay(150);
        a.setInterpolator(new DecelerateInterpolator(1.6f));
        a.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator anim) {
                t.setText(String.valueOf(anim.getAnimatedValue()));
            }
        });
        a.start();
    }

    /** Soft rise and fade used when screen content first appears. */
    public static void fadeRise(View v, long delayMs) {
        if (v == null) return;
        if (!animationsOn()) {
            v.setAlpha(1f);
            v.setTranslationY(0f);
            return;
        }
        v.setAlpha(0f);
        v.setTranslationY(dp(v.getContext(), 14));
        v.animate().alpha(1f).translationY(0f).setStartDelay(Math.max(0, delayMs)).setDuration(320)
                .setInterpolator(new DecelerateInterpolator(1.4f)).start();
    }

    public static void fadeIn(View v) {
        if (!animationsOn()) {
            v.setAlpha(1f);
            return;
        }
        v.setAlpha(0f);
        v.animate().alpha(1f).setDuration(200).setInterpolator(new DecelerateInterpolator()).start();
    }
}

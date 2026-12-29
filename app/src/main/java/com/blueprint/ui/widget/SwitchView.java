package com.blueprint.ui.widget;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;
import com.blueprint.ui.UI;

public class SwitchView extends View {
    public interface Listener {
        void onChanged(boolean checked);
    }

    private boolean checked;
    private float progress;
    private Listener listener;
    private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint thumb = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();

    public SwitchView(Context c, boolean initial) {
        super(c);
        checked = initial;
        progress = initial ? 1f : 0f;
        setClickable(true);
        setContentDescription(initial ? "On" : "Off");
        int v = UI.dp(c, 8);
        setPadding(UI.dp(c, 4), v, UI.dp(c, 4), v);
        setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View view) {
                set(!checked);
                if (listener != null) listener.onChanged(checked);
            }
        });
    }

    public void setListener(Listener l) {
        listener = l;
    }

    private void set(boolean on) {
        checked = on;
        setContentDescription(on ? "On" : "Off");
        if (!UI.animationsOn()) {
            progress = on ? 1f : 0f;
            invalidate();
            return;
        }
        ValueAnimator a = ValueAnimator.ofFloat(progress, on ? 1f : 0f);
        a.setDuration(180);
        a.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator anim) {
                progress = (Float) anim.getAnimatedValue();
                invalidate();
            }
        });
        a.start();
    }

    @Override
    protected void onMeasure(int w, int h) {
        setMeasuredDimension(UI.dp(getContext(), 52) + getPaddingLeft() + getPaddingRight(),
                UI.dp(getContext(), 32) + getPaddingTop() + getPaddingBottom());
    }

    @Override
    protected void onDraw(Canvas c) {
        float l = getPaddingLeft();
        float t = getPaddingTop();
        float w = getWidth() - l - getPaddingRight();
        float h = getHeight() - t - getPaddingBottom();
        float r = h / 2f;
        track.setColor(blend(UI.LINE, UI.INK, progress));
        rect.set(l, t, l + w, t + h);
        c.drawRoundRect(rect, r, r, track);
        float pad = UI.dp(getContext(), 3);
        float tr = r - pad;
        float cx = (l + pad + tr) + ((l + w - pad - tr) - (l + pad + tr)) * progress;
        thumb.setColor(blend(UI.THUMB, UI.ON_ACCENT, progress));
        c.drawCircle(cx, t + h / 2f, tr, thumb);
    }

    private static int blend(int a, int b, float f) {
        return Color.argb(
                (int) (Color.alpha(a) + (Color.alpha(b) - Color.alpha(a)) * f),
                (int) (Color.red(a) + (Color.red(b) - Color.red(a)) * f),
                (int) (Color.green(a) + (Color.green(b) - Color.green(a)) * f),
                (int) (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * f));
    }
}

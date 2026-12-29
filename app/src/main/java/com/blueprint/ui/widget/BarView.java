package com.blueprint.ui.widget;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import com.blueprint.ui.UI;

/** Thin square-ended progress bar: a faint track with an ink fill that glides to its value. */
public class BarView extends View {
    private float fraction;
    private ValueAnimator anim;
    private final Paint paint = new Paint();

    public BarView(Context c) {
        super(c);
    }

    public void setFraction(float f) {
        float target = Math.max(0f, Math.min(1f, f));
        if (anim != null) anim.cancel();
        if (!UI.animationsOn() || !isAttachedToWindow() || Math.abs(target - fraction) < 0.001f) {
            fraction = target;
            invalidate();
            return;
        }
        anim = ValueAnimator.ofFloat(fraction, target);
        anim.setDuration(380);
        anim.setInterpolator(new DecelerateInterpolator(1.5f));
        anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator a) {
                fraction = (Float) a.getAnimatedValue();
                invalidate();
            }
        });
        anim.start();
    }

    @Override
    protected void onDraw(Canvas c) {
        paint.setColor(UI.S3);
        c.drawRect(0, 0, getWidth(), getHeight(), paint);
        if (fraction <= 0f) return;
        paint.setColor(UI.INK);
        c.drawRect(0, 0, getWidth() * fraction, getHeight(), paint);
    }
}

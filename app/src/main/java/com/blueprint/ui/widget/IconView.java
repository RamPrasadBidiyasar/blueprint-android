package com.blueprint.ui.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

/** Small line icons drawn on a 24-unit grid. */
public class IconView extends View {
    public static final int CHEV_R = 0, CHEV_L = 1, CLOSE = 2, LIBRARY = 3, SLIDERS = 4, CHECK = 5, PLAY = 6;

    private int type;
    private int color;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();

    public IconView(Context c, int type, int color) {
        super(c);
        this.type = type;
        this.color = color;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
    }

    private void line(Canvas c, float s, float x1, float y1, float x2, float y2) {
        c.drawLine(x1 * s, y1 * s, x2 * s, y2 * s, p);
    }

    private void poly(Canvas c, float s, float... pts) {
        path.reset();
        path.moveTo(pts[0] * s, pts[1] * s);
        for (int i = 2; i < pts.length; i += 2) path.lineTo(pts[i] * s, pts[i + 1] * s);
        c.drawPath(path, p);
    }

    @Override
    protected void onDraw(Canvas c) {
        float s = Math.min(getWidth(), getHeight()) / 24f;
        p.setColor(color);
        p.setStrokeWidth(1.75f * s);
        switch (type) {
            case CHEV_R:
                poly(c, s, 9, 6, 15, 12, 9, 18);
                break;
            case CHEV_L:
                poly(c, s, 15, 6, 9, 12, 15, 18);
                break;
            case CLOSE:
                line(c, s, 6, 6, 18, 18);
                line(c, s, 18, 6, 6, 18);
                break;
            case LIBRARY:
                // three stacked cards
                poly(c, s, 7, 5, 17, 5);
                poly(c, s, 5, 9, 19, 9);
                c.drawRoundRect(3 * s, 12 * s, 21 * s, 20 * s, 2.5f * s, 2.5f * s, p);
                break;
            case SLIDERS:
                line(c, s, 4, 7, 13, 7);
                line(c, s, 17, 7, 20, 7);
                c.drawCircle(15 * s, 7 * s, 2 * s, p);
                line(c, s, 4, 17, 7, 17);
                line(c, s, 11, 17, 20, 17);
                c.drawCircle(9 * s, 17 * s, 2 * s, p);
                break;
            case CHECK:
                poly(c, s, 5, 12, 10, 17, 20, 7);
                break;
            case PLAY:
                path.reset();
                path.moveTo(8 * s, 5 * s);
                path.lineTo(19 * s, 12 * s);
                path.lineTo(8 * s, 19 * s);
                path.close();
                p.setStyle(Paint.Style.FILL);
                c.drawPath(path, p);
                p.setStyle(Paint.Style.STROKE);
                break;
            default:
                break;
        }
    }
}

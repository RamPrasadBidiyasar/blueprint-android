package com.blueprint.ui;

import android.app.Activity;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.blueprint.data.Store;
import com.blueprint.ui.widget.IconView;

public abstract class BaseActivity extends Activity {

    private boolean dark;

    /** Applies the reader's Light or Dark choice. With Auto the phone's own setting is left alone. */
    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(base);
        int theme = new Store(base).theme();
        if (theme == Store.THEME_AUTO) return;
        Configuration c = new Configuration();
        c.fontScale = 0;   // 0 means "not set", so the phone's text size still applies
        c.uiMode = theme == Store.THEME_DARK ? Configuration.UI_MODE_NIGHT_YES : Configuration.UI_MODE_NIGHT_NO;
        applyOverrideConfiguration(c);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        dark = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        UI.paint(dark);
        super.onCreate(savedInstanceState);
        UI.load(this);
    }

    /** The theme may have been changed on another screen while this one was in the background. */
    @Override
    protected void onResume() {
        super.onResume();
        if (dark != UI.DARK) recreate();
    }

    /** Shows {@code content} edge to edge, padded by the system bars. */
    protected void show(final View content) {
        FrameLayout host = new FrameLayout(this);
        host.setBackgroundColor(UI.BG);
        host.addView(content, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        host.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override
            public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                content.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                        insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
                return insets;
            }
        });
        setContentView(host);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);
        int flags = View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
        // Light ground: dark status and navigation icons.
        if (!UI.DARK) flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        host.setSystemUiVisibility(flags);
    }

    protected LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    protected int dp(float v) {
        return UI.dp(this, v);
    }

    /** A 48dp tappable icon with a content description. */
    protected View iconButton(int type, String description, View.OnClickListener onClick) {
        FrameLayout btn = new FrameLayout(this);
        btn.addView(new IconView(this, type, UI.INK), new FrameLayout.LayoutParams(dp(24), dp(24), Gravity.CENTER));
        btn.setClickable(true);
        btn.setContentDescription(description);
        btn.setOnClickListener(onClick);
        UI.pressable(btn);
        return btn;
    }

    /**
     * Screen header: optional back arrow, serif title, trailing icon buttons. A non-empty title is
     * underlined with the double rule; an empty one gives just the back arrow.
     */
    protected LinearLayout topBar(String title, boolean back, View... trailing) {
        LinearLayout wrap = column();
        wrap.setPadding(dp(back ? 8 : 24), dp(8), dp(trailing.length > 0 ? 12 : 24), 0);

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL | Gravity.BOTTOM);
        if (back) {
            bar.addView(iconButton(IconView.CHEV_L, "Back", new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    finish();
                }
            }), new LinearLayout.LayoutParams(dp(48), dp(48)));
        }
        TextView t = UI.text(this, title, 36, UI.INK, UI.SERIF);
        t.setLetterSpacing(-0.01f);
        t.setPadding(back ? dp(4) : 0, 0, 0, dp(4));
        bar.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        for (View v : trailing) bar.addView(v, new LinearLayout.LayoutParams(dp(48), dp(48)));
        wrap.addView(bar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(56)));

        if (!title.isEmpty()) {
            LinearLayout rule = UI.doubleRule(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = dp(8);
            lp.leftMargin = dp(back ? 16 : 0);
            lp.rightMargin = dp(trailing.length > 0 ? 12 : 0);
            wrap.addView(rule, lp);
        }
        return wrap;
    }
}

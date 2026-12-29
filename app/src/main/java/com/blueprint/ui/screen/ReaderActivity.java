package com.blueprint.ui.screen;

import android.annotation.SuppressLint;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.blueprint.ui.BaseActivity;
import com.blueprint.ui.UI;
import com.blueprint.ui.widget.BarView;
import com.blueprint.ui.widget.IconView;

/** A page from {@code LessonHtml} under a slim bar with a back arrow and reading progress. */
public abstract class ReaderActivity extends BaseActivity {
    private WebView web;
    private BarView progress;

    @SuppressLint({"SetJavaScriptEnabled", "AddJavascriptInterface"})
    protected void showPage(String label, String html) {
        LinearLayout root = column();
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(8), 0, dp(24), 0);
        bar.addView(iconButton(IconView.CHEV_L, "Back", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        }), new LinearLayout.LayoutParams(dp(48), dp(48)));
        TextView t = UI.caption(this, label, UI.T3);
        t.setSingleLine(true);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        bar.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        root.addView(bar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52)));
        progress = new BarView(this);
        root.addView(progress, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(2)));

        destroyPage();
        web = new WebView(this);
        web.setBackgroundColor(UI.BG);
        web.setVerticalScrollBarEnabled(false);
        web.setOverScrollMode(View.OVER_SCROLL_NEVER);
        web.getSettings().setJavaScriptEnabled(true);
        web.addJavascriptInterface(new Bridge(), "App");
        web.loadDataWithBaseURL("file:///android_asset/", html, "text/html", "utf-8", null);
        root.addView(web, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        show(root);
    }

    /** Where to reopen the page, 0 to 100. */
    protected int startPosition() {
        return 0;
    }

    protected void onProgress(int percent) {}

    protected abstract void onAnswer(String lessonId, boolean right);

    protected abstract void onDone();

    protected void onUndo() {}

    protected void onOpenLesson(String lessonId) {}

    private void destroyPage() {
        if (web == null) return;
        if (web.getParent() != null) ((ViewGroup) web.getParent()).removeView(web);
        web.destroy();
        web = null;
    }

    @Override
    protected void onDestroy() {
        destroyPage();
        super.onDestroy();
    }

    /** Called from reader.js on a WebView thread; everything moves to the main thread. */
    private final class Bridge {
        private final int start = startPosition();

        @JavascriptInterface
        public int position() {
            return start;
        }

        @JavascriptInterface
        public void progress(final int percent) {
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    progress.setFraction(percent / 100f);
                    onProgress(percent);
                }
            });
        }

        @JavascriptInterface
        public void answer(final String lessonId, final boolean right) {
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    onAnswer(lessonId, right);
                }
            });
        }

        @JavascriptInterface
        public void done() {
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    onDone();
                }
            });
        }

        @JavascriptInterface
        public void undo() {
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    onUndo();
                }
            });
        }

        @JavascriptInterface
        public void open(final String lessonId) {
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    onOpenLesson(lessonId);
                }
            });
        }
    }
}

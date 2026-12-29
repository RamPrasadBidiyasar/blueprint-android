package com.blueprint.ui.screen;

import android.os.Bundle;
import android.widget.Toast;
import com.blueprint.data.Course;
import com.blueprint.data.LessonHtml;
import com.blueprint.data.Store;
import com.blueprint.model.Lesson;
import com.blueprint.sched.Plan;
import com.blueprint.util.Days;
import com.blueprint.ui.UI;
import java.util.List;

/** Up to five questions from lessons already read, weakest first. Each answer is saved straight away. */
public class QuickCheckActivity extends ReaderActivity {
    private int right;
    private int answered;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        long today = Days.epochDay(System.currentTimeMillis());
        List<Lesson> due = Plan.quickCheck(Course.lessons(this), new Store(this).states(), today);
        if (due.isEmpty()) {
            finish();
            return;
        }
        showPage("Quick check", LessonHtml.quickCheck(due, today, UI.DARK));
    }

    @Override
    protected void onAnswer(String lessonId, boolean ok) {
        new Store(this).markChecked(lessonId, ok, System.currentTimeMillis());
        answered++;
        if (ok) right++;
    }

    @Override
    protected void onOpenLesson(String lessonId) {
        startActivity(LessonActivity.open(this, Course.lesson(this, lessonId)));
    }

    @Override
    protected void onDone() {
        if (answered > 0) Toast.makeText(this, right + " of " + answered + " right", Toast.LENGTH_SHORT).show();
        finish();
    }
}

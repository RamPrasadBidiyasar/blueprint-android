package com.blueprint.alarm;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import com.blueprint.R;
import com.blueprint.data.Course;
import com.blueprint.data.Store;
import com.blueprint.model.Lesson;
import com.blueprint.sched.Plan;
import com.blueprint.ui.screen.MainActivity;
import com.blueprint.util.Days;

public class ReminderReceiver extends BroadcastReceiver {
    private static final String CHANNEL = "daily";

    @Override
    public void onReceive(Context context, Intent intent) {
        // Arm tomorrow first so a failure below can never end the chain.
        Reminder.schedule(context);

        Store store = new Store(context);
        long now = System.currentTimeMillis();
        if (store.readOn(Days.epochDay(now)) >= store.goal()) return;
        Lesson next = Plan.next(Course.lessons(context), store.states(), store.lastOpened());
        if (next == null) return;

        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        nm.createNotificationChannel(new NotificationChannel(CHANNEL, "Daily reminder", NotificationManager.IMPORTANCE_DEFAULT));

        PendingIntent open = PendingIntent.getActivity(context, 0, new Intent(context, MainActivity.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification n = new Notification.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_stat_blueprint)
                .setContentTitle(next.title)
                .setContentText("Your next lesson, " + next.minutes + " minutes.")
                .setContentIntent(open)
                .setAutoCancel(true)
                .build();
        nm.notify(1, n);
    }
}

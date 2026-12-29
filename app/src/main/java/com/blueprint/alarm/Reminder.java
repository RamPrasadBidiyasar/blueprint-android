package com.blueprint.alarm;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import com.blueprint.data.Store;
import java.util.Calendar;

/** One daily "next lesson" notification, scheduled as a single inexact alarm at a time. */
public final class Reminder {
    private Reminder() {}

    public static final String ACTION = "com.blueprint.REMINDER";

    /** (Re)arms the next reminder, or cancels it when reminders are off. */
    public static void schedule(Context context) {
        Context app = context.getApplicationContext();
        AlarmManager am = (AlarmManager) app.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        PendingIntent pi = intent(app);
        am.cancel(pi);
        Store store = new Store(app);
        if (!store.reminderOn()) return;
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextTrigger(store.reminderMinute(), System.currentTimeMillis()), pi);
    }

    /** Next time the clock shows {@code minuteOfDay}, today if still ahead, otherwise tomorrow. */
    static long nextTrigger(int minuteOfDay, long now) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(now);
        c.set(Calendar.HOUR_OF_DAY, minuteOfDay / 60);
        c.set(Calendar.MINUTE, minuteOfDay % 60);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        if (c.getTimeInMillis() <= now) c.add(Calendar.DAY_OF_YEAR, 1);
        return c.getTimeInMillis();
    }

    private static PendingIntent intent(Context app) {
        Intent i = new Intent(app, ReminderReceiver.class).setAction(ACTION);
        return PendingIntent.getBroadcast(app, 1, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}

package ir.carcare.app;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import java.util.Calendar;

/** Schedules a daily reminder check with AlarmManager. No exact-alarm permission is required. */
public final class ReminderScheduler {

    private ReminderScheduler() {}

    private static final int REQUEST_CODE = 4201;
    private static final int CHECK_HOUR = 9;

    private static PendingIntent pendingIntent(Context ctx) {
        Intent intent = new Intent(ctx.getApplicationContext(), ReminderReceiver.class);
        intent.setAction(ReminderReceiver.ACTION_CHECK);
        return PendingIntent.getBroadcast(ctx.getApplicationContext(), REQUEST_CODE, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    public static void scheduleNext(Context ctx) {
        if (!Prefs.notificationsEnabled(ctx)) {
            cancel(ctx);
            return;
        }
        AlarmManager am = (AlarmManager) ctx.getApplicationContext().getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        Calendar next = Calendar.getInstance();
        next.set(Calendar.HOUR_OF_DAY, CHECK_HOUR);
        next.set(Calendar.MINUTE, 0);
        next.set(Calendar.SECOND, 0);
        next.set(Calendar.MILLISECOND, 0);
        if (next.getTimeInMillis() <= System.currentTimeMillis()) {
            next.add(Calendar.DAY_OF_YEAR, 1);
        }
        PendingIntent pi = pendingIntent(ctx);
        // Inexact, doze-friendly alarm: Android may delay it slightly to save battery.
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.getTimeInMillis(), pi);
    }

    public static void cancel(Context ctx) {
        AlarmManager am = (AlarmManager) ctx.getApplicationContext().getSystemService(Context.ALARM_SERVICE);
        if (am != null) am.cancel(pendingIntent(ctx));
    }
}

package ir.carcare.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Runs the daily reminder check and schedules the next one. */
public class ReminderReceiver extends BroadcastReceiver {

    public static final String ACTION_CHECK = "ir.carcare.app.action.CHECK_REMINDERS";

    @Override
    public void onReceive(Context context, Intent intent) {
        NotificationHelper.checkAndNotify(context);
        ReminderScheduler.scheduleNext(context);
    }
}

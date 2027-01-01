package ir.carcare.app;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import java.util.List;

/** Builds and posts Android notifications for upcoming, due and overdue items. */
public final class NotificationHelper {

    private NotificationHelper() {}

    public static final String CHANNEL_ID = "carcare_reminders";
    private static final String NOTIFIED_PREFS = "carcare_notified";

    public static void ensureChannels(Context ctx) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager nm = ctx.getSystemService(NotificationManager.class);
            if (nm == null) return;
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID, "یادآورهای CarCare", NotificationManager.IMPORTANCE_HIGH);
            channel.setDescription("یادآوری تعویض روغن، سرویس‌های دوره‌ای، بیمه، معاینه فنی و قطعات");
            channel.enableVibration(true);
            nm.createNotificationChannel(channel);
        }
    }

    public static boolean canPostNotifications(Context ctx) {
        if (!Prefs.notificationsEnabled(ctx)) return false;
        if (!NotificationManagerCompat.from(ctx).areNotificationsEnabled()) return false;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS)
                    == PackageManager.PERMISSION_GRANTED;
        }
        return true;
    }

    /** Checks all reminders and posts at most one notification per item and status per day. */
    public static void checkAndNotify(Context context) {
        Context ctx = context.getApplicationContext();
        ensureChannels(ctx);
        if (!canPostNotifications(ctx)) return;
        DbHelper db = DbHelper.get(ctx);
        List<Models.Car> cars = db.getCars();
        if (cars.isEmpty()) return;

        int today = JalaliDate.today();
        SharedPreferences notified = ctx.getSharedPreferences(NOTIFIED_PREFS, Context.MODE_PRIVATE);
        SharedPreferences.Editor ed = notified.edit();
        String day = String.valueOf(today);
        if (!day.equals(notified.getString("_day", ""))) {
            ed.clear();
            ed.putString("_day", day);
        }

        // Only the newest oil change of each car defines the next oil service.
        for (Models.Car car : cars) {
            Models.OilChange o = db.latestOil(car.id);
            if (o == null || !o.remindEnabled) continue;
            int status = ReminderLogic.status(o.nextDateJalali, o.nextOdometerKm, today,
                    car.odometerKm, o.remindBeforeDays, o.remindBeforeKm);
            if (isAlertStatus(status)) {
                String body = phrase(status) + " • " + Fmt.carTitle(car) + "\n"
                        + ReminderLogic.remainingSummary(ctx, o.nextDateJalali, o.nextOdometerKm, today, car.odometerKm);
                notifyOnce(ctx, ed, notified, "oil:" + o.id, status, "یادآوری تعویض روغن موتور", body);
            }
        }

        for (Models.ServiceRecord s : db.getServices(0)) {
            if (!s.remindEnabled) continue;
            Models.Car car = Ui.findCar(cars, s.carId);
            if (car == null) continue;
            int status = ReminderLogic.status(s.nextDateJalali, s.nextOdometerKm, today,
                    car.odometerKm, s.remindBeforeDays, s.remindBeforeKm);
            if (isAlertStatus(status)) {
                String body = phrase(status) + " • " + Fmt.carTitle(car) + "\n"
                        + ReminderLogic.remainingSummary(ctx, s.nextDateJalali, s.nextOdometerKm, today, car.odometerKm);
                notifyOnce(ctx, ed, notified, "service:" + s.id, status, "یادآوری " + s.title(), body);
            }
        }

        for (Models.Reminder r : db.getReminders()) {
            if (!r.enabled) continue;
            Models.Car car = r.carId > 0 ? Ui.findCar(cars, r.carId) : null;
            double odometer = car != null ? car.odometerKm : 0;
            int status = ReminderLogic.status(r.dueDateJalali, car != null ? r.dueOdometerKm : 0, today,
                    odometer, r.remindBeforeDays, r.remindBeforeKm);
            if (isAlertStatus(status)) {
                String body = phrase(status) + (car != null ? " • " + Fmt.carTitle(car) : "") + "\n"
                        + ReminderLogic.remainingSummary(ctx, r.dueDateJalali, car != null ? r.dueOdometerKm : 0, today, odometer);
                notifyOnce(ctx, ed, notified, "reminder:" + r.id, status, "یادآوری " + r.title, body);
            }
        }
        ed.apply();
    }

    private static boolean isAlertStatus(int status) {
        return status == ReminderLogic.UPCOMING || status == ReminderLogic.DUE || status == ReminderLogic.OVERDUE;
    }

    private static String phrase(int status) {
        if (status == ReminderLogic.OVERDUE) return "از موعد گذشته است";
        if (status == ReminderLogic.DUE) return "به موعد رسیده است";
        return "نزدیک موعد است";
    }

    private static void notifyOnce(Context ctx, SharedPreferences.Editor ed, SharedPreferences notified,
                                   String sourceKey, int status, String title, String body) {
        String key = sourceKey + ":" + status;
        if (notified.getBoolean(key, false)) return;
        ed.putBoolean(key, true);
        int id = Math.abs((sourceKey + ":" + status).hashCode());
        if (id == 0) id = 4202;

        Intent open = new Intent(ctx, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pi = PendingIntent.getActivity(ctx, id, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder b = new NotificationCompat.Builder(ctx, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_bell)
                .setColor(ContextCompat.getColor(ctx, R.color.primary))
                .setContentTitle(title)
                .setContentText(body.replace("\n", " • "))
                .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setAutoCancel(true)
                .setContentIntent(pi);
        try {
            NotificationManagerCompat.from(ctx).notify(id, b.build());
        } catch (SecurityException ignored) {
            // Permission was revoked between the check and notify().
        }
    }
}

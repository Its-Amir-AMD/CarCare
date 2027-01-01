package ir.carcare.app;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;

/** App settings stored locally in SharedPreferences. */
public final class Prefs {

    private Prefs() {}

    private static final String FILE = "carcare_prefs";
    public static final String THEME_SYSTEM = "system";
    public static final String THEME_LIGHT = "light";
    public static final String THEME_DARK = "dark";
    public static final String CURRENCY_TOMAN = "toman";
    public static final String CURRENCY_RIAL = "rial";
    public static final String DISTANCE_KM = "km";
    public static final String DISTANCE_MI = "mi";

    private static SharedPreferences sp(Context ctx) {
        return ctx.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public static String theme(Context ctx) {
        String t = sp(ctx).getString("theme", THEME_LIGHT);
        if (!THEME_SYSTEM.equals(t) && !THEME_DARK.equals(t)) t = THEME_LIGHT;
        return t;
    }

    public static void setTheme(Context ctx, String value) {
        sp(ctx).edit().putString("theme", value).apply();
    }

    public static int nightMode(String theme) {
        if (THEME_DARK.equals(theme)) return AppCompatDelegate.MODE_NIGHT_YES;
        if (THEME_SYSTEM.equals(theme)) return AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
        return AppCompatDelegate.MODE_NIGHT_NO;
    }

    public static void applyTheme(Context ctx) {
        AppCompatDelegate.setDefaultNightMode(nightMode(theme(ctx)));
    }

    public static String currency(Context ctx) {
        return sp(ctx).getString("currency", CURRENCY_TOMAN);
    }

    public static void setCurrency(Context ctx, String value) {
        sp(ctx).edit().putString("currency", CURRENCY_RIAL.equals(value) ? CURRENCY_RIAL : CURRENCY_TOMAN).apply();
    }

    public static boolean isRial(Context ctx) {
        return CURRENCY_RIAL.equals(currency(ctx));
    }

    public static String distance(Context ctx) {
        return sp(ctx).getString("distance", DISTANCE_KM);
    }

    public static void setDistance(Context ctx, String value) {
        sp(ctx).edit().putString("distance", DISTANCE_MI.equals(value) ? DISTANCE_MI : DISTANCE_KM).apply();
    }

    public static boolean isMiles(Context ctx) {
        return DISTANCE_MI.equals(distance(ctx));
    }

    public static boolean notificationsEnabled(Context ctx) {
        return sp(ctx).getBoolean("notifications", true);
    }

    public static void setNotificationsEnabled(Context ctx, boolean enabled) {
        sp(ctx).edit().putBoolean("notifications", enabled).apply();
    }

    public static boolean askedNotificationPermission(Context ctx) {
        return sp(ctx).getBoolean("asked_notif", false);
    }

    public static void setAskedNotificationPermission(Context ctx, boolean asked) {
        sp(ctx).edit().putBoolean("asked_notif", asked).apply();
    }

    public static long selectedCar(Context ctx) {
        return sp(ctx).getLong("selected_car", 0L);
    }

    public static void setSelectedCar(Context ctx, long carId) {
        sp(ctx).edit().putLong("selected_car", carId).apply();
    }

    public static void replaceSettings(Context ctx, String theme, String currency, String distance, boolean notifications) {
        sp(ctx).edit()
                .putString("theme", theme)
                .putString("currency", currency)
                .putString("distance", distance)
                .putBoolean("notifications", notifications)
                .apply();
    }
}

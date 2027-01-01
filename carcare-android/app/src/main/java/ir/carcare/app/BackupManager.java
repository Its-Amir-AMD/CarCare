package ir.carcare.app;

import android.content.Context;
import android.util.Base64;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Complete JSON backup of the local database, settings and images.
 * Export/import uses Android's Storage Access Framework, so no storage permission is needed.
 */
public final class BackupManager {

    private BackupManager() {}

    public static final String APP_TAG = "CarCare";
    public static final int SCHEMA = 1;

    public static class BackupData {
        public List<Models.Car> cars = new ArrayList<>();
        public List<Models.OilChange> oils = new ArrayList<>();
        public List<Models.ServiceRecord> services = new ArrayList<>();
        public List<Models.Reminder> reminders = new ArrayList<>();
        public Map<String, String> imagesBase64 = new LinkedHashMap<>();
        public String theme;
        public String currency;
        public String distance;
        public Boolean notifications;
    }

    public static void export(Context ctx, OutputStream out) throws IOException {
        try {
            DbHelper db = DbHelper.get(ctx);
            JSONObject root = new JSONObject();
            root.put("app", APP_TAG);
            root.put("schema", SCHEMA);
            root.put("versionName", BuildConfig.VERSION_NAME);
            root.put("exportedAt", System.currentTimeMillis());
            root.put("exportedAtJalali", JalaliDate.formatNumeric(JalaliDate.today()));

            JSONObject settings = new JSONObject();
            settings.put("theme", Prefs.theme(ctx));
            settings.put("currency", Prefs.currency(ctx));
            settings.put("distance", Prefs.distance(ctx));
            settings.put("notifications", Prefs.notificationsEnabled(ctx));
            root.put("settings", settings);

            JSONArray cars = new JSONArray();
            for (Models.Car c : db.getCars()) {
                JSONObject o = new JSONObject();
                o.put("id", c.id);
                o.put("name", c.name);
                o.put("brand", c.brand);
                o.put("model", c.model);
                o.put("trim", c.trim);
                o.put("year", c.year);
                o.put("plate", c.plate);
                o.put("odometer_km", c.odometerKm);
                o.put("engine_cc", c.engineCc);
                o.put("fuel_type", c.fuelType);
                o.put("image_file", c.imageFile);
                o.put("created_at", c.createdAt);
                cars.put(o);
            }
            root.put("cars", cars);

            JSONArray oils = new JSONArray();
            for (Models.OilChange c : db.getOilChanges(0)) {
                JSONObject o = new JSONObject();
                o.put("id", c.id);
                o.put("car_id", c.carId);
                o.put("date_jalali", c.dateJalali);
                o.put("odometer_km", c.odometerKm);
                o.put("oil_brand", c.oilBrand);
                o.put("oil_name", c.oilName);
                o.put("viscosity", c.viscosity);
                o.put("standard", c.standard);
                o.put("oil_liters", c.oilLiters);
                o.put("filter_changed", c.filterChanged);
                o.put("filter_brand", c.filterBrand);
                o.put("oil_cost", c.oilCost);
                o.put("filter_cost", c.filterCost);
                o.put("labor_cost", c.laborCost);
                o.put("workshop", c.workshop);
                o.put("notes", c.notes);
                o.put("invoice_image", c.invoiceImage);
                o.put("interval_km", c.intervalKm);
                o.put("interval_months", c.intervalMonths);
                o.put("next_date_jalali", c.nextDateJalali);
                o.put("next_odometer_km", c.nextOdometerKm);
                o.put("remind_enabled", c.remindEnabled);
                o.put("remind_before_days", c.remindBeforeDays);
                o.put("remind_before_km", c.remindBeforeKm);
                o.put("created_at", c.createdAt);
                oils.put(o);
            }
            root.put("oil_changes", oils);

            JSONArray services = new JSONArray();
            for (Models.ServiceRecord c : db.getServices(0)) {
                JSONObject o = new JSONObject();
                o.put("id", c.id);
                o.put("car_id", c.carId);
                o.put("type", c.type);
                o.put("custom_type", c.customType);
                o.put("date_jalali", c.dateJalali);
                o.put("odometer_km", c.odometerKm);
                o.put("cost", c.cost);
                o.put("notes", c.notes);
                o.put("interval_km", c.intervalKm);
                o.put("interval_months", c.intervalMonths);
                o.put("next_date_jalali", c.nextDateJalali);
                o.put("next_odometer_km", c.nextOdometerKm);
                o.put("remind_enabled", c.remindEnabled);
                o.put("remind_before_days", c.remindBeforeDays);
                o.put("remind_before_km", c.remindBeforeKm);
                o.put("created_at", c.createdAt);
                services.put(o);
            }
            root.put("services", services);

            JSONArray reminders = new JSONArray();
            for (Models.Reminder c : db.getReminders()) {
                JSONObject o = new JSONObject();
                o.put("id", c.id);
                o.put("car_id", c.carId);
                o.put("type", c.type);
                o.put("title", c.title);
                o.put("due_date_jalali", c.dueDateJalali);
                o.put("due_odometer_km", c.dueOdometerKm);
                o.put("notes", c.notes);
                o.put("enabled", c.enabled);
                o.put("remind_before_days", c.remindBeforeDays);
                o.put("remind_before_km", c.remindBeforeKm);
                o.put("created_at", c.createdAt);
                reminders.put(o);
            }
            root.put("reminders", reminders);

            JSONObject images = new JSONObject();
            for (File f : ImageStore.allFiles(ctx)) {
                if (!f.isFile()) continue;
                byte[] data = ImageStore.readBytes(f);
                images.put(f.getName(), Base64.encodeToString(data, Base64.NO_WRAP));
            }
            root.put("images", images);

            String text = root.toString(1);
            out.write(text.getBytes(StandardCharsets.UTF_8));
            out.flush();
        } catch (JSONException e) {
            throw new IOException("ساخت فایل پشتیبان ممکن نشد.", e);
        }
    }

    public static BackupData read(InputStream in) throws IOException {
        try {
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            byte[] chunk = new byte[8192];
            int n;
            while ((n = in.read(chunk)) > 0) buffer.write(chunk, 0, n);
            String text = new String(buffer.toByteArray(), StandardCharsets.UTF_8);
            JSONObject root = new JSONObject(text);
            if (!APP_TAG.equals(root.optString("app"))) {
                throw new IOException("این فایل، پشتیبان CarCare نیست.");
            }
            if (root.optInt("schema", 0) != SCHEMA) {
                throw new IOException("نسخه فایل پشتیبان با این نسخه برنامه سازگار نیست.");
            }
            BackupData d = new BackupData();
            JSONObject settings = root.optJSONObject("settings");
            if (settings != null) {
                d.theme = settings.optString("theme", Prefs.THEME_LIGHT);
                d.currency = settings.optString("currency", Prefs.CURRENCY_TOMAN);
                d.distance = settings.optString("distance", Prefs.DISTANCE_KM);
                if (settings.has("notifications")) d.notifications = settings.optBoolean("notifications", true);
            }

            Set<Long> carIds = new HashSet<>();
            JSONArray cars = root.optJSONArray("cars");
            if (cars != null) {
                for (int i = 0; i < cars.length(); i++) {
                    JSONObject o = cars.getJSONObject(i);
                    Models.Car c = new Models.Car();
                    c.id = o.getLong("id");
                    c.name = o.optString("name", "").trim();
                    if (c.id <= 0 || c.name.isEmpty()) throw new IOException("اطلاعات خودرو در فایل پشتیبان ناقص است.");
                    if (!carIds.add(c.id)) throw new IOException("شناسه خودروی تکراری در فایل پشتیبان وجود دارد.");
                    c.brand = o.optString("brand", "");
                    c.model = o.optString("model", "");
                    c.trim = o.optString("trim", "");
                    c.year = o.optInt("year", 0);
                    c.plate = o.optString("plate", "");
                    c.odometerKm = Math.max(0, o.optDouble("odometer_km", 0));
                    c.engineCc = Math.max(0, o.optInt("engine_cc", 0));
                    c.fuelType = o.optString("fuel_type", "");
                    c.imageFile = o.optString("image_file", "");
                    c.createdAt = o.optLong("created_at", 0);
                    d.cars.add(c);
                }
            }

            Set<Long> oilIds = new HashSet<>();
            JSONArray oils = root.optJSONArray("oil_changes");
            if (oils != null) {
                for (int i = 0; i < oils.length(); i++) {
                    JSONObject o = oils.getJSONObject(i);
                    Models.OilChange c = new Models.OilChange();
                    c.id = o.getLong("id");
                    c.carId = o.getLong("car_id");
                    c.dateJalali = o.optInt("date_jalali", 0);
                    if (c.id <= 0 || !oilIds.add(c.id)) throw new IOException("شناسه رکورد روغن در فایل پشتیبان معتبر نیست.");
                    if (!carIds.contains(c.carId)) throw new IOException("رکورد روغن به خودروی ناموجود اشاره می‌کند.");
                    if (!validDate(c.dateJalali)) throw new IOException("تاریخ تعویض روغن در فایل پشتیبان معتبر نیست.");
                    c.odometerKm = Math.max(0, o.optDouble("odometer_km", 0));
                    c.oilBrand = o.optString("oil_brand", "");
                    c.oilName = o.optString("oil_name", "");
                    c.viscosity = o.optString("viscosity", "");
                    c.standard = o.optString("standard", "");
                    c.oilLiters = Math.max(0, o.optDouble("oil_liters", 0));
                    c.filterChanged = o.optBoolean("filter_changed", true);
                    c.filterBrand = o.optString("filter_brand", "");
                    c.oilCost = Math.max(0, o.optDouble("oil_cost", 0));
                    c.filterCost = Math.max(0, o.optDouble("filter_cost", 0));
                    c.laborCost = Math.max(0, o.optDouble("labor_cost", 0));
                    c.workshop = o.optString("workshop", "");
                    c.notes = o.optString("notes", "");
                    c.invoiceImage = o.optString("invoice_image", "");
                    c.intervalKm = Math.max(0, o.optDouble("interval_km", 0));
                    c.intervalMonths = Math.max(0, o.optInt("interval_months", 0));
                    c.nextDateJalali = o.optInt("next_date_jalali", 0);
                    if (c.nextDateJalali != 0 && !validDate(c.nextDateJalali)) throw new IOException("موعد بعدی در فایل پشتیبان معتبر نیست.");
                    c.nextOdometerKm = Math.max(0, o.optDouble("next_odometer_km", 0));
                    c.remindEnabled = o.optBoolean("remind_enabled", true);
                    c.remindBeforeDays = Math.max(0, o.optInt("remind_before_days", 14));
                    c.remindBeforeKm = Math.max(0, o.optInt("remind_before_km", 500));
                    c.createdAt = o.optLong("created_at", 0);
                    d.oils.add(c);
                }
            }

            Set<Long> serviceIds = new HashSet<>();
            JSONArray services = root.optJSONArray("services");
            if (services != null) {
                for (int i = 0; i < services.length(); i++) {
                    JSONObject o = services.getJSONObject(i);
                    Models.ServiceRecord c = new Models.ServiceRecord();
                    c.id = o.getLong("id");
                    c.carId = o.getLong("car_id");
                    c.type = o.optString("type", ServiceTypes.OTHER);
                    c.customType = o.optString("custom_type", "");
                    c.dateJalali = o.optInt("date_jalali", 0);
                    if (c.id <= 0 || !serviceIds.add(c.id)) throw new IOException("شناسه رکورد سرویس در فایل پشتیبان معتبر نیست.");
                    if (!carIds.contains(c.carId)) throw new IOException("رکورد سرویس به خودروی ناموجود اشاره می‌کند.");
                    if (!validDate(c.dateJalali)) throw new IOException("تاریخ سرویس در فایل پشتیبان معتبر نیست.");
                    c.odometerKm = Math.max(0, o.optDouble("odometer_km", 0));
                    c.cost = Math.max(0, o.optDouble("cost", 0));
                    c.notes = o.optString("notes", "");
                    c.intervalKm = Math.max(0, o.optDouble("interval_km", 0));
                    c.intervalMonths = Math.max(0, o.optInt("interval_months", 0));
                    c.nextDateJalali = o.optInt("next_date_jalali", 0);
                    if (c.nextDateJalali != 0 && !validDate(c.nextDateJalali)) throw new IOException("موعد بعدی در فایل پشتیبان معتبر نیست.");
                    c.nextOdometerKm = Math.max(0, o.optDouble("next_odometer_km", 0));
                    c.remindEnabled = o.optBoolean("remind_enabled", true);
                    c.remindBeforeDays = Math.max(0, o.optInt("remind_before_days", 14));
                    c.remindBeforeKm = Math.max(0, o.optInt("remind_before_km", 500));
                    c.createdAt = o.optLong("created_at", 0);
                    d.services.add(c);
                }
            }

            Set<Long> reminderIds = new HashSet<>();
            JSONArray reminders = root.optJSONArray("reminders");
            if (reminders != null) {
                for (int i = 0; i < reminders.length(); i++) {
                    JSONObject o = reminders.getJSONObject(i);
                    Models.Reminder c = new Models.Reminder();
                    c.id = o.getLong("id");
                    c.carId = o.optLong("car_id", 0);
                    c.type = o.optString("type", ReminderTypes.OTHER);
                    c.title = o.optString("title", "").trim();
                    c.dueDateJalali = o.optInt("due_date_jalali", 0);
                    if (c.id <= 0 || !reminderIds.add(c.id)) throw new IOException("شناسه یادآور در فایل پشتیبان معتبر نیست.");
                    if (c.title.isEmpty()) throw new IOException("عنوان یادآور در فایل پشتیبان ناقص است.");
                    if (c.carId != 0 && !carIds.contains(c.carId)) throw new IOException("یادآور به خودروی ناموجود اشاره می‌کند.");
                    if (c.dueDateJalali != 0 && !validDate(c.dueDateJalali)) throw new IOException("تاریخ یادآور در فایل پشتیبان معتبر نیست.");
                    c.dueOdometerKm = Math.max(0, o.optDouble("due_odometer_km", 0));
                    c.notes = o.optString("notes", "");
                    c.enabled = o.optBoolean("enabled", true);
                    c.remindBeforeDays = Math.max(0, o.optInt("remind_before_days", 14));
                    c.remindBeforeKm = Math.max(0, o.optInt("remind_before_km", 500));
                    c.createdAt = o.optLong("created_at", 0);
                    d.reminders.add(c);
                }
            }

            JSONObject images = root.optJSONObject("images");
            if (images != null) {
                Iterator<String> keys = images.keys();
                while (keys.hasNext()) {
                    String name = keys.next();
                    if (name == null || name.contains("/") || name.contains("\\") || name.contains("..")) {
                        throw new IOException("نام تصویر در فایل پشتیبان معتبر نیست.");
                    }
                    String value = images.optString(name, "");
                    try {
                        Base64.decode(value, Base64.DEFAULT);
                    } catch (IllegalArgumentException e) {
                        throw new IOException("تصویر موجود در فایل پشتیبان خراب است.");
                    }
                    d.imagesBase64.put(name, value);
                }
            }
            return d;
        } catch (JSONException e) {
            throw new IOException("فایل انتخاب‌شده یک پشتیبان معتبر CarCare نیست.", e);
        }
    }

    private static boolean validDate(int date) {
        return JalaliDate.isValid(JalaliDate.year(date), JalaliDate.month(date), JalaliDate.day(date));
    }

    /** Applies a validated backup. The caller must confirm before calling this method. */
    public static void apply(Context ctx, BackupData d) throws IOException {
        try {
            ImageStore.clearAll(ctx);
            for (Map.Entry<String, String> e : d.imagesBase64.entrySet()) {
                byte[] bytes = Base64.decode(e.getValue(), Base64.DEFAULT);
                ImageStore.writeFile(ctx, e.getKey(), bytes);
            }
            DbHelper.get(ctx).replaceAll(d.cars, d.oils, d.services, d.reminders);
            String theme = d.theme != null ? d.theme : Prefs.theme(ctx);
            if (!Prefs.THEME_SYSTEM.equals(theme) && !Prefs.THEME_LIGHT.equals(theme) && !Prefs.THEME_DARK.equals(theme)) theme = Prefs.THEME_LIGHT;
            String currency = Prefs.CURRENCY_RIAL.equals(d.currency) ? Prefs.CURRENCY_RIAL : Prefs.CURRENCY_TOMAN;
            String distance = Prefs.DISTANCE_MI.equals(d.distance) ? Prefs.DISTANCE_MI : Prefs.DISTANCE_KM;
            boolean notifications = d.notifications != null ? d.notifications : Prefs.notificationsEnabled(ctx);
            Prefs.replaceSettings(ctx, theme, currency, distance, notifications);
        } catch (IllegalArgumentException e) {
            throw new IOException("یکی از تصاویر فایل پشتیبان قابل بازیابی نیست.", e);
        }
    }
}

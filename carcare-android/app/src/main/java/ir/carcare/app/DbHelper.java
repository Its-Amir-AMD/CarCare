package ir.carcare.app;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** Local SQLite storage. No network is needed for any core feature. */
public class DbHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "carcare.db";
    private static final int DB_VERSION = 1;
    private static volatile DbHelper instance;

    public static DbHelper get(Context ctx) {
        if (instance == null) {
            synchronized (DbHelper.class) {
                if (instance == null) instance = new DbHelper(ctx.getApplicationContext());
            }
        }
        return instance;
    }

    private DbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE cars (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "name TEXT NOT NULL," +
                "brand TEXT NOT NULL DEFAULT ''," +
                "model TEXT NOT NULL DEFAULT ''," +
                "trim TEXT NOT NULL DEFAULT ''," +
                "year INTEGER NOT NULL DEFAULT 0," +
                "plate TEXT NOT NULL DEFAULT ''," +
                "odometer_km REAL NOT NULL DEFAULT 0," +
                "engine_cc INTEGER NOT NULL DEFAULT 0," +
                "fuel_type TEXT NOT NULL DEFAULT ''," +
                "image_file TEXT NOT NULL DEFAULT ''," +
                "created_at INTEGER NOT NULL DEFAULT 0)");

        db.execSQL("CREATE TABLE oil_changes (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "car_id INTEGER NOT NULL," +
                "date_jalali INTEGER NOT NULL," +
                "odometer_km REAL NOT NULL DEFAULT 0," +
                "oil_brand TEXT NOT NULL DEFAULT ''," +
                "oil_name TEXT NOT NULL DEFAULT ''," +
                "viscosity TEXT NOT NULL DEFAULT ''," +
                "standard TEXT NOT NULL DEFAULT ''," +
                "oil_liters REAL NOT NULL DEFAULT 0," +
                "filter_changed INTEGER NOT NULL DEFAULT 1," +
                "filter_brand TEXT NOT NULL DEFAULT ''," +
                "oil_cost REAL NOT NULL DEFAULT 0," +
                "filter_cost REAL NOT NULL DEFAULT 0," +
                "labor_cost REAL NOT NULL DEFAULT 0," +
                "workshop TEXT NOT NULL DEFAULT ''," +
                "notes TEXT NOT NULL DEFAULT ''," +
                "invoice_image TEXT NOT NULL DEFAULT ''," +
                "interval_km REAL NOT NULL DEFAULT 0," +
                "interval_months INTEGER NOT NULL DEFAULT 0," +
                "next_date_jalali INTEGER NOT NULL DEFAULT 0," +
                "next_odometer_km REAL NOT NULL DEFAULT 0," +
                "remind_enabled INTEGER NOT NULL DEFAULT 1," +
                "remind_before_days INTEGER NOT NULL DEFAULT 14," +
                "remind_before_km INTEGER NOT NULL DEFAULT 500," +
                "created_at INTEGER NOT NULL DEFAULT 0," +
                "FOREIGN KEY(car_id) REFERENCES cars(id) ON DELETE CASCADE)");

        db.execSQL("CREATE TABLE services (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "car_id INTEGER NOT NULL," +
                "type TEXT NOT NULL DEFAULT 'other'," +
                "custom_type TEXT NOT NULL DEFAULT ''," +
                "date_jalali INTEGER NOT NULL," +
                "odometer_km REAL NOT NULL DEFAULT 0," +
                "cost REAL NOT NULL DEFAULT 0," +
                "notes TEXT NOT NULL DEFAULT ''," +
                "interval_km REAL NOT NULL DEFAULT 0," +
                "interval_months INTEGER NOT NULL DEFAULT 0," +
                "next_date_jalali INTEGER NOT NULL DEFAULT 0," +
                "next_odometer_km REAL NOT NULL DEFAULT 0," +
                "remind_enabled INTEGER NOT NULL DEFAULT 1," +
                "remind_before_days INTEGER NOT NULL DEFAULT 14," +
                "remind_before_km INTEGER NOT NULL DEFAULT 500," +
                "created_at INTEGER NOT NULL DEFAULT 0," +
                "FOREIGN KEY(car_id) REFERENCES cars(id) ON DELETE CASCADE)");

        db.execSQL("CREATE TABLE reminders (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "car_id INTEGER NOT NULL DEFAULT 0," +
                "type TEXT NOT NULL DEFAULT 'other'," +
                "title TEXT NOT NULL," +
                "due_date_jalali INTEGER NOT NULL DEFAULT 0," +
                "due_odometer_km REAL NOT NULL DEFAULT 0," +
                "notes TEXT NOT NULL DEFAULT ''," +
                "enabled INTEGER NOT NULL DEFAULT 1," +
                "remind_before_days INTEGER NOT NULL DEFAULT 14," +
                "remind_before_km INTEGER NOT NULL DEFAULT 500," +
                "created_at INTEGER NOT NULL DEFAULT 0)");

        db.execSQL("CREATE INDEX idx_oil_car ON oil_changes(car_id, date_jalali)");
        db.execSQL("CREATE INDEX idx_services_car ON services(car_id, date_jalali)");
        db.execSQL("CREATE INDEX idx_reminders_car ON reminders(car_id)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Version 1 is the first public schema. Future migrations go here.
    }

    // --------------------------------------------------------------------- cars

    private ContentValues carValues(Models.Car c) {
        ContentValues v = new ContentValues();
        v.put("name", c.name);
        v.put("brand", c.brand);
        v.put("model", c.model);
        v.put("trim", c.trim);
        v.put("year", c.year);
        v.put("plate", c.plate);
        v.put("odometer_km", c.odometerKm);
        v.put("engine_cc", c.engineCc);
        v.put("fuel_type", c.fuelType);
        v.put("image_file", c.imageFile);
        v.put("created_at", c.createdAt);
        return v;
    }

    public long insertCar(Models.Car c) {
        if (c.createdAt == 0) c.createdAt = System.currentTimeMillis();
        return getWritableDatabase().insertOrThrow("cars", null, carValues(c));
    }

    public int updateCar(Models.Car c) {
        return getWritableDatabase().update("cars", carValues(c), "id=?", new String[]{String.valueOf(c.id)});
    }

    public void deleteCar(long carId) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            String[] arg = {String.valueOf(carId)};
            db.delete("oil_changes", "car_id=?", arg);
            db.delete("services", "car_id=?", arg);
            db.delete("reminders", "car_id=?", arg);
            db.delete("cars", "id=?", arg);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public Models.Car getCar(long id) {
        try (Cursor c = getReadableDatabase().rawQuery("SELECT * FROM cars WHERE id=?", new String[]{String.valueOf(id)})) {
            return c.moveToFirst() ? mapCar(c) : null;
        }
    }

    public List<Models.Car> getCars() {
        List<Models.Car> list = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery("SELECT * FROM cars ORDER BY id DESC", null)) {
            while (c.moveToNext()) list.add(mapCar(c));
        }
        return list;
    }

    private Models.Car mapCar(Cursor c) {
        Models.Car car = new Models.Car();
        car.id = lng(c, "id");
        car.name = str(c, "name");
        car.brand = str(c, "brand");
        car.model = str(c, "model");
        car.trim = str(c, "trim");
        car.year = (int) lng(c, "year");
        car.plate = str(c, "plate");
        car.odometerKm = dbl(c, "odometer_km");
        car.engineCc = (int) lng(c, "engine_cc");
        car.fuelType = str(c, "fuel_type");
        car.imageFile = str(c, "image_file");
        car.createdAt = lng(c, "created_at");
        return car;
    }

    public void updateCarOdometerIfHigher(long carId, double odometerKm) {
        getWritableDatabase().execSQL(
                "UPDATE cars SET odometer_km=? WHERE id=? AND odometer_km<?",
                new Object[]{odometerKm, carId, odometerKm});
    }

    // --------------------------------------------------------------- oil changes

    private ContentValues oilValues(Models.OilChange o) {
        ContentValues v = new ContentValues();
        v.put("car_id", o.carId);
        v.put("date_jalali", o.dateJalali);
        v.put("odometer_km", o.odometerKm);
        v.put("oil_brand", o.oilBrand);
        v.put("oil_name", o.oilName);
        v.put("viscosity", o.viscosity);
        v.put("standard", o.standard);
        v.put("oil_liters", o.oilLiters);
        v.put("filter_changed", o.filterChanged ? 1 : 0);
        v.put("filter_brand", o.filterBrand);
        v.put("oil_cost", o.oilCost);
        v.put("filter_cost", o.filterCost);
        v.put("labor_cost", o.laborCost);
        v.put("workshop", o.workshop);
        v.put("notes", o.notes);
        v.put("invoice_image", o.invoiceImage);
        v.put("interval_km", o.intervalKm);
        v.put("interval_months", o.intervalMonths);
        v.put("next_date_jalali", o.nextDateJalali);
        v.put("next_odometer_km", o.nextOdometerKm);
        v.put("remind_enabled", o.remindEnabled ? 1 : 0);
        v.put("remind_before_days", o.remindBeforeDays);
        v.put("remind_before_km", o.remindBeforeKm);
        v.put("created_at", o.createdAt);
        return v;
    }

    public long insertOil(Models.OilChange o) {
        if (o.createdAt == 0) o.createdAt = System.currentTimeMillis();
        return getWritableDatabase().insertOrThrow("oil_changes", null, oilValues(o));
    }

    public int updateOil(Models.OilChange o) {
        return getWritableDatabase().update("oil_changes", oilValues(o), "id=?", new String[]{String.valueOf(o.id)});
    }

    public void deleteOil(long id) {
        getWritableDatabase().delete("oil_changes", "id=?", new String[]{String.valueOf(id)});
    }

    public Models.OilChange getOil(long id) {
        try (Cursor c = getReadableDatabase().rawQuery("SELECT * FROM oil_changes WHERE id=?", new String[]{String.valueOf(id)})) {
            return c.moveToFirst() ? mapOil(c) : null;
        }
    }

    public List<Models.OilChange> getOilChanges(long carId) {
        List<Models.OilChange> list = new ArrayList<>();
        String sql = "SELECT * FROM oil_changes" + (carId > 0 ? " WHERE car_id=?" : "") + " ORDER BY date_jalali DESC, id DESC";
        try (Cursor c = getReadableDatabase().rawQuery(sql, carId > 0 ? new String[]{String.valueOf(carId)} : null)) {
            while (c.moveToNext()) list.add(mapOil(c));
        }
        return list;
    }

    public Models.OilChange latestOil(long carId) {
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT * FROM oil_changes WHERE car_id=? ORDER BY odometer_km DESC, date_jalali DESC, id DESC LIMIT 1",
                new String[]{String.valueOf(carId)})) {
            return c.moveToFirst() ? mapOil(c) : null;
        }
    }

    private Models.OilChange mapOil(Cursor c) {
        Models.OilChange o = new Models.OilChange();
        o.id = lng(c, "id");
        o.carId = lng(c, "car_id");
        o.dateJalali = (int) lng(c, "date_jalali");
        o.odometerKm = dbl(c, "odometer_km");
        o.oilBrand = str(c, "oil_brand");
        o.oilName = str(c, "oil_name");
        o.viscosity = str(c, "viscosity");
        o.standard = str(c, "standard");
        o.oilLiters = dbl(c, "oil_liters");
        o.filterChanged = lng(c, "filter_changed") == 1;
        o.filterBrand = str(c, "filter_brand");
        o.oilCost = dbl(c, "oil_cost");
        o.filterCost = dbl(c, "filter_cost");
        o.laborCost = dbl(c, "labor_cost");
        o.workshop = str(c, "workshop");
        o.notes = str(c, "notes");
        o.invoiceImage = str(c, "invoice_image");
        o.intervalKm = dbl(c, "interval_km");
        o.intervalMonths = (int) lng(c, "interval_months");
        o.nextDateJalali = (int) lng(c, "next_date_jalali");
        o.nextOdometerKm = dbl(c, "next_odometer_km");
        o.remindEnabled = lng(c, "remind_enabled") == 1;
        o.remindBeforeDays = (int) lng(c, "remind_before_days");
        o.remindBeforeKm = (int) lng(c, "remind_before_km");
        o.createdAt = lng(c, "created_at");
        return o;
    }

    // ------------------------------------------------------------------ services

    private ContentValues serviceValues(Models.ServiceRecord s) {
        ContentValues v = new ContentValues();
        v.put("car_id", s.carId);
        v.put("type", s.type);
        v.put("custom_type", s.customType);
        v.put("date_jalali", s.dateJalali);
        v.put("odometer_km", s.odometerKm);
        v.put("cost", s.cost);
        v.put("notes", s.notes);
        v.put("interval_km", s.intervalKm);
        v.put("interval_months", s.intervalMonths);
        v.put("next_date_jalali", s.nextDateJalali);
        v.put("next_odometer_km", s.nextOdometerKm);
        v.put("remind_enabled", s.remindEnabled ? 1 : 0);
        v.put("remind_before_days", s.remindBeforeDays);
        v.put("remind_before_km", s.remindBeforeKm);
        v.put("created_at", s.createdAt);
        return v;
    }

    public long insertService(Models.ServiceRecord s) {
        if (s.createdAt == 0) s.createdAt = System.currentTimeMillis();
        return getWritableDatabase().insertOrThrow("services", null, serviceValues(s));
    }

    public int updateService(Models.ServiceRecord s) {
        return getWritableDatabase().update("services", serviceValues(s), "id=?", new String[]{String.valueOf(s.id)});
    }

    public void deleteService(long id) {
        getWritableDatabase().delete("services", "id=?", new String[]{String.valueOf(id)});
    }

    public Models.ServiceRecord getService(long id) {
        try (Cursor c = getReadableDatabase().rawQuery("SELECT * FROM services WHERE id=?", new String[]{String.valueOf(id)})) {
            return c.moveToFirst() ? mapService(c) : null;
        }
    }

    public List<Models.ServiceRecord> getServices(long carId) {
        List<Models.ServiceRecord> list = new ArrayList<>();
        String sql = "SELECT * FROM services" + (carId > 0 ? " WHERE car_id=?" : "") + " ORDER BY date_jalali DESC, id DESC";
        try (Cursor c = getReadableDatabase().rawQuery(sql, carId > 0 ? new String[]{String.valueOf(carId)} : null)) {
            while (c.moveToNext()) list.add(mapService(c));
        }
        return list;
    }

    private Models.ServiceRecord mapService(Cursor c) {
        Models.ServiceRecord s = new Models.ServiceRecord();
        s.id = lng(c, "id");
        s.carId = lng(c, "car_id");
        s.type = str(c, "type");
        s.customType = str(c, "custom_type");
        s.dateJalali = (int) lng(c, "date_jalali");
        s.odometerKm = dbl(c, "odometer_km");
        s.cost = dbl(c, "cost");
        s.notes = str(c, "notes");
        s.intervalKm = dbl(c, "interval_km");
        s.intervalMonths = (int) lng(c, "interval_months");
        s.nextDateJalali = (int) lng(c, "next_date_jalali");
        s.nextOdometerKm = dbl(c, "next_odometer_km");
        s.remindEnabled = lng(c, "remind_enabled") == 1;
        s.remindBeforeDays = (int) lng(c, "remind_before_days");
        s.remindBeforeKm = (int) lng(c, "remind_before_km");
        s.createdAt = lng(c, "created_at");
        return s;
    }

    // ----------------------------------------------------------------- reminders

    private ContentValues reminderValues(Models.Reminder r) {
        ContentValues v = new ContentValues();
        v.put("car_id", r.carId);
        v.put("type", r.type);
        v.put("title", r.title);
        v.put("due_date_jalali", r.dueDateJalali);
        v.put("due_odometer_km", r.dueOdometerKm);
        v.put("notes", r.notes);
        v.put("enabled", r.enabled ? 1 : 0);
        v.put("remind_before_days", r.remindBeforeDays);
        v.put("remind_before_km", r.remindBeforeKm);
        v.put("created_at", r.createdAt);
        return v;
    }

    public long insertReminder(Models.Reminder r) {
        if (r.createdAt == 0) r.createdAt = System.currentTimeMillis();
        return getWritableDatabase().insertOrThrow("reminders", null, reminderValues(r));
    }

    public int updateReminder(Models.Reminder r) {
        return getWritableDatabase().update("reminders", reminderValues(r), "id=?", new String[]{String.valueOf(r.id)});
    }

    public void deleteReminder(long id) {
        getWritableDatabase().delete("reminders", "id=?", new String[]{String.valueOf(id)});
    }

    public Models.Reminder getReminder(long id) {
        try (Cursor c = getReadableDatabase().rawQuery("SELECT * FROM reminders WHERE id=?", new String[]{String.valueOf(id)})) {
            return c.moveToFirst() ? mapReminder(c) : null;
        }
    }

    public List<Models.Reminder> getReminders() {
        List<Models.Reminder> list = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery("SELECT * FROM reminders ORDER BY enabled DESC, due_date_jalali ASC, id DESC", null)) {
            while (c.moveToNext()) list.add(mapReminder(c));
        }
        return list;
    }

    private Models.Reminder mapReminder(Cursor c) {
        Models.Reminder r = new Models.Reminder();
        r.id = lng(c, "id");
        r.carId = lng(c, "car_id");
        r.type = str(c, "type");
        r.title = str(c, "title");
        r.dueDateJalali = (int) lng(c, "due_date_jalali");
        r.dueOdometerKm = dbl(c, "due_odometer_km");
        r.notes = str(c, "notes");
        r.enabled = lng(c, "enabled") == 1;
        r.remindBeforeDays = (int) lng(c, "remind_before_days");
        r.remindBeforeKm = (int) lng(c, "remind_before_km");
        r.createdAt = lng(c, "created_at");
        return r;
    }

    // ------------------------------------------------------------------- history

    public List<Models.HistoryItem> getHistory(long carId, String typeKey) {
        List<Models.HistoryItem> list = new ArrayList<>();
        if (typeKey == null || ServiceTypes.OIL.equals(typeKey)) {
            if (ServiceTypes.OIL.equals(typeKey) || typeKey == null) {
                for (Models.OilChange o : getOilChanges(carId)) {
                    Models.HistoryItem h = new Models.HistoryItem();
                    h.source = "oil";
                    h.id = o.id;
                    h.carId = o.carId;
                    h.typeKey = ServiceTypes.OIL;
                    h.title = "تعویض روغن موتور";
                    h.dateJalali = o.dateJalali;
                    h.odometerKm = o.odometerKm;
                    h.cost = o.totalCost();
                    h.notes = o.notes;
                    h.remindEnabled = o.remindEnabled;
                    list.add(h);
                }
            }
        }
        if (!ServiceTypes.OIL.equals(typeKey)) {
            for (Models.ServiceRecord s : getServices(carId)) {
                if (typeKey != null && !typeKey.equals(s.type)) continue;
                Models.HistoryItem h = new Models.HistoryItem();
                h.source = "service";
                h.id = s.id;
                h.carId = s.carId;
                h.typeKey = s.type;
                h.title = s.title();
                h.dateJalali = s.dateJalali;
                h.odometerKm = s.odometerKm;
                h.cost = s.cost;
                h.notes = s.notes;
                h.remindEnabled = s.remindEnabled;
                list.add(h);
            }
        }
        Collections.sort(list, new Comparator<Models.HistoryItem>() {
            @Override
            public int compare(Models.HistoryItem a, Models.HistoryItem b) {
                int d = Integer.compare(b.dateJalali, a.dateJalali);
                if (d != 0) return d;
                int s = b.source.compareTo(a.source);
                if (s != 0) return s;
                return Long.compare(b.id, a.id);
            }
        });
        return list;
    }

    // ------------------------------------------------------------------- expenses

    /** Expense split for a car (0 = all cars). year/month 0 means no limit. */
    public Models.Expense expense(long carId, int jy, int jm) {
        Models.Expense e = new Models.Expense();
        for (Models.OilChange o : getOilChanges(carId)) {
            if (jy > 0 && !JalaliDate.sameMonth(o.dateJalali, jy, jm)) continue;
            e.oilAndFilter += o.oilCost + o.filterCost;
            e.labor += o.laborCost;
        }
        for (Models.ServiceRecord s : getServices(carId)) {
            if (jy > 0 && !JalaliDate.sameMonth(s.dateJalali, jy, jm)) continue;
            e.otherServices += s.cost;
        }
        return e;
    }

    // -------------------------------------------------------------------- restore

    /** Replaces every row with the supplied backup rows inside one transaction. */
    public void replaceAll(List<Models.Car> cars, List<Models.OilChange> oils,
                           List<Models.ServiceRecord> services, List<Models.Reminder> reminders) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete("oil_changes", null, null);
            db.delete("services", null, null);
            db.delete("reminders", null, null);
            db.delete("cars", null, null);
            for (Models.Car c : cars) {
                ContentValues v = carValues(c);
                v.put("id", c.id);
                db.insertOrThrow("cars", null, v);
            }
            for (Models.OilChange o : oils) {
                ContentValues v = oilValues(o);
                v.put("id", o.id);
                db.insertOrThrow("oil_changes", null, v);
            }
            for (Models.ServiceRecord s : services) {
                ContentValues v = serviceValues(s);
                v.put("id", s.id);
                db.insertOrThrow("services", null, v);
            }
            for (Models.Reminder r : reminders) {
                ContentValues v = reminderValues(r);
                v.put("id", r.id);
                db.insertOrThrow("reminders", null, v);
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    // -------------------------------------------------------------- cursor helpers

    private static String str(Cursor c, String col) {
        int i = c.getColumnIndexOrThrow(col);
        return c.isNull(i) ? "" : c.getString(i);
    }

    private static long lng(Cursor c, String col) {
        int i = c.getColumnIndexOrThrow(col);
        return c.isNull(i) ? 0L : c.getLong(i);
    }

    private static double dbl(Cursor c, String col) {
        int i = c.getColumnIndexOrThrow(col);
        return c.isNull(i) ? 0d : c.getDouble(i);
    }
}

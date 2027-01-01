package ir.carcare.app;

/** Other car services. Default intervals are editable suggestions only, not recommendations. */
public final class ServiceTypes {

    private ServiceTypes() {}

    public static final String OTHER = "other";
    public static final String OIL = "oil";

    public static final String[] KEYS = {
            "air_filter", "cabin_filter", "fuel_filter", "brake_pads", "brake_disc",
            "gearbox_oil", "coolant", "spark_plugs", "timing_belt", "battery",
            "ac_service", "tire_pressure", "tires", "suspension", OTHER
    };

    public static final String[] LABELS = {
            "تعویض فیلتر هوا", "تعویض فیلتر کابین", "تعویض فیلتر بنزین", "تعویض لنت ترمز", "تعویض دیسک ترمز",
            "تعویض روغن گیربکس", "تعویض ضدیخ", "تعویض شمع", "تعویض تسمه تایم", "تعویض باتری",
            "سرویس کولر", "تنظیم باد لاستیک", "تعویض لاستیک", "بازدید جلوبندی", "سایر سرویس‌های دلخواه"
    };

    // Editable starting suggestions (km, months). 0 means no suggestion for that measure.
    private static final int[] DEFAULT_KM = {
            15000, 15000, 30000, 30000, 60000,
            60000, 40000, 30000, 70000, 0,
            0, 0, 50000, 20000, 0
    };
    private static final int[] DEFAULT_MONTHS = {
            12, 12, 24, 24, 48,
            48, 24, 24, 60, 24,
            12, 1, 36, 12, 0
    };

    public static int indexOf(String key) {
        for (int i = 0; i < KEYS.length; i++) if (KEYS[i].equals(key)) return i;
        return KEYS.length - 1;
    }

    public static String label(String key) {
        if (OIL.equals(key)) return "تعویض روغن موتور";
        return LABELS[indexOf(key)];
    }

    public static int defaultKm(String key) { return DEFAULT_KM[indexOf(key)]; }

    public static int defaultMonths(String key) { return DEFAULT_MONTHS[indexOf(key)]; }

    /** Labels of service types offered in the service form (custom row is last). */
    public static String[] formLabels() { return LABELS.clone(); }

    /** Type filter labels: all, oil, then the service types. */
    public static String[] filterLabels() {
        String[] result = new String[LABELS.length + 2];
        result[0] = "همه سرویس‌ها";
        result[1] = "تعویض روغن موتور";
        System.arraycopy(LABELS, 0, result, 2, LABELS.length);
        return result;
    }

    /** Maps a filter index to a type key, or null for all. */
    public static String filterKey(int filterIndex) {
        if (filterIndex <= 0) return null;
        if (filterIndex == 1) return OIL;
        return KEYS[filterIndex - 2];
    }

    public static int filterIndexForKey(String key) {
        if (key == null) return 0;
        if (OIL.equals(key)) return 1;
        return indexOf(key) + 2;
    }
}

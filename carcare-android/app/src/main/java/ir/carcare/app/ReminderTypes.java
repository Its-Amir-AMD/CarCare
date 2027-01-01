package ir.carcare.app;

/** Types for manual reminders. Oil and periodic services are derived from records. */
public final class ReminderTypes {

    private ReminderTypes() {}

    public static final String INSURANCE = "insurance";
    public static final String INSPECTION = "inspection";
    public static final String PART = "part";
    public static final String OTHER = "other";

    public static final String[] KEYS = {INSURANCE, INSPECTION, PART, OTHER};
    public static final String[] LABELS = {"بیمه", "معاینه فنی", "تعویض قطعه", "سایر"};

    public static int indexOf(String key) {
        for (int i = 0; i < KEYS.length; i++) if (KEYS[i].equals(key)) return i;
        return KEYS.length - 1;
    }

    public static String label(String key) {
        return LABELS[indexOf(key)];
    }
}

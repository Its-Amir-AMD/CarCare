package ir.carcare.app;

import android.content.Context;

/** Shared due-date / due-kilometer calculations. No value is a recommendation. */
public final class ReminderLogic {

    private ReminderLogic() {}

    public static final int NONE = 0;      // no schedule at all
    public static final int UNKNOWN = 1;   // schedule exists, but odometer is unknown
    public static final int OK = 2;
    public static final int UPCOMING = 3;
    public static final int DUE = 4;
    public static final int OVERDUE = 5;

    public static double kmRemaining(double nextKm, double currentKm) {
        return nextKm > 0 && currentKm > 0 ? nextKm - currentKm : Double.NaN;
    }

    public static int daysRemaining(int nextDate, int today) {
        return nextDate > 0 ? JalaliDate.daysBetween(today, nextDate) : Integer.MAX_VALUE;
    }

    /**
     * Evaluates a schedule. OVERDUE means the vehicle passed either limit.
     * If odometer is unknown, only the date limit is used.
     */
    public static int status(int nextDate, double nextKm, int today, double currentKm,
                             int beforeDays, int beforeKm) {
        boolean hasDate = nextDate > 0;
        boolean hasKm = nextKm > 0;
        if (!hasDate && !hasKm) return NONE;
        boolean odoKnown = currentKm > 0;
        double kmLeft = hasKm && odoKnown ? nextKm - currentKm : Double.NaN;
        int daysLeft = hasDate ? JalaliDate.daysBetween(today, nextDate) : Integer.MAX_VALUE;

        if ((hasKm && odoKnown && kmLeft < 0) || (hasDate && daysLeft < 0)) return OVERDUE;
        if ((hasKm && odoKnown && kmLeft == 0) || (hasDate && daysLeft == 0)) return DUE;
        if (!hasDate && !odoKnown) return UNKNOWN;
        if ((hasKm && odoKnown && kmLeft <= Math.max(0, beforeKm))
                || (hasDate && daysLeft <= Math.max(0, beforeDays))) return UPCOMING;
        return OK;
    }

    public static String statusLabel(int status) {
        switch (status) {
            case NONE: return "بدون زمان‌بندی";
            case UNKNOWN: return "نیاز به کیلومتر";
            case OK: return "وضعیت مناسب";
            case UPCOMING: return "نزدیک به موعد";
            case DUE: return "رسیده به موعد";
            case OVERDUE: return "عبور از موعد";
            default: return "";
        }
    }

    public static int bgColorRes(int status) {
        switch (status) {
            case OK: return R.color.success_bg;
            case UPCOMING: return R.color.warning_bg;
            case DUE:
            case OVERDUE: return R.color.danger_bg;
            case UNKNOWN: return R.color.info_bg;
            default: return R.color.neutral_bg;
        }
    }

    public static int textColorRes(int status) {
        switch (status) {
            case OK: return R.color.success;
            case UPCOMING: return R.color.warning;
            case DUE:
            case OVERDUE: return R.color.danger;
            case UNKNOWN: return R.color.info;
            default: return R.color.text_secondary;
        }
    }

    /** Human readable remaining distance/time for cards. */
    public static String remainingSummary(Context ctx, int nextDate, double nextKm,
                                          int today, double currentKm) {
        StringBuilder sb = new StringBuilder();
        if (nextKm > 0) {
            if (currentKm > 0) {
                double left = nextKm - currentKm;
                double displayLeft = Fmt.toDisplayDistance(ctx, Math.abs(left));
                String amount = Fmt.distanceShort(displayLeft) + " " + Fmt.distanceUnit(ctx);
                if (left > 0) sb.append(amount).append(" باقی‌مانده");
                else if (left == 0) sb.append("به موعد کیلومتر رسیده");
                else sb.append(amount).append(" عبور از موعد کیلومتر");
            } else {
                sb.append("کیلومتر موعد: ").append(Fmt.distance(ctx, nextKm));
            }
        }
        if (nextDate > 0) {
            int days = JalaliDate.daysBetween(today, nextDate);
            if (sb.length() > 0) sb.append(" • ");
            if (days > 0) sb.append(Fmt.fa(String.valueOf(days))).append(" روز باقی‌مانده");
            else if (days == 0) sb.append("امروز موعد تاریخ است");
            else sb.append(Fmt.fa(String.valueOf(-days))).append(" روز عبور از موعد تاریخ");
        }
        return sb.length() == 0 ? "موعدی تعیین نشده است" : sb.toString();
    }

    /** Short due description for reminders and history. */
    public static String dueSummary(Context ctx, int nextDate, double nextKm) {
        StringBuilder sb = new StringBuilder();
        if (nextDate > 0) sb.append("تاریخ: ").append(JalaliDate.formatLong(nextDate));
        if (nextKm > 0) {
            if (sb.length() > 0) sb.append(" • ");
            sb.append("کیلومتر: ").append(Fmt.distance(ctx, nextKm));
        }
        return sb.length() == 0 ? "موعدی تعیین نشده است" : sb.toString();
    }
}

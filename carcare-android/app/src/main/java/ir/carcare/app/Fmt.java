package ir.carcare.app;

import android.content.Context;

import java.util.Locale;

/** Formatting helpers: Persian digits, editable currency and distance units. */
public final class Fmt {

    private Fmt() {}

    public static final double KM_PER_MILE = 1.609344;
    public static final double TOMAN_TO_RIAL = 10.0;

    public static String fa(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder(s.length());
        for (char c : s.toCharArray()) {
            if (c >= '0' && c <= '9') b.append((char) ('۰' + (c - '0')));
            else if (c == '.') b.append('٫');
            else if (c == ',') b.append('٬');
            else b.append(c);
        }
        return b.toString();
    }

    /** Converts Persian/Arabic digits and separators to a plain Latin number string. */
    public static String toLatinDigits(String input) {
        if (input == null) return "";
        StringBuilder b = new StringBuilder(input.length());
        for (char c : input.toCharArray()) {
            if (c >= '۰' && c <= '۹') b.append((char) ('0' + (c - '۰')));
            else if (c >= '٠' && c <= '٩') b.append((char) ('0' + (c - '٠')));
            else if (c == '٫' || c == '،') b.append('.');
            else if (c == '٬' || c == ',' || c == ' ' || c == '\u200c') continue;
            else b.append(c);
        }
        return b.toString();
    }

    public static double parseNumber(String input) {
        String s = toLatinDigits(input);
        if (s.isEmpty()) return Double.NaN;
        try {
            return Double.parseDouble(s);
        } catch (NumberFormatException e) {
            return Double.NaN;
        }
    }

    private static String trimDecimal(String s) {
        if (s.contains(".")) {
            s = s.replaceAll("0+$", "");
            if (s.endsWith(".")) s = s.substring(0, s.length() - 1);
        }
        return s;
    }

    /** Grouped number with Persian digits, up to two decimals. */
    public static String num(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) return "—";
        if (Math.abs(value - Math.rint(value)) < 0.005) {
            return fa(String.format(Locale.US, "%,.0f", value));
        }
        return fa(trimDecimal(String.format(Locale.US, "%,.2f", value)));
    }

    public static String plain(double value) {
        if (Math.abs(value - Math.rint(value)) < 0.0001) {
            return fa(String.format(Locale.US, "%.0f", value));
        }
        return fa(trimDecimal(String.format(Locale.US, "%.2f", value)));
    }

    public static String currencyName(Context ctx) {
        return Prefs.isRial(ctx) ? "ریال" : "تومان";
    }

    private static double currencyFactor(Context ctx) {
        return Prefs.isRial(ctx) ? TOMAN_TO_RIAL : 1.0;
    }

    /** Amounts are stored in Toman; this converts and formats for display. */
    public static String money(Context ctx, double toman) {
        return num(toman * currencyFactor(ctx)) + " " + currencyName(ctx);
    }

    public static double toDisplayMoney(Context ctx, double toman) {
        return toman * currencyFactor(ctx);
    }

    public static double fromDisplayMoney(Context ctx, double displayAmount) {
        return Prefs.isRial(ctx) ? displayAmount / TOMAN_TO_RIAL : displayAmount;
    }

    /** Compact amount for charts, without the currency name. */
    public static String compactMoney(Context ctx, double toman) {
        double v = toman * currencyFactor(ctx);
        if (v >= 1_000_000_000d) return fa(trimDecimal(String.format(Locale.US, "%.1f", v / 1_000_000_000d))) + " میلیارد";
        if (v >= 1_000_000d) return fa(trimDecimal(String.format(Locale.US, "%.1f", v / 1_000_000d))) + " میلیون";
        if (v >= 1_000d) return fa(trimDecimal(String.format(Locale.US, "%.0f", v / 1_000d))) + " هزار";
        return num(v);
    }

    /** Very short amount for chart labels, without the currency name. */
    public static String compactMoneyShort(Context ctx, double toman) {
        double v = toman * currencyFactor(ctx);
        if (v >= 1_000_000_000d) return fa(trimDecimal(String.format(Locale.US, "%.1f", v / 1_000_000_000d))) + " میلیارد";
        if (v >= 1_000_000d) return fa(trimDecimal(String.format(Locale.US, "%.1f", v / 1_000_000d))) + "م";
        if (v >= 1_000d) return fa(trimDecimal(String.format(Locale.US, "%.0f", v / 1_000d))) + "ه";
        return num(v);
    }

    public static String distanceUnit(Context ctx) {
        return Prefs.isMiles(ctx) ? "مایل" : "کیلومتر";
    }

    public static double toDisplayDistance(Context ctx, double km) {
        return Prefs.isMiles(ctx) ? km / KM_PER_MILE : km;
    }

    public static double fromDisplayDistance(Context ctx, double value) {
        return Prefs.isMiles(ctx) ? value * KM_PER_MILE : value;
    }

    public static String distanceInput(Context ctx, double km) {
        return plain(toDisplayDistance(ctx, km));
    }

    public static String distance(Context ctx, double km) {
        return num(toDisplayDistance(ctx, km)) + " " + distanceUnit(ctx);
    }

    public static String distanceShort(double displayValue) {
        if (Math.abs(displayValue - Math.rint(displayValue)) < 0.05) {
            return fa(String.format(Locale.US, "%,.0f", displayValue));
        }
        return fa(trimDecimal(String.format(Locale.US, "%,.1f", displayValue)));
    }

    public static String join(String separator, String... parts) {
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p == null || p.trim().isEmpty()) continue;
            if (sb.length() > 0) sb.append(separator);
            sb.append(p.trim());
        }
        return sb.toString();
    }

    public static String carTitle(Models.Car car) {
        if (car == null) return "";
        return car.name == null || car.name.trim().isEmpty() ? (car.brand + " " + car.model).trim() : car.name.trim();
    }
}

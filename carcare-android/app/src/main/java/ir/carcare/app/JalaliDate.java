package ir.carcare.app;

import java.time.LocalDate;
import java.util.Locale;

/**
 * Jalali (Solar Hijri) calendar utilities. Dates are stored as packed integers:
 * YYYYMMDD, for example 14051010. The conversion is a Java port of the
 * well-known jalaali algorithm by Behnam Esfahbod / Jalaali contributors.
 */
public final class JalaliDate {

    private JalaliDate() {}

    public static final String[] MONTHS = {
            "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
            "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند"
    };

    private static final int[] BREAKS = {
            -61, 9, 38, 199, 426, 686, 756, 818, 1111, 1181, 1210,
            1635, 2060, 2097, 2192, 2262, 2324, 2394, 2456, 3178
    };

    // Java integer division truncates toward zero, matching the reference algorithm.
    private static int div(int a, int b) { return a / b; }

    private static int mod(int a, int b) { return a - div(a, b) * b; }

    /** Returns {gy, marchDay, leap} for a Jalali year. leap == 0 means a leap year. */
    private static int[] jalCal(int jy, boolean withoutLeap) {
        int bl = BREAKS.length;
        int gy = jy + 621;
        int leapJ = -14;
        int jp = BREAKS[0];
        int jm = 0, jump = 0;
        for (int i = 1; i < bl; i++) {
            jm = BREAKS[i];
            jump = jm - jp;
            if (jy < jm) break;
            leapJ = leapJ + div(jump, 33) * 8 + div(mod(jump, 33), 4);
            jp = jm;
        }
        int n = jy - jp;
        leapJ = leapJ + div(n, 33) * 8 + div(mod(n, 33) + 3, 4);
        if (mod(jump, 33) == 4 && jump - n == 4) leapJ += 1;
        int leapG = div(gy, 4) - div((div(gy, 100) + 1) * 3, 4) - 150;
        int march = 20 + leapJ - leapG;
        if (withoutLeap) return new int[]{gy, march, 0};
        if (jump - n < 6) n = n - jump + div(jump + 4, 33) * 33;
        int leap = mod(mod(n + 1, 33) - 1, 4);
        if (leap == -1) leap = 4;
        return new int[]{gy, march, leap};
    }

    private static int g2d(int gy, int gm, int gd) {
        int d = div((gy + div(gm - 8, 6) + 100100) * 1461, 4)
                + div(153 * mod(gm + 9, 12) + 2, 5)
                + gd - 34840408;
        return d - div(div(gy + 100100 + div(gm - 8, 6), 100) * 3, 4) + 752;
    }

    private static int[] d2g(int jdn) {
        int j = 4 * jdn + 139361631;
        j = j + div(div(4 * jdn + 183187720, 146097) * 3, 4) * 4 - 3908;
        int i = div(mod(j, 1461), 4) * 5 + 308;
        int gd = div(mod(i, 153), 5) + 1;
        int gm = mod(div(i, 153), 12) + 1;
        int gy = div(j, 1461) - 100100 + div(8 - gm, 6);
        return new int[]{gy, gm, gd};
    }

    private static int j2d(int jy, int jm, int jd) {
        int[] r = jalCal(jy, true);
        return g2d(r[0], 3, r[1]) + (jm - 1) * 31 - div(jm, 7) * (jm - 7) + jd - 1;
    }

    private static int[] d2j(int jdn) {
        int gy = d2g(jdn)[0];
        int jy = gy - 621;
        int[] r = jalCal(jy, false);
        int jdn1f = g2d(gy, 3, r[1]);
        int k = jdn - jdn1f;
        if (k >= 0) {
            if (k <= 185) {
                return new int[]{jy, 1 + div(k, 31), mod(k, 31) + 1};
            } else {
                k -= 186;
            }
        } else {
            jy -= 1;
            k += 179;
            if (r[2] == 1) k += 1;
        }
        return new int[]{jy, 7 + div(k, 30), mod(k, 30) + 1};
    }

    public static int encode(int jy, int jm, int jd) {
        return jy * 10000 + jm * 100 + jd;
    }

    public static int year(int date) { return date / 10000; }

    public static int month(int date) { return (date / 100) % 100; }

    public static int day(int date) { return date % 100; }

    public static boolean isLeapYear(int jy) {
        if (jy < 1200 || jy > 1600) return false;
        return jalCal(jy, false)[2] == 0;
    }

    public static int monthLength(int jy, int jm) {
        if (jm <= 6) return 31;
        if (jm <= 11) return 30;
        return isLeapYear(jy) ? 30 : 29;
    }

    public static boolean isValid(int jy, int jm, int jd) {
        if (jy < 1200 || jy > 1600 || jm < 1 || jm > 12 || jd < 1) return false;
        return jd <= monthLength(jy, jm);
    }

    public static int today() {
        LocalDate now = LocalDate.now();
        return fromGregorian(now.getYear(), now.getMonthValue(), now.getDayOfMonth());
    }

    public static int fromGregorian(int gy, int gm, int gd) {
        return fromJdn(g2d(gy, gm, gd));
    }

    public static int fromJdn(int jdn) {
        int[] j = d2j(jdn);
        return encode(j[0], j[1], j[2]);
    }

    public static int[] toGregorian(int dateJ) {
        return d2g(j2d(year(dateJ), month(dateJ), day(dateJ)));
    }

    public static int[] toJalaliParts(int dateJ) {
        return new int[]{year(dateJ), month(dateJ), day(dateJ)};
    }

    public static int addDays(int dateJ, int days) {
        return fromJdn(j2d(year(dateJ), month(dateJ), day(dateJ)) + days);
    }

    public static int addMonths(int dateJ, int months) {
        if (dateJ <= 0) return 0;
        int jy = year(dateJ), jm = month(dateJ), jd = day(dateJ);
        int total = jy * 12 + (jm - 1) + months;
        int ny = Math.floorDiv(total, 12);
        int nm = Math.floorMod(total, 12) + 1;
        int nd = Math.min(jd, monthLength(ny, nm));
        return encode(ny, nm, nd);
    }

    /** Number of days from dateA to dateB. Positive when dateB is later. */
    public static int daysBetween(int dateA, int dateB) {
        return j2d(year(dateB), month(dateB), day(dateB))
                - j2d(year(dateA), month(dateA), day(dateA));
    }

    public static boolean sameMonth(int dateJ, int jy, int jm) {
        return dateJ > 0 && year(dateJ) == jy && month(dateJ) == jm;
    }

    public static String monthName(int dateJ) {
        if (dateJ <= 0) return "";
        int m = month(dateJ);
        return (m >= 1 && m <= 12) ? MONTHS[m - 1] : "";
    }

    private static String fa(String s) {
        StringBuilder b = new StringBuilder();
        for (char c : s.toCharArray()) {
            b.append(c >= '0' && c <= '9' ? (char) ('۰' + (c - '0')) : c);
        }
        return b.toString();
    }

    public static String formatLong(int dateJ) {
        if (dateJ <= 0) return "—";
        return fa(String.valueOf(day(dateJ))) + " " + monthName(dateJ) + " " + fa(String.valueOf(year(dateJ)));
    }

    public static String formatNumeric(int dateJ) {
        if (dateJ <= 0) return "—";
        return fa(String.format(Locale.US, "%04d/%02d/%02d", year(dateJ), month(dateJ), day(dateJ)));
    }

    public static int maxDayFor(int dateJ) {
        if (dateJ <= 0) return 31;
        return monthLength(year(dateJ), month(dateJ));
    }
}

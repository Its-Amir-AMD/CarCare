package ir.carcare.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Pure-Java calendar checks (no Android classes needed). */
public class JalaliDateTest {

    @Test
    public void knownGregorianToJalaliDates() {
        // Nowruz 1405 = 21 March 2026
        assertEquals(14050101, JalaliDate.fromGregorian(2026, 3, 21));
        // 31 December 2026 = 10 Dey 1405
        assertEquals(14051010, JalaliDate.fromGregorian(2026, 12, 31));
        // 20 March 2026 = 29 Esfand 1404 (1404 is not a leap year)
        assertEquals(14041229, JalaliDate.fromGregorian(2026, 3, 20));
    }

    @Test
    public void roundTripGregorianDates() {
        for (int[] g : new int[][]{{2024, 2, 29}, {2025, 1, 1}, {2025, 6, 15}, {2026, 3, 20},
                {2026, 3, 21}, {2026, 12, 31}, {2027, 1, 1}, {2028, 3, 19}}) {
            int j = JalaliDate.fromGregorian(g[0], g[1], g[2]);
            int[] back = JalaliDate.toGregorian(j);
            assertEquals(g[0], back[0]);
            assertEquals(g[1], back[1]);
            assertEquals(g[2], back[2]);
        }
    }

    @Test
    public void leapYearsAndMonthLengths() {
        assertTrue(JalaliDate.isLeapYear(1403));
        assertFalse(JalaliDate.isLeapYear(1404));
        assertTrue(JalaliDate.isLeapYear(1408));
        assertEquals(30, JalaliDate.monthLength(1403, 12));
        assertEquals(29, JalaliDate.monthLength(1404, 12));
        assertEquals(31, JalaliDate.monthLength(1405, 6));
        assertEquals(30, JalaliDate.monthLength(1405, 7));
    }

    @Test
    public void addMonthsClampsDayAndAddsDays() {
        // 31 Farvardin -> 31 Ordibehesht
        assertEquals(14050231, JalaliDate.addMonths(14050131, 1));
        // 31 Khordad -> 30 Tir (month 4 has 31, month 5 has 31, month 7 has 30)
        assertEquals(14050730, JalaliDate.addMonths(14050431, 3));
        // End of Esfand to next Farvardin
        assertEquals(14050101, JalaliDate.addDays(14041229, 1));
        // 1403 is leap and 1404 has 365 days: 365 days after 30 Esfand 1403 is 29 Esfand 1404
        assertEquals(14041229, JalaliDate.addDays(14031230, 365));
        assertEquals(14050101, JalaliDate.addDays(14031230, 366));
    }

    @Test
    public void daysBetweenHandlesDirection() {
        assertEquals(1, JalaliDate.daysBetween(14051009, 14051010));
        assertEquals(-1, JalaliDate.daysBetween(14051010, 14051009));
        assertEquals(364, JalaliDate.daysBetween(14050101, 14051229));
        assertEquals(365, JalaliDate.daysBetween(14050101, 14060101));
        assertEquals(365, JalaliDate.daysBetween(14030101, 14031230));
        assertEquals(366, JalaliDate.daysBetween(14030101, 14040101));
    }

    @Test
    public void validationAndFormatting() {
        assertTrue(JalaliDate.isValid(1403, 12, 30));
        assertFalse(JalaliDate.isValid(1404, 12, 30));
        assertFalse(JalaliDate.isValid(1405, 7, 31));
        assertEquals("۱۰ دی ۱۴۰۵", JalaliDate.formatLong(14051010));
        assertEquals("۱۴۰۵/۱۰/۱۰", JalaliDate.formatNumeric(14051010));
    }

    @Test
    public void reminderStatusTransitions() {
        int today = 14051010;
        // 500 km left with 500 km warning => upcoming
        assertEquals(ReminderLogic.UPCOMING, ReminderLogic.status(0, 80500, today, 80000, 0, 500));
        // 501 km left => OK
        assertEquals(ReminderLogic.OK, ReminderLogic.status(0, 80501, today, 80000, 0, 500));
        // exactly at the limit => due
        assertEquals(ReminderLogic.DUE, ReminderLogic.status(0, 80000, today, 80000, 0, 500));
        // one km past => overdue
        assertEquals(ReminderLogic.OVERDUE, ReminderLogic.status(0, 79999, today, 80000, 0, 500));
        // date-based: due today => due, 1 day before with 0-day warning => OK
        assertEquals(ReminderLogic.DUE, ReminderLogic.status(today, 0, today, 80000, 14, 500));
        assertEquals(ReminderLogic.UPCOMING, ReminderLogic.status(14051020, 0, today, 80000, 14, 500));
        assertEquals(ReminderLogic.UPCOMING, ReminderLogic.status(14051024, 0, today, 80000, 14, 500));
        assertEquals(ReminderLogic.OK, ReminderLogic.status(14051025, 0, today, 80000, 14, 500));
        assertEquals(ReminderLogic.OVERDUE, ReminderLogic.status(14051009, 0, today, 80000, 14, 500));
        // no schedule
        assertEquals(ReminderLogic.NONE, ReminderLogic.status(0, 0, today, 80000, 14, 500));
        // km only, odometer unknown
        assertEquals(ReminderLogic.UNKNOWN, ReminderLogic.status(0, 85000, today, 0, 14, 500));
    }
}

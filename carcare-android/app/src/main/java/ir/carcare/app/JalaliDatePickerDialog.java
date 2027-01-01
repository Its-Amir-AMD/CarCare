package ir.carcare.app;

import android.content.Context;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.NumberPicker;
import android.widget.TextView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/** A simple, fully offline Jalali date picker with year, month and day wheels. */
public final class JalaliDatePickerDialog {

    private JalaliDatePickerDialog() {}

    public interface OnDateSelected {
        void onSelected(int dateJalali);
    }

    private static final int MIN_YEAR = 1350;
    private static final int MAX_YEAR = 1450;

    public static void show(Context ctx, int initialDate, OnDateSelected callback) {
        int start = initialDate > 0 ? initialDate : JalaliDate.today();
        if (!JalaliDate.isValid(JalaliDate.year(start), JalaliDate.month(start), JalaliDate.day(start))) {
            start = JalaliDate.today();
        }
        int startYear = Math.max(MIN_YEAR, Math.min(MAX_YEAR, JalaliDate.year(start)));
        int startMonth = JalaliDate.month(start);
        int startDay = JalaliDate.day(start);

        final boolean[] updating = {false};
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.HORIZONTAL);
        root.setLayoutDirection(LinearLayout.LAYOUT_DIRECTION_RTL);
        root.setGravity(Gravity.CENTER);
        int pad = Ui.dp(ctx, 20);
        root.setPadding(pad, pad, pad, 0);

        NumberPicker yearPicker = new NumberPicker(ctx);
        NumberPicker monthPicker = new NumberPicker(ctx);
        NumberPicker dayPicker = new NumberPicker(ctx);

        for (NumberPicker p : new NumberPicker[]{yearPicker, monthPicker, dayPicker}) {
            p.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
            p.setWrapSelectorWheel(false);
        }

        yearPicker.setMinValue(0);
        yearPicker.setMaxValue(MAX_YEAR - MIN_YEAR);
        String[] yearLabels = new String[MAX_YEAR - MIN_YEAR + 1];
        for (int i = 0; i < yearLabels.length; i++) yearLabels[i] = Fmt.fa(String.valueOf(MIN_YEAR + i));
        yearPicker.setDisplayedValues(yearLabels);
        yearPicker.setValue(startYear - MIN_YEAR);

        monthPicker.setMinValue(0);
        monthPicker.setMaxValue(11);
        monthPicker.setDisplayedValues(JalaliDate.MONTHS.clone());
        monthPicker.setValue(startMonth - 1);

        dayPicker.setMinValue(0);
        dayPicker.setMaxValue(30);
        refreshDays(dayPicker, startYear, startMonth, startDay);

        final int[] currentDay = {startDay};

        NumberPicker.OnValueChangeListener change = (picker, oldVal, newVal) -> {
            if (updating[0]) return;
            updating[0] = true;
            int y = MIN_YEAR + yearPicker.getValue();
            int m = monthPicker.getValue() + 1;
            int len = JalaliDate.monthLength(y, m);
            int wantedDay = Math.min(currentDay[0], len);
            refreshDays(dayPicker, y, m, wantedDay);
            currentDay[0] = dayPicker.getValue() + 1;
            updating[0] = false;
        };
        yearPicker.setOnValueChangedListener(change);
        monthPicker.setOnValueChangedListener(change);
        dayPicker.setOnValueChangedListener((picker, oldVal, newVal) -> {
            if (!updating[0]) currentDay[0] = newVal + 1;
        });

        root.addView(column(ctx, "سال", yearPicker));
        root.addView(column(ctx, "ماه", monthPicker));
        root.addView(column(ctx, "روز", dayPicker));

        new MaterialAlertDialogBuilder(ctx)
                .setTitle("انتخاب تاریخ شمسی")
                .setView(root)
                .setNegativeButton("انصراف", null)
                .setPositiveButton("تأیید", (dialog, which) -> {
                    int y = MIN_YEAR + yearPicker.getValue();
                    int m = monthPicker.getValue() + 1;
                    int d = dayPicker.getValue() + 1;
                    d = Math.min(d, JalaliDate.monthLength(y, m));
                    int result = JalaliDate.encode(y, m, d);
                    if (JalaliDate.isValid(y, m, d) && callback != null) callback.onSelected(result);
                })
                .show();
    }

    private static void refreshDays(NumberPicker picker, int year, int month, int wantedDay) {
        int len = JalaliDate.monthLength(year, month);
        String[] values = new String[len];
        for (int i = 0; i < len; i++) values[i] = Fmt.fa(String.valueOf(i + 1));
        picker.setDisplayedValues(null);
        picker.setMinValue(0);
        picker.setMaxValue(len - 1);
        picker.setDisplayedValues(values);
        picker.setValue(Math.max(0, Math.min(len - 1, wantedDay - 1)));
    }

    private static LinearLayout column(Context ctx, String label, NumberPicker picker) {
        LinearLayout col = new LinearLayout(ctx);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams colLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        col.setLayoutParams(colLp);
        TextView tv = new TextView(ctx);
        tv.setText(label);
        tv.setTextSize(12);
        tv.setGravity(Gravity.CENTER);
        tv.setTextColor(ctx.getColor(R.color.text_secondary));
        tv.setTypeface(androidx.core.content.res.ResourcesCompat.getFont(ctx, R.font.vazirmatn_medium));
        col.addView(tv);
        picker.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(ctx, 140)));
        col.addView(picker);
        return col;
    }
}

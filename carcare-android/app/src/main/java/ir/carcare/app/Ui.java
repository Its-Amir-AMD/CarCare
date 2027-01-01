package ir.carcare.app;

import android.content.Context;
import android.content.res.ColorStateList;
import android.text.InputType;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.ContextCompat;

import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

/** Small shared UI helpers. All screens are laid out right-to-left. */
public final class Ui {

    private Ui() {}

    public static int dp(Context ctx, float value) {
        return Math.round(value * ctx.getResources().getDisplayMetrics().density);
    }

    public static void toast(Context ctx, String message) {
        Toast.makeText(ctx.getApplicationContext(), message, Toast.LENGTH_LONG).show();
    }

    public static String text(TextInputEditText edit) {
        return edit.getText() == null ? "" : edit.getText().toString().trim();
    }

    public static void setText(TextInputEditText edit, String value) {
        edit.setText(value == null ? "" : value);
    }

    /** Sets up an exposed dropdown. The callback receives the selected index. */
    public static void dropdown(Context ctx, TextInputLayout til, MaterialAutoCompleteTextView act,
                                List<String> labels, int selected, IntConsumer onSelect) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(ctx, R.layout.item_dropdown, labels);
        act.setAdapter(adapter);
        act.setOnItemClickListener(null);
        int safe = (selected >= 0 && selected < labels.size()) ? selected : -1;
        if (safe >= 0) act.setText(labels.get(safe), false);
        else act.setText("", false);
        act.setOnItemClickListener((parent, view, position, id) -> {
            if (onSelect != null) onSelect.accept(position);
        });
    }

    public static double parseNumber(TextInputEditText edit) {
        return Fmt.parseNumber(text(edit));
    }

    /**
     * Reads an optional/required number. Returns null and marks the field when invalid.
     * The message is written on the TextInputLayout.
     */
    public static Double number(TextInputLayout til, TextInputEditText edit, boolean required,
                                double min, double max, String rangeMessage) {
        til.setError(null);
        String raw = text(edit);
        if (raw.isEmpty()) {
            if (required) {
                til.setError("این فیلد الزامی است");
                return null;
            }
            return 0d;
        }
        double v = Fmt.parseNumber(raw);
        if (Double.isNaN(v) || Double.isInfinite(v)) {
            til.setError("عدد معتبر وارد کنید");
            return null;
        }
        if (v < min || v > max) {
            til.setError(rangeMessage != null ? rangeMessage : "مقدار وارد شده معتبر نیست");
            return null;
        }
        return v;
    }

    public static boolean required(TextInputLayout til, TextInputEditText edit) {
        til.setError(null);
        if (text(edit).isEmpty()) {
            til.setError("این فیلد الزامی است");
            return false;
        }
        return true;
    }

    public static void clearErrors(TextInputLayout... tils) {
        for (TextInputLayout t : tils) if (t != null) t.setError(null);
    }

    public static void pill(TextView view, String text, int bgColorRes, int textColorRes) {
        Context ctx = view.getContext();
        view.setText(text);
        view.setBackgroundResource(R.drawable.bg_pill);
        view.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(ctx, bgColorRes)));
        view.setTextColor(ContextCompat.getColor(ctx, textColorRes));
    }

    public static List<String> carLabels(List<Models.Car> cars) {
        List<String> labels = new ArrayList<>();
        for (Models.Car c : cars) labels.add(Fmt.carTitle(c));
        return labels;
    }

    public static Models.Car findCar(List<Models.Car> cars, long id) {
        for (Models.Car c : cars) if (c.id == id) return c;
        return null;
    }

    /** Makes a date field read-only and opens the Jalali date picker on tap. */
    public static void attachDatePicker(TextInputEditText edit, int initialDate, IntConsumer onChange) {
        edit.setInputType(InputType.TYPE_NULL);
        edit.setFocusable(false);
        edit.setClickable(true);
        edit.setCursorVisible(false);
        edit.setLongClickable(false);
        int start = initialDate > 0 ? initialDate : JalaliDate.today();
        setDate(edit, start);
        View.OnClickListener open = v -> {
            int current = getDate(edit);
            JalaliDatePickerDialog.show(v.getContext(), current, chosen -> {
                setDate(edit, chosen);
                if (onChange != null) onChange.accept(chosen);
            });
        };
        edit.setOnClickListener(open);
        View parent = (View) edit.getParent();
        if (parent != null) {
            View end = parent.findViewById(com.google.android.material.R.id.text_input_end_icon);
            if (end != null) end.setOnClickListener(open);
        }
    }

    public static void setDate(TextInputEditText edit, int dateJalali) {
        edit.setTag(dateJalali);
        edit.setText(JalaliDate.formatNumeric(dateJalali));
    }

    public static int getDate(TextInputEditText edit) {
        Object tag = edit.getTag();
        return tag instanceof Integer ? (Integer) tag : 0;
    }

    public static void setVisible(View view, boolean visible) {
        view.setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    public static void margins(View view, int left, int top, int right, int bottom) {
        ViewGroup.LayoutParams lp = view.getLayoutParams();
        if (lp instanceof ViewGroup.MarginLayoutParams) {
            ((ViewGroup.MarginLayoutParams) lp).setMargins(left, top, right, bottom);
            view.setLayoutParams(lp);
        }
    }
}

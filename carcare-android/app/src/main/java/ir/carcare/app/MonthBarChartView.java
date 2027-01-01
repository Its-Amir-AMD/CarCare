package ir.carcare.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Lightweight bar chart for the last six Jalali months. Drawn with Canvas, no external library. */
public class MonthBarChartView extends View {

    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint valuePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint emptyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private List<Models.MonthTotal> data = new ArrayList<>();

    public MonthBarChartView(Context context) {
        super(context);
        init();
    }

    public MonthBarChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public MonthBarChartView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        trackPaint.setColor(ContextCompat.getColor(getContext(), R.color.neutral_bg));
        barPaint.setColor(ContextCompat.getColor(getContext(), R.color.chart));
        gridPaint.setColor(ContextCompat.getColor(getContext(), R.color.divider));
        gridPaint.setStrokeWidth(Ui.dp(getContext(), 1));
        Typeface regular = ResourcesCompat.getFont(getContext(), R.font.vazirmatn_regular);
        Typeface medium = ResourcesCompat.getFont(getContext(), R.font.vazirmatn_medium);
        labelPaint.setColor(ContextCompat.getColor(getContext(), R.color.text_secondary));
        labelPaint.setTextSize(sp(11));
        labelPaint.setTextAlign(Paint.Align.CENTER);
        labelPaint.setTypeface(regular);
        valuePaint.setColor(ContextCompat.getColor(getContext(), R.color.text_primary));
        valuePaint.setTextSize(sp(10));
        valuePaint.setTextAlign(Paint.Align.CENTER);
        valuePaint.setTypeface(medium);
        emptyPaint.setColor(ContextCompat.getColor(getContext(), R.color.text_secondary));
        emptyPaint.setTextSize(sp(13));
        emptyPaint.setTextAlign(Paint.Align.CENTER);
        emptyPaint.setTypeface(regular);
    }

    private float dp(float v) { return v * getResources().getDisplayMetrics().density; }

    private float sp(float v) { return v * getResources().getDisplayMetrics().scaledDensity; }

    public void setData(List<Models.MonthTotal> months) {
        data = months == null ? new ArrayList<>() : months;
        StringBuilder cd = new StringBuilder("نمودار هزینه ماهانه: ");
        for (Models.MonthTotal m : data) {
            cd.append(m.label).append(" ").append(Fmt.money(getContext(), m.total)).append("، ");
        }
        setContentDescription(cd.toString());
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        int height = MeasureSpec.getMode(heightMeasureSpec) == MeasureSpec.UNSPECIFIED ? Ui.dp(getContext(), 230) : MeasureSpec.getSize(heightMeasureSpec);
        setMeasuredDimension(width, height);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float left = dp(6);
        float right = getWidth() - dp(6);
        float top = dp(26);
        float bottom = getHeight() - dp(30);
        float chartHeight = bottom - top;
        if (chartHeight <= 0 || right <= left) return;

        double max = 0;
        for (Models.MonthTotal m : data) max = Math.max(max, m.total);

        // Horizontal grid lines
        for (int i = 0; i <= 3; i++) {
            float y = bottom - chartHeight * i / 3f;
            canvas.drawLine(left, y, right, y, gridPaint);
        }

        if (data.isEmpty() || max <= 0) {
            float cy = top + chartHeight / 2f;
            canvas.drawText("هنوز هزینه‌ای برای نمایش وجود ندارد", (left + right) / 2f, cy + sp(4), emptyPaint);
            return;
        }

        int n = data.size();
        float slot = (right - left) / n;
        float barWidth = Math.min(dp(34), slot * 0.46f);
        float radius = barWidth / 2f;
        float baseline = bottom;

        for (int i = 0; i < n; i++) {
            Models.MonthTotal item = data.get(i);
            float cx = left + slot * i + slot / 2f;

            // Full-height background track
            rect.set(cx - barWidth / 2f, top, cx + barWidth / 2f, bottom);
            canvas.drawRoundRect(rect, radius, radius, trackPaint);

            float ratio = (float) Math.max(0, Math.min(1, item.total / max));
            float barHeight = (float) (chartHeight * ratio);
            if (item.total > 0) barHeight = Math.max(barHeight, dp(6));
            if (barHeight > 0) {
                rect.set(cx - barWidth / 2f, baseline - barHeight, cx + barWidth / 2f, baseline);
                canvas.drawRoundRect(rect, radius, radius, barPaint);
            }

            String value = Fmt.compactMoneyShort(getContext(), item.total);
            float valueY = baseline - barHeight - dp(7);
            if (valueY < top - dp(6)) valueY = top - dp(6);
            canvas.drawText(value, cx, valueY, valuePaint);

            float labelY = bottom + sp(17);
            String label = item.label;
            // Keep the label inside the view width
            float maxWidth = slot - dp(2);
            if (labelPaint.measureText(label) > maxWidth) {
                label = Fmt.fa(String.format(Locale.US, "%d/%d", JalaliDate.month(JalaliDate.encode(item.year, item.month, 1)), item.month));
                label = JalaliDate.MONTHS[Math.max(0, Math.min(11, item.month - 1))];
            }
            canvas.drawText(label, cx, labelY, labelPaint);
        }
    }
}

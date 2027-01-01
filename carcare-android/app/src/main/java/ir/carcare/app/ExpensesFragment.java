package ir.carcare.app;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.List;

/** Financial dashboard: month/year/total, split by cost type, 6-month chart, and a per-car report. */
public class ExpensesFragment extends Fragment {

    private TextInputLayout tilCar;
    private MaterialAutoCompleteTextView actCar;
    private TextView tvEmpty, tvMonth, tvMonthLabel, tvYear, tvYearLabel, tvTotal, tvOil, tvLabor, tvServices;
    private TextView tvPerCarEmpty;
    private LinearLayout perCarContainer;
    private MonthBarChartView chart;

    private final List<Models.Car> cars = new ArrayList<>(); // index 0 is null = all cars
    private int selectedCarIndex = 0;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_expenses, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(v, savedInstanceState);
        tilCar = v.findViewById(R.id.tilExpCar);
        actCar = v.findViewById(R.id.actExpCar);
        tvEmpty = v.findViewById(R.id.tvExpEmpty);
        tvMonth = v.findViewById(R.id.tvExpMonth);
        tvMonthLabel = v.findViewById(R.id.tvExpMonthLabel);
        tvYear = v.findViewById(R.id.tvExpYear);
        tvYearLabel = v.findViewById(R.id.tvExpYearLabel);
        tvTotal = v.findViewById(R.id.tvExpTotal);
        tvOil = v.findViewById(R.id.tvExpOil);
        tvLabor = v.findViewById(R.id.tvExpLabor);
        tvServices = v.findViewById(R.id.tvExpServices);
        chart = v.findViewById(R.id.chartExpenses);
        perCarContainer = v.findViewById(R.id.expPerCarContainer);
        tvPerCarEmpty = v.findViewById(R.id.tvExpPerCarEmpty);
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshFilter();
        render();
    }

    private void refreshFilter() {
        Context ctx = requireContext();
        long previousCarId = 0;
        if (selectedCarIndex > 0 && selectedCarIndex < cars.size() && cars.get(selectedCarIndex) != null) {
            previousCarId = cars.get(selectedCarIndex).id;
        }
        cars.clear();
        cars.add(null);
        cars.addAll(DbHelper.get(ctx).getCars());
        selectedCarIndex = 0;
        if (previousCarId != 0) {
            for (int i = 1; i < cars.size(); i++) {
                if (cars.get(i).id == previousCarId) selectedCarIndex = i;
            }
        }
        List<String> labels = new ArrayList<>();
        labels.add("همه خودروها");
        for (int i = 1; i < cars.size(); i++) labels.add(Fmt.carTitle(cars.get(i)));
        Ui.dropdown(ctx, tilCar, actCar, labels, selectedCarIndex, pos -> {
            selectedCarIndex = pos;
            render();
        });
    }

    private long selectedCarId() {
        if (selectedCarIndex > 0 && selectedCarIndex < cars.size() && cars.get(selectedCarIndex) != null) {
            return cars.get(selectedCarIndex).id;
        }
        return 0;
    }

    private void render() {
        Context ctx = getContext();
        if (ctx == null) return;
        DbHelper db = DbHelper.get(ctx);
        long carId = selectedCarId();
        int today = JalaliDate.today();
        int jy = JalaliDate.year(today);
        int jm = JalaliDate.month(today);

        Models.Expense month = db.expense(carId, jy, jm);
        Models.Expense year = db.expense(carId, jy, 0);
        Models.Expense all = db.expense(carId, 0, 0);

        tvMonth.setText(Fmt.money(ctx, month.total()));
        tvMonthLabel.setText(JalaliDate.MONTHS[jm - 1] + " " + Fmt.fa(String.valueOf(jy)));
        tvYear.setText(Fmt.money(ctx, year.total()));
        tvYearLabel.setText("سال " + Fmt.fa(String.valueOf(jy)));
        tvTotal.setText(Fmt.money(ctx, all.total()));
        tvOil.setText(Fmt.money(ctx, all.oilAndFilter));
        tvLabor.setText(Fmt.money(ctx, all.labor));
        tvServices.setText(Fmt.money(ctx, all.otherServices));

        boolean empty = db.getHistory(carId, null).isEmpty();
        tvEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);

        List<Models.MonthTotal> months = new ArrayList<>();
        int currentTotalMonth = jy * 12 + (jm - 1);
        for (int i = 5; i >= 0; i--) {
            int total = currentTotalMonth - i;
            int y = Math.floorDiv(total, 12);
            int m = Math.floorMod(total, 12) + 1;
            Models.MonthTotal mt = new Models.MonthTotal(y, m, JalaliDate.MONTHS[m - 1]);
            mt.total = db.expense(carId, y, m).total();
            months.add(mt);
        }
        chart.setData(months);

        // Per-car report
        perCarContainer.removeAllViews();
        List<Models.Car> reportCars = new ArrayList<>();
        for (int i = 1; i < cars.size(); i++) {
            Models.Car c = cars.get(i);
            if (c == null) continue;
            if (carId == 0 || c.id == carId) reportCars.add(c);
        }
        if (reportCars.isEmpty()) {
            tvPerCarEmpty.setVisibility(View.VISIBLE);
            tvPerCarEmpty.setText("برای نمایش گزارش هر خودرو، ابتدا یک خودرو و هزینه‌های آن را ثبت کنید.");
            return;
        }
        tvPerCarEmpty.setVisibility(View.GONE);
        for (int i = 0; i < reportCars.size(); i++) {
            Models.Car c = reportCars.get(i);
            double totalCost = db.expense(c.id, 0, 0).total();
            double monthCost = db.expense(c.id, jy, jm).total();
            int records = db.getHistory(c.id, null).size();
            perCarContainer.addView(buildCarRow(ctx, c, totalCost, monthCost, records));
            if (i < reportCars.size() - 1) {
                View divider = new View(ctx);
                divider.setBackgroundColor(ContextCompat.getColor(ctx, R.color.divider));
                perCarContainer.addView(divider, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(ctx, 1)));
            }
        }
    }

    private View buildCarRow(Context ctx, Models.Car car, double totalCost, double monthCost, int records) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setLayoutDirection(LinearLayout.LAYOUT_DIRECTION_RTL);
        row.setGravity(android.view.Gravity.CENTER_VERTICAL);
        row.setPadding(0, Ui.dp(ctx, 12), 0, Ui.dp(ctx, 12));

        LinearLayout texts = new LinearLayout(ctx);
        texts.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        texts.setLayoutParams(tlp);

        TextView name = new TextView(ctx);
        name.setText(Fmt.carTitle(car));
        name.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        name.setTextSize(14);
        name.setTypeface(ResourcesCompat.getFont(ctx, R.font.vazirmatn_bold));
        texts.addView(name);

        TextView meta = new TextView(ctx);
        meta.setText(records == 0 ? "بدون سابقه هزینه" : Fmt.fa(String.valueOf(records)) + " سرویس • این ماه: " + Fmt.money(ctx, monthCost));
        meta.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
        meta.setTextSize(12);
        meta.setPadding(0, Ui.dp(ctx, 2), 0, 0);
        texts.addView(meta);
        row.addView(texts);

        TextView total = new TextView(ctx);
        total.setText(Fmt.money(ctx, totalCost));
        total.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        total.setTextSize(14);
        total.setTypeface(ResourcesCompat.getFont(ctx, R.font.vazirmatn_bold));
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        vlp.setMarginStart(Ui.dp(ctx, 10));
        total.setLayoutParams(vlp);
        row.addView(total);
        return row;
    }
}

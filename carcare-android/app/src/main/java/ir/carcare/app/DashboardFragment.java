package ir.carcare.app;

import android.content.Context;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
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

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.List;

/** Home dashboard: active car, oil status, next service, alerts and monthly cost. */
public class DashboardFragment extends Fragment {

    private MaterialCardView emptyState;
    private View contentContainer;
    private TextInputLayout tilActiveCar;
    private MaterialAutoCompleteTextView actActiveCar;
    private TextView tvHeroName, tvHeroSub, tvHeroOdometer, tvOilStatus, tvOilLast, tvOilRemaining, tvOilNext;
    private TextView tvNextServiceStatus, tvNextServiceTitle, tvNextServiceDetail, tvNextServiceRemaining;
    private LinearProgressIndicator progressOil;
    private MaterialButton btnEditOil;
    private LinearLayout alertsContainer;
    private TextView tvCostMonthLabel, tvCostMonth, tvCostYearLabel, tvCostYear;

    private final List<Models.Car> cars = new ArrayList<>();
    private long selectedCarId = 0;
    private int oilStatus = ReminderLogic.NONE;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_dashboard, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(v, savedInstanceState);
        emptyState = v.findViewById(R.id.emptyState);
        contentContainer = v.findViewById(R.id.contentContainer);
        tilActiveCar = v.findViewById(R.id.tilActiveCar);
        actActiveCar = v.findViewById(R.id.actActiveCar);
        tvHeroName = v.findViewById(R.id.tvHeroName);
        tvHeroSub = v.findViewById(R.id.tvHeroSub);
        tvHeroOdometer = v.findViewById(R.id.tvHeroOdometer);
        tvOilStatus = v.findViewById(R.id.tvOilStatus);
        tvOilLast = v.findViewById(R.id.tvOilLast);
        tvOilRemaining = v.findViewById(R.id.tvOilRemaining);
        tvOilNext = v.findViewById(R.id.tvOilNext);
        progressOil = v.findViewById(R.id.progressOil);
        btnEditOil = v.findViewById(R.id.btnEditOil);
        tvNextServiceStatus = v.findViewById(R.id.tvNextServiceStatus);
        tvNextServiceTitle = v.findViewById(R.id.tvNextServiceTitle);
        tvNextServiceDetail = v.findViewById(R.id.tvNextServiceDetail);
        tvNextServiceRemaining = v.findViewById(R.id.tvNextServiceRemaining);
        alertsContainer = v.findViewById(R.id.alertsContainer);
        tvCostMonthLabel = v.findViewById(R.id.tvCostMonthLabel);
        tvCostMonth = v.findViewById(R.id.tvCostMonth);
        tvCostYearLabel = v.findViewById(R.id.tvCostYearLabel);
        tvCostYear = v.findViewById(R.id.tvCostYear);

        v.findViewById(R.id.btnEmptyAdd).setOnClickListener(view ->
                openSub(new CarFormFragment(), "افزودن خودرو"));
        v.findViewById(R.id.btnManageCars).setOnClickListener(view -> openSub(new CarsFragment(), "خودروهای من"));
        v.findViewById(R.id.btnUpdateOdometer).setOnClickListener(view -> showOdometerDialog());
        v.findViewById(R.id.btnAddOil).setOnClickListener(view -> {
            if (selectedCarId == 0) return;
            openSub(OilFormFragment.newInstance(selectedCarId, 0), "ثبت تعویض روغن");
        });
        v.findViewById(R.id.btnAddService).setOnClickListener(view -> {
            if (selectedCarId == 0) return;
            openSub(ServiceFormFragment.newInstance(selectedCarId, 0), "ثبت سرویس");
        });
        btnEditOil.setOnClickListener(view -> {
            if (selectedCarId == 0) return;
            Models.OilChange oil = DbHelper.get(requireContext()).latestOil(selectedCarId);
            if (oil != null) openSub(OilFormFragment.newInstance(selectedCarId, oil.id), "ویرایش تعویض روغن");
        });
        v.findViewById(R.id.btnExpenses).setOnClickListener(view -> ((MainActivity) requireActivity()).openExpensesTab());
        v.findViewById(R.id.btnReminders).setOnClickListener(view ->
                openSub(new RemindersFragment(), "یادآورها و اعلان‌ها"));
    }

    private void openSub(Fragment f, String title) {
        if (getActivity() instanceof MainActivity) ((MainActivity) getActivity()).openSub(f, title);
    }

    @Override
    public void onResume() {
        super.onResume();
        loadData();
    }

    private void loadData() {
        DbHelper db = DbHelper.get(requireContext());
        cars.clear();
        cars.addAll(db.getCars());
        if (cars.isEmpty()) {
            emptyState.setVisibility(View.VISIBLE);
            contentContainer.setVisibility(View.GONE);
            return;
        }
        emptyState.setVisibility(View.GONE);
        contentContainer.setVisibility(View.VISIBLE);

        long saved = Prefs.selectedCar(requireContext());
        selectedCarId = saved;
        if (Ui.findCar(cars, selectedCarId) == null) {
            selectedCarId = cars.get(0).id;
            Prefs.setSelectedCar(requireContext(), selectedCarId);
        }
        int selectedIndex = 0;
        for (int i = 0; i < cars.size(); i++) {
            if (cars.get(i).id == selectedCarId) selectedIndex = i;
        }
        Ui.dropdown(requireContext(), tilActiveCar, actActiveCar, Ui.carLabels(cars), selectedIndex, pos -> {
            if (pos < 0 || pos >= cars.size()) return;
            selectedCarId = cars.get(pos).id;
            Prefs.setSelectedCar(requireContext(), selectedCarId);
            renderSelected();
        });
        renderSelected();
    }

    private void renderSelected() {
        Models.Car car = Ui.findCar(cars, selectedCarId);
        if (car == null) return;
        Context ctx = requireContext();
        DbHelper db = DbHelper.get(ctx);
        int today = JalaliDate.today();

        // Hero
        tvHeroName.setText(Fmt.carTitle(car));
        String year = car.year > 0 ? "مدل " + Fmt.fa(String.valueOf(car.year)) : "";
        String plate = car.plate.isEmpty() ? "" : "پلاک " + car.plate;
        String sub = Fmt.join(" • ", plate, car.trim, year);
        tvHeroSub.setText(sub.isEmpty() ? "مشخصات تکمیلی ثبت نشده است" : sub);
        tvHeroOdometer.setText(Fmt.distance(ctx, car.odometerKm));

        // Oil status (only the latest oil change defines the next oil service)
        Models.OilChange oil = db.latestOil(car.id);
        if (oil == null) {
            oilStatus = ReminderLogic.NONE;
            Ui.pill(tvOilStatus, "ثبت نشده", R.color.neutral_bg, R.color.text_secondary);
            tvOilLast.setText("هنوز تعویض روغنی برای این خودرو ثبت نشده است.");
            tvOilRemaining.setText("برای شروع، اولین تعویض روغن را ثبت کنید.");
            tvOilNext.setText("");
            progressOil.setProgressCompat(0, false);
            progressOil.setIndicatorColor(ContextCompat.getColor(ctx, R.color.primary));
            btnEditOil.setVisibility(View.GONE);
        } else {
            oilStatus = ReminderLogic.status(oil.nextDateJalali, oil.nextOdometerKm, today,
                    car.odometerKm, oil.remindBeforeDays, oil.remindBeforeKm);
            Ui.pill(tvOilStatus, ReminderLogic.statusLabel(oilStatus),
                    ReminderLogic.bgColorRes(oilStatus), ReminderLogic.textColorRes(oilStatus));
            String standard = oil.standard.isEmpty() ? "" : "استاندارد " + oil.standard;
            tvOilLast.setText("آخرین تعویض: " + JalaliDate.formatLong(oil.dateJalali) + " • "
                    + Fmt.distance(ctx, oil.odometerKm) + "\n"
                    + Fmt.join(" • ", oil.oilBrand + " " + oil.oilName, oil.viscosity, standard));
            boolean hasSchedule = oil.nextDateJalali > 0 || oil.nextOdometerKm > 0;
            if (hasSchedule) {
                tvOilRemaining.setText(ReminderLogic.remainingSummary(ctx, oil.nextDateJalali, oil.nextOdometerKm, today, car.odometerKm));
                tvOilNext.setText("موعد بعدی: " + ReminderLogic.dueSummary(ctx, oil.nextDateJalali, oil.nextOdometerKm));
            } else {
                tvOilRemaining.setText("موعدی برای سرویس بعدی تعیین نشده است.");
                tvOilNext.setText("برای محاسبه سرویس بعدی، فاصله کیلومتری یا زمانی را در ویرایش روغن وارد کنید.");
            }
            progressOil.setProgressCompat(Math.round(oilProgress(ctx, oil, car, today)), true);
            progressOil.setIndicatorColor(ContextCompat.getColor(ctx, progressColorRes(oilStatus)));
            btnEditOil.setVisibility(View.VISIBLE);
        }

        // Next service among other services
        List<Models.ServiceRecord> services = db.getServices(car.id);
        Models.ServiceRecord next = null;
        int nextStatus = ReminderLogic.NONE;
        for (Models.ServiceRecord s : services) {
            if (s.nextDateJalali <= 0 && s.nextOdometerKm <= 0) continue;
            int st = ReminderLogic.status(s.nextDateJalali, s.nextOdometerKm, today,
                    car.odometerKm, s.remindBeforeDays, s.remindBeforeKm);
            if (next == null || priority(st) > priority(nextStatus)) {
                next = s;
                nextStatus = st;
            }
        }
        if (next == null) {
            Ui.setVisible(tvNextServiceStatus, false);
            tvNextServiceTitle.setText("سرویس زمان‌بندی‌شده‌ای ندارید");
            tvNextServiceDetail.setText("برای فیلترها، لنت ترمز، باتری و سایر موارد، سرویس جدید ثبت کنید.");
            tvNextServiceRemaining.setText("");
        } else {
            Ui.setVisible(tvNextServiceStatus, true);
            Ui.pill(tvNextServiceStatus, ReminderLogic.statusLabel(nextStatus),
                    ReminderLogic.bgColorRes(nextStatus), ReminderLogic.textColorRes(nextStatus));
            tvNextServiceTitle.setText(next.title());
            tvNextServiceDetail.setText("موعد بعدی: " + ReminderLogic.dueSummary(ctx, next.nextDateJalali, next.nextOdometerKm));
            tvNextServiceRemaining.setText(ReminderLogic.remainingSummary(ctx, next.nextDateJalali, next.nextOdometerKm, today, car.odometerKm));
        }

        // Alerts for the active car
        alertsContainer.removeAllViews();
        List<String> alerts = new ArrayList<>();
        List<Integer> alertColors = new ArrayList<>();
        if (oil != null && isAlert(oilStatus)) {
            alerts.add("روغن موتور: " + ReminderLogic.statusLabel(oilStatus) + " — "
                    + ReminderLogic.remainingSummary(ctx, oil.nextDateJalali, oil.nextOdometerKm, today, car.odometerKm));
            alertColors.add(ReminderLogic.textColorRes(oilStatus));
        }
        for (Models.ServiceRecord s : services) {
            if (!s.remindEnabled) continue;
            int st = ReminderLogic.status(s.nextDateJalali, s.nextOdometerKm, today,
                    car.odometerKm, s.remindBeforeDays, s.remindBeforeKm);
            if (isAlert(st)) {
                alerts.add(s.title() + ": " + ReminderLogic.statusLabel(st) + " — "
                        + ReminderLogic.remainingSummary(ctx, s.nextDateJalali, s.nextOdometerKm, today, car.odometerKm));
                alertColors.add(ReminderLogic.textColorRes(st));
            }
        }
        for (Models.Reminder r : db.getReminders()) {
            if (!r.enabled) continue;
            if (r.carId != 0 && r.carId != car.id) continue;
            double dueKm = r.carId == car.id ? r.dueOdometerKm : 0;
            int st = ReminderLogic.status(r.dueDateJalali, dueKm, today, car.odometerKm, r.remindBeforeDays, r.remindBeforeKm);
            if (isAlert(st)) {
                alerts.add("یادآور «" + r.title + "»: " + ReminderLogic.statusLabel(st) + " — "
                        + ReminderLogic.remainingSummary(ctx, r.dueDateJalali, dueKm, today, car.odometerKm));
                alertColors.add(ReminderLogic.textColorRes(st));
            }
        }
        if (alerts.isEmpty()) {
            TextView tv = new TextView(ctx);
            tv.setText("هشدار فعالی وجود ندارد. همه چیز طبق برنامه است.");
            tv.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
            tv.setTextSize(13);
            tv.setPadding(0, Ui.dp(ctx, 4), 0, Ui.dp(ctx, 2));
            alertsContainer.addView(tv);
        } else {
            Typeface regular = ResourcesCompat.getFont(ctx, R.font.vazirmatn_regular);
            for (int i = 0; i < alerts.size(); i++) {
                LinearLayout row = new LinearLayout(ctx);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setLayoutDirection(LinearLayout.LAYOUT_DIRECTION_RTL);
                row.setPadding(0, Ui.dp(ctx, 6), 0, Ui.dp(ctx, 6));
                TextView bullet = new TextView(ctx);
                bullet.setText("●");
                bullet.setTextSize(11);
                bullet.setTextColor(ContextCompat.getColor(ctx, alertColors.get(i)));
                row.addView(bullet);
                TextView text = new TextView(ctx);
                text.setText(alerts.get(i));
                text.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
                text.setTextSize(13);
                text.setLineSpacing(0, 1.15f);
                text.setTypeface(regular);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                lp.setMarginStart(Ui.dp(ctx, 6));
                text.setLayoutParams(lp);
                row.addView(text);
                alertsContainer.addView(row);
            }
        }

        // Costs
        int jy = JalaliDate.year(today);
        int jm = JalaliDate.month(today);
        double monthCost = db.expense(car.id, jy, jm).total();
        double yearCost = db.expense(car.id, jy, 0).total();
        tvCostMonthLabel.setText("هزینه این ماه (" + JalaliDate.MONTHS[jm - 1] + " " + Fmt.fa(String.valueOf(jy)) + ")");
        tvCostMonth.setText(Fmt.money(ctx, monthCost));
        tvCostYearLabel.setText("هزینه سال " + Fmt.fa(String.valueOf(jy)));
        tvCostYear.setText(Fmt.money(ctx, yearCost));
    }

    private boolean isAlert(int status) {
        return status == ReminderLogic.UPCOMING || status == ReminderLogic.DUE || status == ReminderLogic.OVERDUE;
    }

    private int priority(int status) {
        switch (status) {
            case ReminderLogic.OVERDUE: return 4;
            case ReminderLogic.DUE: return 3;
            case ReminderLogic.UPCOMING: return 2;
            case ReminderLogic.OK: return 1;
            default: return 0;
        }
    }

    private int progressColorRes(int status) {
        if (status == ReminderLogic.OVERDUE || status == ReminderLogic.DUE) return R.color.danger;
        if (status == ReminderLogic.UPCOMING) return R.color.warning;
        if (status == ReminderLogic.OK) return R.color.success;
        return R.color.primary;
    }

    /** Remaining fraction of the oil interval, 0..100. */
    private float oilProgress(Context ctx, Models.OilChange oil, Models.Car car, int today) {
        double ratio = Double.NaN;
        if (oil.nextOdometerKm > 0 && oil.intervalKm > 0 && car.odometerKm > 0) {
            ratio = (oil.nextOdometerKm - car.odometerKm) / oil.intervalKm;
        } else if (oil.nextDateJalali > 0 && oil.intervalMonths > 0) {
            ratio = JalaliDate.daysBetween(today, oil.nextDateJalali) / (oil.intervalMonths * 30.44);
        }
        if (Double.isNaN(ratio)) return 0f;
        return (float) Math.max(0, Math.min(1, ratio)) * 100f;
    }

    private void showOdometerDialog() {
        Models.Car car = Ui.findCar(cars, selectedCarId);
        if (car == null) return;
        Context ctx = requireContext();
        View view = LayoutInflater.from(ctx).inflate(R.layout.dialog_odometer, null, false);
        TextInputLayout til = view.findViewById(R.id.tilDialogOdometer);
        TextInputEditText edit = view.findViewById(R.id.etDialogOdometer);
        til.setSuffixText(" " + Fmt.distanceUnit(ctx));
        til.setHint("کیلومتر فعلی خودرو (" + Fmt.distanceUnit(ctx) + ")");
        Ui.setText(edit, Fmt.distanceInput(ctx, car.odometerKm));

        androidx.appcompat.app.AlertDialog dialog = new MaterialAlertDialogBuilder(ctx)
                .setTitle("به‌روزرسانی کیلومتر خودرو")
                .setView(view)
                .setNegativeButton("انصراف", null)
                .setPositiveButton("ذخیره", null)
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(b -> {
            Double displayValue = Ui.number(til, edit, true, 0, 5_000_000, "کیلومتر معتبر وارد کنید");
            if (displayValue == null) return;
            double km = Fmt.fromDisplayDistance(ctx, displayValue);
            car.odometerKm = km;
            DbHelper.get(ctx).updateCar(car);
            ReminderScheduler.scheduleNext(ctx);
            dialog.dismiss();
            loadData();
            Ui.toast(ctx, "کیلومتر خودرو به‌روزرسانی شد.");
        }));
        dialog.show();
    }
}

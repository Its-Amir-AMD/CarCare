package ir.carcare.app;

import android.content.Context;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Form for the 14 extra service types plus a custom service. */
public class ServiceFormFragment extends Fragment {

    private static final String ARG_CAR_ID = "car_id";
    private static final String ARG_SERVICE_ID = "service_id";

    private TextInputLayout tilCar, tilType, tilCustom, tilDate, tilOdometer, tilCost;
    private TextInputLayout tilIntervalKm, tilIntervalMonths, tilBeforeKm, tilBeforeDays;
    private TextInputEditText etCustom, etDate, etOdometer, etCost, etNotes;
    private TextInputEditText etIntervalKm, etIntervalMonths, etBeforeKm, etBeforeDays;
    private MaterialAutoCompleteTextView actCar, actType;
    private MaterialSwitch swRemind;
    private TextView tvPreview;

    private final List<Models.Car> cars = new ArrayList<>();
    private long carId = 0;
    private long serviceId = 0;
    private int selectedCarIndex = -1;
    private int selectedTypeIndex = 0;
    private Models.ServiceRecord editing;
    private boolean initializing = true;

    public static ServiceFormFragment newInstance(long carId, long serviceId) {
        ServiceFormFragment f = new ServiceFormFragment();
        Bundle b = new Bundle();
        b.putLong(ARG_CAR_ID, carId);
        b.putLong(ARG_SERVICE_ID, serviceId);
        f.setArguments(b);
        return f;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_service_form, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(v, savedInstanceState);
        Context ctx = requireContext();
        if (getArguments() != null) {
            carId = getArguments().getLong(ARG_CAR_ID, 0);
            serviceId = getArguments().getLong(ARG_SERVICE_ID, 0);
        }

        tilCar = v.findViewById(R.id.tilServiceCar);
        tilType = v.findViewById(R.id.tilServiceType);
        tilCustom = v.findViewById(R.id.tilServiceCustom);
        tilDate = v.findViewById(R.id.tilServiceDate);
        tilOdometer = v.findViewById(R.id.tilServiceOdometer);
        tilCost = v.findViewById(R.id.tilServiceCost);
        tilIntervalKm = v.findViewById(R.id.tilServiceIntervalKm);
        tilIntervalMonths = v.findViewById(R.id.tilServiceIntervalMonths);
        tilBeforeKm = v.findViewById(R.id.tilServiceBeforeKm);
        tilBeforeDays = v.findViewById(R.id.tilServiceBeforeDays);
        etCustom = v.findViewById(R.id.etServiceCustom);
        etDate = v.findViewById(R.id.etServiceDate);
        etOdometer = v.findViewById(R.id.etServiceOdometer);
        etCost = v.findViewById(R.id.etServiceCost);
        etNotes = v.findViewById(R.id.etServiceNotes);
        etIntervalKm = v.findViewById(R.id.etServiceIntervalKm);
        etIntervalMonths = v.findViewById(R.id.etServiceIntervalMonths);
        etBeforeKm = v.findViewById(R.id.etServiceBeforeKm);
        etBeforeDays = v.findViewById(R.id.etServiceBeforeDays);
        actCar = v.findViewById(R.id.actServiceCar);
        actType = v.findViewById(R.id.actServiceType);
        swRemind = v.findViewById(R.id.swServiceRemind);
        tvPreview = v.findViewById(R.id.tvServiceNextPreview);

        String unit = Fmt.distanceUnit(ctx);
        String currency = Fmt.currencyName(ctx);
        tilOdometer.setSuffixText(" " + unit);
        tilOdometer.setHint("کیلومتر خودرو هنگام سرویس * (" + unit + ")");
        tilIntervalKm.setSuffixText(" " + unit);
        tilIntervalKm.setHint("فاصله سرویس (" + unit + ")");
        tilBeforeKm.setSuffixText(" " + unit);
        tilBeforeKm.setHint("یادآوری قبل از (" + unit + ")");
        tilCost.setSuffixText(" " + currency);
        if (Prefs.isMiles(ctx)) {
            tilOdometer.setHint("کارکرد خودرو هنگام سرویس * (مایل)");
            tilIntervalKm.setHint("فاصله سرویس (مایل)");
            tilBeforeKm.setHint("یادآوری قبل از (مایل)");
        }

        DbHelper db = DbHelper.get(ctx);
        cars.addAll(db.getCars());
        if (cars.isEmpty()) {
            Ui.toast(ctx, "ابتدا یک خودرو ثبت کنید.");
            pop();
            return;
        }
        if (serviceId > 0) editing = db.getService(serviceId);

        long initialCarId;
        if (editing != null) initialCarId = editing.carId;
        else if (carId > 0 && Ui.findCar(cars, carId) != null) initialCarId = carId;
        else initialCarId = cars.get(0).id;
        selectedCarIndex = 0;
        for (int i = 0; i < cars.size(); i++) if (cars.get(i).id == initialCarId) selectedCarIndex = i;
        carId = cars.get(selectedCarIndex).id;
        final int initialCarIndex = selectedCarIndex;
        Ui.dropdown(ctx, tilCar, actCar, Ui.carLabels(cars), initialCarIndex, pos -> {
            if (pos < 0 || pos >= cars.size()) return;
            selectedCarIndex = pos;
            carId = cars.get(pos).id;
            if (editing == null && Ui.text(etOdometer).isEmpty()) {
                Models.Car c = cars.get(pos);
                if (c.odometerKm > 0) Ui.setText(etOdometer, Fmt.distanceInput(ctx, c.odometerKm));
            }
            updatePreview();
        });

        selectedTypeIndex = editing != null ? ServiceTypes.indexOf(editing.type) : 0;
        final int initialTypeIndex = selectedTypeIndex;
        Ui.dropdown(ctx, tilType, actType, Arrays.asList(ServiceTypes.formLabels()), initialTypeIndex, pos -> {
            if (pos < 0 || pos >= ServiceTypes.KEYS.length) return;
            selectedTypeIndex = pos;
            String key = ServiceTypes.KEYS[pos];
            Ui.setVisible(tilCustom, ServiceTypes.OTHER.equals(key));
            tilCustom.setError(null);
            if (ServiceTypes.OTHER.equals(key)) {
                Ui.setText(etIntervalKm, "");
                Ui.setText(etIntervalMonths, "");
            } else {
                applyTypeDefaults(key);
            }
            updatePreview();
        });

        int initialDate;
        if (editing != null) {
            initialDate = editing.dateJalali;
            Ui.setVisible(tilCustom, ServiceTypes.OTHER.equals(editing.type));
            Ui.setText(etCustom, editing.customType);
            Ui.setText(etOdometer, Fmt.distanceInput(ctx, editing.odometerKm));
            Ui.setText(etCost, editing.cost > 0 ? Fmt.plain(Fmt.toDisplayMoney(ctx, editing.cost)) : "");
            Ui.setText(etNotes, editing.notes);
            Ui.setText(etIntervalKm, editing.intervalKm > 0 ? Fmt.distanceInput(ctx, editing.intervalKm) : "");
            Ui.setText(etIntervalMonths, editing.intervalMonths > 0 ? Fmt.plain(editing.intervalMonths) : "");
            Ui.setText(etBeforeKm, Fmt.distanceInput(ctx, editing.remindBeforeKm));
            Ui.setText(etBeforeDays, Fmt.plain(editing.remindBeforeDays));
            swRemind.setChecked(editing.remindEnabled);
        } else {
            initialDate = JalaliDate.today();
            Models.Car c = cars.get(selectedCarIndex);
            if (c.odometerKm > 0) Ui.setText(etOdometer, Fmt.distanceInput(ctx, c.odometerKm));
            Ui.setVisible(tilCustom, ServiceTypes.OTHER.equals(ServiceTypes.KEYS[selectedTypeIndex]));
            Ui.setText(etBeforeKm, Fmt.plain(Fmt.toDisplayDistance(ctx, 500)));
            Ui.setText(etBeforeDays, "14");
            swRemind.setChecked(true);
            applyTypeDefaults(ServiceTypes.KEYS[selectedTypeIndex]);
        }
        Ui.attachDatePicker(etDate, initialDate, chosen -> {
            if (!initializing) updatePreview();
        });

        TextWatcher watcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                if (!initializing) updatePreview();
            }
        };
        etOdometer.addTextChangedListener(watcher);
        etIntervalKm.addTextChangedListener(watcher);
        etIntervalMonths.addTextChangedListener(watcher);

        v.findViewById(R.id.btnSaveService).setOnClickListener(view -> save());
        initializing = false;
        updatePreview();
    }

    private void applyTypeDefaults(String key) {
        Context ctx = getContext();
        if (ctx == null) return;
        int km = ServiceTypes.defaultKm(key);
        int months = ServiceTypes.defaultMonths(key);
        Ui.setText(etIntervalKm, km > 0 ? Fmt.plain(Fmt.toDisplayDistance(ctx, km)) : "");
        Ui.setText(etIntervalMonths, months > 0 ? Fmt.plain(months) : "");
        if (ServiceTypes.OTHER.equals(key)) Ui.setText(etCustom, "");
    }

    private int monthsValue() {
        double m = Fmt.parseNumber(Ui.text(etIntervalMonths));
        if (Double.isNaN(m) || m < 0) return 0;
        return (int) Math.round(m);
    }

    private void updatePreview() {
        if (tvPreview == null) return;
        Context ctx = getContext();
        if (ctx == null) return;
        int date = Ui.getDate(etDate);
        double odoDisplay = Fmt.parseNumber(Ui.text(etOdometer));
        double intKmDisplay = Fmt.parseNumber(Ui.text(etIntervalKm));
        int intMonths = monthsValue();
        StringBuilder sb = new StringBuilder();
        if (date > 0 && intMonths > 0) {
            sb.append("تاریخ سرویس بعدی: ").append(JalaliDate.formatLong(JalaliDate.addMonths(date, intMonths)));
        }
        if (!Double.isNaN(odoDisplay) && odoDisplay > 0 && !Double.isNaN(intKmDisplay) && intKmDisplay > 0) {
            double odoKm = Fmt.fromDisplayDistance(ctx, odoDisplay);
            double intKm = Fmt.fromDisplayDistance(ctx, intKmDisplay);
            if (sb.length() > 0) sb.append("\n");
            sb.append("کیلومتر سرویس بعدی: ").append(Fmt.distance(ctx, odoKm + intKm));
        }
        if (sb.length() == 0) {
            sb.append("برای محاسبه موعد بعدی، کیلومتر سرویس و حداقل یکی از فاصله‌های کیلومتری یا زمانی را وارد کنید.");
        }
        tvPreview.setText(sb.toString());
    }

    private void save() {
        Context ctx = requireContext();
        Ui.clearErrors(tilCar, tilType, tilCustom, tilOdometer, tilCost, tilIntervalKm,
                tilIntervalMonths, tilBeforeKm, tilBeforeDays);
        boolean ok = true;

        if (selectedCarIndex < 0 || selectedCarIndex >= cars.size()) {
            tilCar.setError("خودرو را انتخاب کنید");
            ok = false;
        }
        if (selectedTypeIndex < 0 || selectedTypeIndex >= ServiceTypes.KEYS.length) {
            tilType.setError("نوع سرویس را انتخاب کنید");
            ok = false;
        }
        boolean isOther = selectedTypeIndex >= 0 && selectedTypeIndex < ServiceTypes.KEYS.length
                && ServiceTypes.OTHER.equals(ServiceTypes.KEYS[selectedTypeIndex]);
        if (isOther && !Ui.required(tilCustom, etCustom)) ok = false;
        int date = Ui.getDate(etDate);
        if (date <= 0) {
            tilDate.setError("تاریخ سرویس را انتخاب کنید");
            ok = false;
        }
        Double odometerDisplay = Ui.number(tilOdometer, etOdometer, true, 0.01, 5_000_000,
                "کیلومتر سرویس باید بیشتر از صفر و معتبر باشد");
        if (odometerDisplay == null) ok = false;
        Double costDisplay = Ui.number(tilCost, etCost, false, 0, 1_000_000_000, "هزینه سرویس معتبر نیست");
        if (costDisplay == null) ok = false;

        Double intervalKmDisplay = Ui.number(tilIntervalKm, etIntervalKm, false, 0, 500_000, "فاصله کیلومتری معتبر نیست");
        if (intervalKmDisplay == null) ok = false;
        Double intervalMonthsRaw = Ui.number(tilIntervalMonths, etIntervalMonths, false, 0, 240, "فاصله زمانی را بین ۰ تا ۲۴۰ ماه وارد کنید");
        if (intervalMonthsRaw != null && Math.abs(intervalMonthsRaw - Math.rint(intervalMonthsRaw)) > 0.001) {
            tilIntervalMonths.setError("تعداد ماه باید عدد صحیح باشد");
            ok = false;
        }
        if (intervalMonthsRaw == null) ok = false;
        if (ok && (intervalKmDisplay == 0 || intervalKmDisplay == null)
                && (intervalMonthsRaw == 0 || intervalMonthsRaw == null)) {
            tilIntervalKm.setError("حداقل یکی از فاصله کیلومتری یا زمانی را وارد کنید");
            ok = false;
        }

        Double beforeKmDisplay = Ui.number(tilBeforeKm, etBeforeKm, false, 0, 500_000, "مقدار یادآوری کیلومتری معتبر نیست");
        if (beforeKmDisplay == null) ok = false;
        Double beforeDaysRaw = Ui.number(tilBeforeDays, etBeforeDays, false, 0, 3650, "تعداد روز یادآوری معتبر نیست");
        if (beforeDaysRaw != null && Math.abs(beforeDaysRaw - Math.rint(beforeDaysRaw)) > 0.001) {
            tilBeforeDays.setError("تعداد روز باید عدد صحیح باشد");
            ok = false;
        }
        if (beforeDaysRaw == null) ok = false;

        if (!ok) {
            Ui.toast(ctx, "لطفاً خطاهای فرم را برطرف کنید.");
            return;
        }

        double odometerKm = Fmt.fromDisplayDistance(ctx, odometerDisplay);
        double intervalKm = intervalKmDisplay == null ? 0 : Fmt.fromDisplayDistance(ctx, intervalKmDisplay);
        int intervalMonths = intervalMonthsRaw == null ? 0 : (int) Math.round(intervalMonthsRaw);
        double beforeKm = beforeKmDisplay == null ? 0 : Fmt.fromDisplayDistance(ctx, beforeKmDisplay);
        int beforeDays = beforeDaysRaw == null ? 0 : (int) Math.round(beforeDaysRaw);

        String key = ServiceTypes.KEYS[selectedTypeIndex];
        Models.ServiceRecord s = editing != null ? editing : new Models.ServiceRecord();
        s.carId = carId;
        s.type = key;
        s.customType = ServiceTypes.OTHER.equals(key) ? Ui.text(etCustom) : "";
        s.dateJalali = date;
        s.odometerKm = odometerKm;
        s.cost = Fmt.fromDisplayMoney(ctx, costDisplay);
        s.notes = Ui.text(etNotes);
        s.intervalKm = intervalKm;
        s.intervalMonths = intervalMonths;
        s.nextOdometerKm = intervalKm > 0 ? odometerKm + intervalKm : 0;
        s.nextDateJalali = intervalMonths > 0 ? JalaliDate.addMonths(date, intervalMonths) : 0;
        s.remindEnabled = swRemind.isChecked();
        s.remindBeforeDays = beforeDays;
        s.remindBeforeKm = (int) Math.round(beforeKm);

        DbHelper db = DbHelper.get(ctx);
        try {
            if (editing == null) db.insertService(s);
            else db.updateService(s);
        } catch (Exception e) {
            Ui.toast(ctx, "ذخیره سرویس ممکن نشد.");
            return;
        }
        db.updateCarOdometerIfHigher(carId, odometerKm);
        Prefs.setSelectedCar(ctx, carId);
        ReminderScheduler.scheduleNext(ctx);
        NotificationHelper.checkAndNotify(ctx);
        Ui.toast(ctx, editing == null ? "سرویس ثبت شد و موعد بعدی محاسبه شد." : "سرویس ویرایش شد.");
        pop();
    }

    private void pop() {
        if (getActivity() != null) getActivity().getOnBackPressedDispatcher().onBackPressed();
    }
}

package ir.carcare.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.imageview.ShapeableImageView;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.List;

/** Full oil-change form. After saving, the next service is calculated automatically. */
public class OilFormFragment extends Fragment {

    private static final String ARG_CAR_ID = "car_id";
    private static final String ARG_OIL_ID = "oil_id";

    private TextInputLayout tilCar, tilDate, tilOdometer, tilBrand, tilName, tilViscosity, tilLiters;
    private TextInputLayout tilFilterBrand, tilFilterCost, tilCost, tilLabor, tilIntervalKm, tilIntervalMonths;
    private TextInputLayout tilBeforeKm, tilBeforeDays;
    private TextInputEditText etDate, etOdometer, etBrand, etName, etViscosity, etStandard, etLiters;
    private TextInputEditText etFilterBrand, etFilterCost, etCost, etLabor, etWorkshop, etNotes;
    private TextInputEditText etIntervalKm, etIntervalMonths, etBeforeKm, etBeforeDays;
    private MaterialAutoCompleteTextView actCar;
    private MaterialSwitch swFilter, swRemind;
    private ShapeableImageView ivInvoice;
    private MaterialButton btnRemoveInvoice;
    private android.widget.TextView tvPreview;

    private final List<Models.Car> cars = new ArrayList<>();
    private long carId = 0;
    private long oilId = 0;
    private int selectedCarIndex = -1;
    private Models.OilChange editing;
    private String invoiceFile = "";
    private String originalInvoice = "";
    private boolean saved = false;
    private boolean initializing = true;

    private final ActivityResultLauncher<String> imagePicker =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) onImagePicked(uri);
            });

    public static OilFormFragment newInstance(long carId, long oilId) {
        OilFormFragment f = new OilFormFragment();
        Bundle b = new Bundle();
        b.putLong(ARG_CAR_ID, carId);
        b.putLong(ARG_OIL_ID, oilId);
        f.setArguments(b);
        return f;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_oil_form, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(v, savedInstanceState);
        Context ctx = requireContext();
        if (getArguments() != null) {
            carId = getArguments().getLong(ARG_CAR_ID, 0);
            oilId = getArguments().getLong(ARG_OIL_ID, 0);
        }

        tilCar = v.findViewById(R.id.tilOilCar);
        tilDate = v.findViewById(R.id.tilOilDate);
        tilOdometer = v.findViewById(R.id.tilOilOdometer);
        tilBrand = v.findViewById(R.id.tilOilBrand);
        tilName = v.findViewById(R.id.tilOilName);
        tilViscosity = v.findViewById(R.id.tilOilViscosity);
        tilLiters = v.findViewById(R.id.tilOilLiters);
        tilFilterBrand = v.findViewById(R.id.tilOilFilterBrand);
        tilFilterCost = v.findViewById(R.id.tilOilFilterCost);
        tilCost = v.findViewById(R.id.tilOilCost);
        tilLabor = v.findViewById(R.id.tilOilLabor);
        tilIntervalKm = v.findViewById(R.id.tilOilIntervalKm);
        tilIntervalMonths = v.findViewById(R.id.tilOilIntervalMonths);
        tilBeforeKm = v.findViewById(R.id.tilOilBeforeKm);
        tilBeforeDays = v.findViewById(R.id.tilOilBeforeDays);

        etDate = v.findViewById(R.id.etOilDate);
        etOdometer = v.findViewById(R.id.etOilOdometer);
        etBrand = v.findViewById(R.id.etOilBrand);
        etName = v.findViewById(R.id.etOilName);
        etViscosity = v.findViewById(R.id.etOilViscosity);
        etStandard = v.findViewById(R.id.etOilStandard);
        etLiters = v.findViewById(R.id.etOilLiters);
        etFilterBrand = v.findViewById(R.id.etOilFilterBrand);
        etFilterCost = v.findViewById(R.id.etOilFilterCost);
        etCost = v.findViewById(R.id.etOilCost);
        etLabor = v.findViewById(R.id.etOilLabor);
        etWorkshop = v.findViewById(R.id.etOilWorkshop);
        etNotes = v.findViewById(R.id.etOilNotes);
        etIntervalKm = v.findViewById(R.id.etOilIntervalKm);
        etIntervalMonths = v.findViewById(R.id.etOilIntervalMonths);
        etBeforeKm = v.findViewById(R.id.etOilBeforeKm);
        etBeforeDays = v.findViewById(R.id.etOilBeforeDays);
        actCar = v.findViewById(R.id.actOilCar);
        swFilter = v.findViewById(R.id.swOilFilter);
        swRemind = v.findViewById(R.id.swOilRemind);
        ivInvoice = v.findViewById(R.id.ivInvoiceImage);
        btnRemoveInvoice = v.findViewById(R.id.btnRemoveInvoice);
        tvPreview = v.findViewById(R.id.tvOilNextPreview);

        String unit = Fmt.distanceUnit(ctx);
        String currency = Fmt.currencyName(ctx);
        tilOdometer.setSuffixText(" " + unit);
        tilOdometer.setHint("کیلومتر خودرو هنگام تعویض * (" + unit + ")");
        tilIntervalKm.setSuffixText(" " + unit);
        tilIntervalKm.setHint("فاصله سرویس (" + unit + ")");
        tilBeforeKm.setSuffixText(" " + unit);
        tilBeforeKm.setHint("یادآوری قبل از (" + unit + ")");
        tilCost.setSuffixText(" " + currency);
        tilFilterCost.setSuffixText(" " + currency);
        tilLabor.setSuffixText(" " + currency);
        if (Prefs.isMiles(ctx)) {
            tilOdometer.setHint("کارکرد خودرو هنگام تعویض * (مایل)");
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
        if (oilId > 0) editing = db.getOil(oilId);

        long initialCarId;
        if (editing != null) {
            initialCarId = editing.carId;
        } else if (carId > 0 && Ui.findCar(cars, carId) != null) {
            initialCarId = carId;
        } else {
            initialCarId = cars.get(0).id;
        }
        selectedCarIndex = 0;
        for (int i = 0; i < cars.size(); i++) if (cars.get(i).id == initialCarId) selectedCarIndex = i;
        carId = cars.get(selectedCarIndex).id;
        final int initialIndex = selectedCarIndex;
        Ui.dropdown(ctx, tilCar, actCar, Ui.carLabels(cars), initialIndex, pos -> {
            if (pos < 0 || pos >= cars.size()) return;
            selectedCarIndex = pos;
            carId = cars.get(pos).id;
            if (editing == null && Ui.text(etOdometer).isEmpty()) {
                Models.Car car = cars.get(pos);
                if (car.odometerKm > 0) Ui.setText(etOdometer, Fmt.distanceInput(ctx, car.odometerKm));
            }
            updatePreview();
        });

        int initialDate;
        if (editing != null) {
            initialDate = editing.dateJalali;
            Ui.setText(etOdometer, Fmt.distanceInput(ctx, editing.odometerKm));
            Ui.setText(etBrand, editing.oilBrand);
            Ui.setText(etName, editing.oilName);
            Ui.setText(etViscosity, editing.viscosity);
            Ui.setText(etStandard, editing.standard);
            Ui.setText(etLiters, Fmt.plain(editing.oilLiters));
            Ui.setText(etFilterBrand, editing.filterBrand);
            Ui.setText(etFilterCost, moneyInput(ctx, editing.filterCost));
            Ui.setText(etCost, moneyInput(ctx, editing.oilCost));
            Ui.setText(etLabor, moneyInput(ctx, editing.laborCost));
            Ui.setText(etWorkshop, editing.workshop);
            Ui.setText(etNotes, editing.notes);
            Ui.setText(etIntervalKm, editing.intervalKm > 0 ? Fmt.distanceInput(ctx, editing.intervalKm) : "");
            Ui.setText(etIntervalMonths, editing.intervalMonths > 0 ? Fmt.plain(editing.intervalMonths) : "");
            Ui.setText(etBeforeKm, Fmt.distanceInput(ctx, editing.remindBeforeKm));
            Ui.setText(etBeforeDays, Fmt.plain(editing.remindBeforeDays));
            swFilter.setChecked(editing.filterChanged);
            swRemind.setChecked(editing.remindEnabled);
            invoiceFile = editing.invoiceImage;
            originalInvoice = invoiceFile;
        } else {
            initialDate = JalaliDate.today();
            Models.Car car = cars.get(selectedCarIndex);
            if (car.odometerKm > 0) Ui.setText(etOdometer, Fmt.distanceInput(ctx, car.odometerKm));
            Ui.setText(etIntervalKm, Fmt.plain(Fmt.toDisplayDistance(ctx, 5000)));
            Ui.setText(etIntervalMonths, "6");
            Ui.setText(etBeforeKm, Fmt.plain(Fmt.toDisplayDistance(ctx, 500)));
            Ui.setText(etBeforeDays, "14");
            swFilter.setChecked(true);
            swRemind.setChecked(true);
        }
        Ui.attachDatePicker(etDate, initialDate, chosen -> {
            if (!initializing) updatePreview();
        });

        applyFilterVisibility();
        swFilter.setOnCheckedChangeListener((button, checked) -> applyFilterVisibility());
        refreshImage();

        v.findViewById(R.id.btnPickInvoice).setOnClickListener(view -> imagePicker.launch("image/*"));
        btnRemoveInvoice.setOnClickListener(view -> {
            if (!invoiceFile.isEmpty() && !invoiceFile.equals(originalInvoice)) ImageStore.delete(ctx, invoiceFile);
            invoiceFile = "";
            refreshImage();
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

        v.findViewById(R.id.btnSaveOil).setOnClickListener(view -> save());
        initializing = false;
        updatePreview();
    }

    private static String moneyInput(Context ctx, double toman) {
        return toman > 0 ? Fmt.plain(Fmt.toDisplayMoney(ctx, toman)) : "";
    }

    private void applyFilterVisibility() {
        boolean checked = swFilter.isChecked();
        Ui.setVisible(tilFilterBrand, checked);
        Ui.setVisible(tilFilterCost, checked);
        if (!checked) {
            tilFilterBrand.setError(null);
            tilFilterCost.setError(null);
        }
    }

    private void onImagePicked(Uri uri) {
        Context ctx = requireContext();
        try {
            String newFile = ImageStore.save(ctx, uri);
            if (!invoiceFile.isEmpty() && !invoiceFile.equals(originalInvoice)) ImageStore.delete(ctx, invoiceFile);
            invoiceFile = newFile;
            refreshImage();
        } catch (Exception e) {
            Ui.toast(ctx, "ذخیره تصویر ممکن نشد: " + (e.getMessage() == null ? "خطای نامشخص" : e.getMessage()));
        }
    }

    private void refreshImage() {
        Context ctx = getContext();
        if (ctx == null) return;
        Bitmap bitmap = ImageStore.load(ctx, invoiceFile, 700);
        if (bitmap != null) {
            ivInvoice.setPadding(0, 0, 0, 0);
            ivInvoice.setImageTintList(null);
            ivInvoice.setImageBitmap(bitmap);
            btnRemoveInvoice.setVisibility(View.VISIBLE);
        } else {
            int pad = Ui.dp(ctx, 44);
            ivInvoice.setPadding(pad, pad, pad, pad);
            ivInvoice.setImageTintList(android.content.res.ColorStateList.valueOf(
                    androidx.core.content.ContextCompat.getColor(ctx, R.color.primary)));
            ivInvoice.setImageResource(R.drawable.ic_image);
            btnRemoveInvoice.setVisibility(View.GONE);
        }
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
            sb.append("برای محاسبه سرویس بعدی، کیلومتر تعویض و حداقل یکی از فاصله‌های کیلومتری یا زمانی را وارد کنید.");
        }
        tvPreview.setText(sb.toString());
    }

    private void save() {
        Context ctx = requireContext();
        Ui.clearErrors(tilCar, tilOdometer, tilBrand, tilName, tilViscosity, tilLiters, tilFilterBrand,
                tilFilterCost, tilCost, tilLabor, tilIntervalKm, tilIntervalMonths, tilBeforeKm, tilBeforeDays);
        boolean ok = true;

        if (selectedCarIndex < 0 || selectedCarIndex >= cars.size()) {
            tilCar.setError("خودرو را انتخاب کنید");
            ok = false;
        }
        int date = Ui.getDate(etDate);
        if (date <= 0) {
            tilDate.setError("تاریخ تعویض را انتخاب کنید");
            ok = false;
        }
        Double odometerDisplay = Ui.number(tilOdometer, etOdometer, true, 0.01, 5_000_000,
                "کیلومتر تعویض باید بیشتر از صفر و معتبر باشد");
        if (odometerDisplay == null) ok = false;
        if (!Ui.required(tilBrand, etBrand)) ok = false;
        if (!Ui.required(tilName, etName)) ok = false;
        if (!Ui.required(tilViscosity, etViscosity)) ok = false;
        Double liters = Ui.number(tilLiters, etLiters, true, 0.1, 100, "مقدار روغن را بین ۰٫۱ تا ۱۰۰ لیتر وارد کنید");
        if (liters == null) ok = false;

        boolean filterChanged = swFilter.isChecked();
        if (filterChanged && !Ui.required(tilFilterBrand, etFilterBrand)) ok = false;
        Double filterCostDisplay = Ui.number(tilFilterCost, etFilterCost, false, 0, 1_000_000_000, "هزینه فیلتر معتبر نیست");
        if (filterCostDisplay == null) ok = false;
        Double oilCostDisplay = Ui.number(tilCost, etCost, false, 0, 1_000_000_000, "هزینه روغن معتبر نیست");
        if (oilCostDisplay == null) ok = false;
        Double laborDisplay = Ui.number(tilLabor, etLabor, false, 0, 1_000_000_000, "اجرت تعویض معتبر نیست");
        if (laborDisplay == null) ok = false;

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

        Models.OilChange oil = editing != null ? editing : new Models.OilChange();
        oil.carId = carId;
        oil.dateJalali = date;
        oil.odometerKm = odometerKm;
        oil.oilBrand = Ui.text(etBrand);
        oil.oilName = Ui.text(etName);
        oil.viscosity = Ui.text(etViscosity);
        oil.standard = Ui.text(etStandard);
        oil.oilLiters = liters;
        oil.filterChanged = filterChanged;
        oil.filterBrand = filterChanged ? Ui.text(etFilterBrand) : "";
        oil.filterCost = filterChanged ? Fmt.fromDisplayMoney(ctx, filterCostDisplay) : 0;
        oil.oilCost = Fmt.fromDisplayMoney(ctx, oilCostDisplay);
        oil.laborCost = Fmt.fromDisplayMoney(ctx, laborDisplay);
        oil.workshop = Ui.text(etWorkshop);
        oil.notes = Ui.text(etNotes);
        oil.invoiceImage = invoiceFile;
        oil.intervalKm = intervalKm;
        oil.intervalMonths = intervalMonths;
        oil.nextOdometerKm = intervalKm > 0 ? odometerKm + intervalKm : 0;
        oil.nextDateJalali = intervalMonths > 0 ? JalaliDate.addMonths(date, intervalMonths) : 0;
        oil.remindEnabled = swRemind.isChecked();
        oil.remindBeforeDays = beforeDays;
        oil.remindBeforeKm = (int) Math.round(beforeKm);

        DbHelper db = DbHelper.get(ctx);
        try {
            if (editing == null) db.insertOil(oil);
            else db.updateOil(oil);
        } catch (Exception e) {
            Ui.toast(ctx, "ذخیره تعویض روغن ممکن نشد.");
            return;
        }
        db.updateCarOdometerIfHigher(carId, odometerKm);
        Prefs.setSelectedCar(ctx, carId);
        if (!originalInvoice.isEmpty() && !originalInvoice.equals(invoiceFile)) ImageStore.delete(ctx, originalInvoice);
        saved = true;
        ReminderScheduler.scheduleNext(ctx);
        NotificationHelper.checkAndNotify(ctx);
        Ui.toast(ctx, editing == null ? "تعویض روغن ثبت شد و سرویس بعدی محاسبه شد." : "تعویض روغن ویرایش شد.");
        pop();
    }

    private void pop() {
        if (getActivity() != null) getActivity().getOnBackPressedDispatcher().onBackPressed();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (!saved && getContext() != null && !invoiceFile.isEmpty() && !invoiceFile.equals(originalInvoice)) {
            ImageStore.delete(getContext(), invoiceFile);
        }
    }
}

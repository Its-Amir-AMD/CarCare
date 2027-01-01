package ir.carcare.app;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.imageview.ShapeableImageView;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.Arrays;
import java.util.List;

/** Add or edit a car. Images are copied into private storage. */
public class CarFormFragment extends Fragment {

    private static final String ARG_ID = "car_id";
    private static final String[] FUEL_LABELS = {"بنزین", "گازوئیل", "هیبریدی", "برقی", "دوگانه‌سوز (CNG)"};

    private TextInputLayout tilName, tilBrand, tilModel, tilYear, tilOdometer, tilEngine, tilFuel;
    private TextInputEditText etName, etBrand, etModel, etTrim, etYear, etPlate, etOdometer, etEngine;
    private MaterialAutoCompleteTextView actFuel;
    private ShapeableImageView ivImage;
    private MaterialButton btnRemoveImage;

    private long carId = 0;
    private Models.Car editing;
    private String imageFile = "";
    private String originalImage = "";
    private int selectedFuel = -1;
    private boolean saved = false;

    private final ActivityResultLauncher<String> imagePicker =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) onImagePicked(uri);
            });

    public static CarFormFragment newInstance(long carId) {
        CarFormFragment f = new CarFormFragment();
        Bundle b = new Bundle();
        b.putLong(ARG_ID, carId);
        f.setArguments(b);
        return f;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_car_form, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(v, savedInstanceState);
        Context ctx = requireContext();
        if (getArguments() != null) carId = getArguments().getLong(ARG_ID, 0);

        tilName = v.findViewById(R.id.tilCarName);
        tilBrand = v.findViewById(R.id.tilCarBrand);
        tilModel = v.findViewById(R.id.tilCarModel);
        tilYear = v.findViewById(R.id.tilCarYear);
        tilOdometer = v.findViewById(R.id.tilCarOdometer);
        tilEngine = v.findViewById(R.id.tilCarEngine);
        tilFuel = v.findViewById(R.id.tilCarFuel);
        etName = v.findViewById(R.id.etCarName);
        etBrand = v.findViewById(R.id.etCarBrand);
        etModel = v.findViewById(R.id.etCarModel);
        etTrim = v.findViewById(R.id.etCarTrim);
        etYear = v.findViewById(R.id.etCarYear);
        etPlate = v.findViewById(R.id.etCarPlate);
        etOdometer = v.findViewById(R.id.etCarOdometer);
        etEngine = v.findViewById(R.id.etCarEngine);
        actFuel = v.findViewById(R.id.actCarFuel);
        ivImage = v.findViewById(R.id.ivCarFormImage);
        btnRemoveImage = v.findViewById(R.id.btnRemoveCarImage);

        tilOdometer.setSuffixText(" " + Fmt.distanceUnit(ctx));
        tilOdometer.setHint("کیلومتر فعلی * (" + Fmt.distanceUnit(ctx) + ")");

        List<String> fuels = Arrays.asList(FUEL_LABELS);
        Ui.dropdown(ctx, tilFuel, actFuel, fuels, -1, pos -> {
            selectedFuel = pos;
            tilFuel.setError(null);
        });

        if (carId > 0) editing = DbHelper.get(ctx).getCar(carId);
        if (editing != null) {
            originalImage = editing.imageFile;
            imageFile = originalImage;
            Ui.setText(etName, editing.name);
            Ui.setText(etBrand, editing.brand);
            Ui.setText(etModel, editing.model);
            Ui.setText(etTrim, editing.trim);
            Ui.setText(etYear, editing.year > 0 ? Fmt.fa(String.valueOf(editing.year)) : "");
            Ui.setText(etPlate, editing.plate);
            Ui.setText(etOdometer, Fmt.distanceInput(ctx, editing.odometerKm));
            Ui.setText(etEngine, editing.engineCc > 0 ? Fmt.fa(String.valueOf(editing.engineCc)) : "");
            for (int i = 0; i < FUEL_LABELS.length; i++) {
                if (FUEL_LABELS[i].equals(editing.fuelType)) {
                    selectedFuel = i;
                    actFuel.setText(FUEL_LABELS[i], false);
                }
            }
        }
        refreshImage();
        v.findViewById(R.id.btnPickCarImage).setOnClickListener(view -> imagePicker.launch("image/*"));
        btnRemoveImage.setOnClickListener(view -> {
            if (!imageFile.isEmpty() && !imageFile.equals(originalImage)) ImageStore.delete(ctx, imageFile);
            imageFile = "";
            refreshImage();
        });
        v.findViewById(R.id.btnSaveCar).setOnClickListener(view -> save());
    }

    private void onImagePicked(Uri uri) {
        Context ctx = requireContext();
        try {
            String newFile = ImageStore.save(ctx, uri);
            if (!imageFile.isEmpty() && !imageFile.equals(originalImage)) ImageStore.delete(ctx, imageFile);
            imageFile = newFile;
            refreshImage();
        } catch (Exception e) {
            Ui.toast(ctx, "ذخیره تصویر ممکن نشد: " + (e.getMessage() == null ? "خطای نامشخص" : e.getMessage()));
        }
    }

    private void refreshImage() {
        Context ctx = getContext();
        if (ctx == null) return;
        Bitmap bitmap = ImageStore.load(ctx, imageFile, 700);
        if (bitmap != null) {
            ivImage.setPadding(0, 0, 0, 0);
            ivImage.setImageTintList(null);
            ivImage.setImageBitmap(bitmap);
            btnRemoveImage.setVisibility(View.VISIBLE);
        } else {
            int pad = Ui.dp(ctx, 44);
            ivImage.setPadding(pad, pad, pad, pad);
            ivImage.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.primary)));
            ivImage.setImageResource(R.drawable.ic_image);
            btnRemoveImage.setVisibility(View.GONE);
        }
    }

    private void save() {
        Context ctx = requireContext();
        tilName.setError(null); tilBrand.setError(null); tilModel.setError(null);
        tilYear.setError(null); tilOdometer.setError(null); tilEngine.setError(null); tilFuel.setError(null);

        boolean ok = true;
        if (!Ui.required(tilName, etName)) ok = false;
        if (!Ui.required(tilBrand, etBrand)) ok = false;
        if (!Ui.required(tilModel, etModel)) ok = false;

        Double year = Ui.number(tilYear, etYear, true, 1980, 2100, "سال ساخت را به میلادی و معتبر وارد کنید");
        if (year == null) ok = false;
        Double odometer = Ui.number(tilOdometer, etOdometer, true, 0, 5_000_000, "کیلومتر معتبر وارد کنید");
        if (odometer == null) ok = false;
        Double engine = Ui.number(tilEngine, etEngine, false, 0, 20000, "حجم موتور معتبر وارد کنید");
        if (engine == null) ok = false;
        if (selectedFuel < 0) {
            tilFuel.setError("نوع سوخت را انتخاب کنید");
            ok = false;
        }
        if (!ok) {
            Ui.toast(ctx, "لطفاً خطاهای فرم را برطرف کنید.");
            return;
        }

        Models.Car car = editing != null ? editing : new Models.Car();
        car.name = Ui.text(etName);
        car.brand = Ui.text(etBrand);
        car.model = Ui.text(etModel);
        car.trim = Ui.text(etTrim);
        car.year = year.intValue();
        car.plate = Ui.text(etPlate);
        car.odometerKm = Fmt.fromDisplayDistance(ctx, odometer);
        car.engineCc = engine.intValue();
        car.fuelType = FUEL_LABELS[selectedFuel];
        car.imageFile = imageFile;

        DbHelper db = DbHelper.get(ctx);
        try {
            if (editing == null) {
                long id = db.insertCar(car);
                Prefs.setSelectedCar(ctx, id);
            } else {
                db.updateCar(car);
            }
        } catch (Exception e) {
            Ui.toast(ctx, "ذخیره خودرو ممکن نشد.");
            return;
        }
        if (!originalImage.isEmpty() && !originalImage.equals(imageFile)) ImageStore.delete(ctx, originalImage);
        saved = true;
        ReminderScheduler.scheduleNext(ctx);
        Ui.toast(ctx, editing == null ? "خودرو با موفقیت ثبت شد." : "تغییرات خودرو ذخیره شد.");
        if (getActivity() != null) getActivity().getOnBackPressedDispatcher().onBackPressed();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (!saved && getContext() != null && !imageFile.isEmpty() && !imageFile.equals(originalImage)) {
            ImageStore.delete(getContext(), imageFile);
        }
    }
}

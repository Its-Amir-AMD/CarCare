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
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.List;

/** Automatic service reminders plus user-defined reminders for insurance, inspection, parts and more. */
public class RemindersFragment extends Fragment {

    private LinearLayout autoContainer, manualContainer;
    private TextView tvAutoEmpty, tvManualEmpty;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_reminders, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(v, savedInstanceState);
        autoContainer = v.findViewById(R.id.autoRemindersContainer);
        manualContainer = v.findViewById(R.id.manualContainer);
        tvAutoEmpty = v.findViewById(R.id.tvAutoEmpty);
        tvManualEmpty = v.findViewById(R.id.tvManualEmpty);
        v.findViewById(R.id.btnAddReminder).setOnClickListener(view -> showReminderDialog(null));
        v.findViewById(R.id.btnReminderSettings).setOnClickListener(view -> {
            if (getActivity() instanceof MainActivity) ((MainActivity) getActivity()).openSub(new SettingsFragment(), "تنظیمات");
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        Context ctx = getContext();
        if (ctx == null) return;
        DbHelper db = DbHelper.get(ctx);
        int today = JalaliDate.today();
        autoContainer.removeAllViews();
        manualContainer.removeAllViews();

        int autoCount = 0;
        for (Models.Car car : db.getCars()) {
            Models.OilChange oil = db.latestOil(car.id);
            if (oil != null && oil.remindEnabled && (oil.nextDateJalali > 0 || oil.nextOdometerKm > 0)) {
                int st = ReminderLogic.status(oil.nextDateJalali, oil.nextOdometerKm, today,
                        car.odometerKm, oil.remindBeforeDays, oil.remindBeforeKm);
                autoContainer.addView(autoRow(ctx, "تعویض روغن موتور — " + Fmt.carTitle(car),
                        st, oil.nextDateJalali, oil.nextOdometerKm, today, car.odometerKm));
                autoCount++;
            }
        }
        for (Models.ServiceRecord s : db.getServices(0)) {
            if (!s.remindEnabled || (s.nextDateJalali <= 0 && s.nextOdometerKm <= 0)) continue;
            Models.Car car = db.getCar(s.carId);
            if (car == null) continue;
            int st = ReminderLogic.status(s.nextDateJalali, s.nextOdometerKm, today,
                    car.odometerKm, s.remindBeforeDays, s.remindBeforeKm);
            autoContainer.addView(autoRow(ctx, s.title() + " — " + Fmt.carTitle(car),
                    st, s.nextDateJalali, s.nextOdometerKm, today, car.odometerKm));
            autoCount++;
        }
        autoContainer.setVisibility(autoCount == 0 ? View.GONE : View.VISIBLE);
        tvAutoEmpty.setVisibility(autoCount == 0 ? View.VISIBLE : View.GONE);

        List<Models.Reminder> reminders = db.getReminders();
        tvManualEmpty.setVisibility(reminders.isEmpty() ? View.VISIBLE : View.GONE);
        for (Models.Reminder r : reminders) {
            Models.Car car = r.carId > 0 ? db.getCar(r.carId) : null;
            double odo = car != null ? car.odometerKm : 0;
            double dueKm = car != null ? r.dueOdometerKm : 0;
            int st = ReminderLogic.status(r.dueDateJalali, dueKm, today, odo, r.remindBeforeDays, r.remindBeforeKm);
            manualContainer.addView(manualRow(ctx, db, r, car, dueKm, odo, st, today));
        }
    }

    private View autoRow(Context ctx, String title, int status, int nextDate, double nextKm,
                         int today, double currentKm) {
        View row = LayoutInflater.from(ctx).inflate(R.layout.item_reminder_auto, autoContainer, false);
        TextView tvTitle = row.findViewById(R.id.tvAutoTitle);
        TextView tvStatus = row.findViewById(R.id.tvAutoStatus);
        TextView tvDue = row.findViewById(R.id.tvAutoDue);
        TextView tvRemaining = row.findViewById(R.id.tvAutoRemaining);
        tvTitle.setText(title);
        Ui.pill(tvStatus, ReminderLogic.statusLabel(status),
                ReminderLogic.bgColorRes(status), ReminderLogic.textColorRes(status));
        tvDue.setText("موعد بعدی: " + ReminderLogic.dueSummary(ctx, nextDate, nextKm));
        tvRemaining.setText(ReminderLogic.remainingSummary(ctx, nextDate, nextKm, today, currentKm));
        return row;
    }

    private View manualRow(Context ctx, DbHelper db, Models.Reminder r, Models.Car car,
                           double dueKm, double odo, int status, int today) {
        View row = LayoutInflater.from(ctx).inflate(R.layout.item_reminder_manual, manualContainer, false);
        TextView tvTitle = row.findViewById(R.id.tvManualTitle);
        TextView tvStatus = row.findViewById(R.id.tvManualStatus);
        TextView tvMeta = row.findViewById(R.id.tvManualMeta);
        TextView tvDue = row.findViewById(R.id.tvManualDue);
        TextView tvRemaining = row.findViewById(R.id.tvManualRemaining);
        TextView tvNotes = row.findViewById(R.id.tvManualNotes);
        MaterialSwitch swEnabled = row.findViewById(R.id.swManualEnabled);
        MaterialButton btnEdit = row.findViewById(R.id.btnManualEdit);
        MaterialButton btnDelete = row.findViewById(R.id.btnManualDelete);

        tvTitle.setText(r.title);
        if (!r.enabled) {
            Ui.pill(tvStatus, "غیرفعال", R.color.neutral_bg, R.color.text_secondary);
        } else {
            Ui.pill(tvStatus, ReminderLogic.statusLabel(status),
                    ReminderLogic.bgColorRes(status), ReminderLogic.textColorRes(status));
        }
        tvMeta.setText(ReminderTypes.label(r.type) + " • " + (car != null ? "خودرو: " + Fmt.carTitle(car) : "عمومی / همه خودروها"));
        tvDue.setText("موعد: " + ReminderLogic.dueSummary(ctx, r.dueDateJalali, dueKm));
        tvRemaining.setText(r.enabled
                ? ReminderLogic.remainingSummary(ctx, r.dueDateJalali, dueKm, today, odo)
                : "این یادآور خاموش است و اعلانی ارسال نمی‌کند.");
        if (r.notes == null || r.notes.trim().isEmpty()) {
            tvNotes.setVisibility(View.GONE);
        } else {
            tvNotes.setVisibility(View.VISIBLE);
            tvNotes.setText("یادداشت: " + r.notes.trim());
        }

        swEnabled.setOnCheckedChangeListener(null);
        swEnabled.setChecked(r.enabled);
        swEnabled.setOnCheckedChangeListener((button, checked) -> {
            r.enabled = checked;
            db.updateReminder(r);
            ReminderScheduler.scheduleNext(ctx);
            if (checked) NotificationHelper.checkAndNotify(ctx);
            Ui.toast(ctx, checked ? "یادآور فعال شد." : "یادآور غیرفعال شد.");
            load();
        });
        btnEdit.setOnClickListener(v -> showReminderDialog(r));
        btnDelete.setOnClickListener(v -> confirmDelete(r));
        return row;
    }

    private void confirmDelete(Models.Reminder r) {
        Context ctx = requireContext();
        new MaterialAlertDialogBuilder(ctx)
                .setTitle("حذف یادآور")
                .setMessage("یادآور «" + r.title + "» حذف شود؟ این کار قابل بازگشت نیست.")
                .setNegativeButton("انصراف", null)
                .setPositiveButton("حذف", (dialog, which) -> {
                    DbHelper.get(ctx).deleteReminder(r.id);
                    ReminderScheduler.scheduleNext(ctx);
                    load();
                    Ui.toast(ctx, "یادآور حذف شد.");
                })
                .show();
    }

    private void showReminderDialog(@Nullable Models.Reminder existing) {
        final Context ctx = requireContext();
        final DbHelper db = DbHelper.get(ctx);
        final List<Models.Car> allCars = db.getCars();

        View view = LayoutInflater.from(ctx).inflate(R.layout.dialog_reminder, null, false);
        TextInputLayout tilCar = view.findViewById(R.id.tilReminderCar);
        TextInputLayout tilType = view.findViewById(R.id.tilReminderType);
        TextInputLayout tilTitle = view.findViewById(R.id.tilReminderTitle);
        TextInputLayout tilDate = view.findViewById(R.id.tilReminderDate);
        TextInputLayout tilOdometer = view.findViewById(R.id.tilReminderOdometer);
        TextInputLayout tilBeforeDays = view.findViewById(R.id.tilReminderBeforeDays);
        TextInputLayout tilBeforeKm = view.findViewById(R.id.tilReminderBeforeKm);
        MaterialAutoCompleteTextView actCar = view.findViewById(R.id.actReminderCar);
        MaterialAutoCompleteTextView actType = view.findViewById(R.id.actReminderType);
        TextInputEditText etTitle = view.findViewById(R.id.etReminderTitle);
        TextInputEditText etDate = view.findViewById(R.id.etReminderDate);
        TextInputEditText etOdometer = view.findViewById(R.id.etReminderOdometer);
        TextInputEditText etBeforeDays = view.findViewById(R.id.etReminderBeforeDays);
        TextInputEditText etBeforeKm = view.findViewById(R.id.etReminderBeforeKm);
        TextInputEditText etNotes = view.findViewById(R.id.etReminderNotes);
        MaterialSwitch swEnabled = view.findViewById(R.id.swReminderEnabled);

        String unit = Fmt.distanceUnit(ctx);
        tilOdometer.setSuffixText(" " + unit);
        tilOdometer.setHint("موعد کیلومتر (اختیاری، " + unit + ")");
        tilBeforeKm.setSuffixText(" " + unit);
        tilBeforeKm.setHint("یادآوری قبل از (" + unit + ")");
        if (Prefs.isMiles(ctx)) {
            tilOdometer.setHint("موعد کیلومتر (اختیاری، مایل)");
            tilBeforeKm.setHint("یادآوری قبل از (مایل)");
        }

        List<String> carLabels = new ArrayList<>();
        carLabels.add("عمومی / همه خودروها");
        for (Models.Car c : allCars) carLabels.add(Fmt.carTitle(c));
        final int[] selCar = {0};
        if (existing != null && existing.carId > 0) {
            for (int i = 0; i < allCars.size(); i++) {
                if (allCars.get(i).id == existing.carId) selCar[0] = i + 1;
            }
        }
        Ui.dropdown(ctx, tilCar, actCar, carLabels, selCar[0], pos -> {
            selCar[0] = pos;
            tilCar.setError(null);
        });

        final int[] selType = {ReminderTypes.indexOf(existing != null ? existing.type : ReminderTypes.INSURANCE)};
        Ui.dropdown(ctx, tilType, actType, java.util.Arrays.asList(ReminderTypes.LABELS), selType[0], pos -> selType[0] = pos);

        int initialDate = existing != null && existing.dueDateJalali > 0 ? existing.dueDateJalali : JalaliDate.today();
        Ui.attachDatePicker(etDate, initialDate, null);

        if (existing != null) {
            Ui.setText(etTitle, existing.title);
            Ui.setText(etOdometer, existing.dueOdometerKm > 0 ? Fmt.distanceInput(ctx, existing.dueOdometerKm) : "");
            Ui.setText(etNotes, existing.notes);
            Ui.setText(etBeforeDays, Fmt.plain(existing.remindBeforeDays));
            Ui.setText(etBeforeKm, Fmt.distanceInput(ctx, existing.remindBeforeKm));
            swEnabled.setChecked(existing.enabled);
        } else {
            Ui.setText(etBeforeDays, "14");
            Ui.setText(etBeforeKm, Fmt.plain(Fmt.toDisplayDistance(ctx, 500)));
            swEnabled.setChecked(true);
        }

        AlertDialog dialog = new MaterialAlertDialogBuilder(ctx)
                .setTitle(existing == null ? "افزودن یادآور" : "ویرایش یادآور")
                .setView(view)
                .setNegativeButton("انصراف", null)
                .setPositiveButton("ذخیره", null)
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(b -> {
            Ui.clearErrors(tilTitle, tilDate, tilOdometer, tilBeforeDays, tilBeforeKm);
            boolean ok = true;
            if (!Ui.required(tilTitle, etTitle)) ok = false;
            int date = Ui.getDate(etDate);
            if (date <= 0) {
                tilDate.setError("تاریخ موعد را انتخاب کنید");
                ok = false;
            }
            Double dueOdoDisplay = Ui.number(tilOdometer, etOdometer, false, 0, 5_000_000, "کیلومتر موعد معتبر نیست");
            if (dueOdoDisplay == null) ok = false;
            if (ok && selCar[0] == 0 && dueOdoDisplay != null && dueOdoDisplay > 0) {
                tilOdometer.setError("برای موعد کیلومتری، یک خودرو انتخاب کنید");
                ok = false;
            }
            Double beforeDaysRaw = Ui.number(tilBeforeDays, etBeforeDays, false, 0, 3650, "تعداد روز یادآوری معتبر نیست");
            if (beforeDaysRaw != null && Math.abs(beforeDaysRaw - Math.rint(beforeDaysRaw)) > 0.001) {
                tilBeforeDays.setError("تعداد روز باید عدد صحیح باشد");
                ok = false;
            }
            if (beforeDaysRaw == null) ok = false;
            Double beforeKmDisplay = Ui.number(tilBeforeKm, etBeforeKm, false, 0, 500_000, "مقدار یادآوری کیلومتری معتبر نیست");
            if (beforeKmDisplay == null) ok = false;
            if (!ok) return;

            Models.Reminder r = existing != null ? existing : new Models.Reminder();
            r.carId = selCar[0] == 0 ? 0 : allCars.get(selCar[0] - 1).id;
            r.type = ReminderTypes.KEYS[Math.max(0, Math.min(ReminderTypes.KEYS.length - 1, selType[0]))];
            r.title = Ui.text(etTitle);
            r.dueDateJalali = date;
            r.dueOdometerKm = Fmt.fromDisplayDistance(ctx, dueOdoDisplay);
            r.notes = Ui.text(etNotes);
            r.enabled = swEnabled.isChecked();
            r.remindBeforeDays = (int) Math.round(beforeDaysRaw);
            r.remindBeforeKm = (int) Math.round(Fmt.fromDisplayDistance(ctx, beforeKmDisplay));
            try {
                if (existing == null) db.insertReminder(r);
                else db.updateReminder(r);
            } catch (Exception e) {
                Ui.toast(ctx, "ذخیره یادآور ممکن نشد.");
                return;
            }
            ReminderScheduler.scheduleNext(ctx);
            NotificationHelper.checkAndNotify(ctx);
            dialog.dismiss();
            load();
            Ui.toast(ctx, existing == null ? "یادآور ذخیره شد." : "یادآور ویرایش شد.");
        }));
        dialog.show();
    }
}

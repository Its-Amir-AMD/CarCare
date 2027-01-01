package ir.carcare.app;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputLayout;

import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.Locale;

/** Theme, currency, distance unit, notifications, backup/restore, about and app version. */
public class SettingsFragment extends Fragment {

    private static final String[] THEME_LABELS = {"روشن", "تاریک", "همگام با سیستم"};
    private static final String[] THEME_KEYS = {Prefs.THEME_LIGHT, Prefs.THEME_DARK, Prefs.THEME_SYSTEM};
    private static final String[] CURRENCY_LABELS = {"تومان", "ریال"};
    private static final String[] DISTANCE_LABELS = {"کیلومتر", "مایل"};

    private TextInputLayout tilTheme, tilCurrency, tilDistance;
    private MaterialAutoCompleteTextView actTheme, actCurrency, actDistance;
    private MaterialSwitch swNotif;
    private android.widget.TextView tvNotifStatus, tvAppVersion, tvAppVersionFooter;
    private boolean binding = false;

    private final ActivityResultLauncher<String> notifPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                Context ctx = getContext();
                if (ctx == null) return;
                Prefs.setNotificationsEnabled(ctx, granted);
                binding = true;
                swNotif.setChecked(granted);
                binding = false;
                if (granted) {
                    ReminderScheduler.scheduleNext(ctx);
                    NotificationHelper.checkAndNotify(ctx);
                    Ui.toast(ctx, "اعلان‌ها فعال شدند.");
                } else {
                    ReminderScheduler.cancel(ctx);
                    Ui.toast(ctx, "بدون اجازه اعلان، یادآورها نمایش داده نمی‌شوند. می‌توانید از تنظیمات سیستم اجازه دهید.");
                }
                updateNotifStatus();
            });

    private final ActivityResultLauncher<String> createBackupLauncher =
            registerForActivityResult(new ActivityResultContracts.CreateDocument("application/json"), uri -> {
                if (uri != null) exportBackup(uri);
            });

    private final ActivityResultLauncher<String[]> openBackupLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) readBackup(uri);
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_settings, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(v, savedInstanceState);
        final Context ctx = requireContext();
        tilTheme = v.findViewById(R.id.tilSetTheme);
        actTheme = v.findViewById(R.id.actSetTheme);
        tilCurrency = v.findViewById(R.id.tilSetCurrency);
        actCurrency = v.findViewById(R.id.actSetCurrency);
        tilDistance = v.findViewById(R.id.tilSetDistance);
        actDistance = v.findViewById(R.id.actSetDistance);
        swNotif = v.findViewById(R.id.swSetNotifications);
        tvNotifStatus = v.findViewById(R.id.tvNotifStatus);
        tvAppVersion = v.findViewById(R.id.tvAppVersion);
        tvAppVersionFooter = v.findViewById(R.id.tvAppVersionFooter);

        int themeIndex = 0;
        for (int i = 0; i < THEME_KEYS.length; i++) if (THEME_KEYS[i].equals(Prefs.theme(ctx))) themeIndex = i;
        Ui.dropdown(ctx, tilTheme, actTheme, Arrays.asList(THEME_LABELS), themeIndex, pos -> {
            if (pos < 0 || pos >= THEME_KEYS.length) return;
            String value = THEME_KEYS[pos];
            if (value.equals(Prefs.theme(ctx))) return;
            Prefs.setTheme(ctx, value);
            Prefs.applyTheme(ctx);
        });

        int currencyIndex = Prefs.isRial(ctx) ? 1 : 0;
        Ui.dropdown(ctx, tilCurrency, actCurrency, Arrays.asList(CURRENCY_LABELS), currencyIndex, pos -> {
            String value = pos == 1 ? Prefs.CURRENCY_RIAL : Prefs.CURRENCY_TOMAN;
            if (value.equals(Prefs.currency(ctx))) return;
            Prefs.setCurrency(ctx, value);
            Ui.toast(ctx, "واحد پول به " + (pos == 1 ? "ریال" : "تومان") + " تغییر کرد.");
            requireActivity().recreate();
        });

        int distanceIndex = Prefs.isMiles(ctx) ? 1 : 0;
        Ui.dropdown(ctx, tilDistance, actDistance, Arrays.asList(DISTANCE_LABELS), distanceIndex, pos -> {
            String value = pos == 1 ? Prefs.DISTANCE_MI : Prefs.DISTANCE_KM;
            if (value.equals(Prefs.distance(ctx))) return;
            Prefs.setDistance(ctx, value);
            Ui.toast(ctx, "واحد مسافت به " + (pos == 1 ? "مایل" : "کیلومتر") + " تغییر کرد. اعداد موجود تبدیل شدند.");
            requireActivity().recreate();
        });

        binding = true;
        swNotif.setChecked(Prefs.notificationsEnabled(ctx));
        binding = false;
        swNotif.setOnCheckedChangeListener((button, checked) -> {
            if (binding) return;
            if (checked) {
                enableNotifications();
            } else {
                Prefs.setNotificationsEnabled(ctx, false);
                ReminderScheduler.cancel(ctx);
                updateNotifStatus();
                Ui.toast(ctx, "اعلان‌ها خاموش شدند.");
            }
        });

        v.findViewById(R.id.btnSystemNotifSettings).setOnClickListener(view -> openSystemNotificationSettings());
        v.findViewById(R.id.btnBackup).setOnClickListener(view -> {
            String stamp = new SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(new Date());
            createBackupLauncher.launch("CarCare-backup-" + stamp + ".json");
        });
        v.findViewById(R.id.btnRestore).setOnClickListener(view ->
                openBackupLauncher.launch(new String[]{"application/json", "text/plain", "*/*"}));

        String version = "نسخه " + Fmt.fa(BuildConfig.VERSION_NAME) + " (Build " + Fmt.fa(String.valueOf(BuildConfig.VERSION_CODE)) + ")";
        tvAppVersion.setText(version);
        tvAppVersionFooter.setText("CarCare • " + version + " • نسخه اپلیکیشن");
        updateNotifStatus();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (getContext() == null) return;
        if (Prefs.notificationsEnabled(getContext())) ReminderScheduler.scheduleNext(getContext());
        updateNotifStatus();
    }

    private void enableNotifications() {
        Context ctx = requireContext();
        boolean permissionOk = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
                || ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
        if (!permissionOk) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            return;
        }
        Prefs.setNotificationsEnabled(ctx, true);
        ReminderScheduler.scheduleNext(ctx);
        NotificationHelper.checkAndNotify(ctx);
        updateNotifStatus();
        if (!NotificationManagerCompat.from(ctx).areNotificationsEnabled()) {
            Ui.toast(ctx, "اعلان‌های CarCare در تنظیمات اندروید مسدود است. آن را از دکمه پایین فعال کنید.");
        } else {
            Ui.toast(ctx, "اعلان‌ها فعال شدند.");
        }
    }

    private void updateNotifStatus() {
        Context ctx = getContext();
        if (ctx == null || tvNotifStatus == null) return;
        String status;
        if (!Prefs.notificationsEnabled(ctx)) {
            status = "اعلان‌ها در برنامه خاموش هستند. یادآورها ساخته می‌شوند ولی اعلانی ارسال نمی‌شود.";
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            status = "اجازه اعلان به CarCare داده نشده است. کلید را خاموش و روشن کنید یا از تنظیمات سیستم اجازه دهید.";
        } else if (!NotificationManagerCompat.from(ctx).areNotificationsEnabled()) {
            status = "اعلان‌های CarCare در تنظیمات اندروید مسدود شده‌اند. از دکمه زیر آن‌ها را فعال کنید.";
        } else {
            status = "اعلان‌ها فعال هستند. یادآورها روزانه (حدود ساعت ۹ صبح) بررسی می‌شوند و اندروید ممکن است زمان آن را کمی جابه‌جا کند.";
        }
        tvNotifStatus.setText(status);
    }

    private void openSystemNotificationSettings() {
        Context ctx = requireContext();
        try {
            Intent intent = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
            intent.putExtra(Settings.EXTRA_APP_PACKAGE, ctx.getPackageName());
            startActivity(intent);
        } catch (Exception e) {
            try {
                Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:" + ctx.getPackageName()));
                startActivity(intent);
            } catch (Exception ignored) {
                Ui.toast(ctx, "باز کردن تنظیمات اعلان ممکن نشد.");
            }
        }
    }

    private void exportBackup(Uri uri) {
        Context ctx = requireContext();
        try (OutputStream out = ctx.getContentResolver().openOutputStream(uri, "wt")) {
            if (out == null) throw new java.io.IOException("فایل مقصد قابل نوشتن نیست.");
            BackupManager.export(ctx, out);
            Ui.toast(ctx, "فایل پشتیبان با موفقیت ذخیره شد.");
        } catch (Exception e) {
            Ui.toast(ctx, "خروجی پشتیبان ناموفق بود: " + (e.getMessage() == null ? "خطای نامشخص" : e.getMessage()));
        }
    }

    private void readBackup(Uri uri) {
        Context ctx = requireContext();
        final BackupManager.BackupData data;
        try (InputStream in = ctx.getContentResolver().openInputStream(uri)) {
            if (in == null) throw new java.io.IOException("فایل انتخاب‌شده در دسترس نیست.");
            data = BackupManager.read(in);
        } catch (Exception e) {
            Ui.toast(ctx, "خواندن فایل پشتیبان ناموفق بود: " + (e.getMessage() == null ? "فایل معتبر نیست" : e.getMessage()));
            return;
        }
        String message = "فایل پشتیبان شامل " + Fmt.fa(String.valueOf(data.cars.size())) + " خودرو، "
                + Fmt.fa(String.valueOf(data.oils.size())) + " تعویض روغن، "
                + Fmt.fa(String.valueOf(data.services.size())) + " سرویس و "
                + Fmt.fa(String.valueOf(data.reminders.size())) + " یادآور است.\n\n"
                + "با بازیابی، همه اطلاعات فعلی برنامه (خودروها، سوابق، یادآورها، تصاویر و تنظیمات) جایگزین می‌شود. این کار قابل بازگشت نیست.";
        AlertDialog dialog = new MaterialAlertDialogBuilder(ctx)
                .setTitle("بازیابی پشتیبان")
                .setMessage(message)
                .setNegativeButton("انصراف", null)
                .setPositiveButton("بازیابی", (d, which) -> applyBackup(data))
                .create();
        dialog.show();
    }

    private void applyBackup(BackupManager.BackupData data) {
        Context ctx = requireContext();
        try {
            BackupManager.apply(ctx, data);
        } catch (Exception e) {
            Ui.toast(ctx, "بازیابی ناموفق بود: " + (e.getMessage() == null ? "خطای نامشخص" : e.getMessage()));
            return;
        }
        ReminderScheduler.scheduleNext(ctx);
        NotificationHelper.checkAndNotify(ctx);
        Prefs.applyTheme(ctx);
        Ui.toast(ctx, "بازیابی با موفقیت انجام شد.");
        if (getActivity() != null) getActivity().recreate();
    }
}

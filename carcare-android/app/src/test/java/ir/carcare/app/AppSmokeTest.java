package ir.carcare.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.Manifest;
import android.app.Application;
import android.app.Dialog;
import android.app.NotificationManager;
import android.content.Context;
import android.os.Looper;
import android.view.View;
import android.widget.EditText;

import androidx.appcompat.app.AlertDialog;
import androidx.test.core.app.ApplicationProvider;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.List;

/**
 * End-to-end smoke test on Robolectric (JVM Android simulation):
 * real activities, fragments, layouts, SQLite, backup JSON and notification posting.
 * This does not replace a test on a physical device, but it exercises the real app flows.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, application = App.class)
public class AppSmokeTest {

    private static void idle() {
        shadowOf(Looper.getMainLooper()).idle();
    }

    @Test
    public void fullUserFlowWorksEndToEnd() throws Exception {
        Application app = ApplicationProvider.getApplicationContext();
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS);

        ActivityController<MainActivity> controller = Robolectric.buildActivity(MainActivity.class).setup();
        MainActivity activity = controller.get();
        idle();

        // 1) Fresh dashboard shows the real empty state
        assertEquals("داشبورد باید در شروع خالی باشد", View.VISIBLE, activity.findViewById(R.id.emptyState).getVisibility());
        assertTrue(activity.findViewById(R.id.contentContainer).getVisibility() == View.GONE);

        // 2) Cars tab -> add-car form -> save via UI
        BottomNavigationView bottom = activity.findViewById(R.id.bottom_nav);
        bottom.setSelectedItemId(R.id.nav_cars);
        idle();
        assertTrue(activity.findViewById(R.id.fabAddCar) != null);
        activity.findViewById(R.id.fabAddCar).performClick();
        idle();

        ((EditText) activity.findViewById(R.id.etCarName)).setText("خودرو تست");
        ((EditText) activity.findViewById(R.id.etCarBrand)).setText("ایران‌خودرو");
        ((EditText) activity.findViewById(R.id.etCarModel)).setText("تارا");
        ((EditText) activity.findViewById(R.id.etCarTrim)).setText("اتوماتیک");
        ((EditText) activity.findViewById(R.id.etCarYear)).setText("2023");
        ((EditText) activity.findViewById(R.id.etCarPlate)).setText("۱۲ ب ۳۴۵ ایران ۱۱");
        ((EditText) activity.findViewById(R.id.etCarOdometer)).setText("80000");
        ((EditText) activity.findViewById(R.id.etCarEngine)).setText("1600");
        MaterialAutoCompleteTextView fuel = activity.findViewById(R.id.actCarFuel);
        fuel.getOnItemClickListener().onItemClick(null, null, 0, 0);
        activity.findViewById(R.id.btnSaveCar).performClick();
        idle();

        DbHelper db = DbHelper.get(app);
        List<Models.Car> cars = db.getCars();
        assertEquals("خودرو باید ذخیره شده باشد", 1, cars.size());
        Models.Car car = cars.get(0);
        assertEquals("خودرو تست", car.name);
        assertEquals("بنزین", car.fuelType);
        assertEquals(80000d, car.odometerKm, 0.001);
        assertEquals(1600, car.engineCc);

        // 3) Oil-change form -> save -> automatic next service calculation
        int today = JalaliDate.today();
        activity.openSub(OilFormFragment.newInstance(car.id, 0), "ثبت تعویض روغن");
        idle();
        ((EditText) activity.findViewById(R.id.etOilBrand)).setText("موتورال");
        ((EditText) activity.findViewById(R.id.etOilName)).setText("گلدن");
        ((EditText) activity.findViewById(R.id.etOilViscosity)).setText("5W-30");
        ((EditText) activity.findViewById(R.id.etOilStandard)).setText("API SN");
        ((EditText) activity.findViewById(R.id.etOilLiters)).setText("4.2");
        ((EditText) activity.findViewById(R.id.etOilFilterBrand)).setText("سرکان");
        ((EditText) activity.findViewById(R.id.etOilFilterCost)).setText("250000");
        ((EditText) activity.findViewById(R.id.etOilCost)).setText("1800000");
        ((EditText) activity.findViewById(R.id.etOilLabor)).setText("150000");
        ((EditText) activity.findViewById(R.id.etOilWorkshop)).setText("تعمیرگاه نمونه");
        ((EditText) activity.findViewById(R.id.etOilNotes)).setText("تعویض منظم");
        activity.findViewById(R.id.btnSaveOil).performClick();
        idle();

        List<Models.OilChange> oils = db.getOilChanges(car.id);
        assertEquals("تعویض روغن باید ذخیره شده باشد", 1, oils.size());
        Models.OilChange oil = oils.get(0);
        assertEquals(80000d, oil.odometerKm, 0.001);
        assertEquals(85000d, oil.nextOdometerKm, 0.001);
        assertEquals(JalaliDate.addMonths(today, 6), oil.nextDateJalali);
        assertEquals(1800000d + 250000d + 150000d, oil.totalCost(), 0.001);
        assertTrue(oil.filterChanged);
        assertEquals(4.2, oil.oilLiters, 0.001);

        // 4) Service form -> save -> automatic next service calculation (default air filter: 15,000 km / 12 months)
        activity.openSub(ServiceFormFragment.newInstance(car.id, 0), "ثبت سرویس");
        idle();
        ((EditText) activity.findViewById(R.id.etServiceCost)).setText("450000");
        ((EditText) activity.findViewById(R.id.etServiceNotes)).setText("فیلتر هوا");
        activity.findViewById(R.id.btnSaveService).performClick();
        idle();

        List<Models.ServiceRecord> services = db.getServices(car.id);
        assertEquals("سرویس باید ذخیره شده باشد", 1, services.size());
        Models.ServiceRecord service = services.get(0);
        assertEquals("air_filter", service.type);
        assertEquals(95000d, service.nextOdometerKm, 0.001);
        assertEquals(JalaliDate.addMonths(today, 12), service.nextDateJalali);
        assertEquals(450000d, service.cost, 0.001);

        // 5) Reminders page -> add a manual insurance reminder through the dialog
        activity.openSub(new RemindersFragment(), "یادآورها و اعلان‌ها");
        idle();
        activity.findViewById(R.id.btnAddReminder).performClick();
        idle();
        Dialog latest = ShadowDialog.getLatestDialog();
        assertNotNull("دیالوگ یادآور باید باز شود", latest);
        assertTrue(latest instanceof AlertDialog);
        AlertDialog reminderDialog = (AlertDialog) latest;
        ((EditText) reminderDialog.findViewById(R.id.etReminderTitle)).setText("تمدید بیمه شخص ثالث");
        reminderDialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
        idle();
        assertEquals("یادآور باید ذخیره شده باشد", 1, db.getReminders().size());
        assertEquals("تمدید بیمه شخص ثالث", db.getReminders().get(0).title);
        assertEquals(ReminderTypes.INSURANCE, db.getReminders().get(0).type);

        activity.getOnBackPressedDispatcher().onBackPressed();
        idle();

        // 6) Dashboard renders populated car, oil, service, cost
        bottom.setSelectedItemId(R.id.nav_dashboard);
        idle();
        assertEquals(View.VISIBLE, activity.findViewById(R.id.contentContainer).getVisibility());
        assertEquals(View.GONE, activity.findViewById(R.id.emptyState).getVisibility());
        assertTrue(((android.widget.TextView) activity.findViewById(R.id.tvHeroName)).getText().toString().contains("خودرو تست"));
        assertTrue(((android.widget.TextView) activity.findViewById(R.id.tvOilStatus)).getText().toString().contains("مناسب"));
        assertTrue(((android.widget.TextView) activity.findViewById(R.id.tvCostYear)).getText().toString().contains("تومان"));

        // 7) History and Expenses tabs render the merged data
        bottom.setSelectedItemId(R.id.nav_history);
        idle();
        assertTrue(activity.findViewById(R.id.rvHistory) instanceof androidx.recyclerview.widget.RecyclerView);
        assertEquals(View.VISIBLE, activity.findViewById(R.id.rvHistory).getVisibility());
        bottom.setSelectedItemId(R.id.nav_expenses);
        idle();
        assertTrue(((android.widget.TextView) activity.findViewById(R.id.tvExpTotal)).getText().toString().contains("تومان"));
        assertTrue(((android.widget.TextView) activity.findViewById(R.id.tvExpServices)).getText().toString().contains("۴۵۰"));
        assertTrue(((android.widget.TextView) activity.findViewById(R.id.tvExpMonth)).getText().toString().contains("تومان"));

        // 8) Settings screen and version text
        activity.openSub(new SettingsFragment(), "تنظیمات");
        idle();
        String version = ((android.widget.TextView) activity.findViewById(R.id.tvAppVersion)).getText().toString();
        assertTrue("نسخه برنامه باید نمایش داده شود: " + version, version.contains("۱٫۰٫۰"));
        assertEquals("اعلان‌ها باید به‌صورت پیش‌فرض فعال باشند", true, Prefs.notificationsEnabled(app));
        activity.getOnBackPressedDispatcher().onBackPressed();
        idle();

        // 9) Backup export -> read -> apply round trip (DB + settings)
        Prefs.setCurrency(app, Prefs.CURRENCY_RIAL);
        Prefs.setTheme(app, Prefs.THEME_DARK);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        BackupManager.export(app, out);
        String json = out.toString("UTF-8");
        assertTrue(json.contains("\"app\": \"CarCare\""));
        BackupManager.BackupData data = BackupManager.read(new ByteArrayInputStream(out.toByteArray()));
        assertEquals(1, data.cars.size());
        assertEquals(1, data.oils.size());
        assertEquals(1, data.services.size());
        assertEquals(1, data.reminders.size());
        Prefs.setCurrency(app, Prefs.CURRENCY_TOMAN);
        Prefs.setTheme(app, Prefs.THEME_LIGHT);
        BackupManager.apply(app, data);
        assertEquals(Prefs.CURRENCY_RIAL, Prefs.currency(app));
        assertEquals(Prefs.THEME_DARK, Prefs.theme(app));
        assertEquals(1, db.getCars().size());
        assertEquals(1, db.getOilChanges(0).size());
        assertEquals(1, db.getServices(0).size());
        assertEquals(1, db.getReminders().size());
        // reset appearance for remaining checks
        Prefs.setTheme(app, Prefs.THEME_LIGHT);
        Prefs.setCurrency(app, Prefs.CURRENCY_TOMAN);

        // 10) Notification: when the car approaches the next oil change, a notification is posted
        Models.Car currentCar = db.getCar(car.id);
        currentCar.odometerKm = 84600; // 400 km left, warning threshold is 500 km
        db.updateCar(currentCar);
        NotificationHelper.checkAndNotify(app);
        NotificationManager nm = (NotificationManager) app.getSystemService(Context.NOTIFICATION_SERVICE);
        int count = shadowOf(nm).getAllNotifications().size();
        assertTrue("اعلان نزدیک شدن به تعویض روغن باید ثبت شود", count >= 1);

        // 11) Reminder scheduling: an alarm must be scheduled
        ReminderScheduler.scheduleNext(app);
        android.app.AlarmManager am = (android.app.AlarmManager) app.getSystemService(Context.ALARM_SERVICE);
        assertNotNull("زمان‌بند یادآوری باید تنظیم شود", shadowOf(am).getNextScheduledAlarm());

        // 12) Deletion path: delete oil from DB and make sure the history/cost queries stay consistent
        db.deleteOil(oil.id);
        assertEquals(0, db.getOilChanges(car.id).size());
        assertEquals(1, db.getHistory(car.id, null).size());
    }
}

package ir.carcare.app;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;

/** Single-activity shell: toolbar, bottom navigation and a fragment container. */
public class MainActivity extends AppCompatActivity {

    private MaterialToolbar toolbar;
    private BottomNavigationView bottomNav;
    private boolean suppressNav = false;
    private int currentRootNavId = 0;

    private final ActivityResultLauncher<String> notifPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (!granted) {
                    Ui.toast(this, "اجازه اعلان داده نشد. می‌توانید آن را از تنظیمات برنامه فعال کنید.");
                }
                ReminderScheduler.scheduleNext(this);
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        toolbar = findViewById(R.id.toolbar);
        bottomNav = findViewById(R.id.bottom_nav);
        getSupportFragmentManager().addOnBackStackChangedListener(this::syncUiFromCurrent);

        toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_settings) {
                openSub(new SettingsFragment(), "تنظیمات");
                return true;
            }
            return false;
        });

        bottomNav.setOnItemSelectedListener(item -> {
            if (suppressNav) return true;
            int id = item.getItemId();
            if (id == currentRootNavId && getSupportFragmentManager().getBackStackEntryCount() == 0) {
                return true;
            }
            openTab(id);
            return true;
        });

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                FragmentManager fm = getSupportFragmentManager();
                if (fm.getBackStackEntryCount() > 0) {
                    fm.popBackStack();
                    return;
                }
                if (currentRootNavId != R.id.nav_dashboard) {
                    openTab(R.id.nav_dashboard);
                    return;
                }
                setEnabled(false);
                getOnBackPressedDispatcher().onBackPressed();
                setEnabled(true);
            }
        });

        if (savedInstanceState == null) {
            openRoot(new DashboardFragment(), "داشبورد", R.id.nav_dashboard);
        } else {
            syncUiFromCurrent();
        }

        ReminderScheduler.scheduleNext(this);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && Prefs.notificationsEnabled(this)
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                && !Prefs.askedNotificationPermission(this)) {
            Prefs.setAskedNotificationPermission(this, true);
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        ReminderScheduler.scheduleNext(this);
        NotificationHelper.checkAndNotify(this);
    }

    private void openTab(int id) {
        if (id == R.id.nav_cars) openRoot(new CarsFragment(), "خودروهای من", R.id.nav_cars);
        else if (id == R.id.nav_history) openRoot(new HistoryFragment(), "تاریخچه سرویس‌ها", R.id.nav_history);
        else if (id == R.id.nav_expenses) openRoot(new ExpensesFragment(), "مدیریت هزینه‌ها", R.id.nav_expenses);
        else openRoot(new DashboardFragment(), "داشبورد", R.id.nav_dashboard);
    }

    public void openDashboard() { openTab(R.id.nav_dashboard); }

    public void openTabFromFragment(int navId) { openTab(navId); }

    private void openRoot(Fragment fragment, String title, int navId) {
        FragmentManager fm = getSupportFragmentManager();
        fm.popBackStackImmediate(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
        fm.beginTransaction().replace(R.id.fragment_container, fragment).commit();
        setRootChrome(title, navId);
    }

    /** Opens a detail/form/settings screen above the current tab. */
    public void openSub(Fragment fragment, String title) {
        Bundle args = fragment.getArguments();
        if (args == null) args = new Bundle();
        args.putString("_title", title);
        fragment.setArguments(args);
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .addToBackStack("sub")
                .commit();
        setSubChrome(title);
    }

    public void openCarsTab() { openTab(R.id.nav_cars); }

    public void openHistoryTab() { openTab(R.id.nav_history); }

    public void openExpensesTab() { openTab(R.id.nav_expenses); }

    private int rootNavId(Fragment f) {
        if (f instanceof DashboardFragment) return R.id.nav_dashboard;
        if (f instanceof CarsFragment) return R.id.nav_cars;
        if (f instanceof HistoryFragment) return R.id.nav_history;
        if (f instanceof ExpensesFragment) return R.id.nav_expenses;
        return 0;
    }

    private String rootTitle(int navId) {
        if (navId == R.id.nav_cars) return "خودروهای من";
        if (navId == R.id.nav_history) return "تاریخچه سرویس‌ها";
        if (navId == R.id.nav_expenses) return "مدیریت هزینه‌ها";
        return "داشبورد";
    }

    private void setRootChrome(String title, int navId) {
        currentRootNavId = navId;
        toolbar.setTitle(title);
        toolbar.setNavigationIcon(null);
        if (toolbar.getMenu() != null && toolbar.getMenu().findItem(R.id.action_settings) != null) {
            toolbar.getMenu().findItem(R.id.action_settings).setVisible(true);
        }
        bottomNav.setVisibility(android.view.View.VISIBLE);
        suppressNav = true;
        bottomNav.setSelectedItemId(navId);
        suppressNav = false;
    }

    private void setSubChrome(String title) {
        currentRootNavId = 0;
        toolbar.setTitle(title == null || title.isEmpty() ? "CarCare" : title);
        toolbar.setNavigationIcon(R.drawable.ic_back);
        toolbar.setNavigationContentDescription("بازگشت");
        if (toolbar.getMenu() != null && toolbar.getMenu().findItem(R.id.action_settings) != null) {
            toolbar.getMenu().findItem(R.id.action_settings).setVisible(false);
        }
        bottomNav.setVisibility(android.view.View.GONE);
    }

    private void syncUiFromCurrent() {
        Fragment f = getSupportFragmentManager().findFragmentById(R.id.fragment_container);
        if (f == null) return;
        int navId = rootNavId(f);
        if (navId != 0) {
            setRootChrome(rootTitle(navId), navId);
        } else {
            String title = f.getArguments() != null ? f.getArguments().getString("_title", "") : "";
            setSubChrome(title);
        }
    }
}

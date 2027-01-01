package ir.carcare.app;

import android.app.Application;

public class App extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        Prefs.applyTheme(this);
        NotificationHelper.ensureChannels(this);
    }
}

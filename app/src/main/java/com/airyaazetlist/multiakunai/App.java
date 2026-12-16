package com.airyaazetlist.multiakunai;

import android.app.Application;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.os.Build;

public class App extends Application {
    public static final String CHANNEL = "pesan_ai";
    @Override public void onCreate() {
        super.onCreate();
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm != null) nm.createNotificationChannel(
                new NotificationChannel(CHANNEL, "Pesan AI", NotificationManager.IMPORTANCE_DEFAULT));
        }
    }
}

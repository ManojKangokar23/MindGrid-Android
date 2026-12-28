package com.brainarena.app;

import android.app.Activity;
import android.app.Application;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.work.Configuration;

import com.brainarena.app.notifications.NotificationHelper;
import com.brainarena.app.utils.SessionManager;
import com.brainarena.app.utils.SoundFeedbackManager;
import com.brainarena.app.utils.ThemeManager;

public class BrainArenaApplication extends Application implements Configuration.Provider {
    private int startedActivityCount = 0;

    @Override
    public void onCreate() {
        super.onCreate();
        SessionManager session = new SessionManager(this);
        ThemeManager.applyTheme(session.getCachedThemeMode());
        NotificationHelper.ensureChannel(this);

        registerActivityLifecycleCallbacks(new ActivityLifecycleCallbacks() {
            @Override
            public void onActivityCreated(@NonNull Activity activity, @Nullable Bundle savedInstanceState) {}

            @Override
            public void onActivityStarted(@NonNull Activity activity) {
                startedActivityCount++;
                if (startedActivityCount == 1) {
                    SoundFeedbackManager.getInstance(BrainArenaApplication.this).onAppForegroundChanged(true);
                }
            }

            @Override
            public void onActivityResumed(@NonNull Activity activity) {}

            @Override
            public void onActivityPaused(@NonNull Activity activity) {}

            @Override
            public void onActivityStopped(@NonNull Activity activity) {
                startedActivityCount = Math.max(0, startedActivityCount - 1);
                if (startedActivityCount == 0 && !activity.isChangingConfigurations()) {
                    SoundFeedbackManager.getInstance(BrainArenaApplication.this).onAppForegroundChanged(false);
                }
            }

            @Override
            public void onActivitySaveInstanceState(@NonNull Activity activity, @NonNull Bundle outState) {}

            @Override
            public void onActivityDestroyed(@NonNull Activity activity) {}
        });
    }

    @NonNull
    @Override
    public Configuration getWorkManagerConfiguration() {
        return new Configuration.Builder()
                .setMinimumLoggingLevel(android.util.Log.INFO)
                .build();
    }
}

package com.brainarena.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import com.brainarena.app.repositories.BrainArenaRepository;
import com.brainarena.app.repositories.UserRepository;
import com.brainarena.app.utils.MotionHelper;
import com.brainarena.app.utils.SessionManager;
import com.example.R;

public class SplashActivity extends BaseActivity {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean navigated = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);
        applySystemBarInsets(findViewById(R.id.splash_root));

        MotionHelper.revealSoftly(findViewById(R.id.splash_center_group), 60);
        new BrainArenaRepository(this).seedAchievementsIfEmpty();

        handler.postDelayed(this::routeNext, 900);
    }

    private void routeNext() {
        if (navigated || isFinishing() || isDestroyed()) return;
        navigated = true;

        SessionManager session = new SessionManager(this);
        if (!session.isOnboardingCompleted()) {
            startActivitySoftly(new Intent(this, OnboardingActivity.class));
            finish();
            return;
        }

        new UserRepository(this).verifyActiveUserExists(
                () -> {
                    startActivitySoftly(new Intent(this, MainActivity.class));
                    finish();
                },
                () -> {
                    startActivitySoftly(new Intent(this, LoginActivity.class));
                    finish();
                }
        );
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}

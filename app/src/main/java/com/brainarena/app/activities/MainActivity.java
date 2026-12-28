package com.brainarena.app.activities;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.brainarena.app.fragments.AnalyticsFragment;
import com.brainarena.app.fragments.GamesFragment;
import com.brainarena.app.fragments.HomeFragment;
import com.brainarena.app.fragments.ProfileFragment;
import com.brainarena.app.fragments.TrainingFragment;
import com.brainarena.app.viewmodels.MainViewModel;
import com.example.R;
import com.google.android.material.navigation.NavigationBarView;

public class MainActivity extends BaseActivity {
    private static final String KEY_SELECTED_TAB = "selected_tab";
    private NavigationBarView navView;
    private int currentTabId = R.id.nav_home;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        new ViewModelProvider(this).get(MainViewModel.class);

        NavigationBarView bottomNav = findViewById(R.id.bottom_navigation);
        NavigationBarView railNav = findViewById(R.id.navigation_rail);
        navView = bottomNav != null ? bottomNav : railNav;

        final boolean isRail = (railNav != null && bottomNav == null);
        View container = findViewById(R.id.main_fragment_container);
        final int basePadLeft = container.getPaddingLeft();
        final int basePadRight = container.getPaddingRight();
        ViewCompat.setOnApplyWindowInsetsListener(container, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(
                    basePadLeft + (isRail ? 0 : bars.left),
                    bars.top,
                    basePadRight + bars.right,
                    isRail ? bars.bottom : 0
            );
            return insets;
        });

        if (isRail) {
            ViewCompat.setOnApplyWindowInsetsListener(railNav, (v, insets) -> {
                Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(bars.left, bars.top, 0, bars.bottom);
                return insets;
            });
        }

        if (savedInstanceState != null) {
            currentTabId = savedInstanceState.getInt(KEY_SELECTED_TAB, R.id.nav_home);
        } else {
            showFragmentForTab(currentTabId);
        }

        if (navView != null) {
            navView.setSelectedItemId(currentTabId);
            navView.setOnItemSelectedListener(item -> {
                int id = item.getItemId();
                if (id != currentTabId) {
                    currentTabId = id;
                    showFragmentForTab(id);
                }
                return true;
            });
        }
    }

    public void navigateToTab(int navItemId) {
        if (navView != null) {
            navView.setSelectedItemId(navItemId);
        }
    }

    private void showFragmentForTab(int tabId) {
        Fragment fragment;
        if (tabId == R.id.nav_games) {
            fragment = new GamesFragment();
        } else if (tabId == R.id.nav_training) {
            fragment = new TrainingFragment();
        } else if (tabId == R.id.nav_analytics) {
            fragment = new AnalyticsFragment();
        } else if (tabId == R.id.nav_profile) {
            fragment = new ProfileFragment();
        } else {
            fragment = new HomeFragment();
        }
        getSupportFragmentManager()
                .beginTransaction()
                .setCustomAnimations(R.anim.fade_in_soft, R.anim.fade_out_soft)
                .replace(R.id.main_fragment_container, fragment)
                .commit();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(KEY_SELECTED_TAB, currentTabId);
    }
}

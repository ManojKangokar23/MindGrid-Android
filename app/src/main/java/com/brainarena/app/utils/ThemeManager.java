package com.brainarena.app.utils;

import androidx.appcompat.app.AppCompatDelegate;

public final class ThemeManager {
    public static final String THEME_SYSTEM = "SYSTEM";
    public static final String THEME_DARK = "DARK";
    public static final String THEME_LIGHT = "LIGHT";

    private ThemeManager() {}

    public static void applyTheme(String themeMode) {
        if (THEME_DARK.equals(themeMode)) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
        } else if (THEME_LIGHT.equals(themeMode)) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        }
    }
}

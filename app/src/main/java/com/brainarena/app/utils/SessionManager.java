package com.brainarena.app.utils;

import android.content.Context;
import android.content.SharedPreferences;

public class SessionManager {
    private static final String PREF_NAME = "brainarena_session_prefs";
    private static final String KEY_USER_ID = "active_user_id";
    private static final String KEY_ONBOARDING_DONE = "onboarding_completed";
    private static final String KEY_THEME_MODE = "cached_theme_mode";
    private static final String KEY_SOUND_ENABLED = "cached_sound_enabled";
    private static final String KEY_MUSIC_ENABLED = "cached_music_enabled";
    private static final String KEY_VIBRATION_ENABLED = "cached_vibration_enabled";

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public long getActiveUserId() {
        return prefs.getLong(KEY_USER_ID, -1L);
    }

    public void setActiveUserId(long userId) {
        prefs.edit().putLong(KEY_USER_ID, userId).apply();
    }

    public void clearActiveUser() {
        prefs.edit().remove(KEY_USER_ID).apply();
    }

    public boolean isLoggedIn() {
        return getActiveUserId() > 0L;
    }

    public boolean isOnboardingCompleted() {
        return prefs.getBoolean(KEY_ONBOARDING_DONE, false);
    }

    public void setOnboardingCompleted(boolean completed) {
        prefs.edit().putBoolean(KEY_ONBOARDING_DONE, completed).apply();
    }

    public String getCachedThemeMode() {
        return prefs.getString(KEY_THEME_MODE, ThemeManager.THEME_SYSTEM);
    }

    public void setCachedThemeMode(String themeMode) {
        prefs.edit().putString(KEY_THEME_MODE, themeMode).apply();
    }

    public boolean isSoundEnabled() {
        return prefs.getBoolean(KEY_SOUND_ENABLED, true);
    }

    public void setSoundEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_SOUND_ENABLED, enabled).apply();
    }

    public boolean isMusicEnabled() {
        return prefs.getBoolean(KEY_MUSIC_ENABLED, false);
    }

    public void setMusicEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_MUSIC_ENABLED, enabled).apply();
    }

    public boolean isVibrationEnabled() {
        return prefs.getBoolean(KEY_VIBRATION_ENABLED, true);
    }

    public void setVibrationEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_VIBRATION_ENABLED, enabled).apply();
    }
}

package com.brainarena.app.activities;

import android.Manifest;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;

import com.brainarena.app.database.entities.UserPreferencesEntity;
import com.brainarena.app.notifications.NotificationHelper;
import com.brainarena.app.notifications.ReminderScheduler;
import com.brainarena.app.repositories.LocalBackupManager;
import com.brainarena.app.utils.SoundFeedbackManager;
import com.brainarena.app.utils.ThemeManager;
import com.brainarena.app.viewmodels.SettingsViewModel;
import com.example.R;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;

import java.util.Locale;

public class SettingsActivity extends BaseActivity {
    private SettingsViewModel viewModel;
    private LocalBackupManager backupManager;
    private UserPreferencesEntity currentPrefs;
    private boolean bindingUi = false;

    private RadioGroup rgTheme;
    private MaterialSwitch swSound, swMusic, swVibration, swReminder;
    private TextView tvReminderTime, tvLocalStats;

    private final ActivityResultLauncher<String> notifPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    enableReminderNow();
                } else {
                    if (swReminder != null) swReminder.setChecked(false);
                    Toast.makeText(this, "Notification permission denied. Local reminders remain disabled.", Toast.LENGTH_LONG).show();
                }
            });

    private final ActivityResultLauncher<String> exportLauncher =
            registerForActivityResult(new ActivityResultContracts.CreateDocument("application/json"), uri -> {
                if (uri != null) {
                    backupManager.exportToUri(viewModel.getUserId(), uri, (ok, msg) ->
                            Toast.makeText(this, msg, Toast.LENGTH_LONG).show());
                }
            });

    private final ActivityResultLauncher<String[]> importLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) {
                    backupManager.importFromUri(viewModel.getUserId(), uri, (ok, msg) -> {
                        Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
                        refreshLocalStats();
                    });
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
        applySystemBarInsets(findViewById(R.id.settings_root));

        viewModel = new ViewModelProvider(this).get(SettingsViewModel.class);
        backupManager = new LocalBackupManager(this);

        rgTheme = findViewById(R.id.rg_theme_mode);
        swSound = findViewById(R.id.sw_sound_effects);
        swMusic = findViewById(R.id.sw_focus_music);
        swVibration = findViewById(R.id.sw_vibration);
        swReminder = findViewById(R.id.sw_daily_reminder);
        tvReminderTime = findViewById(R.id.tv_reminder_time_label);
        tvLocalStats = findViewById(R.id.tv_local_data_summary);

        findViewById(R.id.btn_settings_back).setOnClickListener(v -> finish());
        findViewById(R.id.btn_settings_about).setOnClickListener(v ->
                startActivitySoftly(new Intent(this, AboutActivity.class)));

        rgTheme.setOnCheckedChangeListener((group, checkedId) -> {
            if (bindingUi || currentPrefs == null) return;
            String mode = ThemeManager.THEME_SYSTEM;
            if (checkedId == R.id.rb_theme_light) mode = ThemeManager.THEME_LIGHT;
            else if (checkedId == R.id.rb_theme_dark) mode = ThemeManager.THEME_DARK;
            if (!mode.equals(currentPrefs.themeMode)) {
                currentPrefs.themeMode = mode;
                String applied = mode;
                viewModel.savePreferences(currentPrefs, () -> ThemeManager.applyTheme(applied));
            }
        });

        swSound.setOnCheckedChangeListener((btn, checked) -> {
            if (bindingUi || currentPrefs == null) return;
            currentPrefs.soundEnabled = checked;
            viewModel.savePreferences(currentPrefs, null);
        });

        swMusic.setOnCheckedChangeListener((btn, checked) -> {
            if (bindingUi || currentPrefs == null) return;
            currentPrefs.musicEnabled = checked;
            viewModel.savePreferences(currentPrefs, () ->
                    SoundFeedbackManager.getInstance(this).updateAmbientState());
        });

        swVibration.setOnCheckedChangeListener((btn, checked) -> {
            if (bindingUi || currentPrefs == null) return;
            currentPrefs.vibrationEnabled = checked;
            viewModel.savePreferences(currentPrefs, null);
        });

        swReminder.setOnCheckedChangeListener((btn, checked) -> {
            if (bindingUi || currentPrefs == null) return;
            if (checked) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                        && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED) {
                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
                } else {
                    enableReminderNow();
                }
            } else {
                currentPrefs.reminderEnabled = false;
                ReminderScheduler.cancelReminders(this);
                viewModel.savePreferences(currentPrefs, null);
            }
        });

        findViewById(R.id.btn_pick_reminder_time).setOnClickListener(v -> {
            int hour = currentPrefs != null ? currentPrefs.reminderHour : 19;
            int min = currentPrefs != null ? currentPrefs.reminderMinute : 0;
            new TimePickerDialog(this, (picker, h, m) -> {
                if (currentPrefs == null) return;
                currentPrefs.reminderHour = h;
                currentPrefs.reminderMinute = m;
                updateReminderLabel(h, m);
                viewModel.savePreferences(currentPrefs, () -> {
                    if (currentPrefs.reminderEnabled) {
                        ReminderScheduler.scheduleDailyReminder(this, h, m);
                    }
                });
            }, hour, min, true).show();
        });

        findViewById(R.id.btn_test_notification).setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                    && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            } else {
                NotificationHelper.showDailyReminder(
                        this,
                        "MindGrid Offline Reminder",
                        "Local notifications are working without any internet connection!"
                );
                Toast.makeText(this, "Local notification sent.", Toast.LENGTH_SHORT).show();
            }
        });

        findViewById(R.id.btn_backup_export).setOnClickListener(v ->
                exportLauncher.launch("mindgrid_backup.json"));

        findViewById(R.id.btn_backup_import).setOnClickListener(v ->
                importLauncher.launch(new String[]{"application/json", "*/*"}));

        findViewById(R.id.btn_reset_progress).setOnClickListener(v ->
                new MaterialAlertDialogBuilder(this)
                        .setTitle("Reset Progress?")
                        .setMessage("This deletes your game history, XP, streaks, and unlocked achievements while keeping your account.")
                        .setPositiveButton("Reset", (d, w) -> viewModel.resetProgress(() -> {
                            Toast.makeText(this, "Progress reset.", Toast.LENGTH_SHORT).show();
                            refreshLocalStats();
                        }))
                        .setNegativeButton("Cancel", null)
                        .show());

        findViewById(R.id.btn_delete_account).setOnClickListener(v ->
                new MaterialAlertDialogBuilder(this)
                        .setTitle("Delete Account?")
                        .setMessage("Permanently remove this local account and all associated SQLite data?")
                        .setPositiveButton("Delete", (d, w) -> viewModel.deleteAccount((ok, msg) -> {
                            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
                            Intent intent = new Intent(this, LoginActivity.class);
                            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                            startActivitySoftly(intent);
                        }))
                        .setNegativeButton("Cancel", null)
                        .show());

        viewModel.observePreferences().observe(this, prefs -> {
            if (prefs == null) return;
            currentPrefs = prefs;
            bindingUi = true;
            if (ThemeManager.THEME_LIGHT.equals(prefs.themeMode)) rgTheme.check(R.id.rb_theme_light);
            else if (ThemeManager.THEME_DARK.equals(prefs.themeMode)) rgTheme.check(R.id.rb_theme_dark);
            else rgTheme.check(R.id.rb_theme_system);

            swSound.setChecked(prefs.soundEnabled);
            swMusic.setChecked(prefs.musicEnabled);
            swVibration.setChecked(prefs.vibrationEnabled);
            swReminder.setChecked(prefs.reminderEnabled);
            updateReminderLabel(prefs.reminderHour, prefs.reminderMinute);
            bindingUi = false;
        });

        refreshLocalStats();
    }

    private void enableReminderNow() {
        if (currentPrefs == null) return;
        currentPrefs.reminderEnabled = true;
        viewModel.savePreferences(currentPrefs, () -> {
            ReminderScheduler.scheduleDailyReminder(this, currentPrefs.reminderHour, currentPrefs.reminderMinute);
            Toast.makeText(this, "Daily offline reminder scheduled.", Toast.LENGTH_SHORT).show();
        });
    }

    private void updateReminderLabel(int h, int m) {
        tvReminderTime.setText(String.format(Locale.getDefault(), "Reminder Time: %02d:%02d", h, m));
    }

    private void refreshLocalStats() {
        viewModel.loadLocalStats(stats -> tvLocalStats.setText(stats));
    }
}

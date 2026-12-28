package com.brainarena.app.notifications;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.brainarena.app.database.BrainArenaDatabase;
import com.brainarena.app.database.entities.UserPreferencesEntity;
import com.brainarena.app.database.entities.UserProgressEntity;
import com.brainarena.app.utils.DateUtils;
import com.brainarena.app.utils.SessionManager;

public class DailyReminderWorker extends Worker {
    public DailyReminderWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context context = getApplicationContext();
        SessionManager session = new SessionManager(context);
        long userId = session.getActiveUserId();
        if (userId <= 0) {
            return Result.success();
        }
        BrainArenaDatabase db = BrainArenaDatabase.getInstance(context);
        UserPreferencesEntity prefs = db.userPreferencesDao().getByUserIdSync(userId);
        if (prefs == null || !prefs.reminderEnabled) {
            return Result.success();
        }

        UserProgressEntity progress = db.userProgressDao().getByUserIdSync(userId);
        String today = DateUtils.todayKey();
        if (progress != null && today.equals(progress.lastDailyCompletedDate)) {
            // User already finished today's routine; reschedule for tomorrow cleanly.
            ReminderScheduler.scheduleDailyReminder(context, prefs.reminderHour, prefs.reminderMinute);
            return Result.success();
        }

        String title = "MindGrid Daily Training";
        String body = (progress != null && progress.currentStreak > 0)
                ? "Keep your " + progress.currentStreak + "-day streak going! Your personalized offline routine awaits."
                : "Your 3-game MindGrid daily training routine is ready offline.";
        NotificationHelper.showDailyReminder(context, title, body);

        // Reschedule next day's reminder
        ReminderScheduler.scheduleDailyReminder(context, prefs.reminderHour, prefs.reminderMinute);
        return Result.success();
    }
}

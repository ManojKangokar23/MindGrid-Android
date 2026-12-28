package com.brainarena.app.notifications;

import android.content.Context;

import androidx.work.ExistingWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;

public final class ReminderScheduler {
    private static final String WORK_NAME = "brainarena_daily_reminder_work";

    private ReminderScheduler() {}

    public static long computeInitialDelayMillis(int hour, int minute) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime next = now.withHour(hour).withMinute(minute).withSecond(0).withNano(0);
        if (!next.isAfter(now)) {
            next = next.plusDays(1);
        }
        return Math.max(1000L, Duration.between(now, next).toMillis());
    }

    public static void scheduleDailyReminder(Context context, int hour, int minute) {
        NotificationHelper.ensureChannel(context);
        long delayMs = computeInitialDelayMillis(hour, minute);
        OneTimeWorkRequest request = new OneTimeWorkRequest.Builder(DailyReminderWorker.class)
                .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
                .build();
        WorkManager.getInstance(context.getApplicationContext())
                .enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.REPLACE, request);
    }

    public static void cancelReminders(Context context) {
        WorkManager.getInstance(context.getApplicationContext()).cancelUniqueWork(WORK_NAME);
    }
}

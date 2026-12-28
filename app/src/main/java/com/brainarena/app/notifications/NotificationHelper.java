package com.brainarena.app.notifications;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.brainarena.app.activities.SplashActivity;
import com.example.R;

public final class NotificationHelper {
    public static final String CHANNEL_ID = "brainarena_daily_reminders";
    public static final int NOTIFICATION_ID_DAILY = 1001;

    private NotificationHelper() {}

    public static void ensureChannel(Context context) {
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (manager == null) return;
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                "Daily Brain Training Reminders",
                NotificationManager.IMPORTANCE_DEFAULT
        );
        channel.setDescription("Offline local reminders for your MindGrid daily routine and training streak.");
        manager.createNotificationChannel(channel);
    }

    public static boolean hasNotificationPermission(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                    == PackageManager.PERMISSION_GRANTED;
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled();
    }

    public static void showDailyReminder(Context context, String customTitle, String customBody) {
        ensureChannel(context);
        if (!hasNotificationPermission(context)) {
            return;
        }
        Intent launchIntent = new Intent(context, SplashActivity.class);
        launchIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                0,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        String title = customTitle != null ? customTitle : context.getString(R.string.reminder_notification_title);
        String body = customBody != null ? customBody : context.getString(R.string.reminder_notification_body);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_brain_emblem)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent);

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_DAILY, builder.build());
        } catch (SecurityException ignored) {
        }
    }
}

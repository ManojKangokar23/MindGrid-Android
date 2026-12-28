package com.brainarena.app.utils;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

public final class DateUtils {
    private static final DateTimeFormatter DATE_KEY_FMT = DateTimeFormatter.ISO_LOCAL_DATE;
    private static final DateTimeFormatter DISPLAY_DATE_TIME_FMT =
            DateTimeFormatter.ofPattern("MMM d, HH:mm", Locale.getDefault());
    private static final DateTimeFormatter SHORT_DAY_FMT =
            DateTimeFormatter.ofPattern("EEE", Locale.getDefault());

    private DateUtils() {}

    public static String todayKey() {
        return LocalDate.now().format(DATE_KEY_FMT);
    }

    public static String dateKeyForMillis(long millis) {
        return Instant.ofEpochMilli(millis)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
                .format(DATE_KEY_FMT);
    }

    public static String daysAgoKey(int daysAgo) {
        return LocalDate.now().minusDays(daysAgo).format(DATE_KEY_FMT);
    }

    public static String shortDayLabel(int daysAgo) {
        return LocalDate.now().minusDays(daysAgo).format(SHORT_DAY_FMT);
    }

    public static long daysBetweenKeys(String fromKey, String toKey) {
        if (fromKey == null || fromKey.isEmpty() || toKey == null || toKey.isEmpty()) {
            return Long.MAX_VALUE;
        }
        try {
            LocalDate from = LocalDate.parse(fromKey, DATE_KEY_FMT);
            LocalDate to = LocalDate.parse(toKey, DATE_KEY_FMT);
            return ChronoUnit.DAYS.between(from, to);
        } catch (Exception e) {
            return Long.MAX_VALUE;
        }
    }

    public static String formatDateTime(long millis) {
        return Instant.ofEpochMilli(millis)
                .atZone(ZoneId.systemDefault())
                .toLocalDateTime()
                .format(DISPLAY_DATE_TIME_FMT);
    }

    public static String formatDuration(long durationMs) {
        long totalSec = Math.max(0, durationMs / 1000);
        long min = totalSec / 60;
        long sec = totalSec % 60;
        if (min > 0) {
            return String.format(Locale.getDefault(), "%dm %02ds", min, sec);
        }
        return String.format(Locale.getDefault(), "%ds", sec);
    }

    public static String formatPlaytimeHoursOrMinutes(long totalMs) {
        long totalMinutes = totalMs / 60000L;
        if (totalMinutes < 60) {
            return totalMinutes + "m";
        }
        long hours = totalMinutes / 60;
        long mins = totalMinutes % 60;
        return hours + "h " + mins + "m";
    }
}

package com.appholic.app.util;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/**
 * Small, dependency-free date helpers. Dates are handled as midnight millis
 * so day comparisons stay stable across the mock data layer.
 */
public final class DateUtils {

    private DateUtils() {
    }

    public static long todayMidnight() {
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        return calendar.getTimeInMillis();
    }

    public static long addDays(long timeMillis, int days) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(timeMillis);
        calendar.add(Calendar.DAY_OF_YEAR, days);
        return calendar.getTimeInMillis();
    }

    public static boolean isSameDay(long first, long second) {
        Calendar a = Calendar.getInstance();
        Calendar b = Calendar.getInstance();
        a.setTimeInMillis(first);
        b.setTimeInMillis(second);
        return a.get(Calendar.YEAR) == b.get(Calendar.YEAR)
                && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR);
    }

    public static String formatShortDate(long timeMillis) {
        return format(timeMillis, "EEE, d MMM");
    }

    public static String formatFullDate(long timeMillis) {
        return format(timeMillis, "EEE, d MMM yyyy");
    }

    public static String formatDateTime(long timeMillis) {
        return format(timeMillis, "EEE, d MMM · hh:mm a");
    }

    public static String formatDayLabel(long timeMillis) {
        return format(timeMillis, "EEE");
    }

    public static String formatDayNumber(long timeMillis) {
        return format(timeMillis, "d");
    }

    public static String formatMonth(long timeMillis) {
        return format(timeMillis, "MMM");
    }

    public static int hourOfDay() {
        return Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
    }

    private static String format(long timeMillis, String pattern) {
        return new SimpleDateFormat(pattern, Locale.getDefault()).format(new Date(timeMillis));
    }
}

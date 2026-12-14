package com.spmines.monitoring;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import java.util.Calendar;
import java.util.TimeZone;

public class HourlyAlarmScheduler {

    public static final String PREFS = "spmm_native_prefs";
    public static final String KEY_START_HOUR = "start_hour";
    public static final String KEY_END_HOUR = "end_hour";
    public static final String KEY_WINDOW_MIN = "window_min";
    public static final String KEY_ENABLED = "monitoring_enabled";
    private static final int ALARM_REQ_CODE = 50501;

    public static void saveConfig(Context ctx, int startHour, int endHour, int windowMin, boolean enabled) {
        SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        sp.edit()
          .putInt(KEY_START_HOUR, Math.max(0, Math.min(23, startHour)))
          .putInt(KEY_END_HOUR, Math.max(0, Math.min(23, endHour)))
          .putInt(KEY_WINDOW_MIN, Math.max(1, windowMin))
          .putBoolean(KEY_ENABLED, enabled)
          .apply();
    }

    public static void scheduleNextHourlyAlarm(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        boolean enabled = sp.getBoolean(KEY_ENABLED, true);
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;

        Intent intent = new Intent(ctx, HourlyAlarmReceiver.class);
        PendingIntent pi = PendingIntent.getBroadcast(
                ctx,
                ALARM_REQ_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        if (!enabled) {
            am.cancel(pi);
            return;
        }

        int startH = sp.getInt(KEY_START_HOUR, 5);
        int endH = sp.getInt(KEY_END_HOUR, 18);
        if (endH < startH) endH = 18;

        TimeZone ist = TimeZone.getTimeZone("Asia/Kolkata");
        Calendar now = Calendar.getInstance(ist);
        Calendar next = (Calendar) now.clone();
        next.set(Calendar.MINUTE, 0);
        next.set(Calendar.SECOND, 2);
        next.set(Calendar.MILLISECOND, 0);

        // Move to next top-of-the-hour
        next.add(Calendar.HOUR_OF_DAY, 1);

        int nextHour = next.get(Calendar.HOUR_OF_DAY);
        if (nextHour < startH) {
            next.set(Calendar.HOUR_OF_DAY, startH);
        } else if (nextHour > endH) {
            next.add(Calendar.DAY_OF_MONTH, 1);
            next.set(Calendar.HOUR_OF_DAY, startH);
        }

        // Skip Sunday if needed (Mon-Sat active by default)
        if (next.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY) {
            next.add(Calendar.DAY_OF_MONTH, 1);
            next.set(Calendar.HOUR_OF_DAY, startH);
        }

        long triggerAt = next.getTimeInMillis();

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (am.canScheduleExactAlarms()) {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi);
                } else {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi);
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi);
            } else {
                am.setExact(AlarmManager.RTC_WAKEUP, triggerAt, pi);
            }
        } catch (SecurityException se) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi);
        }
    }
}

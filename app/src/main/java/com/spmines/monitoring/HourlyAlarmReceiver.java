package com.spmines.monitoring;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;

import androidx.core.app.NotificationCompat;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

public class HourlyAlarmReceiver extends BroadcastReceiver {

    public static final String CHANNEL_ID = "sp_mines_hourly_alarm_v1";

    @Override
    public void onReceive(Context context, Intent intent) {
        boolean isTest = intent != null && intent.getBooleanExtra("is_test", false);
        showHourlyNotification(context, isTest);

        if (!isTest) {
            HourlyAlarmScheduler.scheduleNextHourlyAlarm(context);
        }
    }

    public static void showHourlyNotification(Context context, boolean isTest) {
        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;

        Uri soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
        if (soundUri == null) {
            soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel(
                    CHANNEL_ID,
                    "SP Mines Hourly Photo Reminder",
                    NotificationManager.IMPORTANCE_HIGH
            );
            ch.setDescription("Hourly site photo submission reminders for SP Mines workers");
            ch.enableVibration(true);
            ch.setVibrationPattern(new long[]{0, 450, 200, 450, 200, 600});
            ch.setLockscreenVisibility(NotificationCompat.VISIBILITY_PUBLIC);

            AudioAttributes attrs = new AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .build();
            ch.setSound(soundUri, attrs);
            nm.createNotificationChannel(ch);
        }

        SharedPreferences sp = context.getSharedPreferences(HourlyAlarmScheduler.PREFS, Context.MODE_PRIVATE);
        int winMin = sp.getInt(HourlyAlarmScheduler.KEY_WINDOW_MIN, 10);

        SimpleDateFormat sdf = new SimpleDateFormat("hh:00 a", Locale.ENGLISH);
        sdf.setTimeZone(TimeZone.getTimeZone("Asia/Kolkata"));
        String slotTime = sdf.format(new Date());

        Intent openIntent = new Intent(context, MainActivity.class);
        openIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent contentPi = PendingIntent.getActivity(
                context,
                1001,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        String title = isTest
                ? "🔔 SP Mines Test Alert"
                : "⏰ Hourly Photo Due (" + slotTime + ")";
        String body = isTest
                ? "Hourly background reminder is active! Even when app is closed, you will get alerted every hour."
                : "Tap to capture & upload your " + slotTime + " crusher site photo within " + winMin + " minutes.";

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_menu_camera)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setAutoCancel(true)
                .setSound(soundUri)
                .setVibrate(new long[]{0, 450, 200, 450, 200, 600})
                .setContentIntent(contentPi);

        nm.notify((int) (System.currentTimeMillis() % 100000), builder.build());
    }
}

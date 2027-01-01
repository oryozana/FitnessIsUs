package com.example.fitnessisus;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import java.util.Calendar;

public final class MealReminderScheduler {

    private static final int[] REQUEST_CODES = {17, 18, 19};
    private static final int[][] REMINDER_TIMES = {
            {9, 30},
            {14, 0},
            {20, 0}
    };

    private MealReminderScheduler() {
    }

    public static void createChannel(Context context) {
        NotificationChannel channel = new NotificationChannel(
                SendNotificationReceiver.CHANNEL_1_ID,
                "Meal Reminders",
                NotificationManager.IMPORTANCE_DEFAULT
        );
        channel.setDescription("Daily meal reminder notifications for FitnessIsUs");
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (manager != null)
            manager.createNotificationChannel(channel);
    }

    public static void scheduleIfNeeded(Context context) {
        if (isAlarmSet(context, REQUEST_CODES[0])
                && isAlarmSet(context, REQUEST_CODES[1])
                && isAlarmSet(context, REQUEST_CODES[2])) {
            return;
        }

        createChannel(context);

        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null)
            return;

        Intent receiverIntent = new Intent(context, SendNotificationReceiver.class);
        Calendar calendar = Calendar.getInstance();

        for (int i = 0; i < REQUEST_CODES.length; i++) {
            PendingIntent pi = PendingIntent.getBroadcast(
                    context, REQUEST_CODES[i], receiverIntent, PendingIntent.FLAG_IMMUTABLE);
            calendar.set(Calendar.HOUR_OF_DAY, REMINDER_TIMES[i][0]);
            calendar.set(Calendar.MINUTE, REMINDER_TIMES[i][1]);
            calendar.set(Calendar.SECOND, 0);
            alarmManager.setRepeating(
                    AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), AlarmManager.INTERVAL_DAY, pi);
        }
    }

    public static void cancelAll(Context context) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null)
            return;

        Intent receiverIntent = new Intent(context, SendNotificationReceiver.class);
        for (int code : REQUEST_CODES) {
            PendingIntent pi = PendingIntent.getBroadcast(
                    context, code, receiverIntent, PendingIntent.FLAG_IMMUTABLE);
            alarmManager.cancel(pi);
        }
    }

    private static boolean isAlarmSet(Context context, int requestCode) {
        Intent intent = new Intent(context, SendNotificationReceiver.class);
        PendingIntent pi = PendingIntent.getBroadcast(
                context, requestCode, intent, PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
        return pi != null;
    }
}

package com.studyai.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

public class ReminderReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        String title = intent.getStringExtra("title");
        if (title == null || title.trim().isEmpty()) title = "زمان انجام کار رسیده است";
        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(new NotificationChannel("study_reminders", "یادآوری‌ها", NotificationManager.IMPORTANCE_HIGH));
        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(context, "study_reminders")
                : new Notification.Builder(context);
        Notification notification = builder.setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle("یادآوری Study AI")
                .setContentText(title)
                .setAutoCancel(true)
                .build();
        nm.notify((int) (System.currentTimeMillis() & 0x7fffffff), notification);
    }
}

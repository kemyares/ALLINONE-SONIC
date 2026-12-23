package com.omegascan.pacsopener;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

public class ReminderReceiver extends BroadcastReceiver {
    public static final String CHANNEL_ID = "sonic_kem_reminders";

    @Override
    public void onReceive(Context context, Intent intent) {
        String note = intent.getStringExtra("note");
        if (note == null || note.trim().isEmpty()) note = "موعد متابعة حالة الأشعة";

        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;

        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel(
                    CHANNEL_ID, "تذكيرات SONIC KEM", NotificationManager.IMPORTANCE_HIGH);
            ch.enableVibration(true);
            nm.createNotificationChannel(ch);
        }

        Intent openIntent = new Intent(context, MainActivity.class);
        openIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pi = PendingIntent.getActivity(
                context, (int) System.currentTimeMillis(), openIntent,
                Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT : PendingIntent.FLAG_UPDATE_CURRENT);

        android.app.Notification.Builder nb = Build.VERSION.SDK_INT >= 26
                ? new android.app.Notification.Builder(context, CHANNEL_ID)
                : new android.app.Notification.Builder(context);

        nb.setSmallIcon(R.drawable.ic_notification)
                .setContentTitle("تذكير فحص — SONIC KEM")
                .setContentText(note)
                .setAutoCancel(true)
                .setContentIntent(pi);

        nm.notify((int) (System.currentTimeMillis() % 100000), nb.build());
    }
}

package com.arismggr.pomodorofocus.timer;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import com.arismggr.pomodorofocus.MainActivity;
import com.arismggr.pomodorofocus.R;
import com.arismggr.pomodorofocus.data.Category;

/**
 * Ongoing notification with a live count-up chronometer. The system draws the ticking clock,
 * so no background service is needed.
 */
public final class TimerNotification {

    private static final String CHANNEL_ID = "focus_timer";
    private static final int NOTIFICATION_ID = 1;

    private TimerNotification() {
    }

    public static void show(Context c, Category category, long startMs) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm == null || !nm.areNotificationsEnabled()) {
            return;
        }
        NotificationChannel channel = new NotificationChannel(CHANNEL_ID,
                c.getString(R.string.notification_channel), NotificationManager.IMPORTANCE_LOW);
        nm.createNotificationChannel(channel);

        PendingIntent open = PendingIntent.getActivity(c, 0,
                new Intent(c, MainActivity.class).setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        PendingIntent stop = PendingIntent.getBroadcast(c, 1,
                new Intent(c, StopTimerReceiver.class),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        Notification n = new Notification.Builder(c, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_timer)
                .setContentTitle(c.getString(R.string.notification_title, category.name))
                .setColor(c.getColor(R.color.accent))
                .setWhen(startMs)
                .setShowWhen(true)
                .setUsesChronometer(true)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setContentIntent(open)
                .addAction(new Notification.Action.Builder(null, c.getString(R.string.stop), stop).build())
                .build();
        nm.notify(NOTIFICATION_ID, n);
    }

    public static void cancel(Context c) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm != null) {
            nm.cancel(NOTIFICATION_ID);
        }
    }
}

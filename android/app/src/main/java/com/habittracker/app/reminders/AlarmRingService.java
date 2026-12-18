package com.habittracker.app.reminders;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.Settings;

import androidx.core.app.NotificationCompat;

import com.habittracker.app.MainActivity;
import com.habittracker.app.R;

/** Rings for an explicitly enabled habit alarm until stopped, snoozed, or timed out. */
public final class AlarmRingService extends Service {
    private static final String CHANNEL = "habit_alarms";
    private static final int NOTIFICATION_ID = 0x48414241;
    private static final long RING_LIMIT_MILLIS = 5 * 60_000L;
    private static volatile String activeHabitId;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable timeout = this::stopSelf;
    private MediaPlayer player;

    static void stopForHabit(Context context, String habitId) {
        if (habitId.equals(activeHabitId)) {
            context.stopService(new Intent(context, AlarmRingService.class));
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null || intent.getStringExtra(ReminderScheduler.EXTRA_HABIT_ID) == null) {
            stopSelf();
            return START_NOT_STICKY;
        }
        String habitId = intent.getStringExtra(ReminderScheduler.EXTRA_HABIT_ID);
        String title = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE);
        String sound = intent.getStringExtra(ReminderScheduler.EXTRA_SOUND);
        Notification notification = buildNotification(habitId, title);
        try {
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(NOTIFICATION_ID, notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_SYSTEM_EXEMPTED);
            } else {
                startForeground(NOTIFICATION_ID, notification);
            }
        } catch (RuntimeException unavailable) {
            new ReminderScheduler(this).showNotificationNow(
                    ReminderScheduler.getNotificationId(habitId), title,
                    "Your habit reminder is due.", habitId);
            stopSelf();
            return START_NOT_STICKY;
        }
        activeHabitId = habitId;
        releasePlayer();
        Uri defaultSound = RingtoneManager.getActualDefaultRingtoneUri(this, RingtoneManager.TYPE_ALARM);
        if (defaultSound == null) defaultSound = Settings.System.DEFAULT_ALARM_ALERT_URI;
        Uri selected = soundUri(sound);
        if (selected == null) selected = defaultSound;
        play(selected, selected.equals(defaultSound) ? null : defaultSound);
        handler.removeCallbacks(timeout);
        handler.postDelayed(timeout, RING_LIMIT_MILLIS);
        return START_NOT_STICKY;
    }

    public static Uri soundUri(String sound) {
        if (sound == null) return null;
        Uri uri = Uri.parse(sound);
        String scheme = uri.getScheme();
        return "content".equals(scheme) || "android.resource".equals(scheme) ? uri : null;
    }

    private void play(Uri sound, Uri fallback) {
        MediaPlayer next = new MediaPlayer();
        player = next;
        try {
            next.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build());
            next.setWakeMode(this, PowerManager.PARTIAL_WAKE_LOCK);
            next.setDataSource(this, sound);
            next.setLooping(true);
            next.setOnPreparedListener(ready -> {
                if (player == ready) ready.start();
            });
            next.setOnErrorListener((failed, what, extra) -> {
                if (player == failed) {
                    releasePlayer();
                    if (fallback != null) play(fallback, null);
                }
                return true;
            });
            next.prepareAsync();
        } catch (Exception unavailable) {
            releasePlayer();
            if (fallback != null) play(fallback, null);
        }
    }

    private Notification buildNotification(String habitId, String title) {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL, "Ringing habit alarms", NotificationManager.IMPORTANCE_HIGH);
            channel.setSound(null, null);
            getSystemService(NotificationManager.class).createNotificationChannel(channel);
        }
        PendingIntent open = PendingIntent.getActivity(this, NOTIFICATION_ID,
                new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        return new NotificationCompat.Builder(this, CHANNEL)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText("Habit alarm")
                .setOngoing(true)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
                .setContentIntent(open)
                .addAction(0, "Stop", action(habitId, title, NotificationActionReceiver.ACTION_STOP_ALARM, 1))
                .addAction(0, "Snooze 15 min", action(habitId, title, NotificationActionReceiver.ACTION_SNOOZE_15M, 2))
                .build();
    }

    private PendingIntent action(String habitId, String title, String action, int request) {
        Intent intent = new Intent(this, NotificationActionReceiver.class).setAction(action)
                .setData(new Uri.Builder().scheme("habit-alarm").authority("action").appendPath(habitId).build())
                .putExtra(ReminderScheduler.EXTRA_HABIT_ID, habitId)
                .putExtra(ReminderScheduler.EXTRA_TITLE, title)
                .putExtra(ReminderScheduler.EXTRA_RING, true);
        return PendingIntent.getBroadcast(this, request, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private void releasePlayer() {
        if (player != null) {
            player.release();
            player = null;
        }
    }

    @Override
    public void onDestroy() {
        activeHabitId = null;
        handler.removeCallbacks(timeout);
        releasePlayer();
        stopForeground(STOP_FOREGROUND_REMOVE);
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}

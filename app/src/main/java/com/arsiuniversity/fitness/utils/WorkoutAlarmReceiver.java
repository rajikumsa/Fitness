package com.arsiuniversity.fitness.utils;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.PowerManager;
import android.util.Log;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import android.net.Uri;

import androidx.core.app.NotificationCompat;

import com.arsiuniversity.fitness.MainActivity;
import com.arsiuniversity.fitness.R;

public class WorkoutAlarmReceiver extends BroadcastReceiver {

    private static final String TAG = "WorkoutAlarmReceiver";
    private static final String CHANNEL_ID = "workout_reminder_channel";
    private static final String CHANNEL_NAME = "Workout Reminders";
    private static final int NOTIFICATION_ID = 1001;
    private static final String WAKE_LOCK_TAG = "fitness:workout_wake_lock";

    @Override
    public void onReceive(Context context, Intent intent) {
        try {
            // Log that we received the alarm
            Log.d(TAG, "WorkoutAlarmReceiver onReceive called");
            
            // Acquire a wake lock to ensure the device stays awake long enough to show the notification
            PowerManager powerManager = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
            PowerManager.WakeLock wakeLock = null;
            
            if (powerManager != null) {
                wakeLock = powerManager.newWakeLock(
                    PowerManager.PARTIAL_WAKE_LOCK | PowerManager.ACQUIRE_CAUSES_WAKEUP | PowerManager.ON_AFTER_RELEASE,
                    WAKE_LOCK_TAG
                );
                wakeLock.acquire(60000); // 60 seconds max
            }
            
            try {
                String workoutTime = intent.getStringExtra("workout_time");
                if (workoutTime == null) {
                    workoutTime = "your scheduled time";
                }

                // Log for debugging
                Log.d(TAG, "Alarm received! Time: " + workoutTime);
                
                // Check for notification permission on Android 13+
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    if (context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) 
                            != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                        // We don't have permission to post notifications
                        Log.e(TAG, "No permission to post notifications on Android 13+");
                        
                        // Try to show a popup or something else instead
                        Intent mainActivityIntent = new Intent(context, MainActivity.class);
                        mainActivityIntent.putExtra("workout_time", workoutTime);
                        mainActivityIntent.putExtra("show_workout_reminder", true);
                        mainActivityIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        context.startActivity(mainActivityIntent);
                        return;
                    }
                }
                
                // Create and show the notification
                showNotification(context, workoutTime);
                
            } finally {
                // Release the wake lock
                if (wakeLock != null && wakeLock.isHeld()) {
                    wakeLock.release();
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Error in onReceive: ", e);
        }
    }
    
    private void showNotification(Context context, String workoutTime) {
        // Create notification channel if needed
        NotificationManager notificationManager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (notificationManager == null) {
            Log.e(TAG, "NotificationManager is null");
            return;
        }
        
        // Get notification sound
        Uri alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
        if (alarmSound == null) {
            alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
        }
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            // Create the notification channel
            NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("Notifications for scheduled workout reminders");
            channel.enableVibration(true);
            channel.setVibrationPattern(new long[]{0, 1000, 500, 1000});
            channel.setShowBadge(true);
            channel.enableLights(true);
            channel.setBypassDnd(true); // Bypass Do Not Disturb
            
            // Set the sound
            AudioAttributes audioAttributes = new AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .setUsage(AudioAttributes.USAGE_ALARM)
                .build();
            channel.setSound(alarmSound, audioAttributes);
            
            notificationManager.createNotificationChannel(channel);
            
            // Log channel creation
            Log.d(TAG, "Notification channel created with sound: " + alarmSound);
        }

        // Intent to open MainActivity when notification is tapped
        Intent mainIntent = new Intent(context, MainActivity.class);
        mainIntent.putExtra("source", "workout_reminder");
        mainIntent.putExtra("workout_time", workoutTime);
        mainIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        
        PendingIntent pendingIntent = PendingIntent.getActivity(
            context, 0, mainIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
        
        // Create a full-screen intent for high-priority notifications
        PendingIntent fullScreenIntent = PendingIntent.getActivity(
            context, 1, mainIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        // Build the notification
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notifications)
            .setContentTitle("Time to Work Out!")
            .setContentText("It's time for your workout at " + workoutTime + "!")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setFullScreenIntent(fullScreenIntent, true)
            .setSound(alarmSound)
            .setDefaults(NotificationCompat.DEFAULT_VIBRATE | NotificationCompat.DEFAULT_LIGHTS)
            .setContentIntent(pendingIntent);

        // Show the notification - use a unique ID based on the current time to ensure multiple notifications show up
        int notificationId = (int) (System.currentTimeMillis() % Integer.MAX_VALUE);
        notificationManager.notify(notificationId, builder.build());
        
        // Try to wake up the device and show the notification
        PowerManager powerManager = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
        if (powerManager != null) {
            PowerManager.WakeLock screenWakeLock = powerManager.newWakeLock(
                PowerManager.FULL_WAKE_LOCK | PowerManager.ACQUIRE_CAUSES_WAKEUP | PowerManager.ON_AFTER_RELEASE,
                "fitness:workout_screen_wake_lock"
            );
            screenWakeLock.acquire(10000); // Acquire for 10 seconds
            screenWakeLock.release();
        }
        
        Log.d(TAG, "Notification sent for workout at: " + workoutTime + " with id: " + notificationId);
    }
}

package com.arsiuniversity.fitness.utils;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.util.Log;
import android.app.AlarmManager;
import java.util.Calendar;

/**
 * Receiver for handling the exact alarm permission state changes
 */
public class AlarmPermissionReceiver extends BroadcastReceiver {
    private static final String TAG = "AlarmPermissionReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || intent.getAction() == null) {
            return;
        }

        if (intent.getAction().equals("android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED")) {
            Log.d(TAG, "Received exact alarm permission change broadcast");
            
            // Check if we now have permission to schedule exact alarms
            AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
            if (alarmManager != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    Log.d(TAG, "Permission granted, rescheduling alarms");
                    
                    // Retrieve saved alarm time
                    SharedPreferences prefs = context.getSharedPreferences("workout_prefs", Context.MODE_PRIVATE);
                    long alarmTimeMillis = prefs.getLong("alarm_time_millis", -1);
                    String timeString = prefs.getString("alarm_time_string", "");
                    
                    // Only reschedule if we have a valid saved alarm
                    if (alarmTimeMillis > 0 && !timeString.isEmpty()) {
                        // Check if the time is still in the future
                        if (alarmTimeMillis > System.currentTimeMillis()) {
                            rescheduleAlarm(context, alarmTimeMillis, timeString);
                        } else {
                            Log.d(TAG, "Saved alarm time is in the past, not rescheduling");
                        }
                    }
                } else {
                    Log.d(TAG, "Permission still not granted");
                }
            }
        }
    }
    
    private void rescheduleAlarm(Context context, long alarmTimeMillis, String timeString) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        Intent intent = new Intent(context, WorkoutAlarmReceiver.class);
        intent.putExtra("message", "It's time for your workout!");
        intent.putExtra("workout_time", timeString);
        
        int flags = android.app.PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= android.app.PendingIntent.FLAG_IMMUTABLE;
        }
        
        android.app.PendingIntent pendingIntent = android.app.PendingIntent.getBroadcast(
                context, 0, intent, flags);
        
        if (alarmManager != null) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    alarmManager.setExactAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            alarmTimeMillis,
                            pendingIntent
                    );
                } else {
                    alarmManager.setExact(
                            AlarmManager.RTC_WAKEUP,
                            alarmTimeMillis,
                            pendingIntent
                    );
                }
                Log.d(TAG, "Successfully rescheduled alarm for: " + new java.util.Date(alarmTimeMillis).toString());
            } catch (Exception e) {
                Log.e(TAG, "Error rescheduling alarm", e);
            }
        }
    }
} 
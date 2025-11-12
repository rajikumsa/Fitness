package com.arsiuniversity.fitness.utils;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.util.Log;

/**
 * BroadcastReceiver that restores scheduled workout alarms after device reboot
 */
public class BootReceiver extends BroadcastReceiver {
    private static final String TAG = "BootReceiver";
    
    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent.getAction() != null && 
            intent.getAction().equals("android.intent.action.BOOT_COMPLETED")) {
            
            Log.d(TAG, "Device rebooted, restoring scheduled workout alarms");
            restoreAlarms(context);
        }
    }
    
    /**
     * Restore all saved alarms from SharedPreferences
     */
    private void restoreAlarms(Context context) {
        SharedPreferences prefs = context.getSharedPreferences("fitness_alarms", Context.MODE_PRIVATE);
        String activeAlarms = prefs.getString("active_alarms", "");
        
        if (activeAlarms.isEmpty()) {
            Log.d(TAG, "No alarms to restore");
            return;
        }
        
        String[] alarmIds = activeAlarms.split(",");
        Log.d(TAG, "Found " + alarmIds.length + " alarms to restore");
        
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) {
            Log.e(TAG, "AlarmManager is null");
            return;
        }
        
        for (String alarmId : alarmIds) {
            // Get alarm details
            long alarmTimeMillis = prefs.getLong("alarm_time_" + alarmId, 0);
            String timeString = prefs.getString("alarm_label_" + alarmId, "");
            
            if (alarmTimeMillis <= System.currentTimeMillis()) {
                // This alarm is in the past, remove it
                Log.d(TAG, "Alarm " + alarmId + " is in the past, removing it");
                removeAlarmFromPrefs(context, alarmId);
                continue;
            }
            
            // Prepare intent for the BroadcastReceiver
            Intent alarmIntent = new Intent(context, WorkoutAlarmReceiver.class);
            alarmIntent.putExtra("workout_time", timeString);
            
            // Create a PendingIntent
            int requestCode = Integer.parseInt(alarmId);
            PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                alarmIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );
            
            // Schedule the alarm with the appropriate method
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
            
            Log.d(TAG, "Restored alarm for " + timeString);
        }
    }
    
    /**
     * Remove an alarm from SharedPreferences
     */
    private void removeAlarmFromPrefs(Context context, String alarmId) {
        SharedPreferences prefs = context.getSharedPreferences("fitness_alarms", Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        
        // Remove alarm details
        editor.remove("alarm_time_" + alarmId);
        editor.remove("alarm_label_" + alarmId);
        
        // Update active alarms list
        String activeAlarms = prefs.getString("active_alarms", "");
        if (activeAlarms.contains(alarmId)) {
            activeAlarms = activeAlarms.replace(alarmId + ",", "")
                                      .replace("," + alarmId, "")
                                      .replace(alarmId, "");
            editor.putString("active_alarms", activeAlarms);
        }
        
        editor.apply();
    }
} 
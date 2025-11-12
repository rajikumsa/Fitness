package com.arsiuniversity.fitness.utils;

import android.app.NotificationManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.util.Log;

import androidx.annotation.NonNull;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.messaging.FirebaseMessaging;

/**
 * Utility class for managing push notifications
 */
public class NotificationUtils {
    private static final String TAG = "NotificationUtils";
    private static final String PREFS_NAME = "fitness_notification_prefs";
    private static final String KEY_FCM_TOKEN = "fcm_token";

    /**
     * Subscribe to a specific topic to receive notifications related to that topic
     * Topics can be used to send notifications to specific groups of users
     * For example, "workouts", "nutrition", "tips", etc.
     *
     * @param context The application context
     * @param topic The topic to subscribe to
     * @param callback Callback to be notified of success or failure
     */
    public static void subscribeToTopic(Context context, String topic, final NotificationCallback callback) {
        FirebaseMessaging.getInstance().subscribeToTopic(topic)
                .addOnCompleteListener(new OnCompleteListener<Void>() {
                    @Override
                    public void onComplete(@NonNull Task<Void> task) {
                        if (task.isSuccessful()) {
                            Log.d(TAG, "Subscribed to topic: " + topic);
                            if (callback != null) {
                                callback.onSuccess();
                            }
                        } else {
                            Log.e(TAG, "Failed to subscribe to topic: " + topic, task.getException());
                            if (callback != null) {
                                callback.onError(task.getException());
                            }
                        }
                    }
                });
    }

    /**
     * Unsubscribe from a specific topic
     *
     * @param context The application context
     * @param topic The topic to unsubscribe from
     * @param callback Callback to be notified of success or failure
     */
    public static void unsubscribeFromTopic(Context context, String topic, final NotificationCallback callback) {
        FirebaseMessaging.getInstance().unsubscribeFromTopic(topic)
                .addOnCompleteListener(new OnCompleteListener<Void>() {
                    @Override
                    public void onComplete(@NonNull Task<Void> task) {
                        if (task.isSuccessful()) {
                            Log.d(TAG, "Unsubscribed from topic: " + topic);
                            if (callback != null) {
                                callback.onSuccess();
                            }
                        } else {
                            Log.e(TAG, "Failed to unsubscribe from topic: " + topic, task.getException());
                            if (callback != null) {
                                callback.onError(task.getException());
                            }
                        }
                    }
                });
    }

    /**
     * Get the current FCM token
     * This token is used to send push notifications to this specific device
     *
     * @param context The application context
     * @param callback Callback to receive the token
     */
    public static void getFCMToken(final Context context, final TokenCallback callback) {
        FirebaseMessaging.getInstance().getToken()
                .addOnCompleteListener(new OnCompleteListener<String>() {
                    @Override
                    public void onComplete(@NonNull Task<String> task) {
                        if (task.isSuccessful() && task.getResult() != null) {
                            String token = task.getResult();
                            Log.d(TAG, "FCM Token: " + token);
                            
                            // Save the token in SharedPreferences
                            saveTokenToPrefs(context, token);
                            
                            if (callback != null) {
                                callback.onTokenReceived(token);
                            }
                        } else {
                            Log.e(TAG, "Failed to get FCM token", task.getException());
                            if (callback != null) {
                                callback.onError(task.getException());
                            }
                        }
                    }
                });
    }

    /**
     * Save the FCM token to SharedPreferences
     *
     * @param context The application context
     * @param token The FCM token
     */
    private static void saveTokenToPrefs(Context context, String token) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().putString(KEY_FCM_TOKEN, token).apply();
    }

    /**
     * Get the FCM token from SharedPreferences
     *
     * @param context The application context
     * @return The FCM token, or null if not found
     */
    public static String getTokenFromPrefs(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getString(KEY_FCM_TOKEN, null);
    }

    /**
     * Check if notifications are enabled for the app
     *
     * @param context The application context
     * @return true if notifications are enabled, false otherwise
     */
    public static boolean areNotificationsEnabled(Context context) {
        NotificationManager notificationManager =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            // For Android Nougat (API 24) and above, check if notifications are enabled
            return notificationManager.areNotificationsEnabled();
        } else {
            // For lower API levels, assume notifications are enabled (no way to check)
            return true;
        }
    }

    /**
     * Check if the POST_NOTIFICATIONS permission is granted
     * This is required for Android 13 (API 33) and above
     *
     * @param context The application context
     * @return true if permission is granted, false otherwise
     */
    public static boolean hasNotificationPermission(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == 
                   android.content.pm.PackageManager.PERMISSION_GRANTED;
        }
        // For older versions, no runtime permission is needed
        return true;
    }

    /**
     * Callback interface for notification operations
     */
    public interface NotificationCallback {
        void onSuccess();
        void onError(Exception e);
    }

    /**
     * Callback interface for token operations
     */
    public interface TokenCallback {
        void onTokenReceived(String token);
        void onError(Exception e);
    }
}

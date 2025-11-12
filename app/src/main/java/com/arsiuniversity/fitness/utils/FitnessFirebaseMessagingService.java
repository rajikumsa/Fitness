package com.arsiuniversity.fitness.utils;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;

import com.arsiuniversity.fitness.MainActivity;
import com.arsiuniversity.fitness.R;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

import java.util.Map;

public class FitnessFirebaseMessagingService extends FirebaseMessagingService {
    private static final String TAG = "FitnessFCM";
    private static final String CHANNEL_ID = "fitness_notification_channel";
    private static final String CHANNEL_NAME = "Fitness Notifications";
    private static final String CHANNEL_DESC = "Receive notifications about workouts, nutrition tips, and progress updates";

    /**
     * Called when a new token is generated for the app
     * This token is used to send push notifications to this specific device
     */
    @Override
    public void onNewToken(@NonNull String token) {
        super.onNewToken(token);
        Log.d(TAG, "New token: " + token);
        
        // Send the token to your server for later use
        sendRegistrationTokenToServer(token);
    }

    /**
     * Called when a message is received
     */
    @Override
    public void onMessageReceived(@NonNull RemoteMessage remoteMessage) {
        super.onMessageReceived(remoteMessage);
        Log.d(TAG, "From: " + remoteMessage.getFrom());

        // Check if message contains a notification payload
        if (remoteMessage.getNotification() != null) {
            Log.d(TAG, "Message Notification Body: " + remoteMessage.getNotification().getBody());
            
            String title = remoteMessage.getNotification().getTitle();
            String body = remoteMessage.getNotification().getBody();
            
            // Display the notification
            sendNotification(title, body, remoteMessage.getData());
        } else if (remoteMessage.getData().size() > 0) {
            // Handle data payload
            Log.d(TAG, "Message Data: " + remoteMessage.getData());
            
            Map<String, String> data = remoteMessage.getData();
            String title = data.get("title");
            String body = data.get("body");
            
            // Display the notification
            sendNotification(title, body, data);
        }
    }

    /**
     * Send the registration token to your server
     */
    private void sendRegistrationTokenToServer(String token) {
        // TODO: Implement this method to send token to your app server
        // This could involve making an API call to your backend with the token
        // For now, we'll just log it
        Log.d(TAG, "Sending token to server: " + token);
        
        // You can store the token in SharedPreferences or a database for later use
        // For example:
        // SharedPreferences sharedPreferences = getSharedPreferences("fitness_prefs", MODE_PRIVATE);
        // sharedPreferences.edit().putString("fcm_token", token).apply();
    }

    /**
     * Create and show a notification with the given title and body
     */
    private void sendNotification(String title, String body, Map<String, String> data) {
        // Create an intent that will be triggered when the user taps the notification
        Intent intent = new Intent(this, MainActivity.class);
        
        // Add any extra data from the notification
        if (data != null) {
            for (String key : data.keySet()) {
                intent.putExtra(key, data.get(key));
            }
        }
        
        // Set the intent to start a new task
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
        
        // Create a PendingIntent
        PendingIntent pendingIntent = PendingIntent.getActivity(
            this, 
            0, 
            intent, 
            PendingIntent.FLAG_IMMUTABLE
        );

        // Set the notification sound
        Uri defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
        
        // Build the notification
        NotificationCompat.Builder notificationBuilder = new NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notifications)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setSound(defaultSoundUri)
            .setContentIntent(pendingIntent);

        // Get the notification manager
        NotificationManager notificationManager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);

        // Create the notification channel for Android Oreo and above
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_DEFAULT
            );
            channel.setDescription(CHANNEL_DESC);
            notificationManager.createNotificationChannel(channel);
        }

        // Show the notification
        int notificationId = (int) System.currentTimeMillis();
        notificationManager.notify(notificationId, notificationBuilder.build());
    }
}

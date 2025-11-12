package com.arsiuniversity.fitness.base;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.arsiuniversity.fitness.R;
import com.arsiuniversity.fitness.dialogs.LanguageSelectionDialog;
import com.arsiuniversity.fitness.utils.FirebaseHelper;
import com.arsiuniversity.fitness.utils.LocaleHelper;
import com.arsiuniversity.fitness.utils.NotificationUtils;
import com.arsiuniversity.fitness.utils.ThemeHelper;
import com.google.firebase.FirebaseApp;

import java.util.Locale;

public abstract class BaseActivity extends AppCompatActivity implements LanguageSelectionDialog.OnLanguageSelectedListener {
    private static final String TAG = "BaseActivity";
    private static final String TOPIC_ALL_USERS = "all_users"; // Topic for all users
    
    // Permission request launcher for notifications
    private ActivityResultLauncher<String> requestPermissionLauncher;

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LocaleHelper.onAttach(newBase));
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        // Apply theme before calling super.onCreate()
        ThemeHelper.applyTheme(this);
        
        super.onCreate(savedInstanceState);
        
        // Initialize Firebase
        initializeFirebase();
        
        // Initialize permission launcher
        requestPermissionLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(),
            isGranted -> {
                if (isGranted) {
                    // Permission granted, initialize notifications
                    initializeNotifications();
                } else {
                    // Permission denied
                    Toast.makeText(this, 
                        "Notification permission denied. You won't receive important updates.", 
                        Toast.LENGTH_LONG).show();
                }
            }
        );
        
        // Check and request notification permission
        checkNotificationPermission();
    }
    
    /**
     * Initialize Firebase and Firestore
     */
    private void initializeFirebase() {
        // Initialize Firebase app if it hasn't been initialized already
        try {
            FirebaseApp.initializeApp(this);
            Log.d(TAG, "Firebase initialized successfully");
            
            // Initialize Firebase helper to set up Firestore
            FirebaseHelper.getInstance();
        } catch (Exception e) {
            Log.e(TAG, "Error initializing Firebase", e);
            Toast.makeText(this, 
                "Error initializing Firebase. Some features may not work correctly.", 
                Toast.LENGTH_LONG).show();
        }
    }
    
    /**
     * Check if notification permission is granted and request it if not
     * This is only needed for Android 13+ (API level 33+)
     */
    private void checkNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) 
                    != PackageManager.PERMISSION_GRANTED) {
                // Permission not granted, request it
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            } else {
                // Permission already granted, initialize notifications
                initializeNotifications();
            }
        } else {
            // For Android 12 and below, no runtime permission needed
            initializeNotifications();
        }
    }
    
    /**
     * Initialize Firebase Cloud Messaging and subscribe to topics
     */
    private void initializeNotifications() {
        // Get FCM token
        NotificationUtils.getFCMToken(this, new NotificationUtils.TokenCallback() {
            @Override
            public void onTokenReceived(String token) {
                Log.d(TAG, "FCM Token: " + token);
                // You can send this token to your server here
            }

            @Override
            public void onError(Exception e) {
                Log.e(TAG, "Failed to get FCM token", e);
            }
        });
        
        // Subscribe to the "all_users" topic to receive general notifications
        NotificationUtils.subscribeToTopic(this, TOPIC_ALL_USERS, new NotificationUtils.NotificationCallback() {
            @Override
            public void onSuccess() {
                Log.d(TAG, "Subscribed to topic: " + TOPIC_ALL_USERS);
            }

            @Override
            public void onError(Exception e) {
                Log.e(TAG, "Failed to subscribe to topic: " + TOPIC_ALL_USERS, e);
            }
        });
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.language_menu, menu);
        // Make sure the menu item is shown in the overflow menu at the top right
        MenuItem languageItem = menu.findItem(R.id.action_language);
        languageItem.setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_language) {
            showLanguageSelectionDialog();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void showLanguageSelectionDialog() {
        LanguageSelectionDialog dialog = new LanguageSelectionDialog();
        dialog.show(getSupportFragmentManager(), "LanguageSelectionDialog");
    }

    @Override
    public void onLanguageSelected(String languageCode) {
        LocaleHelper.setLocale(this, languageCode);
        // Force configuration update
        Configuration configuration = getResources().getConfiguration();
        configuration.setLocale(new Locale(languageCode)); // Now this will work
        getResources().updateConfiguration(configuration, getResources().getDisplayMetrics());
        // Recreate the activity
        recreate();
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        LocaleHelper.onAttach(this);
    }
}

package com.arsiuniversity.fitness;

import android.app.Application;
import android.util.Log;

import com.arsiuniversity.fitness.utils.CloudinaryHelper;

/**
 * Main Application class for the Fitness App
 * Handles global initialization of components
 */
public class FitnessApplication extends Application {
    private static final String TAG = "FitnessApplication";

    @Override
    public void onCreate() {
        super.onCreate();
        
        // Initialize CloudinaryHelper for media uploads
        try {
            CloudinaryHelper.initialize(this);
            Log.d(TAG, "CloudinaryHelper initialized successfully");
        } catch (Exception e) {
            Log.e(TAG, "Error initializing CloudinaryHelper: " + e.getMessage());
        }
    }
} 
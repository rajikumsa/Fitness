package com.arsiuniversity.fitness.utils;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;

public class ThemeHelper {
    private static final String PREFS_NAME = "FitLifePrefs";
    private static final String KEY_DARK_MODE = "pref_dark_mode";

    /**
     * Apply theme based on saved preferences
     * @param context Application context
     */
    public static void applyTheme(Context context) {
        SharedPreferences sharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        boolean isDarkMode = sharedPreferences.getBoolean(KEY_DARK_MODE, false);
        
        int mode = isDarkMode ? 
                AppCompatDelegate.MODE_NIGHT_YES : 
                AppCompatDelegate.MODE_NIGHT_NO;
        
        // Force the mode change
        AppCompatDelegate.setDefaultNightMode(mode);
    }

    /**
     * Set dark mode and apply immediately
     * @param activity The activity to recreate after theme change
     * @param darkModeEnabled Whether dark mode should be enabled
     */
    public static void setDarkMode(AppCompatActivity activity, boolean darkModeEnabled) {
        // Save the preference
        SharedPreferences sharedPreferences = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putBoolean(KEY_DARK_MODE, darkModeEnabled);
        editor.commit(); // Use commit instead of apply for immediate effect
        
        // Apply theme change
        int mode = darkModeEnabled ? 
                AppCompatDelegate.MODE_NIGHT_YES : 
                AppCompatDelegate.MODE_NIGHT_NO;
        
        // Force the mode change
        AppCompatDelegate.setDefaultNightMode(mode);
        
        // Recreate activity to apply theme changes
        if (activity != null && !activity.isFinishing()) {
            activity.recreate();
        }
    }
} 
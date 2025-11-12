package com.arsiuniversity.fitness.admin;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.arsiuniversity.fitness.R;
import com.arsiuniversity.fitness.dialogs.LanguageSelectionDialog;
import com.arsiuniversity.fitness.utils.LocaleHelper;
import com.arsiuniversity.fitness.utils.ThemeHelper;
import com.google.android.material.switchmaterial.SwitchMaterial;

public class SettingsFragment extends Fragment implements LanguageSelectionDialog.OnLanguageSelectedListener {
    
    private SwitchMaterial notificationsSwitch;
    private SwitchMaterial darkModeSwitch;
    private SwitchMaterial downloadOverWifiSwitch;
    private Button clearCacheButton;
    private Button resetSettingsButton;
    private Button changeLanguageButton;
    private TextView currentLanguageText;
    private SharedPreferences sharedPreferences;
    
    // Preference keys
    private static final String PREFS_NAME = "FitLifePrefs";
    private static final String KEY_NOTIFICATIONS = "pref_notifications";
    private static final String KEY_DARK_MODE = "pref_dark_mode";
    private static final String KEY_DOWNLOAD_WIFI = "pref_download_wifi";
    
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_settings, container, false);
        
        // Initialize views
        notificationsSwitch = view.findViewById(R.id.notificationsSwitch);
        darkModeSwitch = view.findViewById(R.id.darkModeSwitch);
        downloadOverWifiSwitch = view.findViewById(R.id.downloadOverWifiSwitch);
        clearCacheButton = view.findViewById(R.id.clearCacheButton);
        resetSettingsButton = view.findViewById(R.id.resetSettingsButton);
        changeLanguageButton = view.findViewById(R.id.changeLanguageButton);
        currentLanguageText = view.findViewById(R.id.currentLanguageText);
        
        // Initialize SharedPreferences
        sharedPreferences = requireActivity().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        
        // Load saved settings
        loadSettings();
        
        // Set up listeners
        setupListeners();
        
        // Enable options menu
        setHasOptionsMenu(true);
        
        return view;
    }
    
    private void loadSettings() {
        // Load saved preferences
        boolean notificationsEnabled = sharedPreferences.getBoolean(KEY_NOTIFICATIONS, true);
        boolean darkModeEnabled = sharedPreferences.getBoolean(KEY_DARK_MODE, false);
        boolean downloadWifiOnly = sharedPreferences.getBoolean(KEY_DOWNLOAD_WIFI, true);
        
        // Set switch states
        notificationsSwitch.setChecked(notificationsEnabled);
        darkModeSwitch.setChecked(darkModeEnabled);
        downloadOverWifiSwitch.setChecked(downloadWifiOnly);
        
        // Set current language text
        updateLanguageText();
    }
    
    private void updateLanguageText() {
        String currentLang = LocaleHelper.getLanguage(requireContext());
        String languageName;
        
        switch (currentLang) {
            case LocaleHelper.AMHARIC:
                languageName = "Amharic (አማርኛ)";
                break;
            case LocaleHelper.OROMIFA:
                languageName = "Oromifa (Afaan Oromoo)";
                break;
            case LocaleHelper.ENGLISH:
            default:
                languageName = "English";
                break;
        }
        
        currentLanguageText.setText("Current language: " + languageName);
    }
    
    private void setupListeners() {
        notificationsSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            // Save notification preference
            sharedPreferences.edit().putBoolean(KEY_NOTIFICATIONS, isChecked).apply();
            Toast.makeText(getContext(), 
                "Notifications " + (isChecked ? "enabled" : "disabled"), 
                Toast.LENGTH_SHORT).show();
        });
        
        darkModeSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            // Save dark mode preference
            sharedPreferences.edit().putBoolean(KEY_DARK_MODE, isChecked).apply();
            
            // Apply theme change
            if (getActivity() instanceof AppCompatActivity) {
                ThemeHelper.setDarkMode((AppCompatActivity) getActivity(), isChecked);
            }
            
            Toast.makeText(getContext(), 
                "Dark mode " + (isChecked ? "enabled" : "disabled"), 
                Toast.LENGTH_SHORT).show();
        });
        
        downloadOverWifiSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            // Save download preference
            sharedPreferences.edit().putBoolean(KEY_DOWNLOAD_WIFI, isChecked).apply();
            Toast.makeText(getContext(), 
                "Download over WiFi only: " + (isChecked ? "enabled" : "disabled"), 
                Toast.LENGTH_SHORT).show();
        });
        
        clearCacheButton.setOnClickListener(v -> {
            // Clear app cache
            try {
                if (getContext() != null) {
                    // Clear the app's cache directory
                    deleteCache(getContext());
                    Toast.makeText(getContext(), "Cache cleared successfully", Toast.LENGTH_SHORT).show();
                }
            } catch (Exception e) {
                Toast.makeText(getContext(), "Failed to clear cache: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
        
        resetSettingsButton.setOnClickListener(v -> {
            // Reset all settings to default
            notificationsSwitch.setChecked(true);
            darkModeSwitch.setChecked(false);
            downloadOverWifiSwitch.setChecked(true);
            
            // Save default preferences
            SharedPreferences.Editor editor = sharedPreferences.edit();
            editor.putBoolean(KEY_NOTIFICATIONS, true);
            editor.putBoolean(KEY_DARK_MODE, false);
            editor.putBoolean(KEY_DOWNLOAD_WIFI, true);
            editor.apply();
            
            // Apply theme change
            if (getActivity() instanceof AppCompatActivity) {
                ThemeHelper.setDarkMode((AppCompatActivity) getActivity(), false);
            }
            
            Toast.makeText(getContext(), "Settings reset to default", Toast.LENGTH_SHORT).show();
        });
        
        changeLanguageButton.setOnClickListener(v -> {
            showLanguageSelectionDialog();
        });
    }
    
    private void showLanguageSelectionDialog() {
        LanguageSelectionDialog dialog = new LanguageSelectionDialog();
        dialog.show(getChildFragmentManager(), "LanguageSelectionDialog");
    }
    
    @Override
    public void onLanguageSelected(String languageCode) {
        if (getActivity() != null) {
            LocaleHelper.setLocale(getActivity(), languageCode);
            getActivity().recreate();
        }
    }
    
    private static void deleteCache(Context context) {
        try {
            if (context.getCacheDir() != null) {
                deleteDir(context.getCacheDir());
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static boolean deleteDir(java.io.File dir) {
        if (dir != null && dir.isDirectory()) {
            String[] children = dir.list();
            if (children != null) {
                for (String child : children) {
                    boolean success = deleteDir(new java.io.File(dir, child));
                    if (!success) {
                        return false;
                    }
                }
            }
        }
        return dir == null || dir.delete();
    }
} 
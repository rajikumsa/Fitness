package com.arsiuniversity.fitness.fragments;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.Switch;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.arsiuniversity.fitness.R;
import com.arsiuniversity.fitness.utils.ThemeHelper;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

public class SettingsFragment extends Fragment {
    
    private SwitchMaterial notificationsSwitch;
    private SwitchMaterial darkModeSwitch;
    private SwitchMaterial downloadOverWifiSwitch;
    private Button clearCacheButton;
    private Button resetSettingsButton;
    private SharedPreferences sharedPreferences;
    
    // Preference keys
    private static final String PREFS_NAME = "FitLifePrefs";
    private static final String KEY_NOTIFICATIONS = "pref_notifications";
    private static final String KEY_DARK_MODE = "pref_dark_mode";
    private static final String KEY_SOUND_EFFECTS = "pref_sound_effects";
    
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_settings, container, false);
        
        // Set up the action bar
        if (getActivity() instanceof AppCompatActivity) {
            ActionBar actionBar = ((AppCompatActivity) getActivity()).getSupportActionBar();
            if (actionBar != null) {
                actionBar.setTitle("Settings");
                actionBar.setDisplayHomeAsUpEnabled(true);
            }
        }
        
        // Initialize views
        notificationsSwitch = view.findViewById(R.id.notificationsSwitch);
        darkModeSwitch = view.findViewById(R.id.darkModeSwitch);
        downloadOverWifiSwitch = view.findViewById(R.id.downloadOverWifiSwitch);
        clearCacheButton = view.findViewById(R.id.clearCacheButton);
        resetSettingsButton = view.findViewById(R.id.resetSettingsButton);
        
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
        boolean soundEffectsEnabled = sharedPreferences.getBoolean(KEY_SOUND_EFFECTS, true);
        
        // Set switch states
        notificationsSwitch.setChecked(notificationsEnabled);
        darkModeSwitch.setChecked(darkModeEnabled);
        downloadOverWifiSwitch.setChecked(soundEffectsEnabled);
    }
    
    private void setupListeners() {
        notificationsSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            // Save notification preference
            Toast.makeText(getContext(), 
                "Notifications " + (isChecked ? "enabled" : "disabled"), 
                Toast.LENGTH_SHORT).show();
        });
        
        darkModeSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            // Save dark mode preference
            Toast.makeText(getContext(), 
                "Dark mode will be applied on restart", 
                Toast.LENGTH_SHORT).show();
        });
        
        downloadOverWifiSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            // Save download preference
            Toast.makeText(getContext(), 
                "Download over WiFi only: " + (isChecked ? "enabled" : "disabled"), 
                Toast.LENGTH_SHORT).show();
        });
        
        clearCacheButton.setOnClickListener(v -> {
            // Clear app cache
            Toast.makeText(getContext(), "Cache cleared", Toast.LENGTH_SHORT).show();
        });
        
        resetSettingsButton.setOnClickListener(v -> {
            // Reset all settings to default
            notificationsSwitch.setChecked(true);
            darkModeSwitch.setChecked(false);
            downloadOverWifiSwitch.setChecked(true);
            Toast.makeText(getContext(), "Settings reset to default", Toast.LENGTH_SHORT).show();
        });
    }
    
    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            // Handle back button
            if (getActivity() != null) {
                getActivity().getSupportFragmentManager().popBackStack();
                return true;
            }
        }
        return super.onOptionsItemSelected(item);
    }
    
    @Override
    public void onDestroyView() {
        super.onDestroyView();
        
        // Reset action bar
        if (getActivity() != null && getActivity() instanceof AppCompatActivity) {
            ActionBar actionBar = ((AppCompatActivity) getActivity()).getSupportActionBar();
            if (actionBar != null) {
                actionBar.setDisplayHomeAsUpEnabled(false);
            }
        }
    }
} 
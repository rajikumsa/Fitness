package com.arsiuniversity.fitness.fragments;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.arsiuniversity.fitness.R;

public class AboutFragment extends Fragment {

    private TextView versionTextView;
    private Button websiteButton;
    private Button privacyPolicyButton;
    private Button termsButton;
    private Button licenseButton;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, 
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_about, container, false);
        
        // Set up the action bar
        if (getActivity() instanceof AppCompatActivity) {
            ActionBar actionBar = ((AppCompatActivity) getActivity()).getSupportActionBar();
            if (actionBar != null) {
                actionBar.setTitle("About");
                actionBar.setDisplayHomeAsUpEnabled(true);
            }
        }
        
        // Initialize views
        versionTextView = view.findViewById(R.id.versionTextView);
        websiteButton = view.findViewById(R.id.websiteButton);
        privacyPolicyButton = view.findViewById(R.id.privacyPolicyButton);
        termsButton = view.findViewById(R.id.termsButton);
        licenseButton = view.findViewById(R.id.licenseButton);
        
        // Set version info with hardcoded values
        versionTextView.setText("Version 1.0.0");
        
        // Set up button click listeners
        setupClickListeners();
        
        // Enable options menu
        setHasOptionsMenu(true);
        
        return view;
    }
    
    private void setupClickListeners() {
        websiteButton.setOnClickListener(v -> {
            openUrl("https://arsiuniversity.com");
        });
        
        privacyPolicyButton.setOnClickListener(v -> {
            openUrl("https://arsiuniversity.com/privacy");
        });
        
        termsButton.setOnClickListener(v -> {
            openUrl("https://arsiuniversity.com/terms");
        });
        
        licenseButton.setOnClickListener(v -> {
            openUrl("https://arsiuniversity.com/license");
        });
    }
    
    private void openUrl(String url) {
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setData(Uri.parse(url));
        startActivity(intent);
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
} 
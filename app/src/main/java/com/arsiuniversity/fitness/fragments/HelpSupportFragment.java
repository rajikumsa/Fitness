package com.arsiuniversity.fitness.fragments;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.arsiuniversity.fitness.R;

public class HelpSupportFragment extends Fragment {
    
    private LinearLayout faqLayout, contactUsLayout, tutorialsLayout, aboutLayout;
    
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_help_support, container, false);
        
        // Set up action bar
        if (getActivity() != null && getActivity() instanceof AppCompatActivity) {
            ActionBar actionBar = ((AppCompatActivity) getActivity()).getSupportActionBar();
            if (actionBar != null) {
                actionBar.setTitle(R.string.help_support);
                actionBar.setDisplayHomeAsUpEnabled(true);
            }
        }
        
        // Initialize views
        faqLayout = view.findViewById(R.id.faq_layout);
        contactUsLayout = view.findViewById(R.id.contact_us_layout);
        tutorialsLayout = view.findViewById(R.id.tutorials_layout);
        aboutLayout = view.findViewById(R.id.about_layout);
        
        // Set up click listeners
        setupClickListeners();
        
        // Enable options menu
        setHasOptionsMenu(true);
        
        return view;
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
    
    private void setupClickListeners() {
        faqLayout.setOnClickListener(v -> {
            // Open FAQ section - could be a new fragment
            Toast.makeText(getContext(), "Opening FAQs", Toast.LENGTH_SHORT).show();
            // TODO: Implement FAQ screen
        });
        
        contactUsLayout.setOnClickListener(v -> {
            // Open email client to contact support
            sendSupportEmail();
        });
        
        tutorialsLayout.setOnClickListener(v -> {
            // Open tutorials
            Toast.makeText(getContext(), "Opening Tutorials", Toast.LENGTH_SHORT).show();
            // TODO: Implement tutorials screen
        });
        
        aboutLayout.setOnClickListener(v -> {
            // Show about dialog
            Toast.makeText(getContext(), "FitLife App v1.0", Toast.LENGTH_SHORT).show();
            // TODO: Show about dialog with more information
        });
    }
    
    private void sendSupportEmail() {
        Intent intent = new Intent(Intent.ACTION_SENDTO);
        intent.setData(Uri.parse("mailto:support@fitlife.com"));
        intent.putExtra(Intent.EXTRA_SUBJECT, "FitLife App Support");
        
        if (intent.resolveActivity(requireActivity().getPackageManager()) != null) {
            startActivity(intent);
        } else {
            Toast.makeText(getContext(), "No email app found", Toast.LENGTH_SHORT).show();
        }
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
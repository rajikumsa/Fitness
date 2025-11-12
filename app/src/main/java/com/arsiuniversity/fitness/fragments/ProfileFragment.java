package com.arsiuniversity.fitness.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.arsiuniversity.fitness.R;
import com.arsiuniversity.fitness.model.User;
import com.arsiuniversity.fitness.utils.FirebaseHelper;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class ProfileFragment extends Fragment {

    private EditText nameEditText, emailEditText, ageEditText;
    private Button updateProfileButton;
    private FirebaseHelper firebaseHelper;

    // Interface for user profile loading - Since it's missing from FirebaseHelper
    private interface OnUserProfileLoadedListener {
        void onUserProfileLoaded(User user);
        void onError(String errorMessage);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_profile, container, false);
        
        // Set up action bar
        if (getActivity() != null && getActivity() instanceof AppCompatActivity) {
            ActionBar actionBar = ((AppCompatActivity) getActivity()).getSupportActionBar();
            if (actionBar != null) {
                actionBar.setTitle(R.string.profile);
                actionBar.setDisplayHomeAsUpEnabled(true);
            }
        }
        
        // Initialize Firebase Helper
        firebaseHelper = FirebaseHelper.getInstance();
        
        // Initialize views
        nameEditText = view.findViewById(R.id.nameEditText);
        emailEditText = view.findViewById(R.id.emailEditText);
        ageEditText = view.findViewById(R.id.ageEditText);
        updateProfileButton = view.findViewById(R.id.updateProfileButton);
        
        // Load user profile data
        loadUserProfile();
        
        // Set up button click listener
        updateProfileButton.setOnClickListener(v -> updateProfile());
        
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
    
    private void loadUserProfile() {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser != null) {
            String userId = currentUser.getUid();
            
            // Use the FirebaseHelper to get user data via existing method
            firebaseHelper.getUserData(userId, new FirebaseHelper.OnLoginListener() {
                @Override
                public void onSuccess(User user) {
                    if (user != null && getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            nameEditText.setText(user.getFullName());
                            emailEditText.setText(user.getEmail());
                            if (user.getAge() > 0) {
                                ageEditText.setText(String.valueOf(user.getAge()));
                            }
                        });
                    }
                }
                
                @Override
                public void onFailure(String errorMessage) {
                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            Toast.makeText(getContext(), "Error loading profile: " + errorMessage, Toast.LENGTH_SHORT).show();
                        });
                    }
                }
            });
        }
    }
    
    private void updateProfile() {
        String name = nameEditText.getText().toString().trim();
        String email = emailEditText.getText().toString().trim();
        String ageStr = ageEditText.getText().toString().trim();
        
        // Validate inputs
        if (name.isEmpty()) {
            nameEditText.setError("Name is required");
            return;
        }
        
        if (email.isEmpty()) {
            emailEditText.setError("Email is required");
            return;
        }
        
        // Parse age (optional)
        int age = 0;
        if (!ageStr.isEmpty()) {
            try {
                age = Integer.parseInt(ageStr);
                if (age <= 0 || age > 120) {
                    ageEditText.setError("Please enter a valid age");
                    return;
                }
            } catch (NumberFormatException e) {
                ageEditText.setError("Please enter a valid age");
                return;
            }
        }
        
        // Get current user
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser != null) {
            String userId = currentUser.getUid();
            
            // Update profile - the updateUserProfile method doesn't accept age parameter
            firebaseHelper.updateUserProfile(userId, name, email, new FirebaseHelper.OnUserActionListener() {
                @Override
                public void onSuccess() {
                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            Toast.makeText(getContext(), R.string.profile_updated, Toast.LENGTH_SHORT).show();
                            // Return to previous screen after successful update
                            getActivity().getSupportFragmentManager().popBackStack();
                        });
                    }
                }
                
                @Override
                public void onFailure(String errorMessage) {
                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            Toast.makeText(getContext(), "Error updating profile: " + errorMessage, Toast.LENGTH_SHORT).show();
                        });
                    }
                }
            });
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
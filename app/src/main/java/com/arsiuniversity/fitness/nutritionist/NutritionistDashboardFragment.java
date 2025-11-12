package com.arsiuniversity.fitness.nutritionist;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.fragment.app.Fragment;

import com.arsiuniversity.fitness.R;
import com.arsiuniversity.fitness.model.User;
import com.arsiuniversity.fitness.utils.FirebaseHelper;

public class NutritionistDashboardFragment extends Fragment {

    private TextView welcomeTextView;
    private TextView totalNutritionItemsTextView;
    private CardView nutritionManagementCard;
    private CardView profileCard;
    
    private FirebaseHelper firebaseHelper;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_nutritionist_dashboard, container, false);
        
        // Initialize Firebase helper
        firebaseHelper = FirebaseHelper.getInstance();
        
        // Initialize views
        welcomeTextView = view.findViewById(R.id.welcomeTextView);
        totalNutritionItemsTextView = view.findViewById(R.id.totalNutritionItemsTextView);
        nutritionManagementCard = view.findViewById(R.id.nutritionManagementCard);
        profileCard = view.findViewById(R.id.profileCard);
        
        // Set up click listeners
        setupClickListeners();
        
        // Load dashboard data
        loadDashboardData();
        
        return view;
    }
    
    private void setupClickListeners() {
        nutritionManagementCard.setOnClickListener(v -> {
            if (getActivity() != null) {
                getActivity().getSupportFragmentManager().beginTransaction()
                        .replace(R.id.nutritionistFragmentContainer, new NutritionistNutritionManagementFragment())
                        .addToBackStack(null)
                        .commit();
                
                // Update toolbar title
                if (getActivity() instanceof AppCompatActivity) {
                    AppCompatActivity activity = (AppCompatActivity) getActivity();
                    if (activity.getSupportActionBar() != null) {
                        activity.getSupportActionBar().setTitle(R.string.nutrition_management);
                    }
                }
            }
        });
        
        profileCard.setOnClickListener(v -> {
            if (getActivity() != null) {
                getActivity().getSupportFragmentManager().beginTransaction()
                        .replace(R.id.nutritionistFragmentContainer, new NutritionistProfileFragment())
                        .addToBackStack(null)
                        .commit();
                
                // Update toolbar title
                if (getActivity() instanceof AppCompatActivity) {
                    AppCompatActivity activity = (AppCompatActivity) getActivity();
                    if (activity.getSupportActionBar() != null) {
                        activity.getSupportActionBar().setTitle(R.string.profile);
                    }
                }
            }
        });
    }
    
    private void loadDashboardData() {
        // Get current user data - use getCurrentUser method and handle User object construction manually
        if (firebaseHelper.getCurrentUser() != null) {
            // Get the current user's ID
            String userId = firebaseHelper.getCurrentUser().getUid();
            
            // Fetch user data from Firestore
            firebaseHelper.getUserData(userId, new FirebaseHelper.OnLoginListener() {
                @Override
                public void onSuccess(User user) {
                    if (getActivity() != null && isAdded()) {
                        getActivity().runOnUiThread(() -> {
                            // Set welcome message
                            welcomeTextView.setText("Welcome, " + user.getFullName());
                        });
                    }
                }
                
                @Override
                public void onFailure(String errorMessage) {
                    // Handle error silently
                    if (getActivity() != null && isAdded()) {
                        getActivity().runOnUiThread(() -> {
                            welcomeTextView.setText("Welcome, Nutritionist");
                        });
                    }
                }
            });
        }
        
        // Load total nutrition items count
        firebaseHelper.getTotalNutritionItemsCount(count -> {
            if (getActivity() != null && isAdded()) {
                getActivity().runOnUiThread(() -> {
                    totalNutritionItemsTextView.setText(String.valueOf(count));
                });
            }
        });
    }
}
package com.arsiuniversity.fitness.trainer;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.arsiuniversity.fitness.R;
import com.arsiuniversity.fitness.model.FirebaseCategory;
import com.arsiuniversity.fitness.model.ThirtyDayWorkoutPlan;
import com.arsiuniversity.fitness.utils.FirebaseHelper;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class ThirtyDayWorkoutPlanFragment extends Fragment {

    private EditText planNameEditText;
    private EditText planDescriptionEditText;
    private Button savePlanDetailsButton;
    private Button saveWorkoutPlanButton;
    private CircularProgressIndicator progressIndicator;
    private TextView clientNameTextView;
    private FirebaseHelper firebaseHelper;
    
    private ThirtyDayWorkoutPlan workoutPlan;
    private List<FirebaseCategory> categories = new ArrayList<>();
    
    private static final String[] DIFFICULTY_LEVELS = {"Beginner", "Intermediate", "Advanced", "Expert"};
    
    // Array to store all day card views
    private MaterialCardView[] dayCards = new MaterialCardView[30];
    
    // Target user ID for this workout plan (if creating for a specific user)
    private String targetUserId;
    private String targetUserName;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_thirty_day_workout_plan, container, false);

        // Initialize Firebase Helper
        firebaseHelper = FirebaseHelper.getInstance();
        
        // Get target user ID from arguments if available
        if (getArguments() != null) {
            targetUserId = getArguments().getString("userId", null);
            targetUserName = getArguments().getString("userName", "Client");
        }
        
        // Initialize the workout plan
        initWorkoutPlan();
        
        // Initialize views
        initializeViews(view);
        
        // Setup click listeners
        setupClickListeners();
        
        // Load categories for spinners
        loadCategories();
        
        return view;
    }
    
    private void initWorkoutPlan() {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser != null) {
            // Create a new 30-day workout plan with default values
            workoutPlan = new ThirtyDayWorkoutPlan(
                    currentUser.getUid(),
                    "",
                    ""
            );
            
            // If we're creating this for a specific user, suggest a plan name
            if (targetUserId != null && targetUserName != null) {
                workoutPlan.setPlanName(targetUserName + "'s 30-Day Workout Plan");
                workoutPlan.setPlanDescription("Custom 30-day workout plan created for " + targetUserName);
            }
        } else {
            Toast.makeText(getContext(), "You must be logged in to create a workout plan", Toast.LENGTH_SHORT).show();
            if (getActivity() != null) {
                getActivity().onBackPressed();
            }
        }
    }
    
    private void initializeViews(View view) {
        planNameEditText = view.findViewById(R.id.planNameEditText);
        planDescriptionEditText = view.findViewById(R.id.planDescriptionEditText);
        savePlanDetailsButton = view.findViewById(R.id.savePlanDetailsButton);
        saveWorkoutPlanButton = view.findViewById(R.id.saveWorkoutPlanButton);
        progressIndicator = view.findViewById(R.id.progressIndicator);
        clientNameTextView = view.findViewById(R.id.clientNameTextView);
        
        // Set text fields from the workout plan
        if (workoutPlan != null) {
            planNameEditText.setText(workoutPlan.getPlanName());
            planDescriptionEditText.setText(workoutPlan.getPlanDescription());
        }
        
        // Show client name if creating for a specific user
        if (targetUserId != null && targetUserName != null) {
            clientNameTextView.setVisibility(View.VISIBLE);
            clientNameTextView.setText("Creating for: " + targetUserName);
        } else {
            clientNameTextView.setVisibility(View.GONE);
        }
        
        // Initialize all day cards (1-30)
        dayCards[0] = view.findViewById(R.id.day1Card);
        dayCards[1] = view.findViewById(R.id.day2Card);
        dayCards[2] = view.findViewById(R.id.day3Card);
        dayCards[3] = view.findViewById(R.id.day4Card);
        dayCards[4] = view.findViewById(R.id.day5Card);
        dayCards[5] = view.findViewById(R.id.day6Card);
        dayCards[6] = view.findViewById(R.id.day7Card);
        dayCards[7] = view.findViewById(R.id.day8Card);
        dayCards[8] = view.findViewById(R.id.day9Card);
        dayCards[9] = view.findViewById(R.id.day10Card);
        dayCards[10] = view.findViewById(R.id.day11Card);
        dayCards[11] = view.findViewById(R.id.day12Card);
        dayCards[12] = view.findViewById(R.id.day13Card);
        dayCards[13] = view.findViewById(R.id.day14Card);
        dayCards[14] = view.findViewById(R.id.day15Card);
        dayCards[15] = view.findViewById(R.id.day16Card);
        dayCards[16] = view.findViewById(R.id.day17Card);
        dayCards[17] = view.findViewById(R.id.day18Card);
        dayCards[18] = view.findViewById(R.id.day19Card);
        dayCards[19] = view.findViewById(R.id.day20Card);
        dayCards[20] = view.findViewById(R.id.day21Card);
        dayCards[21] = view.findViewById(R.id.day22Card);
        dayCards[22] = view.findViewById(R.id.day23Card);
        dayCards[23] = view.findViewById(R.id.day24Card);
        dayCards[24] = view.findViewById(R.id.day25Card);
        dayCards[25] = view.findViewById(R.id.day26Card);
        dayCards[26] = view.findViewById(R.id.day27Card);
        dayCards[27] = view.findViewById(R.id.day28Card);
        dayCards[28] = view.findViewById(R.id.day29Card);
        dayCards[29] = view.findViewById(R.id.day30Card);
    }
    
    private void setupClickListeners() {
        // Setup save plan details button
        savePlanDetailsButton.setOnClickListener(v -> {
            String name = planNameEditText.getText().toString().trim();
            String description = planDescriptionEditText.getText().toString().trim();
            
            if (TextUtils.isEmpty(name)) {
                planNameEditText.setError("Please enter a plan name");
                return;
            }
            
            // Update the workout plan with basic details
            workoutPlan.setPlanName(name);
            workoutPlan.setPlanDescription(description);
            
            Toast.makeText(getContext(), "Plan details saved", Toast.LENGTH_SHORT).show();
        });
        
        // Setup save complete workout plan button
        saveWorkoutPlanButton.setOnClickListener(v -> saveCompleteWorkoutPlan());
        
        // Setup click listeners for each day card (1-30)
        for (int i = 0; i < 30; i++) {
            final int dayNumber = i + 1; // Day numbers are 1-based
            dayCards[i].setOnClickListener(v -> showDayWorkoutDialog(dayNumber));
        }
    }
    
    private void loadCategories() {
        showLoading(true);
        
        firebaseHelper.getAllCategories(new FirebaseHelper.OnCategoriesLoadedListener() {
            @Override
            public void onCategoriesLoaded(List<FirebaseCategory> categoriesList) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        showLoading(false);
                        categories.clear();
                        categories.addAll(categoriesList);
                    });
                }
            }

            @Override
            public void onFailure(String errorMessage) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        showLoading(false);
                        Toast.makeText(getContext(), 
                                "Failed to load categories: " + errorMessage, 
                                Toast.LENGTH_SHORT).show();
                    });
                }
            }
        });
    }
    
    private void showDayWorkoutDialog(int dayNumber) {
        if (getContext() == null) return;
        
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_workout_day_details, null);
        builder.setView(dialogView);
        
        TextView dayTitleTextView = dialogView.findViewById(R.id.dayTitleTextView);
        Spinner categorySpinner = dialogView.findViewById(R.id.categorySpinner);
        EditText workoutDescriptionEditText = dialogView.findViewById(R.id.workoutDescriptionEditText);
        Spinner difficultySpinner = dialogView.findViewById(R.id.difficultySpinner);
        EditText restPeriodEditText = dialogView.findViewById(R.id.restPeriodEditText);
        EditText notesEditText = dialogView.findViewById(R.id.notesEditText);
        Button cancelButton = dialogView.findViewById(R.id.cancelButton);
        Button saveButton = dialogView.findViewById(R.id.saveButton);
        
        // Set day title
        dayTitleTextView.setText("Day " + dayNumber + " Workout");
        
        // Setup category spinner
        List<String> categoryNames = new ArrayList<>();
        for (FirebaseCategory category : categories) {
            categoryNames.add(category.getName());
        }
        ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(
                getContext(), android.R.layout.simple_spinner_item, categoryNames);
        categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        categorySpinner.setAdapter(categoryAdapter);
        
        // Setup difficulty spinner
        ArrayAdapter<String> difficultyAdapter = new ArrayAdapter<>(
                getContext(), android.R.layout.simple_spinner_item, DIFFICULTY_LEVELS);
        difficultyAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        difficultySpinner.setAdapter(difficultyAdapter);
        
        // Get current workout day data if exists
        ThirtyDayWorkoutPlan.WorkoutDay workoutDay = workoutPlan.getWorkoutDay(dayNumber);
        
        // Populate fields with existing data if available
        if (workoutDay.hasWorkout()) {
            // Set category spinner selection
            int categoryPosition = categoryNames.indexOf(workoutDay.getCategory());
            if (categoryPosition >= 0) {
                categorySpinner.setSelection(categoryPosition);
            }
            
            workoutDescriptionEditText.setText(workoutDay.getDescription());
            
            // Set difficulty spinner selection
            int difficultyPosition = Arrays.asList(DIFFICULTY_LEVELS).indexOf(workoutDay.getDifficulty());
            if (difficultyPosition >= 0) {
                difficultySpinner.setSelection(difficultyPosition);
            }
            
            restPeriodEditText.setText(workoutDay.getRestPeriod());
            notesEditText.setText(workoutDay.getNotes());
        }
        
        AlertDialog dialog = builder.create();
        
        // Setup cancel button
        cancelButton.setOnClickListener(v -> dialog.dismiss());
        
        // Setup save button
        saveButton.setOnClickListener(v -> {
            // Get selected category
            String category = "";
            if (categorySpinner.getSelectedItemPosition() >= 0) {
                category = categorySpinner.getSelectedItem().toString();
            }
            
            String description = workoutDescriptionEditText.getText().toString().trim();
            
            // Get selected difficulty
            String difficulty = DIFFICULTY_LEVELS[0]; // Default to Beginner
            if (difficultySpinner.getSelectedItemPosition() >= 0) {
                difficulty = difficultySpinner.getSelectedItem().toString();
            }
            
            String restPeriod = restPeriodEditText.getText().toString().trim();
            String notes = notesEditText.getText().toString().trim();
            
            // Validate required fields
            if (TextUtils.isEmpty(category)) {
                Toast.makeText(getContext(), "Please select a category", Toast.LENGTH_SHORT).show();
                return;
            }
            
            if (TextUtils.isEmpty(description)) {
                workoutDescriptionEditText.setError("Please enter workout description");
                return;
            }
            
            // Create/update workout day
            ThirtyDayWorkoutPlan.WorkoutDay newDay = new ThirtyDayWorkoutPlan.WorkoutDay(
                    category, description, difficulty, restPeriod, notes);
            
            // Update workout plan with the new day data
            workoutPlan.setWorkoutDay(dayNumber, newDay);
            
            // Change card background to indicate it has workout data
            updateDayCardAppearance(dayNumber);
            
            // Dismiss dialog
            dialog.dismiss();
            
            // Show success message
            Toast.makeText(getContext(), "Day " + dayNumber + " workout saved", Toast.LENGTH_SHORT).show();
        });
        
        dialog.show();
    }
    
    private void updateDayCardAppearance(int dayNumber) {
        if (dayNumber < 1 || dayNumber > 30) return;
        
        // Check if the day has workout data
        ThirtyDayWorkoutPlan.WorkoutDay day = workoutPlan.getWorkoutDay(dayNumber);
        
        if (day.hasWorkout()) {
            // Add a border to indicate it has data
            dayCards[dayNumber - 1].setStrokeWidth(4);
            dayCards[dayNumber - 1].setStrokeColor(getResources().getColor(android.R.color.holo_green_dark));
        } else {
            // Reset appearance
            dayCards[dayNumber - 1].setStrokeWidth(0);
        }
    }
    
    private void saveCompleteWorkoutPlan() {
        // Get plan name and description
        String planName = planNameEditText.getText().toString().trim();
        String planDescription = planDescriptionEditText.getText().toString().trim();
        
        // Check if inputs are valid
        if (planName.isEmpty() || planDescription.isEmpty()) {
            Toast.makeText(getContext(), "Please enter plan name and description", Toast.LENGTH_SHORT).show();
            return;
        }
        
        // Update the workout plan with name and description
        workoutPlan.setPlanName(planName);
        workoutPlan.setPlanDescription(planDescription);
        
        // If creating for a specific user, store the user ID in the plan
        if (targetUserId != null) {
            // Add the target user ID as metadata to the plan
            workoutPlan.setAssignedUserId(targetUserId);
            workoutPlan.setAssignedUserName(targetUserName);
            Log.d("ThirtyDayWorkoutPlanFragment", "Assigning plan to user: " + targetUserId + " (" + targetUserName + ")");
        }
        
        // Save the workout plan to Firebase
        showLoading(true);
        
        Log.d("ThirtyDayWorkoutPlanFragment", "Saving workout plan: " + planName + 
              ", Plan ID: " + (workoutPlan.getPlanId() != null ? workoutPlan.getPlanId() : "new plan") +
              ", Assigned to: " + (workoutPlan.getAssignedUserId() != null ? workoutPlan.getAssignedUserId() : "nobody"));
        
        firebaseHelper.saveThirtyDayWorkoutPlan(workoutPlan, new FirebaseHelper.OnWorkoutPlanSavedListener() {
            @Override
            public void onSuccess(String planId) {
                if (getActivity() != null) {
                    // Now that the plan is saved, make sure to assign it to the user if needed
                    if (targetUserId != null && !targetUserId.isEmpty()) {
                        // Use the assignWorkoutPlanToUser method to ensure proper assignment
                        firebaseHelper.assignWorkoutPlanToUser(planId, targetUserId, targetUserName, 
                            new FirebaseHelper.OnActionListener() {
                                @Override
                                public void onSuccess() {
                                    showFinalSuccess();
                                }

                                @Override
                                public void onFailure(String errorMessage) {
                                    Log.e("ThirtyDayWorkoutPlanFragment", "Failed to assign plan: " + errorMessage);
                                    // Still consider it a success since the plan was saved
                                    showFinalSuccess();
                                }
                            }
                        );
                    } else {
                        showFinalSuccess();
                    }
                }
            }

            @Override
            public void onFailure(String errorMessage) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        showLoading(false);
                        Toast.makeText(getContext(), 
                                "Failed to save workout plan: " + errorMessage, 
                                Toast.LENGTH_SHORT).show();
                    });
                }
            }
        });
    }
    
    /**
     * Show final success message and navigate back
     */
    private void showFinalSuccess() {
        if (getActivity() != null) {
            getActivity().runOnUiThread(() -> {
                showLoading(false);
                Toast.makeText(getContext(), "Workout plan saved successfully", Toast.LENGTH_SHORT).show();
                
                // Return to the previous screen
                getActivity().onBackPressed();
            });
        }
    }
    
    private void showLoading(boolean isLoading) {
        if (progressIndicator != null) {
            progressIndicator.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        }
    }
} 
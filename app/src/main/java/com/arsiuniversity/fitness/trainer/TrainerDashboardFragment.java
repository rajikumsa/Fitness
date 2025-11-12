package com.arsiuniversity.fitness.trainer;

import android.animation.ValueAnimator;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.arsiuniversity.fitness.R;
import com.arsiuniversity.fitness.utils.FirebaseHelper;
import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

public class TrainerDashboardFragment extends Fragment {

    private TextView totalClientsCount, activeClientsCount, workoutPlansCount;
    private CircularProgressIndicator progressIndicator;
    private FirebaseHelper firebaseHelper;
    private View[] statBars;
    private TextView welcomeMessageTextView, trainerSpecializationTextView, trainerExperienceTextView;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_trainer_dashboard, container, false);
        
        // Initialize Firebase helper
        firebaseHelper = FirebaseHelper.getInstance();
        
        // Initialize views
        initializeViews(view);
        
        // Load trainer profile data
        loadTrainerProfile();
        
        // Load statistics
        loadStatistics();
        
        return view;
    }

    private void initializeViews(View view) {
        totalClientsCount = view.findViewById(R.id.totalClientsCount);
        activeClientsCount = view.findViewById(R.id.activeClientsCount);
        workoutPlansCount = view.findViewById(R.id.workoutPlansCount);
        progressIndicator = view.findViewById(R.id.statsProgressIndicator);
        welcomeMessageTextView = view.findViewById(R.id.welcomeMessageTextView);
        trainerSpecializationTextView = view.findViewById(R.id.trainerSpecializationTextView);
        trainerExperienceTextView = view.findViewById(R.id.trainerExperienceTextView);
        
        // Find the stat bars for animation
        statBars = new View[3];
        // Find the bars by looking at the layout
        try {
            ViewGroup totalClientsCardContent = (ViewGroup) totalClientsCount.getParent();
            ViewGroup activeClientsCardContent = (ViewGroup) activeClientsCount.getParent();
            ViewGroup workoutPlansCardContent = (ViewGroup) workoutPlansCount.getParent();
            
            // Find the bar views (should be the second child in each card)
            statBars[0] = totalClientsCardContent.getChildAt(1);
            statBars[1] = activeClientsCardContent.getChildAt(1);
            statBars[2] = workoutPlansCardContent.getChildAt(1);
            
            // Initially set width to 0
            for (View bar : statBars) {
                if (bar != null) {
                    bar.getLayoutParams().width = 0;
                    bar.requestLayout();
                }
            }
        } catch (Exception e) {
            // If there's an issue, just log it and continue
            e.printStackTrace();
        }
    }
    
    private void loadTrainerProfile() {
        if (!firebaseHelper.isUserAuthenticated()) {
            return;
        }
        
        FirebaseUser currentUser = firebaseHelper.getCurrentUser();
        if (currentUser == null) return;
        
        String userId = currentUser.getUid();
        
        // Get user profile data
        FirebaseFirestore.getInstance()
            .collection("users")
            .document(userId)
            .get()
            .addOnSuccessListener(documentSnapshot -> {
                if (documentSnapshot.exists() && isAdded()) {
                    String fullName = documentSnapshot.getString("fullName");
                    
                    if (fullName != null) {
                        welcomeMessageTextView.setText("Welcome, " + fullName);
                    }
                    
                    // Now get trainer-specific data
                    FirebaseFirestore.getInstance()
                        .collection("trainers")
                        .document(userId)
                        .get()
                        .addOnSuccessListener(trainerDoc -> {
                            if (trainerDoc.exists() && isAdded()) {
                                String specialization = trainerDoc.getString("specialization");
                                Long experience = trainerDoc.getLong("yearsOfExperience");
                                
                                if (specialization != null) {
                                    trainerSpecializationTextView.setVisibility(View.VISIBLE);
                                    trainerSpecializationTextView.setText("Specialization: " + specialization);
                                }
                                
                                if (experience != null) {
                                    trainerExperienceTextView.setVisibility(View.VISIBLE);
                                    trainerExperienceTextView.setText("Experience: " + experience + " years");
                                }
                            }
                        });
                }
            });
    }
    
    private void loadStatistics() {
        // Show loading state
        if (progressIndicator != null) {
            progressIndicator.setVisibility(View.VISIBLE);
        }
        
        // Set default/placeholder values while loading
        totalClientsCount.setText("--");
        activeClientsCount.setText("--");
        workoutPlansCount.setText("--");
        
        // Check if Firebase is authenticated
        if (!firebaseHelper.isUserAuthenticated()) {
            // If not authenticated, show placeholder data
            showPlaceholderStats();
            if (progressIndicator != null) {
                progressIndicator.setVisibility(View.GONE);
            }
            return;
        }
        
        FirebaseUser currentUser = firebaseHelper.getCurrentUser();
        if (currentUser == null) {
            showPlaceholderStats();
            return;
        }
        
        String trainerId = currentUser.getUid();
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        
        // Create an array to track when all queries are complete
        final boolean[] queriesCompleted = new boolean[3];
        final int[] stats = new int[3]; // Total clients, active clients, workout plans
        
        // 1. Query total clients assigned to this trainer
        db.collection("users")
            .whereEqualTo("assignedTrainerId", trainerId)
            .get()
            .addOnSuccessListener(clientsSnapshot -> {
                if (isAdded()) {
                    int totalClients = clientsSnapshot.size();
                    stats[0] = totalClients;
                    queriesCompleted[0] = true;
                    
                    // Check if all queries are complete
                    if (areAllQueriesComplete(queriesCompleted)) {
                        updateStatsUI(stats);
                    }
                }
            })
            .addOnFailureListener(e -> {
                if (isAdded()) {
                    queriesCompleted[0] = true;
                    stats[0] = 0; // Set to 0 on failure
                    
                    // Still check if all other queries are complete
                    if (areAllQueriesComplete(queriesCompleted)) {
                        updateStatsUI(stats);
                    }
                }
            });
        
        // 2. Query active clients (users who have logged in within the last 7 days)
        // Get timestamp from 7 days ago
        long sevenDaysAgo = System.currentTimeMillis() - (7 * 24 * 60 * 60 * 1000);
        
        db.collection("users")
            .whereEqualTo("assignedTrainerId", trainerId)
            .whereGreaterThan("lastLoginTimestamp", sevenDaysAgo)
            .get()
            .addOnSuccessListener(activeClientsSnapshot -> {
                if (isAdded()) {
                    int activeClientsCount = activeClientsSnapshot.size();
                    stats[1] = activeClientsCount;
                    queriesCompleted[1] = true;
                    
                    // Check if all queries are complete
                    if (areAllQueriesComplete(queriesCompleted)) {
                        updateStatsUI(stats);
                    }
                }
            })
            .addOnFailureListener(e -> {
                if (isAdded()) {
                    queriesCompleted[1] = true;
                    stats[1] = 0; // Set to 0 on failure
                    
                    // Still check if all other queries are complete
                    if (areAllQueriesComplete(queriesCompleted)) {
                        updateStatsUI(stats);
                    }
                }
            });
        
        // 3. Query workout plans created by this trainer
        db.collection("workoutPlans")
            .whereEqualTo("createdBy", trainerId)
            .get()
            .addOnSuccessListener(plansSnapshot -> {
                if (isAdded()) {
                    int workoutPlansCount = plansSnapshot.size();
                    stats[2] = workoutPlansCount;
                    queriesCompleted[2] = true;
                    
                    // Check if all queries are complete
                    if (areAllQueriesComplete(queriesCompleted)) {
                        updateStatsUI(stats);
                    }
                }
            })
            .addOnFailureListener(e -> {
                if (isAdded()) {
                    queriesCompleted[2] = true;
                    stats[2] = 0; // Set to 0 on failure
                    
                    // Still check if all other queries are complete
                    if (areAllQueriesComplete(queriesCompleted)) {
                        updateStatsUI(stats);
                    }
                }
            });
    }

    /**
     * Checks if all queries have completed
     */
    private boolean areAllQueriesComplete(boolean[] queriesCompleted) {
        for (boolean completed : queriesCompleted) {
            if (!completed) {
                return false;
            }
        }
        return true;
    }

    /**
     * Updates the UI with stats after all queries are complete
     */
    private void updateStatsUI(int[] stats) {
        // Make sure we're still attached to the activity
        if (!isAdded()) return;
        
        // Animate the numbers
        animateTextCounter(totalClientsCount, 0, stats[0]);
        animateTextCounter(activeClientsCount, 0, stats[1]);
        animateTextCounter(workoutPlansCount, 0, stats[2]);
        
        // Animate the bars
        animateStatBars(stats);
        
        // Hide loading indicator
        if (progressIndicator != null) {
            progressIndicator.setVisibility(View.GONE);
        }
    }

    /**
     * Shows placeholder statistics when real data can't be loaded
     */
    private void showPlaceholderStats() {
        // Use animation even for placeholders for a better visual effect
        animateTextCounter(totalClientsCount, 0, 0);
        animateTextCounter(activeClientsCount, 0, 0);
        animateTextCounter(workoutPlansCount, 0, 0);
        
        // Set all bars to minimal widths
        for (View bar : statBars) {
            if (bar != null) {
                animateBarWidth(bar, 0, 30); // Small width for visual indication
            }
        }
    }
    
    /**
     * Animates a counter from start to end value
     */
    private void animateTextCounter(final TextView textView, int startValue, int endValue) {
        ValueAnimator animator = ValueAnimator.ofInt(startValue, endValue);
        animator.setDuration(1500); // Animation duration in milliseconds
        animator.setInterpolator(new AccelerateDecelerateInterpolator());
        
        animator.addUpdateListener(animation -> {
            int animatedValue = (int) animation.getAnimatedValue();
            textView.setText(String.valueOf(animatedValue));
        });
        
        animator.start();
    }
    
    /**
     * Animates the statistics bars
     */
    private void animateStatBars(int[] values) {
        // Find the maximum value for scaling
        int maxValue = 1; // Default to avoid division by zero
        for (int value : values) {
            maxValue = Math.max(maxValue, value);
        }
        
        // Calculate relative widths (as a percentage of the maximum)
        for (int i = 0; i < values.length && i < statBars.length; i++) {
            if (statBars[i] != null) {
                // Calculate target width (max is parent width)
                View parent = (View) statBars[i].getParent();
                int parentWidth = parent.getWidth() - parent.getPaddingLeft() - parent.getPaddingRight();
                
                // Ensure a minimum width for visibility
                float percentage = values[i] / (float) maxValue;
                int targetWidth = Math.max(
                    (int) (parentWidth * percentage),
                    (int) (parentWidth * 0.15f) // Minimum width (15% of parent)
                );
                
                // Animate the width change
                animateBarWidth(statBars[i], 0, targetWidth);
            }
        }
    }
    
    /**
     * Animates a view's width from start to end value
     */
    private void animateBarWidth(final View view, int startWidth, int endWidth) {
        ValueAnimator animator = ValueAnimator.ofInt(startWidth, endWidth);
        animator.setDuration(1000); // Animation duration
        animator.setStartDelay(500); // Delay start for better visual effect
        animator.setInterpolator(new AccelerateDecelerateInterpolator());
        
        animator.addUpdateListener(animation -> {
            int width = (int) animation.getAnimatedValue();
            ViewGroup.LayoutParams params = view.getLayoutParams();
            params.width = width;
            view.setLayoutParams(params);
        });
        
        animator.start();
    }
} 
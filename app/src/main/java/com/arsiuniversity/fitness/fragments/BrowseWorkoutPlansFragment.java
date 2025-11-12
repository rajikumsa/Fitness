package com.arsiuniversity.fitness.fragments;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.arsiuniversity.fitness.R;
import com.arsiuniversity.fitness.model.WorkoutPlan;
import com.arsiuniversity.fitness.model.WorkoutSession;
import com.arsiuniversity.fitness.utils.FirebaseHelper;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.google.firebase.auth.FirebaseUser;

import java.util.ArrayList;
import java.util.List;

public class BrowseWorkoutPlansFragment extends Fragment {

    private RecyclerView workoutPlansRecyclerView;
    private CircularProgressIndicator progressIndicator;
    private TextView emptyStateTextView;
    private FirebaseHelper firebaseHelper;
    private WorkoutPlanAdapter workoutPlanAdapter;
    private List<WorkoutPlan> workoutPlans = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_browse_workout_plans, container, false);
        
        // Initialize Firebase helper
        firebaseHelper = FirebaseHelper.getInstance();
        
        // Initialize views
        initializeViews(view);
        
        // Setup RecyclerView
        setupRecyclerView();
        
        // Load workout plans
        loadWorkoutPlans();
        
        return view;
    }

    private void initializeViews(View view) {
        workoutPlansRecyclerView = view.findViewById(R.id.workoutPlansRecyclerView);
        progressIndicator = view.findViewById(R.id.progressIndicator);
        emptyStateTextView = view.findViewById(R.id.emptyStateTextView);
    }
    
    private void setupRecyclerView() {
        workoutPlanAdapter = new WorkoutPlanAdapter(workoutPlans);
        workoutPlansRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        workoutPlansRecyclerView.setAdapter(workoutPlanAdapter);
    }
    
    private void loadWorkoutPlans() {
        showLoading(true);
        
        // Load public workout plans
        firebaseHelper.getPublicWorkoutPlans(new FirebaseHelper.OnWorkoutPlansLoadedListener() {
            @Override
            public void onWorkoutPlansLoaded(List<WorkoutPlan> plans) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        showLoading(false);
                        
                        workoutPlans.clear();
                        workoutPlans.addAll(plans);
                        workoutPlanAdapter.notifyDataSetChanged();
                        
                        if (workoutPlans.isEmpty()) {
                            showEmptyState("No workout plans available");
                        } else {
                            hideEmptyState();
                        }
                    });
                }
            }

            @Override
            public void onFailure(String errorMessage) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        showLoading(false);
                        showEmptyState("Failed to load workout plans: " + errorMessage);
                    });
                }
            }
        });
    }
    
    private void showWorkoutPlanDetailsDialog(WorkoutPlan plan) {
        if (getContext() == null) return;
        
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_workout_plan_user_details, null);
        builder.setView(dialogView);
        
        TextView nameTextView = dialogView.findViewById(R.id.nameTextView);
        TextView descriptionTextView = dialogView.findViewById(R.id.descriptionTextView);
        TextView categoryTextView = dialogView.findViewById(R.id.categoryTextView);
        TextView difficultyTextView = dialogView.findViewById(R.id.difficultyTextView);
        TextView durationTextView = dialogView.findViewById(R.id.durationTextView);
        TextView caloriesTextView = dialogView.findViewById(R.id.caloriesTextView);
        RecyclerView exercisesRecyclerView = dialogView.findViewById(R.id.exercisesRecyclerView);
        Button closeButton = dialogView.findViewById(R.id.closeButton);
        Button startWorkoutButton = dialogView.findViewById(R.id.startWorkoutButton);
        
        // Set workout plan details
        nameTextView.setText(plan.getName());
        descriptionTextView.setText(plan.getDescription());
        categoryTextView.setText("Category: " + plan.getCategory());
        difficultyTextView.setText("Difficulty: " + plan.getDifficulty());
        durationTextView.setText("Duration: " + plan.getEstimatedDurationMinutes() + " mins");
        caloriesTextView.setText("Calories: " + plan.getEstimatedCaloriesBurn() + " kcal");
        
        // TODO: Set up exercises RecyclerView
        
        AlertDialog dialog = builder.create();
        
        closeButton.setOnClickListener(v -> dialog.dismiss());
        
        startWorkoutButton.setOnClickListener(v -> {
            // Start workout from this plan
            startWorkoutFromPlan(plan);
            dialog.dismiss();
        });
        
        dialog.show();
    }
    
    private void startWorkoutFromPlan(WorkoutPlan plan) {
        FirebaseUser currentUser = firebaseHelper.getCurrentUser();
        if (currentUser == null) {
            Toast.makeText(getContext(), "You need to be logged in to start a workout", 
                    Toast.LENGTH_SHORT).show();
            return;
        }
        
        String userId = currentUser.getUid();
        
        // Show loading indicator
        showLoading(true);
        
        // Start workout session from plan
        firebaseHelper.startWorkoutSessionFromPlan(userId, plan.getPlanId(), 
                new FirebaseHelper.OnSessionActionListener() {
            @Override
            public void onSuccess(WorkoutSession session) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        showLoading(false);
                        Toast.makeText(getContext(), "Workout started successfully!", 
                                Toast.LENGTH_SHORT).show();
                        
                        // Navigate to workout in progress screen
                        navigateToWorkoutSession(session);
                    });
                }
            }

            @Override
            public void onFailure(String errorMessage) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        showLoading(false);
                        Toast.makeText(getContext(), "Failed to start workout: " + errorMessage, 
                                Toast.LENGTH_SHORT).show();
                    });
                }
            }
        });
    }
    
    private void navigateToWorkoutSession(WorkoutSession session) {
        // Create a bundle with the session ID
        Bundle args = new Bundle();
        args.putString("sessionId", session.getSessionId());
        
        // Create the workout session fragment
        WorkoutSessionFragment fragment = new WorkoutSessionFragment();
        fragment.setArguments(args);
        
        // Replace the current fragment with the workout session fragment
        getActivity().getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .addToBackStack(null)
                .commit();
    }
    
    private void showLoading(boolean isLoading) {
        if (progressIndicator != null) {
            progressIndicator.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        }
        
        if (workoutPlansRecyclerView != null) {
            workoutPlansRecyclerView.setVisibility(isLoading ? View.GONE : View.VISIBLE);
        }
    }
    
    private void showEmptyState(String message) {
        if (emptyStateTextView != null) {
            emptyStateTextView.setText(message);
            emptyStateTextView.setVisibility(View.VISIBLE);
        }
    }
    
    private void hideEmptyState() {
        if (emptyStateTextView != null) {
            emptyStateTextView.setVisibility(View.GONE);
        }
    }
    
    private class WorkoutPlanAdapter extends RecyclerView.Adapter<WorkoutPlanAdapter.WorkoutPlanViewHolder> {
        
        private List<WorkoutPlan> plans;
        
        public WorkoutPlanAdapter(List<WorkoutPlan> plans) {
            this.plans = plans;
        }
        
        @NonNull
        @Override
        public WorkoutPlanViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_workout_plan_user, parent, false);
            return new WorkoutPlanViewHolder(view);
        }
        
        @Override
        public void onBindViewHolder(@NonNull WorkoutPlanViewHolder holder, int position) {
            WorkoutPlan plan = plans.get(position);
            
            holder.nameTextView.setText(plan.getName());
            holder.descriptionTextView.setText(plan.getDescription());
            holder.categoryTextView.setText(plan.getCategory());
            holder.difficultyTextView.setText(plan.getDifficulty());
            holder.durationTextView.setText(plan.getEstimatedDurationMinutes() + " mins");
            
            // Set exercise count
            int exerciseCount = plan.getExerciseIds() != null ? plan.getExerciseIds().size() : 0;
            holder.exerciseCountTextView.setText(exerciseCount + " exercises");
            
            // Set card color based on difficulty
            int colorResId;
            switch (plan.getDifficulty()) {
                case "Advanced":
                    colorResId = R.color.energy_high;
                    break;
                case "Intermediate":
                    colorResId = R.color.energy_medium;
                    break;
                default:
                    colorResId = R.color.colorPrimary;
                    break;
            }
            
            if (getContext() != null) {
                holder.planCard.setCardBackgroundColor(getContext().getResources().getColor(colorResId));
            }
            
            // Set click listener
            holder.planCard.setOnClickListener(v -> {
                // Show workout plan details dialog
                showWorkoutPlanDetailsDialog(plan);
            });
            
            // Set start workout button click listener
            holder.startWorkoutButton.setOnClickListener(v -> {
                startWorkoutFromPlan(plan);
            });
        }
        
        @Override
        public int getItemCount() {
            return plans.size();
        }
        
        class WorkoutPlanViewHolder extends RecyclerView.ViewHolder {
            MaterialCardView planCard;
            TextView nameTextView;
            TextView descriptionTextView;
            TextView categoryTextView;
            TextView difficultyTextView;
            TextView durationTextView;
            TextView exerciseCountTextView;
            Button startWorkoutButton;
            
            public WorkoutPlanViewHolder(@NonNull View itemView) {
                super(itemView);
                planCard = itemView.findViewById(R.id.planCard);
                nameTextView = itemView.findViewById(R.id.nameTextView);
                descriptionTextView = itemView.findViewById(R.id.descriptionTextView);
                categoryTextView = itemView.findViewById(R.id.categoryTextView);
                difficultyTextView = itemView.findViewById(R.id.difficultyTextView);
                durationTextView = itemView.findViewById(R.id.durationTextView);
                exerciseCountTextView = itemView.findViewById(R.id.exerciseCountTextView);
                startWorkoutButton = itemView.findViewById(R.id.startWorkoutButton);
            }
        }
    }
} 
package com.arsiuniversity.fitness.trainer;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.arsiuniversity.fitness.R;
import com.arsiuniversity.fitness.model.FirebaseCategory;
import com.arsiuniversity.fitness.model.FirebaseExercise;
import com.arsiuniversity.fitness.model.ThirtyDayWorkoutPlan;
import com.arsiuniversity.fitness.utils.FirebaseHelper;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.google.firebase.auth.FirebaseUser;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class TrainerWorkoutPlanFragment extends Fragment {

    private RecyclerView thirtyDayPlansRecyclerView;
    private CircularProgressIndicator progressIndicator;
    private TextView emptyStateTextView;
    private FloatingActionButton addWorkoutPlanFab;
    private FirebaseHelper firebaseHelper;
    private ThirtyDayPlanAdapter thirtyDayPlanAdapter;
    private List<ThirtyDayWorkoutPlan> thirtyDayWorkoutPlans = new ArrayList<>();
    private List<FirebaseCategory> categories = new ArrayList<>();
    private List<FirebaseExercise> exercises = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_trainer_workout_plans, container, false);
        
        // Initialize Firebase helper
        firebaseHelper = FirebaseHelper.getInstance();
        
        // Initialize views
        initializeViews(view);
        
        // Setup RecyclerView
        setupRecyclerView();
        
        // Load data
        loadData();
        
        return view;
    }

    private void initializeViews(View view) {
        thirtyDayPlansRecyclerView = view.findViewById(R.id.thirtyDayPlansRecyclerView);
        progressIndicator = view.findViewById(R.id.progressIndicator);
        emptyStateTextView = view.findViewById(R.id.emptyStateTextView);
        addWorkoutPlanFab = view.findViewById(R.id.addWorkoutPlanFab);
        
        // Update title
        TextView titleTextView = view.findViewById(R.id.titleTextView);
        if (titleTextView != null) {
            titleTextView.setText("30-Day Workout Plans");
        }
        
        // Update subtitle
        TextView subtitleTextView = view.findViewById(R.id.subtitleTextView);
        if (subtitleTextView != null) {
            subtitleTextView.setText("Create comprehensive 30-day workout schedules");
        }
        
        // Set up FAB click listener
        addWorkoutPlanFab.setOnClickListener(v -> navigateToThirtyDayPlanCreation());
        
        // Apply entrance animation to FAB
        addWorkoutPlanFab.setScaleX(0);
        addWorkoutPlanFab.setScaleY(0);
        addWorkoutPlanFab.setAlpha(0f);
        addWorkoutPlanFab.animate()
            .scaleX(1)
            .scaleY(1)
            .alpha(1f)
            .setInterpolator(new AccelerateDecelerateInterpolator())
            .setDuration(500)
            .setStartDelay(300)
            .start();
    }
    
    private void setupRecyclerView() {
        // Setup 30-day workout plans recycler view
        thirtyDayPlanAdapter = new ThirtyDayPlanAdapter(thirtyDayWorkoutPlans);
        thirtyDayPlansRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        thirtyDayPlansRecyclerView.setAdapter(thirtyDayPlanAdapter);
    }
    
    private void loadData() {
        showLoading(true);
        
        // Load categories first
        firebaseHelper.getAllCategories(new FirebaseHelper.OnCategoriesLoadedListener() {
            @Override
            public void onCategoriesLoaded(List<FirebaseCategory> categoriesList) {
                categories.clear();
                categories.addAll(categoriesList);
                
                // Then load exercises
                firebaseHelper.getAllExercises(new FirebaseHelper.OnExercisesLoadedListener() {
                    @Override
                    public void onExercisesLoaded(List<FirebaseExercise> exercisesList) {
                        exercises.clear();
                        exercises.addAll(exercisesList);
                        
                        // Load 30-day workout plans
                        loadThirtyDayWorkoutPlans();
                    }

                    @Override
                    public void onFailure(String errorMessage) {
                        if (getActivity() != null) {
                            getActivity().runOnUiThread(() -> {
                                showLoading(false);
                                showEmptyState("Failed to load exercises: " + errorMessage);
                            });
                        }
                    }
                });
            }

            @Override
            public void onFailure(String errorMessage) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        showLoading(false);
                        showEmptyState("Failed to load categories: " + errorMessage);
                    });
                }
            }
        });
    }
    
    private void loadThirtyDayWorkoutPlans() {
        FirebaseUser currentUser = firebaseHelper.getCurrentUser();
        if (currentUser == null) {
            showEmptyState("You need to be logged in to view 30-day workout plans");
            return;
        }
        
        String trainerId = currentUser.getUid();
        
        firebaseHelper.getTrainerThirtyDayWorkoutPlans(trainerId, new FirebaseHelper.OnThirtyDayWorkoutPlansLoadedListener() {
            @Override
            public void onPlansLoaded(List<ThirtyDayWorkoutPlan> plans) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        showLoading(false);
                        
                        thirtyDayWorkoutPlans.clear();
                        thirtyDayWorkoutPlans.addAll(plans);
                        thirtyDayPlanAdapter.notifyDataSetChanged();
                        
                        if (thirtyDayWorkoutPlans.isEmpty()) {
                            showEmptyState("You haven't created any 30-day workout plans yet");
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
                        showEmptyState("Failed to load 30-day workout plans: " + errorMessage);
                    });
                }
            }
        });
    }
    
    private void navigateToThirtyDayPlanCreation() {
        if (getActivity() != null) {
            // Navigate to the ThirtyDayWorkoutPlanFragment
            getActivity().getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.trainerFragmentContainer, new ThirtyDayWorkoutPlanFragment())
                    .addToBackStack(null)
                    .commit();
            
            // Update action bar title
            if (getActivity() instanceof AppCompatActivity) {
                AppCompatActivity activity = (AppCompatActivity) getActivity();
                if (activity.getSupportActionBar() != null) {
                    activity.getSupportActionBar().setTitle("Create 30-Day Workout Plan");
                }
            }
        }
    }
    
    private void showLoading(boolean isLoading) {
        if (progressIndicator != null) {
            progressIndicator.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        }
        
        if (thirtyDayPlansRecyclerView != null) {
            thirtyDayPlansRecyclerView.setVisibility(isLoading ? View.GONE : View.VISIBLE);
        }
    }
    
    private void showEmptyState(String message) {
        if (emptyStateTextView != null) {
            emptyStateTextView.setText(message);
            emptyStateTextView.setVisibility(View.VISIBLE);
            thirtyDayPlansRecyclerView.setVisibility(View.GONE);
        }
    }
    
    private void hideEmptyState() {
        if (emptyStateTextView != null) {
            emptyStateTextView.setVisibility(View.GONE);
            thirtyDayPlansRecyclerView.setVisibility(View.VISIBLE);
        }
    }
    
    /**
     * Adapter for 30-day workout plans
     */
    private class ThirtyDayPlanAdapter extends RecyclerView.Adapter<ThirtyDayPlanAdapter.ThirtyDayPlanViewHolder> {
        
        private List<ThirtyDayWorkoutPlan> plans;
        
        public ThirtyDayPlanAdapter(List<ThirtyDayWorkoutPlan> plans) {
            this.plans = plans;
        }
        
        @NonNull
        @Override
        public ThirtyDayPlanViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_thirty_day_workout_plan, parent, false);
            return new ThirtyDayPlanViewHolder(view);
        }
        
        @Override
        public void onBindViewHolder(@NonNull ThirtyDayPlanViewHolder holder, int position) {
            ThirtyDayWorkoutPlan plan = plans.get(position);
            
            holder.nameTextView.setText(plan.getPlanName());
            holder.descriptionTextView.setText(plan.getPlanDescription());
            
            // Set completed days count
            int completedDays = plan.getCompletedDaysCount();
            holder.daysCompletedTextView.setText(completedDays + "/30 days defined");
            
            // Setup card click to view details
            holder.planCard.setOnClickListener(v -> navigateToEditThirtyDayPlan(plan));
            
            // Setup delete button
            holder.deletePlanButton.setOnClickListener(v -> 
                    showDeleteThirtyDayPlanConfirmation(plan));
        }
        
        @Override
        public int getItemCount() {
            return plans.size();
        }
        
        class ThirtyDayPlanViewHolder extends RecyclerView.ViewHolder {
            MaterialCardView planCard;
            TextView nameTextView;
            TextView descriptionTextView;
            TextView daysCompletedTextView;
            ImageButton deletePlanButton;
            
            public ThirtyDayPlanViewHolder(@NonNull View itemView) {
                super(itemView);
                planCard = (MaterialCardView) itemView;
                nameTextView = itemView.findViewById(R.id.planNameTextView);
                descriptionTextView = itemView.findViewById(R.id.planDescriptionTextView);
                daysCompletedTextView = itemView.findViewById(R.id.daysCompletedTextView);
                deletePlanButton = itemView.findViewById(R.id.deletePlanButton);
            }
        }
    }
    
    private void navigateToEditThirtyDayPlan(ThirtyDayWorkoutPlan plan) {
        if (getActivity() != null) {
            // Create fragment and pass the plan data
            ThirtyDayWorkoutPlanFragment fragment = new ThirtyDayWorkoutPlanFragment();
            Bundle args = new Bundle();
            args.putString("planId", plan.getPlanId());
            fragment.setArguments(args);
            
            // Navigate to the fragment
            getActivity().getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.trainerFragmentContainer, fragment)
                    .addToBackStack(null)
                    .commit();
            
            // Update action bar title
            if (getActivity() instanceof AppCompatActivity) {
                AppCompatActivity activity = (AppCompatActivity) getActivity();
                if (activity.getSupportActionBar() != null) {
                    activity.getSupportActionBar().setTitle("Edit 30-Day Workout Plan");
                }
            }
        }
    }
    
    private void showDeleteThirtyDayPlanConfirmation(ThirtyDayWorkoutPlan plan) {
        if (getContext() == null) return;
        
        new AlertDialog.Builder(getContext())
                .setTitle("Delete 30-Day Workout Plan")
                .setMessage("Are you sure you want to delete this 30-day workout plan? This action cannot be undone.")
                .setPositiveButton("Delete", (dialog, which) -> deleteThirtyDayPlan(plan))
                .setNegativeButton("Cancel", null)
                .show();
    }
    
    private void deleteThirtyDayPlan(ThirtyDayWorkoutPlan plan) {
        showLoading(true);
        
        firebaseHelper.deleteThirtyDayWorkoutPlan(plan.getPlanId(), new FirebaseHelper.OnActionListener() {
            @Override
            public void onSuccess() {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        showLoading(false);
                        
                        // Remove the plan from the list
                        int position = -1;
                        for (int i = 0; i < thirtyDayWorkoutPlans.size(); i++) {
                            if (thirtyDayWorkoutPlans.get(i).getPlanId().equals(plan.getPlanId())) {
                                position = i;
                                break;
                            }
                        }
                        
                        if (position != -1) {
                            thirtyDayWorkoutPlans.remove(position);
                            thirtyDayPlanAdapter.notifyItemRemoved(position);
                            
                            // Show empty state if no plans left
                            if (thirtyDayWorkoutPlans.isEmpty()) {
                                showEmptyState("You haven't created any 30-day workout plans yet");
                            }
                        }
                        
                        Toast.makeText(getContext(), "30-day workout plan deleted successfully", Toast.LENGTH_SHORT).show();
                    });
                }
            }
            
            @Override
            public void onFailure(String errorMessage) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        showLoading(false);
                        Toast.makeText(getContext(), "Failed to delete 30-day workout plan: " + errorMessage, Toast.LENGTH_SHORT).show();
                    });
                }
            }
        });
    }
} 
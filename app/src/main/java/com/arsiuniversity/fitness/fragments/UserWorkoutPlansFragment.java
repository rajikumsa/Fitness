package com.arsiuniversity.fitness.fragments;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.arsiuniversity.fitness.R;
import com.arsiuniversity.fitness.adapters.UserThirtyDayPlanAdapter;
import com.arsiuniversity.fitness.model.ThirtyDayWorkoutPlan;
import com.arsiuniversity.fitness.model.WorkoutSession;
import com.arsiuniversity.fitness.utils.FirebaseHelper;
import com.google.android.material.progressindicator.CircularProgressIndicator;

import java.util.ArrayList;
import java.util.List;

/**
 * Fragment for displaying user's assigned workout plans
 */
public class UserWorkoutPlansFragment extends Fragment {

    private RecyclerView plansRecyclerView;
    private TextView emptyStateTextView;
    private CircularProgressIndicator progressIndicator;
    
    private FirebaseHelper firebaseHelper;
    private UserThirtyDayPlanAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_user_workout_plans, container, false);
        
        // Initialize Firebase helper
        firebaseHelper = FirebaseHelper.getInstance();
        
        // Initialize views
        initViews(view);
        
        // Set up recycler view
        setupRecyclerView();
        
        // Load workout plans
        loadWorkoutPlans();
        
        return view;
    }
    
    private void initViews(View view) {
        plansRecyclerView = view.findViewById(R.id.plansRecyclerView);
        emptyStateTextView = view.findViewById(R.id.emptyStateTextView);
        progressIndicator = view.findViewById(R.id.progressIndicator);
    }
    
    private void setupRecyclerView() {
        adapter = new UserThirtyDayPlanAdapter(new ArrayList<>(), this::onPlanClicked);
        plansRecyclerView.setAdapter(adapter);
        plansRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
    }
    
    private void loadWorkoutPlans() {
        if (firebaseHelper.getCurrentUser() == null) {
            showEmptyState("Please log in to view your workout plans");
            return;
        }
        
        String userId = firebaseHelper.getCurrentUser().getUid();
        
        // Show loading indicator
        showLoading(true);
        
        try {
            // Get assigned workout plans
            firebaseHelper.getUserAssignedThirtyDayWorkoutPlans(userId, new FirebaseHelper.OnThirtyDayWorkoutPlansLoadedListener() {
                @Override
                public void onPlansLoaded(List<ThirtyDayWorkoutPlan> plans) {
                    if (getActivity() == null) return;
                    
                    getActivity().runOnUiThread(() -> {
                        try {
                            showLoading(false);
                            
                            if (plans == null || plans.isEmpty()) {
                                showEmptyState("No workout plans assigned to you yet");
                            } else {
                                // Filter out any invalid plans
                                List<ThirtyDayWorkoutPlan> validPlans = new ArrayList<>();
                                for (ThirtyDayWorkoutPlan plan : plans) {
                                    if (plan != null && plan.getPlanId() != null && !plan.getPlanId().isEmpty()) {
                                        validPlans.add(plan);
                                    } else {
                                        Log.w("UserWorkoutPlansFragment", "Found invalid plan in results, skipping");
                                    }
                                }
                                
                                if (validPlans.isEmpty()) {
                                    showEmptyState("No valid workout plans found");
                                } else {
                                    showPlans(validPlans);
                                }
                            }
                        } catch (Exception e) {
                            Log.e("UserWorkoutPlansFragment", "Error processing workout plans: " + e.getMessage());
                            showEmptyState("Error loading workout plans: " + e.getMessage());
                            Toast.makeText(getContext(), "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    });
                }

                @Override
                public void onFailure(String errorMessage) {
                    if (getActivity() == null) return;
                    
                    getActivity().runOnUiThread(() -> {
                        try {
                            showLoading(false);
                            showEmptyState("Failed to load workout plans: " + errorMessage);
                            Log.e("UserWorkoutPlansFragment", "Failed to load workout plans: " + errorMessage);
                            if (getContext() != null) {
                                Toast.makeText(getContext(), "Error: " + errorMessage, Toast.LENGTH_SHORT).show();
                            }
                        } catch (Exception e) {
                            Log.e("UserWorkoutPlansFragment", "Error in onFailure handler: " + e.getMessage());
                        }
                    });
                }
            });
        } catch (Exception e) {
            Log.e("UserWorkoutPlansFragment", "Exception during loadWorkoutPlans: " + e.getMessage());
            showLoading(false);
            showEmptyState("Error loading workout plans: " + e.getMessage());
            if (getContext() != null) {
                Toast.makeText(getContext(), "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        }
    }
    
    private void showLoading(boolean isLoading) {
        if (progressIndicator != null) {
            progressIndicator.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        }
        
        if (plansRecyclerView != null) {
            plansRecyclerView.setVisibility(isLoading ? View.GONE : View.VISIBLE);
        }
        
        if (emptyStateTextView != null) {
            emptyStateTextView.setVisibility(View.GONE);
        }
    }
    
    private void showEmptyState(String message) {
        if (emptyStateTextView != null) {
            emptyStateTextView.setText(message);
            emptyStateTextView.setVisibility(View.VISIBLE);
        }
        
        if (plansRecyclerView != null) {
            plansRecyclerView.setVisibility(View.GONE);
        }
    }
    
    private void showPlans(List<ThirtyDayWorkoutPlan> plans) {
        if (plansRecyclerView != null) {
            plansRecyclerView.setVisibility(View.VISIBLE);
        }
        
        if (emptyStateTextView != null) {
            emptyStateTextView.setVisibility(View.GONE);
        }
        
        // Update adapter with plans
        if (adapter != null) {
            adapter.updatePlans(plans);
        }
    }
    
    private void onPlanClicked(ThirtyDayWorkoutPlan plan) {
        if (plan == null) return;
        
        // Find the next incomplete day
        int nextDay = 1;
        for (int i = 1; i <= 30; i++) {
            ThirtyDayWorkoutPlan.WorkoutDay day = plan.getWorkoutDay(i);
            if (day.hasWorkout() && !day.isCompleted()) {
                nextDay = i;
                break;
            }
        }
        
        // Start workout session
        String userId = firebaseHelper.getCurrentUser().getUid();
        
        // Show loading
        Toast.makeText(getContext(), "Starting workout session...", Toast.LENGTH_SHORT).show();
        
        firebaseHelper.startThirtyDayWorkoutSession(userId, plan.getPlanId(), nextDay, new FirebaseHelper.OnSessionActionListener() {
            @Override
            public void onSuccess(WorkoutSession session) {
                if (getActivity() == null) return;
                
                getActivity().runOnUiThread(() -> {
                    // Navigate to workout session
                    Bundle args = new Bundle();
                    args.putString("sessionId", session.getSessionId());
                    
                    WorkoutSessionFragment fragment = new WorkoutSessionFragment();
                    fragment.setArguments(args);
                    
                    getActivity().getSupportFragmentManager()
                            .beginTransaction()
                            .replace(R.id.fragment_container, fragment)
                            .addToBackStack(null)
                            .commit();
                });
            }

            @Override
            public void onFailure(String errorMessage) {
                if (getActivity() == null) return;
                
                getActivity().runOnUiThread(() -> {
                    Toast.makeText(getContext(), "Failed to start workout: " + errorMessage, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }
} 
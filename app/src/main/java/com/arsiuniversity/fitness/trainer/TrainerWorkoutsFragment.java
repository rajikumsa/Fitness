package com.arsiuniversity.fitness.trainer;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.AnimationUtils;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.arsiuniversity.fitness.R;
import com.arsiuniversity.fitness.utils.FirebaseHelper;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.progressindicator.CircularProgressIndicator;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class TrainerWorkoutsFragment extends Fragment {

    private RecyclerView workoutsRecyclerView;
    private CircularProgressIndicator progressIndicator;
    private TextView emptyStateTextView;
    private FloatingActionButton addWorkoutFab;
    private WorkoutAdapter workoutAdapter;
    private FirebaseHelper firebaseHelper;
    
    // Workout category cards
    private MaterialCardView homeWorkoutCard, fullBodyCard, upperBodyCard, lowerBodyCard, coreCard;
    private MaterialButton viewHomeWorkoutsButton;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_trainer_workouts, container, false);
        
        // Initialize Firebase helper
        firebaseHelper = FirebaseHelper.getInstance();
        
        // Initialize views
        initializeViews(view);
        
        // Setup RecyclerView
        setupRecyclerView();
        
        // Setup click listeners
        setupClickListeners();
        
        // Apply animations
        applyAnimations();
        
        // Load workouts
        loadWorkouts();
        
        return view;
    }

    private void initializeViews(View view) {
        workoutsRecyclerView = view.findViewById(R.id.workoutsRecyclerView);
        progressIndicator = view.findViewById(R.id.workoutsProgressIndicator);
        emptyStateTextView = view.findViewById(R.id.emptyStateTextView);
        addWorkoutFab = view.findViewById(R.id.addWorkoutFab);
        
        // Initialize category cards
        homeWorkoutCard = view.findViewById(R.id.homeWorkoutCard);
        fullBodyCard = view.findViewById(R.id.fullBodyCard);
        upperBodyCard = view.findViewById(R.id.upperBodyCard);
        lowerBodyCard = view.findViewById(R.id.lowerBodyCard);
        coreCard = view.findViewById(R.id.coreCard);
        
        // Initialize buttons
        viewHomeWorkoutsButton = view.findViewById(R.id.viewHomeWorkoutsButton);
    }
    
    private void setupRecyclerView() {
        workoutsRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        workoutAdapter = new WorkoutAdapter(new ArrayList<>());
        workoutsRecyclerView.setAdapter(workoutAdapter);
    }
    
    private void setupClickListeners() {
        // FAB click listener
        addWorkoutFab.setOnClickListener(v -> {
            showAddWorkoutDialog();
        });
        
        // Category cards click listeners
        homeWorkoutCard.setOnClickListener(v -> {
            animateCardClick(homeWorkoutCard);
            openWorkoutCategory("Home Workouts");
        });
        
        fullBodyCard.setOnClickListener(v -> {
            animateCardClick(fullBodyCard);
            openWorkoutCategory("Full Body");
        });
        
        upperBodyCard.setOnClickListener(v -> {
            animateCardClick(upperBodyCard);
            openWorkoutCategory("Upper Body");
        });
        
        lowerBodyCard.setOnClickListener(v -> {
            animateCardClick(lowerBodyCard);
            openWorkoutCategory("Lower Body");
        });
        
        coreCard.setOnClickListener(v -> {
            animateCardClick(coreCard);
            openWorkoutCategory("Core");
        });
        
        // Home workouts button click listener
        viewHomeWorkoutsButton.setOnClickListener(v -> {
            openWorkoutCategory("Home Workouts");
        });
    }
    
    private void applyAnimations() {
        // Apply entrance animations to cards
        applyEntranceAnimation(homeWorkoutCard, 100);
        applyEntranceAnimation(fullBodyCard, 200);
        applyEntranceAnimation(upperBodyCard, 300);
        applyEntranceAnimation(lowerBodyCard, 400);
        applyEntranceAnimation(coreCard, 500);
        
        // Scale animation for FAB
        addWorkoutFab.setScaleX(0);
        addWorkoutFab.setScaleY(0);
        addWorkoutFab.setAlpha(0f);
        addWorkoutFab.animate()
            .scaleX(1)
            .scaleY(1)
            .alpha(1f)
            .setInterpolator(new AccelerateDecelerateInterpolator())
            .setDuration(500)
            .setStartDelay(600)
            .start();
    }
    
    private void applyEntranceAnimation(View view, long delay) {
        if (view == null) return;
        
        // Start from below and slide up with fade in
        view.setTranslationY(100f);
        view.setAlpha(0f);
        view.animate()
            .translationY(0f)
            .alpha(1f)
            .setInterpolator(new AccelerateDecelerateInterpolator())
            .setDuration(500)
            .setStartDelay(delay)
            .start();
    }
    
    private void animateCardClick(MaterialCardView card) {
        // Scale down and up quickly to give feedback
        card.animate()
            .scaleX(0.95f)
            .scaleY(0.95f)
            .setDuration(100)
            .withEndAction(() -> {
                card.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(100)
                    .start();
            })
            .start();
    }
    
    private void openWorkoutCategory(String category) {
        if (getActivity() != null) {
            // Create the WorkoutCategoryFragment with the selected category
            WorkoutCategoryFragment fragment = WorkoutCategoryFragment.newInstance(category);
            
            // Navigate to the fragment
            getActivity().getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.trainerFragmentContainer, fragment)
                .addToBackStack(null)
                .commit();
        }
    }
    
    private void showAddWorkoutDialog() {
        if (getContext() != null) {
            Toast.makeText(getContext(), "Create workout feature coming soon!", Toast.LENGTH_SHORT).show();
        }
        
        // TODO: Show a dialog to create a new workout
        // Example:
        // CreateWorkoutDialog dialog = new CreateWorkoutDialog();
        // dialog.show(getChildFragmentManager(), "CreateWorkoutDialog");
    }
    
    private void loadWorkouts() {
        // Show loading state
        progressIndicator.setVisibility(View.VISIBLE);
        workoutsRecyclerView.setVisibility(View.GONE);
        emptyStateTextView.setVisibility(View.GONE);
        
        // Check if Firebase is authenticated
        if (!firebaseHelper.isUserAuthenticated()) {
            showEmptyState("Authentication required to view workouts");
            progressIndicator.setVisibility(View.GONE);
            return;
        }
        
        // For this demo, we'll use mock data
        // In a real app, you would retrieve workouts from Firestore
        List<WorkoutModel> mockWorkouts = Arrays.asList(
            new WorkoutModel("1", "Morning HIIT", "20 minutes", "Intermediate", "HIIT", "#FF9800"),
            new WorkoutModel("2", "Full Body Strength", "45 minutes", "Advanced", "Strength", "#4CAF50"),
            new WorkoutModel("3", "Yoga Flow", "30 minutes", "All Levels", "Flexibility", "#03A9F4")
        );
        
        // Simulate network delay
        workoutsRecyclerView.postDelayed(() -> {
            // Update UI with the mock workouts
            progressIndicator.setVisibility(View.GONE);
            
            if (mockWorkouts.isEmpty()) {
                showEmptyState("No workouts found");
            } else {
                emptyStateTextView.setVisibility(View.GONE);
                workoutsRecyclerView.setVisibility(View.VISIBLE);
                workoutAdapter.updateWorkouts(mockWorkouts);
                
                // Animate the RecyclerView items
                runLayoutAnimation(workoutsRecyclerView);
            }
        }, 800); // Simulate network delay of 800ms
    }
    
    private void runLayoutAnimation(RecyclerView recyclerView) {
        if (getContext() == null) return;
        
        final android.view.animation.LayoutAnimationController controller = 
            AnimationUtils.loadLayoutAnimation(getContext(), android.R.anim.slide_in_left);
        
        recyclerView.setLayoutAnimation(controller);
        recyclerView.getAdapter().notifyDataSetChanged();
        recyclerView.scheduleLayoutAnimation();
    }
    
    private void showEmptyState(String message) {
        workoutsRecyclerView.setVisibility(View.GONE);
        emptyStateTextView.setVisibility(View.VISIBLE);
        emptyStateTextView.setText(message);
    }
    
    /**
     * Model class for workout data
     */
    private static class WorkoutModel {
        private String id;
        private String name;
        private String duration;
        private String level;
        private String type;
        private String color;
        
        public WorkoutModel(String id, String name, String duration, String level, String type, String color) {
            this.id = id;
            this.name = name;
            this.duration = duration;
            this.level = level;
            this.type = type;
            this.color = color;
        }
        
        public String getId() { return id; }
        public String getName() { return name; }
        public String getDuration() { return duration; }
        public String getLevel() { return level; }
        public String getType() { return type; }
        public String getColor() { return color; }
    }
    
    /**
     * Adapter for workouts RecyclerView
     */
    private class WorkoutAdapter extends RecyclerView.Adapter<WorkoutAdapter.WorkoutViewHolder> {
        
        private List<WorkoutModel> workouts;
        
        public WorkoutAdapter(List<WorkoutModel> workouts) {
            this.workouts = workouts;
        }
        
        public void updateWorkouts(List<WorkoutModel> newWorkouts) {
            this.workouts = newWorkouts;
            notifyDataSetChanged();
        }
        
        @NonNull
        @Override
        public WorkoutViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_workout, parent, false);
            return new WorkoutViewHolder(view);
        }
        
        @Override
        public void onBindViewHolder(@NonNull WorkoutViewHolder holder, int position) {
            WorkoutModel workout = workouts.get(position);
            
            holder.nameTextView.setText(workout.getName());
            holder.durationTextView.setText("Duration: " + workout.getDuration());
            holder.levelTextView.setText("Level: " + workout.getLevel());
            holder.typeTextView.setText("Type: " + workout.getType());
            
            try {
                // Try to set text color from the workout color
                int color = android.graphics.Color.parseColor(workout.getColor());
                holder.levelTextView.setTextColor(color);
            } catch (Exception e) {
                // Fallback to default colors if parsing fails
                if ("Beginner".equals(workout.getLevel())) {
                    holder.levelTextView.setTextColor(getResources().getColor(R.color.colorPrimary));
                } else if ("Intermediate".equals(workout.getLevel())) {
                    holder.levelTextView.setTextColor(getResources().getColor(R.color.energy_medium));
                } else if ("Advanced".equals(workout.getLevel())) {
                    holder.levelTextView.setTextColor(getResources().getColor(R.color.energy_high));
                } else {
                    holder.levelTextView.setTextColor(getResources().getColor(R.color.grey));
                }
            }
            
            // Set up click listener for the card
            holder.workoutCard.setOnClickListener(v -> {
                if (getContext() != null) {
                    // Animate the card click
                    animateCardClick(holder.workoutCard);
                    
                    // Show a toast for now
                    Toast.makeText(getContext(), "Workout details coming soon!", Toast.LENGTH_SHORT).show();
                    
                    // TODO: Navigate to workout detail view or show workout detail dialog
                }
            });
        }
        
        @Override
        public int getItemCount() {
            return workouts.size();
        }
        
        class WorkoutViewHolder extends RecyclerView.ViewHolder {
            MaterialCardView workoutCard;
            TextView nameTextView;
            TextView durationTextView;
            TextView levelTextView;
            TextView typeTextView;
            
            public WorkoutViewHolder(@NonNull View itemView) {
                super(itemView);
                workoutCard = (MaterialCardView) itemView;
                nameTextView = itemView.findViewById(R.id.workoutNameTextView);
                durationTextView = itemView.findViewById(R.id.workoutDurationTextView);
                levelTextView = itemView.findViewById(R.id.workoutLevelTextView);
                typeTextView = itemView.findViewById(R.id.workoutTypeTextView);
            }
        }
    }
} 
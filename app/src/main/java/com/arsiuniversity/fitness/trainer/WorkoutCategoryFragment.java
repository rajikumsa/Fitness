package com.arsiuniversity.fitness.trainer;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.AnimationUtils;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.arsiuniversity.fitness.R;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.progressindicator.CircularProgressIndicator;

import java.util.ArrayList;
import java.util.List;

public class WorkoutCategoryFragment extends Fragment {
    private static final String ARG_CATEGORY = "category";
    
    private String categoryName;
    private TextView categoryTitleTextView, categoryDescriptionTextView, exerciseCountTextView;
    private RecyclerView exercisesRecyclerView;
    private CircularProgressIndicator progressIndicator;
    private FloatingActionButton addExerciseFab;
    private MaterialToolbar toolbar;
    private ExerciseAdapter exerciseAdapter;
    private View headerCard;
    
    public static WorkoutCategoryFragment newInstance(String category) {
        WorkoutCategoryFragment fragment = new WorkoutCategoryFragment();
        Bundle args = new Bundle();
        args.putString(ARG_CATEGORY, category);
        fragment.setArguments(args);
        return fragment;
    }
    
    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            categoryName = getArguments().getString(ARG_CATEGORY);
        }
    }
    
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_workout_category, container, false);
        
        // Initialize views
        initializeViews(view);
        
        // Setup toolbar
        setupToolbar();
        
        // Setup RecyclerView
        setupRecyclerView();
        
        // Setup category header
        setupCategoryHeader();
        
        // Load exercises
        loadExercises();
        
        // Apply animations
        applyAnimations();
        
        return view;
    }
    
    private void initializeViews(View view) {
        toolbar = view.findViewById(R.id.toolbar);
        categoryTitleTextView = view.findViewById(R.id.categoryTitleTextView);
        categoryDescriptionTextView = view.findViewById(R.id.categoryDescriptionTextView);
        exerciseCountTextView = view.findViewById(R.id.exerciseCountTextView);
        exercisesRecyclerView = view.findViewById(R.id.exercisesRecyclerView);
        progressIndicator = view.findViewById(R.id.progressIndicator);
        addExerciseFab = view.findViewById(R.id.addExerciseFab);
        headerCard = view.findViewById(R.id.headerCard);
        
        addExerciseFab.setOnClickListener(v -> {
            if (getContext() != null) {
                Toast.makeText(getContext(), "Add exercise feature coming soon!", Toast.LENGTH_SHORT).show();
            }
        });
    }
    
    private void setupToolbar() {
        if (getActivity() != null) {
            ((AppCompatActivity) getActivity()).setSupportActionBar(toolbar);
            ((AppCompatActivity) getActivity()).getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            ((AppCompatActivity) getActivity()).getSupportActionBar().setTitle(categoryName);
            
            toolbar.setNavigationOnClickListener(v -> getActivity().onBackPressed());
        }
    }
    
    private void setupRecyclerView() {
        exercisesRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        exerciseAdapter = new ExerciseAdapter(new ArrayList<>());
        exercisesRecyclerView.setAdapter(exerciseAdapter);
    }
    
    private void setupCategoryHeader() {
        categoryTitleTextView.setText(categoryName);
        
        // Set description based on category
        String description = "Improve your " + categoryName.toLowerCase() + " strength and mobility with these effective exercises.";
        int exerciseCount = 0;
        int headerColor = R.color.colorPrimary;
        
        // Customize based on category
        switch (categoryName) {
            case "Full Body":
                description = "Complete workout targeting all major muscle groups for balanced strength and fitness.";
                exerciseCount = 28;
                headerColor = R.color.colorPrimary;
                break;
            case "Upper Body":
                description = "Focus on chest, shoulders, arms, and back to build upper body strength and definition.";
                exerciseCount = 18;
                headerColor = R.color.energy_medium;
                break;
            case "Lower Body":
                description = "Target your legs, glutes, and lower core for improved power and stability.";
                exerciseCount = 30;
                headerColor = R.color.colorAccent;
                break;
            case "Core":
                description = "Strengthen your abs, obliques, and lower back for better stability and posture.";
                exerciseCount = 20;
                headerColor = R.color.energy_high;
                break;
            case "Home Workouts":
                description = "No equipment needed! Effective exercises you can do anywhere with just your body weight.";
                exerciseCount = 25;
                headerColor = R.color.colorPrimaryDark;
                break;
        }
        
        // Set the values
        categoryDescriptionTextView.setText(description);
        exerciseCountTextView.setText(exerciseCount + " exercises");
        
        // Set header color
        if (getContext() != null && headerCard != null) {
            headerCard.setBackgroundColor(ContextCompat.getColor(getContext(), headerColor));
        }
    }
    
    private void loadExercises() {
        // Show loading state
        progressIndicator.setVisibility(View.VISIBLE);
        exercisesRecyclerView.setVisibility(View.GONE);
        
        // For this demo, we'll use mock data
        // In a real app, you would retrieve exercises for this category from Firestore
        List<ExerciseModel> mockExercises = generateMockExercises();
        
        // Simulate network delay
        exercisesRecyclerView.postDelayed(() -> {
            // Update UI with the mock exercises
            progressIndicator.setVisibility(View.GONE);
            
            if (mockExercises.isEmpty()) {
                // Handle empty state
                Toast.makeText(getContext(), "No exercises found for this category", Toast.LENGTH_SHORT).show();
            } else {
                exercisesRecyclerView.setVisibility(View.VISIBLE);
                exerciseAdapter.updateExercises(mockExercises);
                
                // Animate the RecyclerView items
                runLayoutAnimation(exercisesRecyclerView);
            }
        }, 800); // Simulate network delay of 800ms
    }
    
    private List<ExerciseModel> generateMockExercises() {
        List<ExerciseModel> exercises = new ArrayList<>();
        
        // Add mock exercises based on category
        switch (categoryName) {
            case "Full Body":
                exercises.add(new ExerciseModel("1", "Burpees", "30 seconds", "High", 4.5f, "Cardio"));
                exercises.add(new ExerciseModel("2", "Jumping Jacks", "45 seconds", "Medium", 4.8f, "Cardio"));
                exercises.add(new ExerciseModel("3", "Mountain Climbers", "40 seconds", "Medium", 4.2f, "Cardio"));
                exercises.add(new ExerciseModel("4", "Push-ups", "15 reps", "Medium", 4.7f, "Strength"));
                exercises.add(new ExerciseModel("5", "Squats", "20 reps", "Medium", 4.9f, "Strength"));
                exercises.add(new ExerciseModel("6", "Lunges", "10 reps each side", "Medium", 4.3f, "Strength"));
                exercises.add(new ExerciseModel("7", "Plank", "45 seconds", "Medium", 4.6f, "Core"));
                break;
                
            case "Upper Body":
                exercises.add(new ExerciseModel("8", "Push-ups", "15 reps", "Medium", 4.7f, "Strength"));
                exercises.add(new ExerciseModel("9", "Tricep Dips", "12 reps", "Medium", 4.4f, "Strength"));
                exercises.add(new ExerciseModel("10", "Shoulder Taps", "30 seconds", "Medium", 4.2f, "Strength"));
                exercises.add(new ExerciseModel("11", "Arm Circles", "20 reps each direction", "Low", 4.0f, "Mobility"));
                exercises.add(new ExerciseModel("12", "Diamond Push-ups", "10 reps", "High", 4.6f, "Strength"));
                break;
                
            case "Lower Body":
                exercises.add(new ExerciseModel("13", "Squats", "20 reps", "Medium", 4.9f, "Strength"));
                exercises.add(new ExerciseModel("14", "Lunges", "10 reps each side", "Medium", 4.3f, "Strength"));
                exercises.add(new ExerciseModel("15", "Calf Raises", "20 reps", "Low", 4.1f, "Strength"));
                exercises.add(new ExerciseModel("16", "Glute Bridges", "15 reps", "Medium", 4.5f, "Strength"));
                exercises.add(new ExerciseModel("17", "Side Lunges", "10 reps each side", "Medium", 4.4f, "Mobility"));
                break;
                
            case "Core":
                exercises.add(new ExerciseModel("18", "Plank", "45 seconds", "Medium", 4.6f, "Core"));
                exercises.add(new ExerciseModel("19", "Crunches", "20 reps", "Medium", 4.2f, "Core"));
                exercises.add(new ExerciseModel("20", "Russian Twists", "20 reps", "Medium", 4.3f, "Core"));
                exercises.add(new ExerciseModel("21", "Leg Raises", "15 reps", "High", 4.7f, "Core"));
                exercises.add(new ExerciseModel("22", "Bicycle Crunches", "30 seconds", "Medium", 4.5f, "Core"));
                break;
                
            case "Home Workouts":
                exercises.add(new ExerciseModel("1", "Burpees", "30 seconds", "High", 4.5f, "Cardio"));
                exercises.add(new ExerciseModel("8", "Push-ups", "15 reps", "Medium", 4.7f, "Strength"));
                exercises.add(new ExerciseModel("13", "Squats", "20 reps", "Medium", 4.9f, "Strength"));
                exercises.add(new ExerciseModel("18", "Plank", "45 seconds", "Medium", 4.6f, "Core"));
                exercises.add(new ExerciseModel("2", "Jumping Jacks", "45 seconds", "Medium", 4.8f, "Cardio"));
                break;
        }
        
        return exercises;
    }
    
    private void applyAnimations() {
        // Fab animation
        addExerciseFab.setScaleX(0);
        addExerciseFab.setScaleY(0);
        addExerciseFab.setAlpha(0f);
        addExerciseFab.animate()
            .scaleX(1)
            .scaleY(1)
            .alpha(1f)
            .setInterpolator(new AccelerateDecelerateInterpolator())
            .setDuration(300)
            .setStartDelay(600)
            .start();
    }
    
    private void runLayoutAnimation(RecyclerView recyclerView) {
        if (getContext() == null) return;
        
        final android.view.animation.LayoutAnimationController controller = 
            AnimationUtils.loadLayoutAnimation(getContext(), android.R.anim.slide_in_left);
        
        recyclerView.setLayoutAnimation(controller);
        recyclerView.getAdapter().notifyDataSetChanged();
        recyclerView.scheduleLayoutAnimation();
    }
    
    /**
     * Model class for exercise data
     */
    private static class ExerciseModel {
        private String id;
        private String name;
        private String duration;
        private String intensity;
        private float rating;
        private String type;
        
        public ExerciseModel(String id, String name, String duration, String intensity, float rating, String type) {
            this.id = id;
            this.name = name;
            this.duration = duration;
            this.intensity = intensity;
            this.rating = rating;
            this.type = type;
        }
        
        public String getId() { return id; }
        public String getName() { return name; }
        public String getDuration() { return duration; }
        public String getIntensity() { return intensity; }
        public float getRating() { return rating; }
        public String getType() { return type; }
    }
    
    /**
     * Adapter for exercises RecyclerView
     */
    private class ExerciseAdapter extends RecyclerView.Adapter<ExerciseAdapter.ExerciseViewHolder> {
        
        private List<ExerciseModel> exercises;
        
        public ExerciseAdapter(List<ExerciseModel> exercises) {
            this.exercises = exercises;
        }
        
        public void updateExercises(List<ExerciseModel> newExercises) {
            this.exercises = newExercises;
            notifyDataSetChanged();
        }
        
        @NonNull
        @Override
        public ExerciseViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_exercise, parent, false);
            return new ExerciseViewHolder(view);
        }
        
        @Override
        public void onBindViewHolder(@NonNull ExerciseViewHolder holder, int position) {
            ExerciseModel exercise = exercises.get(position);
            
            holder.nameTextView.setText(exercise.getName());
            holder.durationTextView.setText(exercise.getDuration());
            holder.intensityTextView.setText(exercise.getIntensity());
            holder.typeTextView.setText(exercise.getType());
            
            // Set color for intensity
            int intensityColor;
            switch (exercise.getIntensity()) {
                case "High":
                    intensityColor = R.color.energy_high;
                    break;
                case "Medium":
                    intensityColor = R.color.energy_medium;
                    break;
                default:
                    intensityColor = R.color.energy_low;
                    break;
            }
            
            if (getContext() != null) {
                holder.intensityTextView.setTextColor(ContextCompat.getColor(getContext(), intensityColor));
            }
            
            // Set up click listener for the card
            holder.exerciseCard.setOnClickListener(v -> {
                if (getContext() != null) {
                    // Animate the card click
                    animateCardClick(holder.exerciseCard);
                    
                    // Show toast for now
                    Toast.makeText(getContext(), "Exercise details coming soon!", Toast.LENGTH_SHORT).show();
                }
            });
            
            // Set play button click listener
            holder.playButton.setOnClickListener(v -> {
                if (getContext() != null) {
                    // Animate the button
                    v.animate()
                        .scaleX(0.8f)
                        .scaleY(0.8f)
                        .setDuration(100)
                        .withEndAction(() -> {
                            v.animate()
                                .scaleX(1f)
                                .scaleY(1f)
                                .setDuration(100)
                                .start();
                            
                            // Show toast
                            Toast.makeText(getContext(), "Starting " + exercise.getName() + "...", Toast.LENGTH_SHORT).show();
                        })
                        .start();
                }
            });
        }
        
        @Override
        public int getItemCount() {
            return exercises.size();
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
        
        class ExerciseViewHolder extends RecyclerView.ViewHolder {
            MaterialCardView exerciseCard;
            TextView nameTextView;
            TextView durationTextView;
            TextView intensityTextView;
            TextView typeTextView;
            ImageView playButton;
            
            public ExerciseViewHolder(@NonNull View itemView) {
                super(itemView);
                exerciseCard = itemView.findViewById(R.id.exerciseCard);
                nameTextView = itemView.findViewById(R.id.exerciseNameText);
                durationTextView = itemView.findViewById(R.id.exerciseDurationTextView);
                intensityTextView = itemView.findViewById(R.id.exerciseIntensityTextView);
                typeTextView = itemView.findViewById(R.id.exerciseTypeTextView);
                playButton = itemView.findViewById(R.id.playButton);
            }
        }
    }
} 
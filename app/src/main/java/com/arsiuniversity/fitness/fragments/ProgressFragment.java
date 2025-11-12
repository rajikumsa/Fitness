package com.arsiuniversity.fitness.fragments;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Gravity;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.arsiuniversity.fitness.MainActivity;
import com.arsiuniversity.fitness.R;
import com.arsiuniversity.fitness.adapters.ExerciseProgressAdapter;
import com.arsiuniversity.fitness.model.CompletedExercise;
import com.arsiuniversity.fitness.model.ExerciseProgress;
import com.arsiuniversity.fitness.model.FirebaseExercise;
import com.arsiuniversity.fitness.model.FirebaseNutrition;
import com.arsiuniversity.fitness.utils.FirebaseHelper;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.auth.FirebaseUser;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

public class ProgressFragment extends Fragment {
    private static final String TAG = "ProgressFragment";
    
    private RecyclerView recyclerView;
    private ProgressBar overallProgressBar;
    private TextView overallProgressText;
    private LinearLayout progressChartLayout;
    private TextView noProgressText;
    private FirebaseHelper firebaseHelper;
    private List<ExerciseProgress> exerciseProgressList = new ArrayList<>();
    private ExerciseProgressAdapter adapter;
    // Array of gradient drawables for the graph
    private int[] barGradients = new int[] {
        R.drawable.bar_chart_gradient,
        R.drawable.bar_chart_gradient_2,
        R.drawable.bar_chart_gradient_3
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_progress, container, false);
        
        // Initialize UI components
        recyclerView = view.findViewById(R.id.exerciseProgressRecyclerView);
        overallProgressBar = view.findViewById(R.id.overallProgressBar);
        overallProgressText = view.findViewById(R.id.overallProgressText);
        progressChartLayout = view.findViewById(R.id.progressChartLayout);
        noProgressText = view.findViewById(R.id.noProgressText);
        
        // Initialize Firebase Helper
        firebaseHelper = FirebaseHelper.getInstance();
        
        // Setup RecyclerView
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new ExerciseProgressAdapter(exerciseProgressList, this::showExerciseDetails);
        recyclerView.setAdapter(adapter);
        
        // Set initial progress to 0
        overallProgressBar.setProgress(0);
        
        // Load user's progress data
        loadUserProgress();
        
        return view;
    }
    
    private void loadUserProgress() {
        FirebaseUser currentUser = firebaseHelper.getCurrentUser();
        if (currentUser == null) {
            showNoProgressMessage();
            return;
        }
        
        String userId = currentUser.getUid();
        
        // Get all completed exercises for the user
        firebaseHelper.getUserCompletedExercises(userId, new FirebaseHelper.OnCompletedExercisesLoadedListener() {
            @Override
            public void onCompletedExercisesLoaded(List<CompletedExercise> exercises) {
                if (exercises.isEmpty()) {
                    showNoProgressMessage();
                    return;
                }
                
                // Get all exercises to calculate overall progress
                firebaseHelper.getAllExercises(new FirebaseHelper.OnExercisesLoadedListener() {
                    @Override
                    public void onExercisesLoaded(List<FirebaseExercise> allExercises) {
                        processProgressData(exercises, allExercises);
                    }
                    
                    @Override
                    public void onFailure(String errorMessage) {
                        Toast.makeText(getContext(), "Error loading exercises: " + errorMessage, Toast.LENGTH_SHORT).show();
                        showNoProgressMessage();
                    }
                });
            }
            
            @Override
            public void onFailure(String errorMessage) {
                Toast.makeText(getContext(), "Error loading progress: " + errorMessage, Toast.LENGTH_SHORT).show();
                showNoProgressMessage();
            }
        });
    }
    
    private void processProgressData(List<CompletedExercise> completedExercises, List<FirebaseExercise> allExercises) {
        // Group completed exercises by name
        Map<String, List<CompletedExercise>> exerciseMap = new HashMap<>();
        
        for (CompletedExercise exercise : completedExercises) {
            String exerciseName = exercise.getExerciseName();
            if (!exerciseMap.containsKey(exerciseName)) {
                exerciseMap.put(exerciseName, new ArrayList<>());
            }
            exerciseMap.get(exerciseName).add(exercise);
        }
        
        // Create progress entries
        List<ExerciseProgress> progressList = new ArrayList<>();
        
        for (Map.Entry<String, List<CompletedExercise>> entry : exerciseMap.entrySet()) {
            String exerciseName = entry.getKey();
            List<CompletedExercise> completions = entry.getValue();
            
            // Get details from the actual exercise if available
            FirebaseExercise exerciseDetails = null;
            for (FirebaseExercise exercise : allExercises) {
                if (exercise.getName().equals(exerciseName)) {
                    exerciseDetails = exercise;
                    break;
                }
            }
            
            // Calculate percentage (number of days completed / last 7 days)
            int completedInLastWeek = countCompletionsInLastWeek(completions);
            int progressPercentage = (completedInLastWeek * 100) / 7;
            
            // Create progress entry
            ExerciseProgress progress = new ExerciseProgress(
                    exerciseName,
                    completions.size(),
                    progressPercentage,
                    exerciseDetails != null ? exerciseDetails.getImageUrl() : "",
                    exerciseDetails != null ? exerciseDetails.getCategoryId() : "",
                    completions
            );
            
            progressList.add(progress);
        }
        
        // Sort progress by percentage (highest first)
        Collections.sort(progressList, new Comparator<ExerciseProgress>() {
            @Override
            public int compare(ExerciseProgress a, ExerciseProgress b) {
                return Integer.compare(b.getProgressPercentage(), a.getProgressPercentage());
            }
        });
        
        // Update UI with the processed data
        exerciseProgressList.clear();
        exerciseProgressList.addAll(progressList);
        updateProgressUI(progressList);
    }
    
    private int countCompletionsInLastWeek(List<CompletedExercise> completions) {
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.DAY_OF_YEAR, -7);
        Date oneWeekAgo = calendar.getTime();
        
        int count = 0;
        // Get unique days in the last week
        List<String> completedDays = new ArrayList<>();
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        
        for (CompletedExercise exercise : completions) {
            Date completedDate = exercise.getCompletedDate();
            if (completedDate != null && completedDate.after(oneWeekAgo)) {
                String dateString = dateFormat.format(completedDate);
                if (!completedDays.contains(dateString)) {
                    completedDays.add(dateString);
                    count++;
                }
            }
        }
        
        return Math.min(count, 7);
    }
    
    private void updateProgressUI(List<ExerciseProgress> progressList) {
        if (getActivity() == null) return;
        
        getActivity().runOnUiThread(() -> {
            if (progressList.isEmpty()) {
                showNoProgressMessage();
                return;
            }
            
            // Show progress list
            noProgressText.setVisibility(View.GONE);
            recyclerView.setVisibility(View.VISIBLE);
            progressChartLayout.setVisibility(View.VISIBLE);
            overallProgressBar.setVisibility(View.VISIBLE);
            overallProgressText.setVisibility(View.VISIBLE);
            
            // Calculate overall completion percentage
            int totalPercentage = 0;
            for (ExerciseProgress progress : progressList) {
                totalPercentage += progress.getProgressPercentage();
            }
            
            int overallProgress = progressList.isEmpty() ? 0 : totalPercentage / progressList.size();
            
            // Animate the progress bar
            ObjectAnimator progressAnimator = ObjectAnimator.ofInt(overallProgressBar, "progress", 0, overallProgress);
            progressAnimator.setDuration(1500);
            progressAnimator.start();
            
            // Animate the text counter
            animateTextCounter(overallProgressText, 0, overallProgress);
            
            // Update adapter
            adapter.notifyDataSetChanged();
            
            // Update graph with animation
            updateProgressGraph(progressList);
            
            // Fetch nutrition recommendations based on exercise categories
            fetchNutritionRecommendations();
        });
    }
    
    private void animateTextCounter(final TextView textView, int start, int end) {
        ValueAnimator animator = ValueAnimator.ofInt(start, end);
        animator.setDuration(1500);
        animator.addUpdateListener(animation -> {
            int animatedValue = (int) animation.getAnimatedValue();
            textView.setText(animatedValue + "%");
        });
        animator.start();
    }
    
    private void updateProgressGraph(List<ExerciseProgress> progressList) {
        if (getContext() == null) return;
        
        // Clear existing views
        progressChartLayout.removeAllViews();
        
        // Header view for the chart
        TextView headerText = new TextView(getContext());
        headerText.setText("Weekly Activity Graph");
        headerText.setTextSize(16);
        headerText.setTextColor(Color.DKGRAY);
        headerText.setTypeface(null, Typeface.BOLD);
        headerText.setPadding(0, 0, 0, 24);
        progressChartLayout.addView(headerText);
        
        // Limit to top 5 exercises for better display
        int count = Math.min(progressList.size(), 5);
        
        // Get animation for cards
        Animation cardAnimation = AnimationUtils.loadAnimation(getContext(), R.anim.card_fade_in);
        
        // Delayed animation for each card
        Handler handler = new Handler();
        
        for (int i = 0; i < count; i++) {
            ExerciseProgress progress = progressList.get(i);
            final int position = i;
            
            // Create the entire graph bar layout
            LinearLayout graphBarLayout = new LinearLayout(getContext());
            graphBarLayout.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams barLayoutParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            barLayoutParams.setMargins(0, 8, 0, 24);
            graphBarLayout.setLayoutParams(barLayoutParams);
            
            // Exercise name with larger text
            TextView nameText = new TextView(getContext());
            nameText.setText(progress.getExerciseName());
            nameText.setTextColor(Color.BLACK);
            nameText.setTextSize(15);
            nameText.setTypeface(null, Typeface.BOLD);
            nameText.setPadding(12, 0, 12, 8);
            graphBarLayout.addView(nameText);
            
            // Completed info
            TextView completedText = new TextView(getContext());
            completedText.setText("Completed " + progress.getTotalCompletions() + " times");
            completedText.setTextColor(Color.GRAY);
            completedText.setTextSize(13);
            completedText.setPadding(12, 0, 12, 16);
            graphBarLayout.addView(completedText);
            
            // Create a container for the bar
            FrameLayout barContainer = new FrameLayout(getContext());
            barContainer.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    getResources().getDimensionPixelSize(R.dimen.graph_bar_height)));
            
            // Background bar (full width)
            View backgroundBar = new View(getContext());
            FrameLayout.LayoutParams bgParams = new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT);
            bgParams.setMargins(12, 0, 12, 0);
            backgroundBar.setLayoutParams(bgParams);
            backgroundBar.setBackgroundColor(Color.parseColor("#F0F0F0"));
            // Set rounded corners
            backgroundBar.setClipToOutline(true);
            backgroundBar.setBackground(getResources().getDrawable(R.drawable.rounded_background));
            barContainer.addView(backgroundBar);
            
            // Progress bar
            View progressBar = new View(getContext());
            // Calculate width based on percentage
            int percentage = progress.getProgressPercentage();
            int maxWidth = getResources().getDisplayMetrics().widthPixels - 48; // Screen width minus margins
            int progressWidth = (percentage * maxWidth) / 100;
            
            FrameLayout.LayoutParams progressParams = new FrameLayout.LayoutParams(
                    progressWidth,
                    FrameLayout.LayoutParams.MATCH_PARENT);
            progressParams.setMargins(12, 0, 0, 0);
            progressBar.setLayoutParams(progressParams);
            
            // Select a gradient from our array based on position (cycling through them)
            int gradientIndex = position % barGradients.length;
            progressBar.setBackground(getResources().getDrawable(barGradients[gradientIndex]));
            
            barContainer.addView(progressBar);
            
            // Add percentage text on the right
            TextView percentText = new TextView(getContext());
            FrameLayout.LayoutParams percentParams = new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT);
            percentParams.gravity = Gravity.END | Gravity.CENTER_VERTICAL;
            percentParams.rightMargin = 24;
            percentText.setLayoutParams(percentParams);
            percentText.setText(percentage + "%");
            percentText.setTextColor(Color.DKGRAY);
            percentText.setTypeface(null, Typeface.BOLD);
            barContainer.addView(percentText);
            
            // Add the bar container to the graph layout
            graphBarLayout.addView(barContainer);
            
            // Add to the chart layout with delay based on position
            handler.postDelayed(() -> {
                progressChartLayout.addView(graphBarLayout);
                graphBarLayout.startAnimation(cardAnimation);
                
                // Animate the progress bar
                View progressView = ((FrameLayout)graphBarLayout.getChildAt(2)).getChildAt(1);
                Animation barAnimation = AnimationUtils.loadAnimation(getContext(), R.anim.progress_animation);
                progressView.startAnimation(barAnimation);
            }, position * 200); // 200ms delay between each item
        }
        
        // If no exercises, show a message
        if (count == 0) {
            TextView noDataText = new TextView(getContext());
            noDataText.setText("No exercise data to display yet");
            noDataText.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
            noDataText.setTextColor(Color.GRAY);
            noDataText.setPadding(0, 48, 0, 0);
            progressChartLayout.addView(noDataText);
        }
    }
    
    private void showExerciseDetails(ExerciseProgress exerciseProgress) {
        // Show a detailed view of the exercise progress
        if (getContext() == null) return;
        
        // For now, just show a toast with completion count
        String message = String.format(Locale.getDefault(), 
                "%s completed %d times (%d%% last week)", 
                exerciseProgress.getExerciseName(), 
                exerciseProgress.getTotalCompletions(),
                exerciseProgress.getProgressPercentage());
        
        Toast.makeText(getContext(), message, Toast.LENGTH_SHORT).show();
        
        // In a real implementation, you would show a dialog or navigate to a detail screen
    }
    
    private void showNoProgressMessage() {
        if (getActivity() == null) return;
        
        getActivity().runOnUiThread(() -> {
            noProgressText.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);
            overallProgressBar.setVisibility(View.GONE);
            overallProgressText.setVisibility(View.GONE);
            progressChartLayout.setVisibility(View.GONE);
        });
    }

    /**
     * Get nutrition recommendations based on completed exercise categories
     * This can be called when the user views their progress to suggest appropriate nutrition
     */
    private void fetchNutritionRecommendations() {
        if (exerciseProgressList.isEmpty()) {
            return;
        }
        
        // Find the most frequently completed exercise category
        Map<String, Integer> categoryCounts = new HashMap<>();
        
        for (ExerciseProgress progress : exerciseProgressList) {
            List<CompletedExercise> completions = progress.getCompletions();
            if (completions != null && !completions.isEmpty()) {
                String categoryName = completions.get(0).getCategoryName();
                if (categoryName != null && !categoryName.isEmpty()) {
                    Integer count = categoryCounts.get(categoryName);
                    if (count == null) {
                        count = 0;
                    }
                    categoryCounts.put(categoryName, count + 1);
                }
            }
        }
        
        // Find the most frequent category
        String mostFrequentCategory = null;
        int maxCount = 0;
        
        for (Map.Entry<String, Integer> entry : categoryCounts.entrySet()) {
            if (entry.getValue() > maxCount) {
                maxCount = entry.getValue();
                mostFrequentCategory = entry.getKey();
            }
        }
        
        // If we found a category, get nutrition recommendations
        if (mostFrequentCategory != null) {
            final String category = mostFrequentCategory;
            
            firebaseHelper.getNutritionByExerciseCategory(category, new FirebaseHelper.OnNutritionListLoadedListener() {
                @Override
                public void onNutritionListLoaded(List<FirebaseNutrition> nutritionList) {
                    if (getActivity() != null && !nutritionList.isEmpty()) {
                        getActivity().runOnUiThread(() -> {
                            // Show a recommendation with animation
                            Snackbar snackbar = Snackbar.make(requireView(),
                                "We have nutrition recommendations for your " + category + " exercises!",
                                Snackbar.LENGTH_LONG);
                            
                            snackbar.setAction("VIEW", v -> {
                                // Navigate to Nutrition tab with this category pre-selected
                                if (getActivity() instanceof MainActivity) {
                                    Bundle args = new Bundle();
                                    args.putString("exerciseCategory", category);
                                    ((MainActivity) getActivity()).navigateToNutritionTab(args);
                                }
                            });
                            
                            // Make snackbar more colorful
                            View snackbarView = snackbar.getView();
                            snackbarView.setBackgroundColor(getResources().getColor(R.color.colorPrimaryDark));
                            TextView textView = snackbarView.findViewById(com.google.android.material.R.id.snackbar_text);
                            textView.setTextColor(Color.WHITE);
                            
                            snackbar.show();
                        });
                    }
                }
                
                @Override
                public void onFailure(String errorMessage) {
                    Log.e(TAG, "Failed to load nutrition recommendations: " + errorMessage);
                }
            });
        }
    }
} 
package com.arsiuniversity.fitness.fragments;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.arsiuniversity.fitness.MainActivity;
import com.arsiuniversity.fitness.R;
import com.arsiuniversity.fitness.model.Category;
import com.arsiuniversity.fitness.model.CompletedExercise;
import com.arsiuniversity.fitness.model.Exercise;
import com.arsiuniversity.fitness.model.FirebaseCategory;
import com.arsiuniversity.fitness.model.FirebaseExercise;
import com.arsiuniversity.fitness.adapters.CategoryAdapter;
import com.arsiuniversity.fitness.adapters.ExerciseAdapter;
import com.arsiuniversity.fitness.utils.FirebaseHelper;
import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.auth.FirebaseUser;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ExercisesFragment extends Fragment implements 
        ExerciseAdapter.ExerciseCompletionListener,
        ExerciseAdapter.ExerciseTimerListener {
    private static final String TAG = "ExercisesFragment";

    private RecyclerView categoryRecyclerView;
    private RecyclerView exerciseRecyclerView;
    private CategoryAdapter categoryAdapter;
    private ExerciseAdapter exerciseAdapter;
    private List<Category> categoryList;
    private FirebaseHelper firebaseHelper;
    private CircularProgressIndicator progressIndicator;
    private String currentCategoryName;
    
    // Map to store Firebase category IDs with their corresponding UI category
    private Map<String, Category> categoryMap = new HashMap<>();
    // Map to store loaded exercises for each category
    private Map<String, List<Exercise>> exercisesByCategory = new HashMap<>();
    // List of completed exercises
    private List<CompletedExercise> completedExercises = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_exercises, container, false);

        categoryRecyclerView = view.findViewById(R.id.categoryRecyclerView);
        exerciseRecyclerView = view.findViewById(R.id.exerciseRecyclerView);
        progressIndicator = view.findViewById(R.id.progressIndicator);
        
        if (progressIndicator == null) {
            // If progress indicator isn't in the layout, add it programmatically
            progressIndicator = new CircularProgressIndicator(requireContext());
            ((ViewGroup) view).addView(progressIndicator);
            progressIndicator.setVisibility(View.VISIBLE);
            progressIndicator.setIndeterminate(true);
        }

        // Initialize Firebase Helper
        firebaseHelper = FirebaseHelper.getInstance();
        
        // Initialize data with default categories (will be populated with Firebase data)
        categoryList = initializeDefaultCategories();
        
        // Log initial categories
        logCategories("Initial categories", categoryList);
        
        // Set up exercise adapter with empty list (will be populated later)
        exerciseAdapter = new ExerciseAdapter(new ArrayList<>(), this);
        exerciseAdapter.setTimerListener(this);
        exerciseRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        exerciseRecyclerView.setAdapter(exerciseAdapter);

        // Set up category RecyclerView
        categoryAdapter = new CategoryAdapter(categoryList, position -> {
            // When a category is selected, update the exercises list
            Category selectedCategory = categoryList.get(position);
            currentCategoryName = selectedCategory.getName();
            exerciseAdapter.setCurrentCategoryName(currentCategoryName);
            
            Log.d(TAG, "Category selected: " + currentCategoryName);
            
            if (exercisesByCategory.containsKey(currentCategoryName) && !exercisesByCategory.get(currentCategoryName).isEmpty()) {
                // If we already loaded exercises for this category, use them
                List<Exercise> exercises = exercisesByCategory.get(currentCategoryName);
                Log.d(TAG, "Using cached exercises: " + exercises.size() + " exercise(s) for " + currentCategoryName);
                for (Exercise ex : exercises) {
                    Log.d(TAG, "- Exercise: " + ex.getName() + ", Animation path: " + ex.getAnimationAssetPath());
                }
                exerciseAdapter.setExercises(exercises);
            } else {
                // Otherwise load from Firebase
                Log.d(TAG, "Loading exercises for category: " + currentCategoryName);
                loadExercisesForCategory(selectedCategory);
            }
        });
        
        categoryRecyclerView.setLayoutManager(new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));
        categoryRecyclerView.setAdapter(categoryAdapter);

        // Load Firebase categories and match them with our UI categories
        loadFirebaseCategories();
        
        // Load completed exercises for the current user
        loadCompletedExercises();

        return view;
    }

    private void loadCompletedExercises() {
        if (!firebaseHelper.isUserAuthenticated()) {
            Log.d(TAG, "User not authenticated, skipping loading completed exercises");
            return;
        }
        
        String userId = firebaseHelper.getCurrentUser().getUid();
        firebaseHelper.getUserCompletedExercises(userId, new FirebaseHelper.OnCompletedExercisesLoadedListener() {
            @Override
            public void onCompletedExercisesLoaded(List<CompletedExercise> exercises) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        completedExercises.clear();
                        completedExercises.addAll(exercises);
                        
                        Log.d(TAG, "Loaded " + completedExercises.size() + " completed exercises");
                        for (CompletedExercise exercise : completedExercises) {
                            Log.d(TAG, "- Completed: " + exercise.getExerciseName() + 
                                  " on " + exercise.getCompletedDate());
                        }
                        
                        exerciseAdapter.setCompletedExercises(completedExercises);
                    });
                }
            }

            @Override
            public void onFailure(String errorMessage) {
                Log.e(TAG, "Failed to load completed exercises: " + errorMessage);
            }
        });
    }

    @Override
    public void onExerciseCompleted(Exercise exercise, boolean isCompleted) {
        if (firebaseHelper == null || getActivity() == null) {
            return;
        }
        
        String userId = firebaseHelper.getCurrentUser().getUid();
        
        if (isCompleted) {
            // Fetch all completed exercises for this user
            firebaseHelper.getUserCompletedExercises(userId, new FirebaseHelper.OnCompletedExercisesLoadedListener() {
                @Override
                public void onCompletedExercisesLoaded(List<CompletedExercise> exercises) {
                    // Check if this exercise is already completed today
                    boolean alreadyCompletedToday = false;
                    CompletedExercise existingExercise = null;
                    
                    // Get today's date range
                    Calendar calendar = Calendar.getInstance();
                    calendar.set(Calendar.HOUR_OF_DAY, 0);
                    calendar.set(Calendar.MINUTE, 0);
                    calendar.set(Calendar.SECOND, 0);
                    calendar.set(Calendar.MILLISECOND, 0);
                    Date startOfDay = calendar.getTime();
                    
                    calendar.set(Calendar.HOUR_OF_DAY, 23);
                    calendar.set(Calendar.MINUTE, 59);
                    calendar.set(Calendar.SECOND, 59);
                    calendar.set(Calendar.MILLISECOND, 999);
                    Date endOfDay = calendar.getTime();
                    
                    // Look for this exercise completed today
                    for (CompletedExercise completed : exercises) {
                        if (completed.getExerciseName().equals(exercise.getName())) {
                            Date completedDate = completed.getCompletedDate();
                            if (completedDate != null && 
                                completedDate.compareTo(startOfDay) >= 0 && 
                                completedDate.compareTo(endOfDay) <= 0) {
                                alreadyCompletedToday = true;
                                existingExercise = completed;
                                break;
                            }
                        }
                    }
                    
                    if (alreadyCompletedToday) {
                        // Exercise already completed today
                        if (getActivity() != null) {
                            // Create a final copy of the existingExercise to use in the lambda
                            final CompletedExercise finalExistingExercise = existingExercise;
                            getActivity().runOnUiThread(() -> {
                                // Make sure the checkbox stays checked
                                exerciseAdapter.markExerciseCompleted(exercise.getName(), finalExistingExercise);
                                
                                Toast.makeText(getContext(), 
                                    "You've already completed this exercise today!", 
                                    Toast.LENGTH_SHORT).show();
                            });
                        }
                    } else {
                        // Mark exercise as completed
                        CompletedExercise completedExercise = new CompletedExercise(
                            exercise.getName(),
                            currentCategoryName,
                            userId
                        );
                        
                        firebaseHelper.addCompletedExercise(completedExercise, 
                            new FirebaseHelper.OnCompletedExerciseListener() {
                                @Override
                                public void onSuccess(CompletedExercise exercise) {
                                    if (getActivity() != null) {
                                        getActivity().runOnUiThread(() -> {
                                            // Update the adapter with the new completed exercise
                                            exerciseAdapter.markExerciseCompleted(exercise.getExerciseName(), exercise);
                                            
                                            Snackbar.make(getView(),
                                                "Exercise marked as completed! Great job!",
                                                Snackbar.LENGTH_SHORT).show();
                                            
                                            // Add to local list
                                            completedExercises.add(exercise);
                                            
                                            // Navigate to progress tab to show updated progress
                                            if (getActivity() instanceof MainActivity) {
                                                // Show snackbar with option to view progress
                                                Snackbar.make(getView(),
                                                    "Exercise completed! Great job!",
                                                    Snackbar.LENGTH_LONG)
                                                    .setAction("VIEW PROGRESS", v -> {
                                                        ((MainActivity) getActivity()).navigateToProgressTab();
                                                    })
                                                    .show();
                                            }
                                        });
                                    }
                                }

                                @Override
                                public void onFailure(String errorMessage) {
                                    if (getActivity() != null) {
                                        getActivity().runOnUiThread(() -> {
                                            // Uncheck the checkbox
                                            exerciseAdapter.markExerciseUncompleted(exercise.getName());
                                            
                                            Toast.makeText(getContext(),
                                                "Failed to mark exercise as completed: " + errorMessage,
                                                Toast.LENGTH_SHORT).show();
                                        });
                                    }
                                }
                            });
                    }
                }

                @Override
                public void onFailure(String errorMessage) {
                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            // Uncheck the checkbox
                            exerciseAdapter.markExerciseUncompleted(exercise.getName());
                            
                            Toast.makeText(getContext(),
                                "Failed to check exercise completion: " + errorMessage,
                                Toast.LENGTH_SHORT).show();
                        });
                    }
                }
            });
        } else {
            // Find the completed exercise entry to remove
            final CompletedExercise completedExercise = findCompletedExerciseByName(exercise.getName());
            
            if (completedExercise != null && completedExercise.getId() != null) {
                final String exerciseId = completedExercise.getId();
                
                // Show confirmation dialog before removing completed exercise
                new android.app.AlertDialog.Builder(getContext())
                    .setTitle("Remove Progress")
                    .setMessage("Are you sure you want to remove this exercise from your progress?")
                    .setPositiveButton("Yes", (dialog, which) -> {
                        // Proceed with removing exercise
                        removeCompletedExercise(exerciseId, exercise, completedExercise);
                    })
                    .setNegativeButton("No", (dialog, which) -> {
                        // Keep checkbox checked
                        exerciseAdapter.markExerciseCompleted(exercise.getName(), completedExercise);
                        dialog.dismiss();
                    })
                    .show();
            } else {
                // No completed exercise found or ID is null
                Log.d(TAG, "No completed exercise found to remove for: " + exercise.getName());
            }
        }
    }

    // Helper method to remove a completed exercise
    private void removeCompletedExercise(String exerciseId, Exercise exercise, CompletedExercise completedExercise) {
        firebaseHelper.removeCompletedExercise(exerciseId, new FirebaseHelper.OnActionListener() {
            @Override
            public void onSuccess() {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        // Update the adapter
                        exerciseAdapter.markExerciseUncompleted(exercise.getName());
                        
                        // Remove from list
                        completedExercises.remove(completedExercise);
                        
                        Snackbar.make(getView(),
                            "Exercise marked as not completed",
                            Snackbar.LENGTH_SHORT).show();
                    });
                }
            }

            @Override
            public void onFailure(String errorMessage) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        // Check the checkbox again
                        exerciseAdapter.markExerciseCompleted(exercise.getName(), completedExercise);
                        
                        Toast.makeText(getContext(),
                            "Failed to remove completed exercise: " + errorMessage,
                            Toast.LENGTH_SHORT).show();
                    });
                }
            }
        });
    }

    private void loadFirebaseCategories() {
        progressIndicator.setVisibility(View.VISIBLE);
        
        firebaseHelper.getAllCategories(new FirebaseHelper.OnCategoriesLoadedListener() {
            @Override
            public void onCategoriesLoaded(List<FirebaseCategory> categories) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        Log.d(TAG, "Loaded " + categories.size() + " categories from Firebase:");
                        
                        // Clear existing categories and rebuild the list from Firebase
                        categoryList.clear();
                        
                        for (FirebaseCategory fbCategory : categories) {
                            Log.d(TAG, "- Category: " + fbCategory.getName() + " (ID: " + fbCategory.getCategoryId() + ")");
                            
                            // Create UI category from Firebase category
                            Category uiCategory = new Category(fbCategory.getName(), R.drawable.ic_exercise, new ArrayList<>());
                            categoryList.add(uiCategory);
                            
                            // Store the mapping between Firebase category ID and UI category
                            categoryMap.put(fbCategory.getCategoryId(), uiCategory);
                        }
                        
                        // Check if we got any categories from Firebase
                        if (categoryList.isEmpty()) {
                            // If no categories were found, add some defaults
                            categoryList.add(new Category("Strength", R.drawable.ic_exercise, new ArrayList<>()));
                            categoryList.add(new Category("Obesity", R.drawable.ic_nutrition, new ArrayList<>()));
                            categoryList.add(new Category("Heart", R.drawable.ic_profile, new ArrayList<>()));
                            categoryList.add(new Category("Yoga", R.drawable.ic_music, new ArrayList<>()));
                            categoryList.add(new Category("More", R.drawable.ic_more, new ArrayList<>()));
                        }
                        
                        // Notify adapter of category changes
                        categoryAdapter.notifyDataSetChanged();
                        
                        // Log the resulting category map
                        Log.d(TAG, "Category map has " + categoryMap.size() + " entries:");
                        for (Map.Entry<String, Category> entry : categoryMap.entrySet()) {
                            Log.d(TAG, "- ID " + entry.getKey() + " -> " + entry.getValue().getName());
                        }
                        
                        // Load exercises for the first category
                        if (!categoryList.isEmpty()) {
                            loadExercisesForCategory(categoryList.get(0));
                        } else {
                            progressIndicator.setVisibility(View.GONE);
                        }
                    });
                }
            }

            @Override
            public void onFailure(String errorMessage) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        progressIndicator.setVisibility(View.GONE);
                        Toast.makeText(getContext(), "Failed to load categories: " + errorMessage, 
                            Toast.LENGTH_SHORT).show();
                        Log.e(TAG, "Failed to load categories: " + errorMessage);    
                        
                        // Use default categories if Firebase loading fails
                        categoryList.clear();
                        categoryList.add(new Category("Strength", R.drawable.ic_exercise, new ArrayList<>()));
                        categoryList.add(new Category("Obesity", R.drawable.ic_nutrition, new ArrayList<>()));
                        categoryList.add(new Category("Heart", R.drawable.ic_profile, new ArrayList<>()));
                        categoryList.add(new Category("Yoga", R.drawable.ic_music, new ArrayList<>()));
                        categoryList.add(new Category("More", R.drawable.ic_more, new ArrayList<>()));
                        
                        categoryAdapter.notifyDataSetChanged();
                        
                        // Use default exercises if Firebase loading fails
                        if (!categoryList.isEmpty()) {
                            exerciseAdapter.setExercises(categoryList.get(0).getExercises());
                        }
                    });
                }
            }
        });
    }
    
    private void loadExercisesForCategory(Category uiCategory) {
        progressIndicator.setVisibility(View.VISIBLE);
        
        // Find Firebase category ID for this UI category using both forward and reverse lookups
        String categoryId = null;
        
        // Method 1: Forward lookup - Find the entry in categoryMap where the value matches uiCategory
        for (Map.Entry<String, Category> entry : categoryMap.entrySet()) {
            if (entry.getValue() == uiCategory || 
                entry.getValue().getName().equalsIgnoreCase(uiCategory.getName())) {
                categoryId = entry.getKey();
                Log.d(TAG, "Found category ID via forward lookup: " + categoryId);
                break;
            }
        }
        
        // If not found, try method 2: Find all categories from Firebase and look for a name match
        if (categoryId == null) {
            Log.d(TAG, "Forward lookup failed, trying to load all categories...");
            
            // This is a fallback option - we'll load all exercises instead and filter them
            loadAllExercisesAndFilter(uiCategory);
            return;
        }
        
        Log.d(TAG, "Finding exercises for UI category: " + uiCategory.getName() + 
              ", Firebase category ID: " + (categoryId != null ? categoryId : "not found"));
        
        if (categoryId == null) {
            // If no matching Firebase category, use default exercises
            Log.d(TAG, "No matching Firebase category found for " + uiCategory.getName() + 
                  ", using default exercises: " + uiCategory.getExercises().size() + " exercises");
            exerciseAdapter.setExercises(uiCategory.getExercises());
            progressIndicator.setVisibility(View.GONE);
            return;
        }
        
        // Store final value for use in lambda
        final String finalCategoryId = categoryId;
        
        firebaseHelper.getExercisesByCategory(categoryId, new FirebaseHelper.OnExercisesLoadedListener() {
            @Override
            public void onExercisesLoaded(List<FirebaseExercise> firebaseExercises) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        progressIndicator.setVisibility(View.GONE);
                        
                        Log.d(TAG, "Loaded " + firebaseExercises.size() + " exercises for category " + 
                              uiCategory.getName() + " (ID: " + finalCategoryId + ")");
                        for (FirebaseExercise fbExercise : firebaseExercises) {
                            Log.d(TAG, "- Exercise: " + fbExercise.getName() + 
                                  ", Video: " + fbExercise.getVideoUrl());
                        }
                        
                        // Convert Firebase exercises to UI exercises
                        List<Exercise> exercises = new ArrayList<>();
                        for (FirebaseExercise fbExercise : firebaseExercises) {
                            Exercise uiExercise = new Exercise(
                                fbExercise.getName(),
                                fbExercise.getDescription(),
                                R.drawable.ic_exercise, // Default icon
                                fbExercise.getVideoUrl() // Use video URL as animation path
                            );
                            exercises.add(uiExercise);
                            Log.d(TAG, "Created UI exercise from Firebase: " + uiExercise.getName() + 
                                  ", Animation path: " + uiExercise.getAnimationAssetPath());
                        }
                        
                        // If we got exercises from Firebase, use them
                        if (!exercises.isEmpty()) {
                            exercisesByCategory.put(uiCategory.getName(), exercises);
                            exerciseAdapter.setExercises(exercises);
                            Log.d(TAG, "Set " + exercises.size() + " exercises for category " + uiCategory.getName());
                        } else {
                            // Fall back to default exercises if none were found in Firebase
                            Log.d(TAG, "No exercises found in Firebase for category " + uiCategory.getName() + 
                                  ", using default exercises");
                            exerciseAdapter.setExercises(uiCategory.getExercises());
                        }
                    });
                }
            }

            @Override
            public void onFailure(String errorMessage) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        progressIndicator.setVisibility(View.GONE);
                        Toast.makeText(getContext(), 
                            "Failed to load exercises: " + errorMessage, 
                            Toast.LENGTH_SHORT).show();
                        Log.e(TAG, "Failed to load exercises for category " + uiCategory.getName() + 
                              ": " + errorMessage);
                            
                        // Use default exercises if Firebase loading fails
                        exerciseAdapter.setExercises(uiCategory.getExercises());
                    });
                }
            }
        });
    }
    
    private void loadAllExercisesAndFilter(Category uiCategory) {
        Log.d(TAG, "Loading all exercises and filtering for category: " + uiCategory.getName());
        
        firebaseHelper.getAllExercises(new FirebaseHelper.OnExercisesLoadedListener() {
            @Override
            public void onExercisesLoaded(List<FirebaseExercise> exercisesList) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        progressIndicator.setVisibility(View.GONE);
                        
                        // Filter exercises that match this category by name
                        List<FirebaseExercise> matchingExercises = new ArrayList<>();
                        
                        for (FirebaseExercise exercise : exercisesList) {
                            // Check if category name contains or matches our UI category
                            String categoryName = exercise.getCategoryName();
                            if (categoryName != null && 
                                (categoryName.equalsIgnoreCase(uiCategory.getName()) ||
                                 categoryName.toLowerCase().contains(uiCategory.getName().toLowerCase()) ||
                                 uiCategory.getName().toLowerCase().contains(categoryName.toLowerCase()))) {
                                matchingExercises.add(exercise);
                                Log.d(TAG, "Found matching exercise: " + exercise.getName() + 
                                      " in category '" + exercise.getCategoryName() + "'");
                            }
                        }
                        
                        Log.d(TAG, "Filtered " + matchingExercises.size() + " exercises for category " + uiCategory.getName());
                        
                        // Convert Firebase exercises to UI exercises
                        List<Exercise> exercises = new ArrayList<>();
                        for (FirebaseExercise fbExercise : matchingExercises) {
                            Exercise uiExercise = new Exercise(
                                fbExercise.getName(),
                                fbExercise.getDescription(),
                                R.drawable.ic_exercise, // Default icon
                                fbExercise.getVideoUrl() // Use video URL as animation path
                            );
                            exercises.add(uiExercise);
                        }
                        
                        // If we got exercises, use them
                        if (!exercises.isEmpty()) {
                            exercisesByCategory.put(uiCategory.getName(), exercises);
                            exerciseAdapter.setExercises(exercises);
                            Log.d(TAG, "Set " + exercises.size() + " filtered exercises for category " + uiCategory.getName());
                        } else {
                            // Fall back to default exercises if none were found
                            Log.d(TAG, "No matching exercises found for category " + uiCategory.getName() + 
                                  ", using default exercises");
                            exerciseAdapter.setExercises(uiCategory.getExercises());
                        }
                    });
                }
            }

            @Override
            public void onFailure(String errorMessage) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        progressIndicator.setVisibility(View.GONE);
                        Log.e(TAG, "Failed to load all exercises: " + errorMessage);
                        exerciseAdapter.setExercises(uiCategory.getExercises());
                    });
                }
            }
        });
    }
    
    // Helper method to log category information
    private void logCategories(String prefix, List<Category> categories) {
        Log.d(TAG, prefix + " (" + categories.size() + " categories):");
        for (Category category : categories) {
            Log.d(TAG, "- Category: " + category.getName() + ", " + 
                  category.getExercises().size() + " default exercises");
        }
    }

    // Initialize default categories and exercises as a fallback
    private List<Category> initializeDefaultCategories() {
        // Just return an empty list - will be populated from Firebase
        return new ArrayList<>();
    }

    /**
     * Helper method to find a CompletedExercise by its name
     */
    private CompletedExercise findCompletedExerciseByName(String exerciseName) {
        for (CompletedExercise ce : completedExercises) {
            if (ce.getExerciseName().equals(exerciseName)) {
                return ce;
            }
        }
        return null;
    }

    /**
     * Mark an exercise as completed
     */
    private void markExerciseAsCompleted(FirebaseExercise exercise) {
        if (exercise == null || getContext() == null) return;
        
        FirebaseHelper firebaseHelper = FirebaseHelper.getInstance();
        FirebaseUser currentUser = firebaseHelper.getCurrentUser();
        
        if (currentUser == null) {
            Toast.makeText(getContext(), "You must be logged in to track progress", Toast.LENGTH_SHORT).show();
            return;
        }
        
        // Check if this exercise has already been completed today
        firebaseHelper.checkExerciseCompletedToday(currentUser.getUid(), exercise.getName(), 
                new FirebaseHelper.OnExerciseCompletedCheckListener() {
                    @Override
                    public void onCheckComplete(boolean completed, CompletedExercise existingExercise) {
                        if (completed) {
                            Toast.makeText(getContext(), "You've already completed this exercise today!", Toast.LENGTH_SHORT).show();
                        } else {
                            // Create a new completed exercise record using the simple constructor
                            CompletedExercise completedExercise = new CompletedExercise(
                                    exercise.getName(),
                                    exercise.getCategoryName(),
                                    currentUser.getUid()
                            );
                            
                            // Save to Firebase
                            firebaseHelper.addCompletedExercise(completedExercise, 
                                    new FirebaseHelper.OnCompletedExerciseListener() {
                                        @Override
                                        public void onSuccess(CompletedExercise exercise) {
                                            Toast.makeText(getContext(), "Exercise marked as completed!", Toast.LENGTH_SHORT).show();
                                            
                                            // Navigate to progress tab to show updated progress
                                            if (getActivity() instanceof MainActivity) {
                                                ((MainActivity) getActivity()).navigateToProgressTab();
                                            }
                                        }
                                        
                                        @Override
                                        public void onFailure(String errorMessage) {
                                            Toast.makeText(getContext(), "Error: " + errorMessage, Toast.LENGTH_SHORT).show();
                                        }
                                    });
                        }
                    }
                    
                    @Override
                    public void onCheckFailed(String errorMessage) {
                        Toast.makeText(getContext(), "Error checking completion: " + errorMessage, Toast.LENGTH_SHORT).show();
                    }
                });
    }

    /**
     * Implement ExerciseTimerListener interface
     */
    @Override
    public void onStartTimer(Exercise exercise, String categoryName) {
        if (exercise == null) {
            Toast.makeText(getContext(), "Cannot start timer: exercise data is incomplete", Toast.LENGTH_SHORT).show();
            return;
        }
        
        // Create and show the timer fragment
        TimerFragment timerFragment = TimerFragment.newInstance(exercise.getName(), categoryName);
        
        // Replace current fragment with timer fragment
        if (getActivity() != null) {
            getActivity().getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragment_container, timerFragment)
                    .addToBackStack(null)
                    .commit();
        }
    }
}

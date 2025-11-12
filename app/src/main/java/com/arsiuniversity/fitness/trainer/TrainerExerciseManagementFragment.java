package com.arsiuniversity.fitness.trainer;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.arsiuniversity.fitness.R;
import com.arsiuniversity.fitness.admin.ExerciseAdapter;
import com.arsiuniversity.fitness.model.FirebaseCategory;
import com.arsiuniversity.fitness.model.FirebaseExercise;
import com.arsiuniversity.fitness.utils.CloudinaryHelper;
import com.arsiuniversity.fitness.utils.FirebaseHelper;
import com.arsiuniversity.fitness.utils.PermissionManager;
import com.bumptech.glide.Glide;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

public class TrainerExerciseManagementFragment extends Fragment implements ExerciseAdapter.ExerciseActionListener {

    private static final String MANAGE_EXERCISES_PERMISSION = "manage_exercises";

    private RecyclerView exercisesRecyclerView;
    private FloatingActionButton addExerciseFab;
    private EditText searchInput;
    private CircularProgressIndicator progressIndicator;
    private Spinner categoryFilterSpinner;

    private FirebaseHelper firebaseHelper;
    private PermissionManager permissionManager;
    private ExerciseAdapter exerciseAdapter;
    private List<FirebaseExercise> exercises = new ArrayList<>();
    private List<FirebaseExercise> filteredExercises = new ArrayList<>();
    private List<FirebaseCategory> categories = new ArrayList<>();
    private Map<String, FirebaseCategory> categoryMap = new HashMap<>();
    private String selectedCategoryId = null;

    private ActivityResultLauncher<String> imagePickerLauncher;
    private ActivityResultLauncher<String> videoPickerLauncher;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_exercise_management, container, false);
        
        // Initialize Firebase helper and Permission Manager
        firebaseHelper = FirebaseHelper.getInstance();
        permissionManager = new PermissionManager(requireContext());
        
        // Initialize views
        exercisesRecyclerView = view.findViewById(R.id.exercisesRecyclerView);
        addExerciseFab = view.findViewById(R.id.addExerciseFab);
        searchInput = view.findViewById(R.id.searchInput);
        progressIndicator = view.findViewById(R.id.progressIndicator);
        categoryFilterSpinner = view.findViewById(R.id.categoryFilterSpinner);
        
        // Hide the manage categories button if present
        Button manageCategoriesButton = view.findViewById(R.id.manageCategoriesButton);
        if (manageCategoriesButton != null) {
            manageCategoriesButton.setVisibility(View.GONE);
        }
        
        // Set up RecyclerView
        exerciseAdapter = new ExerciseAdapter(filteredExercises, this);
        exercisesRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        exercisesRecyclerView.setAdapter(exerciseAdapter);
        
        // Set up FAB - check permission before showing dialog
        addExerciseFab.setOnClickListener(v -> checkPermissionAndExecute(MANAGE_EXERCISES_PERMISSION, "Add Exercise", 
            () -> showExerciseDialog(null)));
        
        // Set up search
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                filterExercises(s.toString());
            }
        });
        
        // Set up category filter spinner
        categoryFilterSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position == 0) {
                    // "All Categories" selected
                    selectedCategoryId = null;
                } else {
                    selectedCategoryId = categories.get(position - 1).getCategoryId();
                }
                filterExercises(searchInput.getText().toString());
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                selectedCategoryId = null;
                filterExercises(searchInput.getText().toString());
            }
        });
        
        // Load data
        loadCategories();
        
        return view;
    }
    
    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // Initialize ActivityResultLauncher for image picking
        imagePickerLauncher = registerForActivityResult(
            new ActivityResultContracts.GetContent(),
            uri -> {
                if (uri != null) {
                    Bundle result = new Bundle();
                    result.putString("uri", uri.toString());
                    requireActivity().getSupportFragmentManager().setFragmentResult("image_picker_result", result);
                }
            }
        );
        
        // Initialize ActivityResultLauncher for video picking
        videoPickerLauncher = registerForActivityResult(
            new ActivityResultContracts.GetContent(),
            uri -> {
                if (uri != null) {
                    Bundle result = new Bundle();
                    result.putString("uri", uri.toString());
                    requireActivity().getSupportFragmentManager().setFragmentResult("video_picker_result", result);
                }
            }
        );
    }
    
    private void loadCategories() {
        progressIndicator.setVisibility(View.VISIBLE);
        
        firebaseHelper.getAllCategories(new FirebaseHelper.OnCategoriesLoadedListener() {
            @Override
            public void onCategoriesLoaded(List<FirebaseCategory> categoriesList) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        categories.clear();
                        categories.addAll(categoriesList);
                        
                        // Build category map for quick lookup
                        categoryMap.clear();
                        for (FirebaseCategory category : categories) {
                            categoryMap.put(category.getCategoryId(), category);
                        }
                        
                        // Set up category spinner
                        setupCategorySpinner();
                        
                        // Load exercises after categories
                        loadExercises();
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
                    });
                }
            }
        });
    }
    
    private void setupCategorySpinner() {
        if (getContext() == null) {
            return;
        }
        
        List<String> categoryNames = new ArrayList<>();
        categoryNames.add("All Categories"); // First item is for showing all exercises
        
        for (FirebaseCategory category : categories) {
            categoryNames.add(category.getName());
        }
        
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                getContext(), android.R.layout.simple_spinner_item, categoryNames);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        categoryFilterSpinner.setAdapter(adapter);
        
        // Default to showing all exercises
        categoryFilterSpinner.setSelection(0);
    }
    
    private void loadExercises() {
        firebaseHelper.getAllExercises(new FirebaseHelper.OnExercisesLoadedListener() {
            @Override
            public void onExercisesLoaded(List<FirebaseExercise> exercisesList) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        progressIndicator.setVisibility(View.GONE);
                        exercises.clear();
                        exercises.addAll(exercisesList);
                        
                        // Apply current filter
                        filterExercises(searchInput.getText().toString());
                    });
                }
            }

            @Override
            public void onFailure(String errorMessage) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        progressIndicator.setVisibility(View.GONE);
                        Toast.makeText(getContext(), "Failed to load exercises: " + errorMessage, 
                            Toast.LENGTH_SHORT).show();
                    });
                }
            }
        });
    }
    
    private void filterExercises(String query) {
        filteredExercises.clear();
        
        for (FirebaseExercise exercise : exercises) {
            // Filter by category if a category is selected
            if (selectedCategoryId != null && !selectedCategoryId.equals(exercise.getCategoryId())) {
                continue;
            }
            
            // Filter by search query if not empty
            if (!query.isEmpty()) {
                String lowercaseQuery = query.toLowerCase();
                if (exercise.getName().toLowerCase().contains(lowercaseQuery) ||
                    exercise.getDescription().toLowerCase().contains(lowercaseQuery) ||
                    exercise.getCategoryName().toLowerCase().contains(lowercaseQuery)) {
                    filteredExercises.add(exercise);
                }
            } else {
                filteredExercises.add(exercise);
            }
        }
        
        exerciseAdapter.notifyDataSetChanged();
    }
    
    // Permission checking helper method
    private void checkPermissionAndExecute(String permission, String featureName, Runnable onPermissionGranted) {
        try {
            permissionManager.checkPermission(permission, new PermissionManager.PermissionListener() {
                @Override
                public void onPermissionGranted() {
                    onPermissionGranted.run();
                }

                @Override
                public void onPermissionDenied(String reason) {
                    permissionManager.showPermissionRequestDialog(featureName, permission, null);
                }
            });
        } catch (Exception e) {
            Log.e("TrainerExercise", "Error checking permission: " + e.getMessage(), e);
            Toast.makeText(getContext(), 
                "Error checking permissions. Please try again later.", 
                Toast.LENGTH_SHORT).show();
        }
    }
    
    private void showExerciseDialog(FirebaseExercise exercise) {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        View dialogView = LayoutInflater.from(getContext()).inflate(R.layout.dialog_exercise, null);
        builder.setView(dialogView);
        
        // Get dialog views
        TextInputLayout nameInput = dialogView.findViewById(R.id.nameInput);
        TextInputLayout descriptionInput = dialogView.findViewById(R.id.descriptionInput);
        TextInputLayout durationInput = dialogView.findViewById(R.id.durationInput);
        TextInputLayout caloriesInput = dialogView.findViewById(R.id.caloriesInput);
        Spinner categorySpinner = dialogView.findViewById(R.id.categorySpinner);
        Spinner difficultySpinner = dialogView.findViewById(R.id.difficultySpinner);
        Button uploadImageBtn = dialogView.findViewById(R.id.uploadImageBtn);
        Button uploadVideoBtn = dialogView.findViewById(R.id.uploadVideoBtn);
        ImageView exerciseImagePreview = dialogView.findViewById(R.id.exerciseImagePreview);
        Button saveBtn = dialogView.findViewById(R.id.saveButton);
        Button cancelBtn = dialogView.findViewById(R.id.cancelButton);
        LinearProgressIndicator uploadProgressBar = dialogView.findViewById(R.id.uploadProgressBar);
        
        // Setup category spinner
        List<String> categoryNames = new ArrayList<>();
        List<String> categoryIds = new ArrayList<>();
        for (FirebaseCategory category : categories) {
            categoryNames.add(category.getName());
            categoryIds.add(category.getCategoryId());
        }
        
        ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(
                requireContext(), android.R.layout.simple_spinner_item, categoryNames);
        categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        categorySpinner.setAdapter(categoryAdapter);
        
        // Setup difficulty spinner
        String[] difficulties = {"Beginner", "Intermediate", "Advanced"};
        ArrayAdapter<String> difficultyAdapter = new ArrayAdapter<>(
                requireContext(), android.R.layout.simple_spinner_item, difficulties);
        difficultyAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        difficultySpinner.setAdapter(difficultyAdapter);
        
        // Set initial values if editing
        final Uri[] imageUri = {null};
        final Uri[] videoUri = {null};
        final String[] existingImageUrl = {null};
        final String[] existingVideoUrl = {null};
        
        if (exercise != null) {
            nameInput.getEditText().setText(exercise.getName());
            descriptionInput.getEditText().setText(exercise.getDescription());
            durationInput.getEditText().setText(String.valueOf(exercise.getDurationMinutes()));
            caloriesInput.getEditText().setText(String.valueOf(exercise.getCaloriesBurned()));
            
            // Set category spinner selection
            int categoryPosition = categoryIds.indexOf(exercise.getCategoryId());
            if (categoryPosition >= 0) {
                categorySpinner.setSelection(categoryPosition);
            }
            
            // Set difficulty spinner selection
            for (int i = 0; i < difficulties.length; i++) {
                if (difficulties[i].equals(exercise.getDifficulty())) {
                    difficultySpinner.setSelection(i);
                    break;
                }
            }
            
            // Load existing image if available
            if (exercise.getImageUrl() != null && !exercise.getImageUrl().isEmpty()) {
                existingImageUrl[0] = exercise.getImageUrl();
                Glide.with(requireContext())
                        .load(exercise.getImageUrl())
                        .placeholder(R.drawable.placeholder_image)
                        .into(exerciseImagePreview);
            }
            
            // Store existing video URL if available
            if (exercise.getVideoUrl() != null && !exercise.getVideoUrl().isEmpty()) {
                existingVideoUrl[0] = exercise.getVideoUrl();
            }
        }
        
        // Image upload button
        uploadImageBtn.setOnClickListener(v -> {
            imagePickerLauncher.launch("image/*");
        });
        
        // Video upload button
        uploadVideoBtn.setOnClickListener(v -> {
            videoPickerLauncher.launch("video/*");
        });
        
        // Register result listeners for picked media
        requireActivity().getSupportFragmentManager().setFragmentResultListener(
                "image_picker_result", this, (requestKey, result) -> {
                    String uriString = result.getString("uri");
                    if (uriString != null) {
                        imageUri[0] = Uri.parse(uriString);
                        // Show image preview
                        Glide.with(requireContext())
                                .load(imageUri[0])
                                .placeholder(R.drawable.placeholder_image)
                                .into(exerciseImagePreview);
                    }
                });
        
        requireActivity().getSupportFragmentManager().setFragmentResultListener(
                "video_picker_result", this, (requestKey, result) -> {
                    String uriString = result.getString("uri");
                    if (uriString != null) {
                        videoUri[0] = Uri.parse(uriString);
                        Toast.makeText(getContext(), "Video selected", Toast.LENGTH_SHORT).show();
                    }
                });
        
        AlertDialog dialog = builder.create();
        
        // Save button
        saveBtn.setOnClickListener(v -> {
            // Validate inputs
            if (nameInput.getEditText().getText().toString().trim().isEmpty()) {
                nameInput.setError("Name is required");
                return;
            }
            
            String name = nameInput.getEditText().getText().toString().trim();
            String description = descriptionInput.getEditText().getText().toString().trim();
            String durationStr = durationInput.getEditText().getText().toString().trim();
            String caloriesStr = caloriesInput.getEditText().getText().toString().trim();
            
            if (description.isEmpty()) {
                descriptionInput.setError("Description is required");
                return;
            }
            
            if (durationStr.isEmpty()) {
                durationInput.setError("Duration is required");
                return;
            }
            
            if (caloriesStr.isEmpty()) {
                caloriesInput.setError("Calories is required");
                return;
            }
            
            int duration;
            int calories;
            try {
                duration = Integer.parseInt(durationStr);
                calories = Integer.parseInt(caloriesStr);
            } catch (NumberFormatException e) {
                Toast.makeText(getContext(), "Invalid duration or calories", Toast.LENGTH_SHORT).show();
                return;
            }
            
            if (categorySpinner.getSelectedItemPosition() < 0 && categories.size() > 0) {
                Toast.makeText(getContext(), "Please select a category", Toast.LENGTH_SHORT).show();
                return;
            }
            
            String categoryId = categoryIds.get(categorySpinner.getSelectedItemPosition());
            String categoryName = categoryNames.get(categorySpinner.getSelectedItemPosition());
            String difficulty = difficulties[difficultySpinner.getSelectedItemPosition()];
            
            // Let's handle the save operation
            uploadProgressBar.setVisibility(View.VISIBLE);
            
            // Check if we have permission to do this
            checkPermissionAndExecute(MANAGE_EXERCISES_PERMISSION, "Exercise Management", () -> {
                // Process media uploads and save exercise
                saveExercise(dialog, exercise, name, description, categoryId, categoryName, 
                            difficulty, duration, calories, existingImageUrl[0], existingVideoUrl[0], 
                            imageUri[0], videoUri[0], uploadProgressBar);
            });
        });
        
        // Cancel button
        cancelBtn.setOnClickListener(v -> dialog.dismiss());
        
        dialog.show();
    }
    
    private void saveExercise(AlertDialog dialog, FirebaseExercise exercise, String name, String description,
                           String categoryId, String categoryName, String difficulty, int duration, 
                           int calories, String existingImageUrl, String existingVideoUrl, 
                           Uri newImageUri, Uri newVideoUri, LinearProgressIndicator uploadProgressBar) {
                           
        // Initialize CloudinaryHelper if not already done
        try {
            CloudinaryHelper.initialize(requireContext());
        } catch (Exception e) {
            Log.e("TrainerExercise", "Error initializing CloudinaryHelper: " + e.getMessage());
            Toast.makeText(getContext(), "Error initializing media upload", Toast.LENGTH_SHORT).show();
        }
        
        // Handle media uploads first
        AtomicInteger uploadsRemaining = new AtomicInteger(0);
        final String[] finalImageUrl = {existingImageUrl};
        final String[] finalVideoUrl = {existingVideoUrl};
        
        if (newImageUri != null) uploadsRemaining.incrementAndGet();
        if (newVideoUri != null) uploadsRemaining.incrementAndGet();
        
        // If no uploads needed, save directly
        if (uploadsRemaining.get() == 0) {
            saveExerciseToFirebase(dialog, exercise, name, description, categoryId, 
                categoryName, difficulty, duration, calories, finalImageUrl[0], finalVideoUrl[0]);
            return;
        }
        
        // Upload image if selected
        if (newImageUri != null) {
            try {
                // Use the Uri directly instead of InputStream
                CloudinaryHelper.getInstance().uploadImage(newImageUri, "exercises", 
                    new CloudinaryHelper.UploadListener() {
                        @Override
                        public void onSuccess(String publicId, String url, Map<String, Object> metadata) {
                            finalImageUrl[0] = url;
                            Log.d("TrainerExercise", "Image uploaded successfully: " + url);
                            
                            if (uploadsRemaining.decrementAndGet() == 0) {
                                // All uploads complete, proceed with saving exercise
                                saveExerciseToFirebase(dialog, exercise, name, description, categoryId, 
                                    categoryName, difficulty, duration, calories, finalImageUrl[0], finalVideoUrl[0]);
                            }
                        }
                        
                        @Override
                        public void onFailure(String error) {
                            Log.e("TrainerExercise", "Image upload failed: " + error);
                            Toast.makeText(getContext(), "Image upload failed: " + error, Toast.LENGTH_SHORT).show();
                            
                            if (uploadsRemaining.decrementAndGet() == 0) {
                                // Continue with existing image URL
                                saveExerciseToFirebase(dialog, exercise, name, description, categoryId, 
                                    categoryName, difficulty, duration, calories, finalImageUrl[0], finalVideoUrl[0]);
                            }
                        }
                        
                        @Override
                        public void onProgress(int progress) {
                            if (uploadProgressBar != null) {
                                uploadProgressBar.setProgress(progress);
                            }
                        }
                    });
            } catch (Exception e) {
                Log.e("TrainerExercise", "Error preparing image: " + e.getMessage());
                Toast.makeText(getContext(), "Error accessing image file", Toast.LENGTH_SHORT).show();
                uploadsRemaining.decrementAndGet();
                
                if (uploadsRemaining.get() == 0) {
                    saveExerciseToFirebase(dialog, exercise, name, description, categoryId, 
                        categoryName, difficulty, duration, calories, finalImageUrl[0], finalVideoUrl[0]);
                }
            }
        }
        
        // Upload video if selected
        if (newVideoUri != null) {
            try {
                // Use the Uri directly instead of InputStream
                CloudinaryHelper.getInstance().uploadVideo(newVideoUri, "exercises", 
                    new CloudinaryHelper.UploadListener() {
                        @Override
                        public void onSuccess(String publicId, String url, Map<String, Object> metadata) {
                            finalVideoUrl[0] = url;
                            Log.d("TrainerExercise", "Video uploaded successfully: " + url);
                            
                            if (uploadsRemaining.decrementAndGet() == 0) {
                                // All uploads complete, proceed with saving exercise
                                saveExerciseToFirebase(dialog, exercise, name, description, categoryId, 
                                    categoryName, difficulty, duration, calories, finalImageUrl[0], finalVideoUrl[0]);
                            }
                        }
                        
                        @Override
                        public void onFailure(String error) {
                            Log.e("TrainerExercise", "Video upload failed: " + error);
                            Toast.makeText(getContext(), "Video upload failed: " + error, Toast.LENGTH_SHORT).show();
                            
                            if (uploadsRemaining.decrementAndGet() == 0) {
                                // Continue with existing video URL
                                saveExerciseToFirebase(dialog, exercise, name, description, categoryId, 
                                    categoryName, difficulty, duration, calories, finalImageUrl[0], finalVideoUrl[0]);
                            }
                        }
                        
                        @Override
                        public void onProgress(int progress) {
                            if (uploadProgressBar != null) {
                                uploadProgressBar.setProgress(progress);
                            }
                        }
                    });
            } catch (Exception e) {
                Log.e("TrainerExercise", "Error preparing video: " + e.getMessage());
                Toast.makeText(getContext(), "Error accessing video file", Toast.LENGTH_SHORT).show();
                uploadsRemaining.decrementAndGet();
                
                if (uploadsRemaining.get() == 0) {
                    saveExerciseToFirebase(dialog, exercise, name, description, categoryId, 
                        categoryName, difficulty, duration, calories, finalImageUrl[0], finalVideoUrl[0]);
                }
            }
        }
    }
    
    private void saveExerciseToFirebase(AlertDialog dialog, FirebaseExercise exercise, String name, String description,
                           String categoryId, String categoryName, String difficulty, int duration, 
                           int calories, String imageUrl, String videoUrl) {
        // Create or update exercise
        if (exercise == null) {
            // Create new exercise
            FirebaseExercise newExercise = new FirebaseExercise(
                name, description, categoryId, categoryName, difficulty, duration, calories, 
                FirebaseAuth.getInstance().getCurrentUser().getUid()
            );
            
            // Set media URLs
            if (imageUrl != null && !imageUrl.isEmpty()) {
                newExercise.setImageUrl(imageUrl);
            }
            
            if (videoUrl != null && !videoUrl.isEmpty()) {
                newExercise.setVideoUrl(videoUrl);
            }
            
            // Add the exercise to Firestore
            firebaseHelper.addExercise(newExercise, new FirebaseHelper.OnExerciseActionListener() {
                @Override
                public void onSuccess(FirebaseExercise savedExercise) {
                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            dialog.dismiss();
                            Toast.makeText(getContext(), "Exercise added successfully with media", Toast.LENGTH_SHORT).show();
                            
                            // Reload exercises
                            loadExercises();
                        });
                    }
                }
                
                @Override
                public void onFailure(String errorMessage) {
                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            dialog.dismiss();
                            Toast.makeText(getContext(), "Failed to add exercise: " + errorMessage, 
                                Toast.LENGTH_SHORT).show();
                        });
                    }
                }
            });
        } else {
            // Update existing exercise
            exercise.setName(name);
            exercise.setDescription(description);
            exercise.setCategoryId(categoryId);
            exercise.setCategoryName(categoryName);
            exercise.setDifficulty(difficulty);
            exercise.setDurationMinutes(duration);
            exercise.setCaloriesBurned(calories);
            exercise.updateTimestamp();
            
            // Set media URLs if new ones were uploaded
            if (imageUrl != null && !imageUrl.isEmpty()) {
                exercise.setImageUrl(imageUrl);
            }
            
            if (videoUrl != null && !videoUrl.isEmpty()) {
                exercise.setVideoUrl(videoUrl);
            }
            
            // Update the exercise in Firestore
            firebaseHelper.updateExercise(exercise, new FirebaseHelper.OnExerciseActionListener() {
                @Override
                public void onSuccess(FirebaseExercise updatedExercise) {
                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            dialog.dismiss();
                            Toast.makeText(getContext(), "Exercise updated successfully with media", Toast.LENGTH_SHORT).show();
                            
                            // Reload exercises
                            loadExercises();
                        });
                    }
                }
                
                @Override
                public void onFailure(String errorMessage) {
                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            dialog.dismiss();
                            Toast.makeText(getContext(), "Failed to update exercise: " + errorMessage, 
                                Toast.LENGTH_SHORT).show();
                        });
                    }
                }
            });
        }
    }
    
    @Override
    public void onEditExercise(FirebaseExercise exercise) {
        checkPermissionAndExecute(MANAGE_EXERCISES_PERMISSION, "Edit Exercise", 
            () -> showExerciseDialog(exercise));
    }
    
    @Override
    public void onDeleteExercise(FirebaseExercise exercise) {
        new AlertDialog.Builder(requireContext())
            .setTitle("Delete Exercise")
            .setMessage("Are you sure you want to delete this exercise?")
            .setPositiveButton("Delete", (dialog, which) -> {
                checkPermissionAndExecute(MANAGE_EXERCISES_PERMISSION, "Delete Exercise", () -> {
                    progressIndicator.setVisibility(View.VISIBLE);
                    
                    firebaseHelper.deleteExercise(exercise.getExerciseId(), new FirebaseHelper.OnActionListener() {
                        @Override
                        public void onSuccess() {
                            if (getActivity() != null) {
                                getActivity().runOnUiThread(() -> {
                                    progressIndicator.setVisibility(View.GONE);
                                    Toast.makeText(getContext(), "Exercise deleted", Toast.LENGTH_SHORT).show();
                                    
                                    // Remove from local list and refresh
                                    exercises.remove(exercise);
                                    filterExercises(searchInput.getText().toString());
                                });
                            }
                        }
                        
                        @Override
                        public void onFailure(String errorMessage) {
                            if (getActivity() != null) {
                                getActivity().runOnUiThread(() -> {
                                    progressIndicator.setVisibility(View.GONE);
                                    Toast.makeText(getContext(), "Failed to delete exercise: " + errorMessage, 
                                        Toast.LENGTH_SHORT).show();
                                });
                            }
                        }
                    });
                });
            })
            .setNegativeButton("Cancel", null)
            .show();
    }
} 
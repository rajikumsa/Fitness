package com.arsiuniversity.fitness.admin;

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
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.arsiuniversity.fitness.R;
import com.arsiuniversity.fitness.model.FirebaseCategory;
import com.arsiuniversity.fitness.model.FirebaseExercise;
import com.arsiuniversity.fitness.utils.CloudinaryHelper;
import com.arsiuniversity.fitness.utils.FirebaseHelper;
import com.bumptech.glide.Glide;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * This fragment handles exercise management functionality.
 * NOTE: This fragment is now used only by trainers, not by admins.
 * Exercise management has been removed from admin responsibilities.
 */
public class ExerciseManagementFragment extends Fragment implements ExerciseAdapter.ExerciseActionListener {

    private static final int PICK_IMAGE_REQUEST = 1;
    private static final int PICK_VIDEO_REQUEST = 2;

    private RecyclerView exercisesRecyclerView;
    private FloatingActionButton addExerciseFab;
    private EditText searchInput;
    private CircularProgressIndicator progressIndicator;
    private Spinner categoryFilterSpinner;
    private Button manageCategoriesButton;

    private FirebaseHelper firebaseHelper;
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
        
        // Initialize Firebase helper
        firebaseHelper = FirebaseHelper.getInstance();
        
        // Initialize views
        exercisesRecyclerView = view.findViewById(R.id.exercisesRecyclerView);
        addExerciseFab = view.findViewById(R.id.addExerciseFab);
        searchInput = view.findViewById(R.id.searchInput);
        progressIndicator = view.findViewById(R.id.progressIndicator);
        categoryFilterSpinner = view.findViewById(R.id.categoryFilterSpinner);
        manageCategoriesButton = view.findViewById(R.id.manageCategoriesButton);
        
        // Set up RecyclerView
        exerciseAdapter = new ExerciseAdapter(filteredExercises, this);
        exercisesRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        exercisesRecyclerView.setAdapter(exerciseAdapter);
        
        // Set up FAB
        addExerciseFab.setOnClickListener(v -> showExerciseDialog(null));
        
        // Set up Categories Management button
        manageCategoriesButton.setOnClickListener(v -> {
            if (getActivity() != null) {
                getActivity().getSupportFragmentManager()
                        .beginTransaction()
                        .replace(R.id.adminFragmentContainer, new CategoryManagementFragment())
                        .addToBackStack(null)
                        .commit();
            }
        });
        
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
        
        // Filter by search query and category
        for (FirebaseExercise exercise : exercises) {
            boolean matchesQuery = query.isEmpty() || 
                exercise.getName().toLowerCase().contains(query.toLowerCase()) ||
                exercise.getDescription().toLowerCase().contains(query.toLowerCase());
                
            boolean matchesCategory = selectedCategoryId == null || 
                exercise.getCategoryId().equals(selectedCategoryId);
                
            if (matchesQuery && matchesCategory) {
                filteredExercises.add(exercise);
            }
        }
        
        exerciseAdapter.notifyDataSetChanged();
    }
    
    private void showExerciseDialog(FirebaseExercise exercise) {
        // Reset upload related variables
        String uploadedImageUrl = null;
        String uploadedVideoUrl = null;

        // Create dialog
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_exercise, null);
        builder.setView(dialogView);
        
        // Initialize dialog views
        TextInputLayout nameInput = dialogView.findViewById(R.id.nameInput);
        TextInputLayout descriptionInput = dialogView.findViewById(R.id.descriptionInput);
        TextInputLayout durationInput = dialogView.findViewById(R.id.durationInput);
        TextInputLayout caloriesInput = dialogView.findViewById(R.id.caloriesInput);
        Spinner categorySpinner = dialogView.findViewById(R.id.categorySpinner);
        Spinner difficultySpinner = dialogView.findViewById(R.id.difficultySpinner);
        Button saveButton = dialogView.findViewById(R.id.saveButton);
        Button cancelButton = dialogView.findViewById(R.id.cancelButton);
        Button uploadImageBtn = dialogView.findViewById(R.id.uploadImageBtn);
        Button uploadVideoBtn = dialogView.findViewById(R.id.uploadVideoBtn);
        ImageView exerciseImagePreview = dialogView.findViewById(R.id.exerciseImagePreview);
        LinearProgressIndicator uploadProgressBar = dialogView.findViewById(R.id.uploadProgressBar);
        
        EditText nameInputEditText = nameInput.getEditText();
        EditText descriptionInputEditText = descriptionInput.getEditText();
        EditText durationInputEditText = durationInput.getEditText();
        EditText caloriesInputEditText = caloriesInput.getEditText();
        
        // Set dialog title
        TextView dialogTitle = dialogView.findViewById(android.R.id.title);
        if (dialogTitle != null) {
            dialogTitle.setText(exercise == null ? R.string.add_exercise : R.string.edit_exercise);
        }
        
        // Set up difficulty spinner
        ArrayAdapter<CharSequence> difficultyAdapter = ArrayAdapter.createFromResource(
            getContext(), R.array.difficulty_levels, android.R.layout.simple_spinner_item);
        difficultyAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        difficultySpinner.setAdapter(difficultyAdapter);
        
        // Set up category spinner
        List<String> categoryNames = new ArrayList<>();
        for (FirebaseCategory category : categories) {
            categoryNames.add(category.getName());
        }
        
        ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(
            getContext(), android.R.layout.simple_spinner_item, categoryNames);
        categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        categorySpinner.setAdapter(categoryAdapter);
        
        // Fill in existing data if editing
        if (exercise != null) {
            nameInputEditText.setText(exercise.getName());
            descriptionInputEditText.setText(exercise.getDescription());
            durationInputEditText.setText(String.valueOf(exercise.getDurationMinutes()));
            caloriesInputEditText.setText(String.valueOf(exercise.getCaloriesBurned()));
            
            // Set category spinner selection
            for (int i = 0; i < categories.size(); i++) {
                if (categories.get(i).getCategoryId().equals(exercise.getCategoryId())) {
                    categorySpinner.setSelection(i);
                    break;
                }
            }
            
            // Set difficulty spinner selection
            String difficulty = exercise.getDifficulty();
            for (int i = 0; i < difficultyAdapter.getCount(); i++) {
                if (difficultyAdapter.getItem(i).toString().equals(difficulty)) {
                    difficultySpinner.setSelection(i);
                    break;
                }
            }
            
            // Load images if available
            if (exercise.getImageUrl() != null && !exercise.getImageUrl().isEmpty()) {
                uploadedImageUrl = exercise.getImageUrl();
                Glide.with(requireContext())
                        .load(exercise.getImageUrl())
                        .placeholder(R.drawable.placeholder_image)
                        .into(exerciseImagePreview);
            }
            
            if (exercise.getVideoUrl() != null && !exercise.getVideoUrl().isEmpty()) {
                uploadedVideoUrl = exercise.getVideoUrl();
                // Video URL is saved but we won't show a thumbnail
                Toast.makeText(getContext(), "Video URL loaded", Toast.LENGTH_SHORT).show();
            }
        }
        
        // Create and show dialog
        AlertDialog dialog = builder.create();
        dialog.show();
        
        // Create final variables for lambdas
        final Uri[] selectedImageUri = {null};
        final Uri[] selectedVideoUri = {null};
        final String[] finalUploadedImageUrl = {uploadedImageUrl};
        final String[] finalUploadedVideoUrl = {uploadedVideoUrl};
        final int[] pendingUploads = {0};
        
        // Set up media selection buttons
        uploadImageBtn.setOnClickListener(v -> {
            imagePickerLauncher.launch("image/*");
        });
        
        uploadVideoBtn.setOnClickListener(v -> {
            videoPickerLauncher.launch("video/*");
        });
        
        // Set up button click listeners
        cancelButton.setOnClickListener(v -> dialog.dismiss());
        
        // Save button click listener
        saveButton.setOnClickListener(v -> {
            // Validate inputs
            String name = nameInputEditText.getText().toString().trim();
            String description = descriptionInputEditText.getText().toString().trim();
            String durationStr = durationInputEditText.getText().toString().trim();
            String caloriesStr = caloriesInputEditText.getText().toString().trim();
            
            if (name.isEmpty()) {
                nameInput.setError("Exercise name is required");
                return;
            } else {
                nameInput.setError(null);
            }
            
            if (description.isEmpty()) {
                descriptionInput.setError("Description is required");
                return;
            } else {
                descriptionInput.setError(null);
            }
            
            if (durationStr.isEmpty()) {
                durationInput.setError("Duration is required");
                return;
            } else {
                durationInput.setError(null);
            }
            
            if (caloriesStr.isEmpty()) {
                caloriesInput.setError("Calories is required");
                return;
            } else {
                caloriesInput.setError(null);
            }
            
            if (categorySpinner.getSelectedItem() == null) {
                Toast.makeText(getContext(), "Please select a category", Toast.LENGTH_SHORT).show();
                return;
            }
            
            // Get selected values
            int duration = Integer.parseInt(durationStr);
            int calories = Integer.parseInt(caloriesStr);
            String difficulty = difficultySpinner.getSelectedItem().toString();
            int categoryPosition = categorySpinner.getSelectedItemPosition();
            String categoryId = categories.get(categoryPosition).getCategoryId();
            String categoryName = categories.get(categoryPosition).getName();
            
            // Check if we need to upload any media
            pendingUploads[0] = 0;
            
            if (selectedImageUri[0] != null && finalUploadedImageUrl[0] == null) {
                pendingUploads[0]++;
                uploadExerciseImage(selectedImageUri[0], new OnMediaUploadListener() {
                    @Override
                    public void onUploadSuccess(String url) {
                        finalUploadedImageUrl[0] = url;
                        if (pendingUploads[0] == 0) {
                            saveExercise(dialog, exercise, name, description, categoryId, categoryName, 
                                difficulty, duration, calories, finalUploadedImageUrl[0], finalUploadedVideoUrl[0]);
                        }
                    }

                    @Override
                    public void onUploadFailed(String error) {
                        pendingUploads[0]--;
                        if (getActivity() != null) {
                            getActivity().runOnUiThread(() -> {
                                progressIndicator.setVisibility(View.GONE);
                                Toast.makeText(getContext(), "Failed to upload image: " + error, Toast.LENGTH_SHORT).show();
                            });
                        }
                    }

                    @Override
                    public void onUploadProgress(int progress) {
                        if (getActivity() != null) {
                            getActivity().runOnUiThread(() -> uploadProgressBar.setProgress(progress));
                        }
                    }
                });
            }
            
            if (selectedVideoUri[0] != null && finalUploadedVideoUrl[0] == null) {
                pendingUploads[0]++;
                uploadExerciseVideo(selectedVideoUri[0], new OnMediaUploadListener() {
                    @Override
                    public void onUploadSuccess(String url) {
                        finalUploadedVideoUrl[0] = url;
                        if (pendingUploads[0] == 0) {
                            saveExercise(dialog, exercise, name, description, categoryId, categoryName, 
                                difficulty, duration, calories, finalUploadedImageUrl[0], finalUploadedVideoUrl[0]);
                        }
                    }

                    @Override
                    public void onUploadFailed(String error) {
                        pendingUploads[0]--;
                        if (getActivity() != null) {
                            getActivity().runOnUiThread(() -> {
                                progressIndicator.setVisibility(View.GONE);
                                Toast.makeText(getContext(), "Failed to upload video: " + error, Toast.LENGTH_SHORT).show();
                            });
                        }
                    }

                    @Override
                    public void onUploadProgress(int progress) {
                        if (getActivity() != null) {
                            getActivity().runOnUiThread(() -> uploadProgressBar.setProgress(progress));
                        }
                    }
                });
            }
            
            // If any uploads are pending, don't save the exercise yet
            if (pendingUploads[0] > 0) {
                uploadProgressBar.setVisibility(View.VISIBLE);
                return;
            }
            
            // Save the exercise
            saveExercise(dialog, exercise, name, description, categoryId, categoryName, 
                difficulty, duration, calories, finalUploadedImageUrl[0], finalUploadedVideoUrl[0]);
        });

        // Set listeners for activity results for this dialog
        requireActivity().getSupportFragmentManager().setFragmentResultListener(
            "image_picker_result", getViewLifecycleOwner(), (requestKey, result) -> {
                if (result.containsKey("uri")) {
                    Uri uri = Uri.parse(result.getString("uri"));
                    selectedImageUri[0] = uri;
                    Glide.with(requireContext())
                        .load(uri)
                        .into(exerciseImagePreview);
                }
            });
        
        requireActivity().getSupportFragmentManager().setFragmentResultListener(
            "video_picker_result", getViewLifecycleOwner(), (requestKey, result) -> {
                if (result.containsKey("uri")) {
                    Uri uri = Uri.parse(result.getString("uri"));
                    selectedVideoUri[0] = uri;
                    // Video URL is saved but we won't show a thumbnail
                    Toast.makeText(getContext(), "Video URL loaded", Toast.LENGTH_SHORT).show();
                }
            });
    }
    
    private void uploadExerciseImage(Uri imageUri, final OnMediaUploadListener listener) {
        if (getContext() == null || imageUri == null) {
            listener.onUploadFailed("Context or URI is null");
            return;
        }
        
        try {
            // Make sure CloudinaryHelper is initialized
            CloudinaryHelper.initialize(requireContext());
            
            // Use the singleton instance and the new method signature
            CloudinaryHelper.getInstance().uploadImage(imageUri, "exercises", new CloudinaryHelper.UploadListener() {
                @Override
                public void onSuccess(String publicId, String url, Map<String, Object> metadata) {
                    listener.onUploadSuccess(url);
                }

                @Override
                public void onFailure(String error) {
                    listener.onUploadFailed(error);
                }

                @Override
                public void onProgress(int progress) {
                    listener.onUploadProgress(progress);
                }
            });
        } catch (Exception e) {
            Log.e("ExerciseManagement", "Error uploading image: " + e.getMessage());
            listener.onUploadFailed("Error: " + e.getMessage());
        }
    }
    
    private void uploadExerciseVideo(Uri videoUri, final OnMediaUploadListener listener) {
        if (getContext() == null || videoUri == null) {
            listener.onUploadFailed("Context or URI is null");
            return;
        }
        
        try {
            // Make sure CloudinaryHelper is initialized
            CloudinaryHelper.initialize(requireContext());
            
            // Use the singleton instance and the new method signature
            CloudinaryHelper.getInstance().uploadVideo(videoUri, "exercises", new CloudinaryHelper.UploadListener() {
                @Override
                public void onSuccess(String publicId, String url, Map<String, Object> metadata) {
                    listener.onUploadSuccess(url);
                }

                @Override
                public void onFailure(String error) {
                    listener.onUploadFailed(error);
                }

                @Override
                public void onProgress(int progress) {
                    listener.onUploadProgress(progress);
                }
            });
        } catch (Exception e) {
            Log.e("ExerciseManagement", "Error uploading video: " + e.getMessage());
            listener.onUploadFailed("Error: " + e.getMessage());
        }
    }
    
    private void saveExercise(AlertDialog dialog, FirebaseExercise exercise, String name, String description,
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
                            Toast.makeText(getContext(), "Exercise added", Toast.LENGTH_SHORT).show();
                            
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
                            Toast.makeText(getContext(), "Exercise updated", Toast.LENGTH_SHORT).show();
                            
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
        showExerciseDialog(exercise);
    }

    @Override
    public void onDeleteExercise(FirebaseExercise exercise) {
        if (getContext() == null) {
            return;
        }
        
        new AlertDialog.Builder(getContext())
                .setTitle(R.string.confirm_delete)
                .setMessage("Are you sure you want to delete the '" + exercise.getName() + "' exercise?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    progressIndicator.setVisibility(View.VISIBLE);
                    
                    firebaseHelper.deleteExercise(exercise.getExerciseId(), new FirebaseHelper.OnActionListener() {
                        @Override
                        public void onSuccess() {
                            if (getActivity() != null) {
                                getActivity().runOnUiThread(() -> {
                                    progressIndicator.setVisibility(View.GONE);
                                    
                                    // Remove from list and refresh
                                    exercises.remove(exercise);
                                    filterExercises(searchInput.getText().toString());
                                    
                                    Toast.makeText(getContext(), "Exercise deleted successfully", 
                                        Toast.LENGTH_SHORT).show();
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
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    /**
     * Interface for media upload callbacks
     */
    private interface OnMediaUploadListener {
        void onUploadSuccess(String url);
        void onUploadFailed(String error);
        void onUploadProgress(int progress);
    }
} 
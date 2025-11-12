package com.arsiuniversity.fitness.admin;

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
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.arsiuniversity.fitness.R;
import com.arsiuniversity.fitness.model.FirebaseCategory;
import com.arsiuniversity.fitness.model.FirebaseNutrition;
import com.arsiuniversity.fitness.utils.CloudinaryHelper;
import com.arsiuniversity.fitness.utils.FirebaseHelper;
import com.bumptech.glide.Glide;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class NutritionManagementFragment extends Fragment {
    private static final String TAG = "NutritionMgmtFragment";

    private RecyclerView nutritionRecyclerView;
    private FloatingActionButton addNutritionFab;
    private EditText searchInput;
    private CircularProgressIndicator progressIndicator;
    private Spinner categoryFilterSpinner;
    private Spinner exerciseCategoryFilterSpinner;
    private TextView emptyStateTextView;

    private FirebaseHelper firebaseHelper;
    private List<FirebaseNutrition> nutritionItems = new ArrayList<>();
    private List<FirebaseNutrition> filteredNutritionItems = new ArrayList<>();
    private List<FirebaseCategory> exerciseCategories = new ArrayList<>();
    private NutritionAdapter adapter;
    private ActivityResultLauncher<String> imagePickerLauncher;
    
    // Filters
    private String selectedMealCategory = null;
    private String selectedExerciseCategory = null;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_nutrition_management, container, false);
        
        // Initialize Firebase helper
        firebaseHelper = FirebaseHelper.getInstance();
        
        // Initialize views
        nutritionRecyclerView = view.findViewById(R.id.nutritionRecyclerView);
        addNutritionFab = view.findViewById(R.id.addNutritionFab);
        searchInput = view.findViewById(R.id.searchInput);
        progressIndicator = view.findViewById(R.id.progressIndicator);
        categoryFilterSpinner = view.findViewById(R.id.categoryFilterSpinner);
        exerciseCategoryFilterSpinner = view.findViewById(R.id.exerciseCategoryFilterSpinner);
        emptyStateTextView = view.findViewById(R.id.emptyStateTextView);
        
        // Setup RecyclerView
        adapter = new NutritionAdapter(filteredNutritionItems, this::showNutritionDialog, this::confirmDeleteNutrition);
        nutritionRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        nutritionRecyclerView.setAdapter(adapter);
        
        // Setup FAB for adding new nutrition item
        addNutritionFab.setOnClickListener(v -> showNutritionDialog(null));
        
        // Setup search
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                applyFilters();
            }
        });
        
        // Setup meal category filter
        categoryFilterSpinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                if (position == 0) {
                    // "All Categories" selected
                    selectedMealCategory = null;
                } else {
                    selectedMealCategory = parent.getItemAtPosition(position).toString();
                }
                applyFilters();
            }

            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) {
                selectedMealCategory = null;
                applyFilters();
            }
        });
        
        // Setup exercise category filter
        exerciseCategoryFilterSpinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                if (position == 0) {
                    // "All Exercise Types" selected
                    selectedExerciseCategory = null;
                } else {
                    selectedExerciseCategory = parent.getItemAtPosition(position).toString();
                }
                applyFilters();
            }

            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) {
                selectedExerciseCategory = null;
                applyFilters();
            }
        });
        
        // Initialize image picker
        imagePickerLauncher = registerForActivityResult(
            new ActivityResultContracts.GetContent(),
            uri -> {
                if (uri != null) {
                    Bundle result = new Bundle();
                    result.putString("uri", uri.toString());
                    requireActivity().getSupportFragmentManager().setFragmentResult("nutrition_image_result", result);
                }
            }
        );
        
        // Load data
        showLoading(true);
        loadExerciseCategories();
        
        return view;
    }
    
    private void loadExerciseCategories() {
        firebaseHelper.getAllCategories(new FirebaseHelper.OnCategoriesLoadedListener() {
            @Override
            public void onCategoriesLoaded(List<FirebaseCategory> categories) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        exerciseCategories.clear();
                        exerciseCategories.addAll(categories);
                        
                        // Set up both spinners
                        setupCategorySpinners();
                        
                        // Now load nutrition items after categories are loaded
                        loadNutritionItems();
                    });
                }
            }

            @Override
            public void onFailure(String errorMessage) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        Toast.makeText(getContext(), "Failed to load categories: " + errorMessage, Toast.LENGTH_SHORT).show();
                        // Still attempt to load nutrition items
                        setupCategorySpinners();
                        loadNutritionItems();
                    });
                }
            }
        });
    }
    
    private void loadNutritionItems() {
        firebaseHelper.getAllNutrition(new FirebaseHelper.OnNutritionListLoadedListener() {
            @Override
            public void onNutritionListLoaded(List<FirebaseNutrition> nutritionList) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        showLoading(false);
                        
                        nutritionItems.clear();
                        nutritionItems.addAll(nutritionList);
                        
                        // Apply filters with current settings
                        applyFilters();
                    });
                }
            }

            @Override
            public void onFailure(String errorMessage) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        showLoading(false);
                        Toast.makeText(getContext(), "Failed to load nutrition items: " + errorMessage, Toast.LENGTH_SHORT).show();
                        showEmptyState("Failed to load nutrition items. Tap + to add new items.");
                    });
                }
            }
        });
    }
    
    private void setupCategorySpinners() {
        if (getContext() == null) return;
        
        // Setup Meal Category Spinner
        List<String> mealCategories = new ArrayList<>();
        mealCategories.add("All Meal Types");
        mealCategories.add("Breakfast");
        mealCategories.add("Lunch");
        mealCategories.add("Dinner");
        mealCategories.add("Snack");
        mealCategories.add("Supplement");
        
        ArrayAdapter<String> mealAdapter = new ArrayAdapter<>(
                getContext(), android.R.layout.simple_spinner_item, mealCategories);
        mealAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        categoryFilterSpinner.setAdapter(mealAdapter);
        
        // Setup Exercise Category Spinner
        List<String> exerciseCategoryNames = new ArrayList<>();
        exerciseCategoryNames.add("All Exercise Types");
        
        // Add exercise categories from Firebase
        for (FirebaseCategory category : exerciseCategories) {
            exerciseCategoryNames.add(category.getName());
        }
        
        // Add fixed categories if they're not already there
        if (!exerciseCategoryNames.contains("Strength")) exerciseCategoryNames.add("Strength");
        if (!exerciseCategoryNames.contains("Heart")) exerciseCategoryNames.add("Heart");
        if (!exerciseCategoryNames.contains("Obesity")) exerciseCategoryNames.add("Obesity");
        if (!exerciseCategoryNames.contains("Yoga")) exerciseCategoryNames.add("Yoga");
        
        ArrayAdapter<String> exerciseAdapter = new ArrayAdapter<>(
            getContext(), android.R.layout.simple_spinner_item, exerciseCategoryNames);
        exerciseAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        exerciseCategoryFilterSpinner.setAdapter(exerciseAdapter);
    }
    
    private void applyFilters() {
        String query = searchInput.getText().toString().toLowerCase().trim();
        
        filteredNutritionItems.clear();
        
        for (FirebaseNutrition nutrition : nutritionItems) {
            // Filter by search query
            boolean matchesQuery = query.isEmpty() || 
                nutrition.getName().toLowerCase().contains(query) ||
                (nutrition.getDescription() != null && 
                 nutrition.getDescription().toLowerCase().contains(query));
                
            // Filter by meal category
            boolean matchesMealCategory = selectedMealCategory == null || 
                (nutrition.getCategory() != null && 
                 nutrition.getCategory().equalsIgnoreCase(selectedMealCategory));
            
            // Filter by exercise category
            boolean matchesExerciseCategory = selectedExerciseCategory == null ||
                (nutrition.getExerciseCategory() != null &&
                 nutrition.getExerciseCategory().equalsIgnoreCase(selectedExerciseCategory));
                
            if (matchesQuery && matchesMealCategory && matchesExerciseCategory) {
                filteredNutritionItems.add(nutrition);
            }
        }
        
        adapter.notifyDataSetChanged();
        
        // Show empty state if no items match filters
        if (filteredNutritionItems.isEmpty()) {
            showEmptyState("No nutrition items found for the selected filters");
        } else {
            hideEmptyState();
        }
    }
    
    private void showLoading(boolean isLoading) {
        if (progressIndicator != null) {
            progressIndicator.setVisibility(isLoading ? View.VISIBLE : View.GONE);
            nutritionRecyclerView.setVisibility(isLoading ? View.GONE : View.VISIBLE);
        }
    }
    
    private void showEmptyState(String message) {
        if (emptyStateTextView != null) {
            emptyStateTextView.setText(message);
            emptyStateTextView.setVisibility(View.VISIBLE);
            nutritionRecyclerView.setVisibility(View.GONE);
        }
    }
    
    private void hideEmptyState() {
        if (emptyStateTextView != null) {
            emptyStateTextView.setVisibility(View.GONE);
            nutritionRecyclerView.setVisibility(View.VISIBLE);
        }
    }
    
    private void showNutritionDialog(FirebaseNutrition nutrition) {
        // Reset upload variables
        final Uri[] selectedImageUri = new Uri[1];
        String uploadedImageUrl = null;
        
        // Create dialog
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_nutrition, null);
        builder.setView(dialogView);
        
        // Initialize dialog views
        TextInputLayout nameLayout = dialogView.findViewById(R.id.nameLayout);
        TextInputLayout descriptionLayout = dialogView.findViewById(R.id.descriptionLayout);
        TextInputLayout caloriesLayout = dialogView.findViewById(R.id.caloriesLayout);
        TextInputLayout proteinLayout = dialogView.findViewById(R.id.proteinLayout);
        TextInputLayout carbsLayout = dialogView.findViewById(R.id.carbsLayout);
        TextInputLayout fatLayout = dialogView.findViewById(R.id.fatLayout);
        TextInputLayout ingredientsLayout = dialogView.findViewById(R.id.ingredientsLayout);
        TextInputLayout preparationLayout = dialogView.findViewById(R.id.preparationLayout);
        TextInputLayout healthBenefitsLayout = dialogView.findViewById(R.id.healthBenefitsLayout);
        Spinner mealCategorySpinner = dialogView.findViewById(R.id.mealCategorySpinner);
        Spinner exerciseCategorySpinner = dialogView.findViewById(R.id.exerciseCategorySpinner);
        Button saveButton = dialogView.findViewById(R.id.saveButton);
        Button cancelButton = dialogView.findViewById(R.id.cancelButton);
        Button selectImageButton = dialogView.findViewById(R.id.selectImageButton);
        ImageView nutritionImageView = dialogView.findViewById(R.id.nutritionImageView);
        LinearProgressIndicator imageUploadProgress = dialogView.findViewById(R.id.imageUploadProgress);
        
        // Get EditText fields
        EditText nameInput = nameLayout.getEditText();
        EditText descriptionInput = descriptionLayout.getEditText();
        EditText caloriesInput = caloriesLayout.getEditText();
        EditText proteinInput = proteinLayout.getEditText();
        EditText carbsInput = carbsLayout.getEditText();
        EditText fatInput = fatLayout.getEditText();
        EditText ingredientsInput = ingredientsLayout.getEditText();
        EditText preparationInput = preparationLayout.getEditText();
        EditText healthBenefitsInput = healthBenefitsLayout.getEditText();
        
        // Set dialog title
        dialogView.findViewById(R.id.dialogTitle).setVisibility(View.VISIBLE);
        ((android.widget.TextView) dialogView.findViewById(R.id.dialogTitle))
            .setText(nutrition == null ? R.string.add_nutrition : R.string.edit_nutrition);
        
        // Setup meal category spinner
        ArrayAdapter<CharSequence> mealAdapter = ArrayAdapter.createFromResource(
            getContext(), R.array.meal_categories, android.R.layout.simple_spinner_item);
        mealAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        mealCategorySpinner.setAdapter(mealAdapter);
        
        // Setup exercise category spinner
        List<String> exerciseCategoryNames = new ArrayList<>();
        exerciseCategoryNames.add("All"); // Default option
        
        // Add exercise categories from Firebase
        for (FirebaseCategory category : exerciseCategories) {
            exerciseCategoryNames.add(category.getName());
        }
        
        // Add fixed categories if they're not already there
        if (!exerciseCategoryNames.contains("Strength")) exerciseCategoryNames.add("Strength");
        if (!exerciseCategoryNames.contains("Heart")) exerciseCategoryNames.add("Heart");
        if (!exerciseCategoryNames.contains("Obesity")) exerciseCategoryNames.add("Obesity");
        if (!exerciseCategoryNames.contains("Yoga")) exerciseCategoryNames.add("Yoga");
        
        ArrayAdapter<String> exerciseAdapter = new ArrayAdapter<>(
            getContext(), android.R.layout.simple_spinner_item, exerciseCategoryNames);
        exerciseAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        exerciseCategorySpinner.setAdapter(exerciseAdapter);
        
        // Fill in existing data if editing
        if (nutrition != null) {
            nameInput.setText(nutrition.getName());
            descriptionInput.setText(nutrition.getDescription());
            
            // Set numerical values
            caloriesInput.setText(String.valueOf(nutrition.getCalories()));
            proteinInput.setText(String.valueOf(nutrition.getProtein()));
            carbsInput.setText(String.valueOf(nutrition.getCarbs()));
            fatInput.setText(String.valueOf(nutrition.getFat()));
            
            ingredientsInput.setText(nutrition.getIngredients());
            preparationInput.setText(nutrition.getPreparation());
            healthBenefitsInput.setText(nutrition.getHealthBenefits());
            
            // Set meal category spinner
            String mealCategory = nutrition.getCategory();
            if (mealCategory != null) {
                for (int i = 0; i < mealAdapter.getCount(); i++) {
                    if (mealAdapter.getItem(i).toString().equalsIgnoreCase(mealCategory)) {
                        mealCategorySpinner.setSelection(i);
                        break;
                    }
                }
            }
            
            // Set exercise category spinner
            String exerciseCategory = nutrition.getExerciseCategory();
            if (exerciseCategory != null) {
                for (int i = 0; i < exerciseAdapter.getCount(); i++) {
                    if (exerciseAdapter.getItem(i).toString().equalsIgnoreCase(exerciseCategory)) {
                        exerciseCategorySpinner.setSelection(i);
                        break;
                    }
                }
            }
            
            // Load image if available
            if (nutrition.getImageUrl() != null && !nutrition.getImageUrl().isEmpty()) {
                uploadedImageUrl = nutrition.getImageUrl();
                Glide.with(requireContext())
                    .load(nutrition.getImageUrl())
                    .placeholder(R.drawable.ic_nutrition)
                    .into(nutritionImageView);
            }
        }
        
        // Create and show dialog
        AlertDialog dialog = builder.create();
        dialog.show();
        
        // Setup image selection
        selectImageButton.setOnClickListener(v -> {
            imagePickerLauncher.launch("image/*");
        });
        
        // Listen for image selection result
        requireActivity().getSupportFragmentManager().setFragmentResultListener(
            "nutrition_image_result", this, (requestKey, result) -> {
                String uriString = result.getString("uri");
                if (uriString != null) {
                    selectedImageUri[0] = Uri.parse(uriString);
                    nutritionImageView.setImageURI(selectedImageUri[0]);
                }
            });
        
        // Setup button click listeners
        cancelButton.setOnClickListener(v -> dialog.dismiss());
        
        // Create final references for the lambda
        final String[] finalUploadedImageUrl = { uploadedImageUrl };
        
        saveButton.setOnClickListener(v -> {
            // Validate inputs
            String name = nameInput.getText().toString().trim();
            String description = descriptionInput.getText().toString().trim();
            String caloriesStr = caloriesInput.getText().toString().trim();
            String proteinStr = proteinInput.getText().toString().trim();
            String carbsStr = carbsInput.getText().toString().trim();
            String fatStr = fatInput.getText().toString().trim();
            String ingredients = ingredientsInput.getText().toString().trim();
            String preparation = preparationInput.getText().toString().trim();
            String healthBenefits = healthBenefitsInput.getText().toString().trim();
            String mealCategory = mealCategorySpinner.getSelectedItem().toString();
            String exerciseCategory = exerciseCategorySpinner.getSelectedItem().toString();
            
            if (name.isEmpty()) {
                nameLayout.setError("Name is required");
                return;
            }
            
            if (description.isEmpty()) {
                descriptionLayout.setError("Description is required");
                return;
            }
            
            // Parse numerical values
            int calories = 0, protein = 0, carbs = 0, fat = 0;
            try {
                calories = Integer.parseInt(caloriesStr);
                protein = Integer.parseInt(proteinStr);
                carbs = Integer.parseInt(carbsStr);
                fat = Integer.parseInt(fatStr);
            } catch (NumberFormatException e) {
                Toast.makeText(getContext(), "Please enter valid numbers for calories, protein, carbs, and fat", Toast.LENGTH_SHORT).show();
                return;
            }
            
            // Create final copies of all variables used in the lambda
            final String finalName = name;
            final String finalDescription = description;
            final String finalMealCategory = mealCategory;
            final String finalExerciseCategory = exerciseCategory;
            final int finalCalories = calories;
            final int finalProtein = protein;
            final int finalCarbs = carbs;
            final int finalFat = fat;
            final String finalIngredients = ingredients;
            final String finalPreparation = preparation;
            final String finalHealthBenefits = healthBenefits;
            
            // Check if image needs to be uploaded
            if (selectedImageUri[0] != null) {
                imageUploadProgress.setVisibility(View.VISIBLE);
                
                try {
                    // Make sure CloudinaryHelper is initialized
                    CloudinaryHelper.initialize(requireContext());
                    
                    // Use the singleton instance and the new method signature
                    CloudinaryHelper.getInstance().uploadImage(
                        selectedImageUri[0],
                        "nutrition",
                        new CloudinaryHelper.UploadListener() {
                            @Override
                            public void onSuccess(String publicId, String url, Map<String, Object> metadata) {
                                if (getActivity() != null) {
                                    getActivity().runOnUiThread(() -> {
                                        imageUploadProgress.setVisibility(View.GONE);
                                        finalUploadedImageUrl[0] = url;
                                        
                                        // Save nutrition with uploaded image
                                        saveNutrition(dialog, nutrition, finalName, finalDescription, 
                                            finalMealCategory, finalExerciseCategory,
                                            finalCalories, finalProtein, finalCarbs, finalFat, 
                                            finalIngredients, finalPreparation,
                                            finalHealthBenefits, finalUploadedImageUrl[0]);
                                    });
                                }
                            }

                            @Override
                            public void onFailure(String error) {
                                if (getActivity() != null) {
                                    getActivity().runOnUiThread(() -> {
                                        imageUploadProgress.setVisibility(View.GONE);
                                        Toast.makeText(getContext(), "Failed to upload image: " + error, Toast.LENGTH_SHORT).show();
                                    });
                                }
                            }

                            @Override
                            public void onProgress(int progress) {
                                if (getActivity() != null) {
                                    getActivity().runOnUiThread(() -> {
                                        imageUploadProgress.setProgress(progress);
                                    });
                                }
                            }
                        });
                } catch (Exception e) {
                    Log.e(TAG, "Error uploading image: " + e.getMessage());
                    Toast.makeText(getContext(), "Error uploading image: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    imageUploadProgress.setVisibility(View.GONE);
                }
            } else {
                // Save nutrition with existing or no image
                saveNutrition(dialog, nutrition, finalName, finalDescription, finalMealCategory, finalExerciseCategory,
                    finalCalories, finalProtein, finalCarbs, finalFat, finalIngredients, finalPreparation,
                    finalHealthBenefits, finalUploadedImageUrl[0]);
            }
        });
    }
    
    private void saveNutrition(AlertDialog dialog, FirebaseNutrition nutrition, String name, String description,
                                String mealCategory, String exerciseCategory, int calories, int protein, 
                                int carbs, int fat, String ingredients, String preparation,
                                String healthBenefits, String imageUrl) {
        
        // Get current user ID
        String userId = firebaseHelper.getCurrentUser().getUid();
        
        if (nutrition == null) {
            // Create new nutrition item
            FirebaseNutrition newNutrition = new FirebaseNutrition(
                name, description, mealCategory, exerciseCategory,
                calories, protein, carbs, fat,
                ingredients, preparation, healthBenefits, userId
            );
            
            if (imageUrl != null) {
                newNutrition.setImageUrl(imageUrl);
            }
            
            firebaseHelper.addNutrition(newNutrition, new FirebaseHelper.OnNutritionActionListener() {
                @Override
                public void onSuccess(FirebaseNutrition addedNutrition) {
                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            dialog.dismiss();
                            nutritionItems.add(addedNutrition);
                            applyFilters();
                            Toast.makeText(getContext(), "Nutrition added successfully", Toast.LENGTH_SHORT).show();
                        });
                    }
                }

                @Override
                public void onFailure(String errorMessage) {
                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            Toast.makeText(getContext(), "Failed to add nutrition: " + errorMessage, Toast.LENGTH_SHORT).show();
                        });
                    }
                }
            });
        } else {
            // Update existing nutrition item
            nutrition.setName(name);
            nutrition.setDescription(description);
            nutrition.setCategory(mealCategory);
            nutrition.setExerciseCategory(exerciseCategory);
            nutrition.setCalories(calories);
            nutrition.setProtein(protein);
            nutrition.setCarbs(carbs);
            nutrition.setFat(fat);
            nutrition.setIngredients(ingredients);
            nutrition.setPreparation(preparation);
            nutrition.setHealthBenefits(healthBenefits);
            
            if (imageUrl != null) {
                nutrition.setImageUrl(imageUrl);
            }
            
            firebaseHelper.updateNutrition(nutrition, new FirebaseHelper.OnNutritionActionListener() {
                @Override
                public void onSuccess(FirebaseNutrition updatedNutrition) {
                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            dialog.dismiss();
                            
                            // Update in the list
                            for (int i = 0; i < nutritionItems.size(); i++) {
                                if (nutritionItems.get(i).getNutritionId().equals(updatedNutrition.getNutritionId())) {
                                    nutritionItems.set(i, updatedNutrition);
                                    break;
                                }
                            }
                            
                            applyFilters();
                            Toast.makeText(getContext(), "Nutrition updated successfully", Toast.LENGTH_SHORT).show();
                        });
                    }
                }

                @Override
                public void onFailure(String errorMessage) {
                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            Toast.makeText(getContext(), "Failed to update nutrition: " + errorMessage, Toast.LENGTH_SHORT).show();
                        });
                    }
                }
            });
        }
    }
    
    private void confirmDeleteNutrition(FirebaseNutrition nutrition) {
        new AlertDialog.Builder(getContext())
            .setTitle("Delete Nutrition")
            .setMessage("Are you sure you want to delete " + nutrition.getName() + "?")
            .setPositiveButton("Delete", (dialog, which) -> {
                deleteNutrition(nutrition);
            })
            .setNegativeButton("Cancel", null)
            .show();
    }
    
    private void deleteNutrition(FirebaseNutrition nutrition) {
        progressIndicator.setVisibility(View.VISIBLE);
        
        firebaseHelper.deleteNutrition(nutrition.getNutritionId(), new FirebaseHelper.OnActionListener() {
            @Override
            public void onSuccess() {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        progressIndicator.setVisibility(View.GONE);
                        
                        // Remove from lists
                        nutritionItems.remove(nutrition);
                        filteredNutritionItems.remove(nutrition);
                        adapter.notifyDataSetChanged();
                        
                        Toast.makeText(getContext(), "Nutrition deleted successfully", Toast.LENGTH_SHORT).show();
                    });
                }
            }

            @Override
            public void onFailure(String errorMessage) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        progressIndicator.setVisibility(View.GONE);
                        Toast.makeText(getContext(), "Failed to delete nutrition: " + errorMessage, Toast.LENGTH_SHORT).show();
                    });
                }
            }
        });
    }
    
    /**
     * Adapter for nutrition items in the admin interface
     */
    private static class NutritionAdapter extends RecyclerView.Adapter<NutritionAdapter.NutritionViewHolder> {
        
        private List<FirebaseNutrition> nutritionItems;
        private OnNutritionClickListener editListener;
        private OnNutritionClickListener deleteListener;
        
        public interface OnNutritionClickListener {
            void onNutritionClick(FirebaseNutrition nutrition);
        }
        
        public NutritionAdapter(List<FirebaseNutrition> nutritionItems, 
                              OnNutritionClickListener editListener,
                              OnNutritionClickListener deleteListener) {
            this.nutritionItems = nutritionItems;
            this.editListener = editListener;
            this.deleteListener = deleteListener;
        }
        
        @NonNull
        @Override
        public NutritionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_admin_nutrition, parent, false);
            return new NutritionViewHolder(view);
        }
        
        @Override
        public void onBindViewHolder(@NonNull NutritionViewHolder holder, int position) {
            FirebaseNutrition nutrition = nutritionItems.get(position);
            
            holder.nameTextView.setText(nutrition.getName());
            holder.categoryTextView.setText(nutrition.getCategory());
            
            if (nutrition.getExerciseCategory() != null && !nutrition.getExerciseCategory().isEmpty() && 
                !nutrition.getExerciseCategory().equals("All")) {
                holder.exerciseCategoryTextView.setText(nutrition.getExerciseCategory());
                holder.exerciseCategoryTextView.setVisibility(View.VISIBLE);
            } else {
                holder.exerciseCategoryTextView.setVisibility(View.GONE);
            }
            
            // Format nutrition info to include protein, carbs, and fat
            String nutritionInfo = nutrition.getCalories() + " kcal";
            if (nutrition.getProtein() > 0 || nutrition.getCarbs() > 0 || nutrition.getFat() > 0) {
                nutritionInfo += " • P:" + nutrition.getProtein() + "g";
                nutritionInfo += " • C:" + nutrition.getCarbs() + "g";
                nutritionInfo += " • F:" + nutrition.getFat() + "g";
            }
            holder.caloriesTextView.setText(nutritionInfo);
            
            // Load image if available
            if (nutrition.getImageUrl() != null && !nutrition.getImageUrl().isEmpty()) {
                Glide.with(holder.itemView.getContext())
                    .load(nutrition.getImageUrl())
                    .placeholder(R.drawable.ic_nutrition)
                    .into(holder.imageView);
            } else {
                holder.imageView.setImageResource(R.drawable.ic_nutrition);
            }
            
            // Setup click listeners
            holder.editButton.setOnClickListener(v -> {
                editListener.onNutritionClick(nutrition);
            });
            
            holder.deleteButton.setOnClickListener(v -> {
                deleteListener.onNutritionClick(nutrition);
            });
        }
        
        @Override
        public int getItemCount() {
            return nutritionItems.size();
        }
        
        static class NutritionViewHolder extends RecyclerView.ViewHolder {
            ImageView imageView;
            TextView nameTextView;
            TextView categoryTextView;
            TextView exerciseCategoryTextView;
            TextView caloriesTextView;
            Button editButton;
            Button deleteButton;
            
            public NutritionViewHolder(@NonNull View itemView) {
                super(itemView);
                
                imageView = itemView.findViewById(R.id.nutritionImageView);
                nameTextView = itemView.findViewById(R.id.nutritionNameTextView);
                categoryTextView = itemView.findViewById(R.id.nutritionCategoryTextView);
                exerciseCategoryTextView = itemView.findViewById(R.id.nutritionExerciseCategoryTextView);
                caloriesTextView = itemView.findViewById(R.id.nutritionCaloriesTextView);
                editButton = itemView.findViewById(R.id.editButton);
                deleteButton = itemView.findViewById(R.id.deleteButton);
            }
        }
    }
} 
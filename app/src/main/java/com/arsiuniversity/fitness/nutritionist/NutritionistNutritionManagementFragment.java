package com.arsiuniversity.fitness.nutritionist;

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

/**
 * Fragment for nutritionists to manage nutrition items
 */
public class NutritionistNutritionManagementFragment extends Fragment {
    private static final String TAG = "NutritionistNutritionMgmt";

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
    private String searchQuery = null;
    
    // Image uploading
    private Uri selectedImageUri = null;
    private String tempImageUrl = null;
    private CloudinaryHelper cloudinaryHelper;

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
        
        // Initialize CloudinaryHelper for image uploads
        cloudinaryHelper = new CloudinaryHelper(getContext());
        
        // Setup RecyclerView
        setupRecyclerView();
        
        // Setup search input
        setupSearchInput();
        
        // Setup category spinners
        setupCategorySpinners();
        
        // Setup add button
        addNutritionFab.setOnClickListener(v -> showAddEditDialog(null));
        
        // Setup image picker
        setupImagePicker();
        
        // Load data
        loadNutritionData();
        loadExerciseCategories();
        
        return view;
    }
    
    private void setupRecyclerView() {
        adapter = new NutritionAdapter(
            filteredNutritionItems,
            nutrition -> showAddEditDialog(nutrition),
            this::deleteNutrition
        );
        
        nutritionRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        nutritionRecyclerView.setAdapter(adapter);
    }
    
    private void setupSearchInput() {
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s.toString().trim().toLowerCase();
                if (searchQuery.isEmpty()) {
                    searchQuery = null;
                }
                applyFilters();
            }
            
            @Override
            public void afterTextChanged(Editable s) {}
        });
    }
    
    private void setupCategorySpinners() {
        // Setup meal category spinner
        ArrayAdapter<CharSequence> mealAdapter = ArrayAdapter.createFromResource(
            requireContext(),
            R.array.meal_categories,
            android.R.layout.simple_spinner_item
        );
        mealAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        categoryFilterSpinner.setAdapter(mealAdapter);
        categoryFilterSpinner.setSelection(0); // "All" is the first item
        
        categoryFilterSpinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                String selected = parent.getItemAtPosition(position).toString();
                selectedMealCategory = "All".equals(selected) ? null : selected;
                applyFilters();
            }
            
            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) {
                selectedMealCategory = null;
                applyFilters();
            }
        });
        
        // Exercise category spinner will be set up after loading categories from Firebase
    }
    
    private void setupExerciseCategorySpinner() {
        List<String> categoryNames = new ArrayList<>();
        categoryNames.add("All"); // Default option
        
        // Add all exercise categories
        for (FirebaseCategory category : exerciseCategories) {
            categoryNames.add(category.getName());
        }
        
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
            requireContext(),
            android.R.layout.simple_spinner_item,
            categoryNames
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        exerciseCategoryFilterSpinner.setAdapter(adapter);
        
        exerciseCategoryFilterSpinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                String selected = parent.getItemAtPosition(position).toString();
                selectedExerciseCategory = "All".equals(selected) ? null : selected;
                applyFilters();
            }
            
            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) {
                selectedExerciseCategory = null;
                applyFilters();
            }
        });
    }
    
    private void setupImagePicker() {
        imagePickerLauncher = registerForActivityResult(
            new ActivityResultContracts.GetContent(),
            uri -> {
                if (uri != null) {
                    selectedImageUri = uri;
                    // Store the URI for later use when saving
                }
            }
        );
    }
    
    private void loadNutritionData() {
        progressIndicator.setVisibility(View.VISIBLE);
        
        // For nutritionists, only load nutrition items created by this user
        String currentUserId = firebaseHelper.getCurrentUser().getUid();
        
        firebaseHelper.getNutritionByNutritionist(currentUserId, new FirebaseHelper.OnNutritionListLoadedListener() {
            @Override
            public void onNutritionListLoaded(List<FirebaseNutrition> loadedItems) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        progressIndicator.setVisibility(View.GONE);
                        
                        nutritionItems.clear();
                        if (loadedItems != null) {
                            nutritionItems.addAll(loadedItems);
                        }
                        
                        applyFilters();
                    });
                }
            }
            
            @Override
            public void onFailure(String errorMessage) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        progressIndicator.setVisibility(View.GONE);
                        showEmptyState("Failed to load nutrition data: " + errorMessage);
                    });
                }
            }
        });
    }
    
    private void loadExerciseCategories() {
        firebaseHelper.getExerciseCategories(new FirebaseHelper.OnCategoriesLoadedListener() {
            @Override
            public void onCategoriesLoaded(List<FirebaseCategory> categories) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        exerciseCategories.clear();
                        exerciseCategories.addAll(categories);
                        
                        // Now set up the spinner with data
                        setupExerciseCategorySpinner();
                    });
                }
            }
            
            @Override
            public void onFailure(String errorMessage) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        Toast.makeText(getContext(), "Failed to load exercise categories: " + errorMessage, Toast.LENGTH_SHORT).show();
                        
                        // Set up spinner with default items
                        List<String> defaultCategories = new ArrayList<>();
                        defaultCategories.add("All");
                        defaultCategories.add("Strength");
                        defaultCategories.add("Heart");
                        defaultCategories.add("Obesity");
                        defaultCategories.add("Yoga");
                        
                        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                            requireContext(),
                            android.R.layout.simple_spinner_item,
                            defaultCategories
                        );
                        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                        exerciseCategoryFilterSpinner.setAdapter(adapter);
                    });
                }
            }
        });
    }
    
    private void applyFilters() {
        filteredNutritionItems.clear();
        
        for (FirebaseNutrition nutrition : nutritionItems) {
            // Apply meal category filter
            boolean matchesMealCategory = selectedMealCategory == null || 
                selectedMealCategory.equals(nutrition.getCategory());
            
            // Apply exercise category filter
            boolean matchesExerciseCategory = selectedExerciseCategory == null ||
                selectedExerciseCategory.equals(nutrition.getExerciseCategory());
            
            // Apply search filter
            boolean matchesSearch = searchQuery == null ||
                (nutrition.getName() != null && nutrition.getName().toLowerCase().contains(searchQuery)) ||
                (nutrition.getDescription() != null && nutrition.getDescription().toLowerCase().contains(searchQuery));
            
            if (matchesMealCategory && matchesExerciseCategory && matchesSearch) {
                filteredNutritionItems.add(nutrition);
            }
        }
        
        // Show empty state if needed
        if (filteredNutritionItems.isEmpty()) {
            showEmptyState("No nutrition items found matching the current filters.");
        } else {
            hideEmptyState();
        }
        
        adapter.notifyDataSetChanged();
    }
    
    private void showEmptyState(String message) {
        emptyStateTextView.setText(message);
        emptyStateTextView.setVisibility(View.VISIBLE);
        nutritionRecyclerView.setVisibility(View.GONE);
    }
    
    private void hideEmptyState() {
        emptyStateTextView.setVisibility(View.GONE);
        nutritionRecyclerView.setVisibility(View.VISIBLE);
    }
    
    private void showAddEditDialog(FirebaseNutrition nutrition) {
        // Reset image variables
        selectedImageUri = null;
        tempImageUrl = null;
        
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_add_edit_nutrition, null);
        builder.setView(dialogView);
        
        // Get dialog views
        EditText nameInput = dialogView.findViewById(R.id.nameInput);
        EditText descriptionInput = dialogView.findViewById(R.id.descriptionInput);
        Spinner mealCategorySpinner = dialogView.findViewById(R.id.mealCategorySpinner);
        Spinner exerciseCategorySpinner = dialogView.findViewById(R.id.exerciseCategorySpinner);
        EditText caloriesInput = dialogView.findViewById(R.id.caloriesInput);
        EditText proteinInput = dialogView.findViewById(R.id.proteinInput);
        EditText carbsInput = dialogView.findViewById(R.id.carbsInput);
        EditText fatInput = dialogView.findViewById(R.id.fatInput);
        EditText ingredientsInput = dialogView.findViewById(R.id.ingredientsInput);
        EditText preparationInput = dialogView.findViewById(R.id.preparationInput);
        EditText healthBenefitsInput = dialogView.findViewById(R.id.healthBenefitsInput);
        ImageView nutritionImageView = dialogView.findViewById(R.id.nutritionImageView);
        Button selectImageButton = dialogView.findViewById(R.id.selectImageButton);
        LinearProgressIndicator imageUploadProgress = dialogView.findViewById(R.id.imageUploadProgress);
        
        // Setup meal category spinner
        ArrayAdapter<CharSequence> mealAdapter = ArrayAdapter.createFromResource(
            requireContext(),
            R.array.meal_categories_no_all,
            android.R.layout.simple_spinner_item
        );
        mealAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        mealCategorySpinner.setAdapter(mealAdapter);
        
        // Setup exercise category spinner
        List<String> exerciseItems = new ArrayList<>();
        exerciseItems.add("All"); // Default
        for (FirebaseCategory category : exerciseCategories) {
            exerciseItems.add(category.getName());
        }
        
        ArrayAdapter<String> exerciseAdapter = new ArrayAdapter<>(
            requireContext(),
            android.R.layout.simple_spinner_item,
            exerciseItems
        );
        exerciseAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        exerciseCategorySpinner.setAdapter(exerciseAdapter);
        
        // Set values if editing an existing item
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
                Glide.with(requireContext())
                    .load(nutrition.getImageUrl())
                    .into(nutritionImageView);
                tempImageUrl = nutrition.getImageUrl();
            }
        }
        
        // Setup image selection
        selectImageButton.setOnClickListener(v -> imagePickerLauncher.launch("image/*"));
        
        // Create and show dialog
        AlertDialog dialog = builder.create();
        dialog.setTitle(nutrition == null ? "Add Nutrition Item" : "Edit Nutrition Item");
        
        // Set dialog buttons
        dialog.setButton(AlertDialog.BUTTON_POSITIVE, "Save", (dialogInterface, i) -> {
            // Validation
            String name = nameInput.getText().toString().trim();
            String description = descriptionInput.getText().toString().trim();
            String mealCategory = mealCategorySpinner.getSelectedItem().toString();
            String exerciseCategory = exerciseCategorySpinner.getSelectedItem().toString();
            
            if (name.isEmpty()) {
                Toast.makeText(getContext(), "Please enter a name", Toast.LENGTH_SHORT).show();
                return;
            }
            
            // Parse numerical inputs (with defaults of 0)
            int calories = parseIntWithDefault(caloriesInput.getText().toString(), 0);
            int protein = parseIntWithDefault(proteinInput.getText().toString(), 0);
            int carbs = parseIntWithDefault(carbsInput.getText().toString(), 0);
            int fat = parseIntWithDefault(fatInput.getText().toString(), 0);
            
            String ingredients = ingredientsInput.getText().toString().trim();
            String preparation = preparationInput.getText().toString().trim();
            String healthBenefits = healthBenefitsInput.getText().toString().trim();
            
            // If we have a new image selected, upload it first
            if (selectedImageUri != null) {
                imageUploadProgress.setVisibility(View.VISIBLE);
                
                cloudinaryHelper.uploadImage(selectedImageUri, new CloudinaryHelper.OnImageUploadListener() {
                    @Override
                    public void onSuccess(String imageUrl) {
                        if (getActivity() != null) {
                            getActivity().runOnUiThread(() -> {
                                saveNutrition(dialog, nutrition, name, description, mealCategory, exerciseCategory,
                                             calories, protein, carbs, fat, ingredients, preparation,
                                             healthBenefits, imageUrl);
                            });
                        }
                    }
                    
                    @Override
                    public void onFailure(String errorMessage) {
                        if (getActivity() != null) {
                            getActivity().runOnUiThread(() -> {
                                imageUploadProgress.setVisibility(View.GONE);
                                Toast.makeText(getContext(), "Failed to upload image: " + errorMessage, Toast.LENGTH_SHORT).show();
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
            } else {
                // No new image, use existing URL or null
                saveNutrition(dialog, nutrition, name, description, mealCategory, exerciseCategory,
                             calories, protein, carbs, fat, ingredients, preparation,
                             healthBenefits, tempImageUrl);
            }
        });
        
        dialog.setButton(AlertDialog.BUTTON_NEGATIVE, "Cancel", (dialogInterface, i) -> {
            dialog.dismiss();
        });
        
        dialog.show();
    }
    
    private int parseIntWithDefault(String value, int defaultValue) {
        if (value == null || value.isEmpty()) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return defaultValue;
        }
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
                            dialog.dismiss();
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
                            dialog.dismiss();
                            Toast.makeText(getContext(), "Failed to update nutrition: " + errorMessage, Toast.LENGTH_SHORT).show();
                        });
                    }
                }
            });
        }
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
     * Adapter for nutrition items in the nutritionist interface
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
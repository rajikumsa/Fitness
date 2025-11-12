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
import com.arsiuniversity.fitness.adapters.NutritionAdapter;
import com.arsiuniversity.fitness.model.FirebaseNutrition;
import com.arsiuniversity.fitness.utils.EthiopianNutritionSeeder;
import com.arsiuniversity.fitness.utils.FirebaseHelper;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.progressindicator.CircularProgressIndicator;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class NutritionFragment extends Fragment {
    private static final String TAG = "NutritionFragment";

    private RecyclerView nutritionRecyclerView;
    private TextView emptyStateTextView;
    private CircularProgressIndicator progressIndicator;
    private ChipGroup mealTypeChipGroup;
    private ChipGroup exerciseCategoryChipGroup;
    private Chip allCategoryChip;
    private Chip strengthChip;
    private Chip heartChip;
    private Chip obesityChip;
    private Chip yogaChip;
    private Chip breakfastChip;
    private Chip lunchChip;
    private Chip dinnerChip;
    private Chip snackChip;
    private Chip supplementChip;

    private NutritionAdapter nutritionAdapter;
    private List<FirebaseNutrition> allNutritionItems = new ArrayList<>();
    private FirebaseHelper firebaseHelper;

    // Current filters
    private String currentExerciseCategory = "All";
    private Set<String> selectedMealTypes = new HashSet<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_nutrition, container, false);
        
        // Initialize views
        nutritionRecyclerView = view.findViewById(R.id.nutritionRecyclerView);
        emptyStateTextView = view.findViewById(R.id.emptyStateTextView);
        progressIndicator = view.findViewById(R.id.progressIndicator);
        
        // Initialize chip groups
        mealTypeChipGroup = view.findViewById(R.id.mealTypeChipGroup);
        exerciseCategoryChipGroup = view.findViewById(R.id.exerciseCategoryChipGroup);
        
        // Initialize individual chips
        allCategoryChip = view.findViewById(R.id.allCategoryChip);
        strengthChip = view.findViewById(R.id.strengthChip);
        heartChip = view.findViewById(R.id.heartChip);
        obesityChip = view.findViewById(R.id.obesityChip);
        yogaChip = view.findViewById(R.id.yogaChip);
        breakfastChip = view.findViewById(R.id.breakfastChip);
        lunchChip = view.findViewById(R.id.lunchChip);
        dinnerChip = view.findViewById(R.id.dinnerChip);
        snackChip = view.findViewById(R.id.snackChip);
        supplementChip = view.findViewById(R.id.supplementChip);
        
        // Initialize Firebase helper
        firebaseHelper = FirebaseHelper.getInstance();
        
        // Set up RecyclerView
        nutritionAdapter = new NutritionAdapter(new ArrayList<>());
        nutritionRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        nutritionRecyclerView.setAdapter(nutritionAdapter);
        
        // Set up chip listeners
        setupChipListeners();
        
        // Load nutrition data
        loadNutritionData();
        
        return view;
    }
    
    private void setupChipListeners() {
        // Exercise category chips
        exerciseCategoryChipGroup.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.allCategoryChip) {
                currentExerciseCategory = "All";
            } else if (checkedId == R.id.strengthChip) {
                currentExerciseCategory = "Strength";
            } else if (checkedId == R.id.heartChip) {
                currentExerciseCategory = "Heart";
            } else if (checkedId == R.id.obesityChip) {
                currentExerciseCategory = "Obesity";
            } else if (checkedId == R.id.yogaChip) {
                currentExerciseCategory = "Yoga";
            }
            
            applyFilters();
        });
        
        // Meal type chips
        mealTypeChipGroup.setOnCheckedChangeListener((group, checkedId) -> {
            selectedMealTypes.clear();
            
            if (breakfastChip.isChecked()) selectedMealTypes.add("breakfast");
            if (lunchChip.isChecked()) selectedMealTypes.add("lunch");
            if (dinnerChip.isChecked()) selectedMealTypes.add("dinner");
            if (snackChip.isChecked()) selectedMealTypes.add("snack");
            if (supplementChip.isChecked()) selectedMealTypes.add("supplement");
            
            applyFilters();
        });
    }
    
    private void loadNutritionData() {
        progressIndicator.setVisibility(View.VISIBLE);
        
        firebaseHelper.getAllNutrition(new FirebaseHelper.OnNutritionListLoadedListener() {
            @Override
            public void onNutritionListLoaded(List<FirebaseNutrition> nutritionList) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        // Check if we have nutrition data, if not, seed with Ethiopian foods
                        if (nutritionList == null || nutritionList.isEmpty()) {
                            seedEthiopianNutritionData();
                            return;
                        }
                        
                        progressIndicator.setVisibility(View.GONE);
                        
                        allNutritionItems.clear();
                        allNutritionItems.addAll(nutritionList);
                        
                        Log.d(TAG, "Loaded " + nutritionList.size() + " nutrition items");
                        
                        // Apply current filters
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
                        Toast.makeText(getContext(), "Failed to load nutrition data: " + errorMessage, 
                            Toast.LENGTH_SHORT).show();
                    });
                }
            }
        });
    }
    
    /**
     * Seeds the database with Ethiopian nutrition data if it's empty
     */
    private void seedEthiopianNutritionData() {
        Log.d(TAG, "Seeding Ethiopian nutrition data");
        EthiopianNutritionSeeder.seedEthiopianNutrition(firebaseHelper, new FirebaseHelper.OnActionListener() {
            @Override
            public void onSuccess() {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        // Load the newly seeded data
                        loadNutritionData();
                        Toast.makeText(getContext(), "Added Ethiopian nutrition recommendations", Toast.LENGTH_SHORT).show();
                    });
                }
            }

            @Override
            public void onFailure(String errorMessage) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        progressIndicator.setVisibility(View.GONE);
                        showEmptyState("Failed to load nutrition data");
                        Toast.makeText(getContext(), "Failed to add nutrition data: " + errorMessage, 
                            Toast.LENGTH_SHORT).show();
                    });
                }
            }
        });
    }
    
    private void applyFilters() {
        List<FirebaseNutrition> filteredList = new ArrayList<>();
        
        for (FirebaseNutrition nutrition : allNutritionItems) {
            // Filter by exercise category
            boolean matchesExerciseCategory = currentExerciseCategory.equals("All") || 
                                             nutrition.getExerciseCategory() == null ||
                                             nutrition.getExerciseCategory().equals("All") ||
                                             nutrition.getExerciseCategory().equals(currentExerciseCategory);
            
            // Filter by meal type
            boolean matchesMealType = selectedMealTypes.isEmpty() || 
                                     (nutrition.getCategory() != null && 
                                      selectedMealTypes.contains(nutrition.getCategory().toLowerCase()));
            
            if (matchesExerciseCategory && matchesMealType) {
                filteredList.add(nutrition);
            }
        }
        
        // Update UI
        if (filteredList.isEmpty()) {
            showEmptyState("No nutrition recommendations found for these filters");
        } else {
            hideEmptyState();
            nutritionAdapter.setNutritionList(filteredList);
        }
        
        Log.d(TAG, "Applied filters: Exercise Category=" + currentExerciseCategory + 
              ", Meal Types=" + selectedMealTypes + ", Results=" + filteredList.size());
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

    /**
     * Apply external filters to the nutrition list
     * @param args Bundle containing filter parameters
     */
    public void applyFilters(Bundle args) {
        if (args == null) return;
        
        // Check if we should filter by exercise category
        if (args.containsKey("exerciseCategory")) {
            String category = args.getString("exerciseCategory");
            
            // Find and select the appropriate chip
            if ("Strength".equalsIgnoreCase(category)) {
                strengthChip.setChecked(true);
            } else if ("Heart".equalsIgnoreCase(category)) {
                heartChip.setChecked(true);
            } else if ("Obesity".equalsIgnoreCase(category)) {
                obesityChip.setChecked(true);
            } else if ("Yoga".equalsIgnoreCase(category)) {
                yogaChip.setChecked(true);
            } else {
                // Default to "All" if we don't recognize the category
                allCategoryChip.setChecked(true);
            }
        }
    }
} 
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
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.arsiuniversity.fitness.R;
import com.arsiuniversity.fitness.model.FirebaseCategory;
import com.arsiuniversity.fitness.utils.CloudinaryHelper;
import com.arsiuniversity.fitness.utils.FirebaseHelper;
import com.bumptech.glide.Glide;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class CategoryManagementFragment extends Fragment implements CategoryAdapter.CategoryActionListener {

    private static final int PICK_IMAGE_REQUEST = 1;

    private RecyclerView categoriesRecyclerView;
    private FloatingActionButton addCategoryFab;
    private EditText searchInput;
    private CircularProgressIndicator progressIndicator;

    private FirebaseHelper firebaseHelper;
    private CategoryAdapter categoryAdapter;
    private List<FirebaseCategory> categories = new ArrayList<>();
    private List<FirebaseCategory> filteredCategories = new ArrayList<>();

    // Dialog views
    private ImageView categoryIconView;
    private LinearProgressIndicator iconUploadProgress;
    private Uri selectedIconUri;
    private String uploadedIconUrl;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_category_management, container, false);
        
        // Initialize Firebase helper
        firebaseHelper = FirebaseHelper.getInstance();
        
        // Initialize views
        categoriesRecyclerView = view.findViewById(R.id.categoriesRecyclerView);
        addCategoryFab = view.findViewById(R.id.addCategoryFab);
        searchInput = view.findViewById(R.id.searchInput);
        progressIndicator = view.findViewById(R.id.progressIndicator);
        
        // Set up RecyclerView
        categoryAdapter = new CategoryAdapter(filteredCategories, this);
        categoriesRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        categoriesRecyclerView.setAdapter(categoryAdapter);
        
        // Set up FAB
        addCategoryFab.setOnClickListener(v -> showCategoryDialog(null));
        
        // Set up search
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                filterCategories(s.toString());
            }
        });
        
        // Load data
        loadCategories();
        
        return view;
    }
    
    private void loadCategories() {
        progressIndicator.setVisibility(View.VISIBLE);
        
        firebaseHelper.getAllCategories(new FirebaseHelper.OnCategoriesLoadedListener() {
            @Override
            public void onCategoriesLoaded(List<FirebaseCategory> categoriesList) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        progressIndicator.setVisibility(View.GONE);
                        categories.clear();
                        categories.addAll(categoriesList);
                        
                        // Apply current filter
                        filterCategories(searchInput.getText().toString());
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
    
    private void filterCategories(String query) {
        filteredCategories.clear();
        
        // Filter by search query
        for (FirebaseCategory category : categories) {
            if (query.isEmpty() || 
                category.getName().toLowerCase(Locale.getDefault()).contains(query.toLowerCase(Locale.getDefault())) ||
                category.getDescription().toLowerCase(Locale.getDefault()).contains(query.toLowerCase(Locale.getDefault()))) {
                filteredCategories.add(category);
            }
        }
        
        categoryAdapter.notifyDataSetChanged();
    }
    
    private void showCategoryDialog(FirebaseCategory category) {
        // Reset upload related variables
        selectedIconUri = null;
        uploadedIconUrl = null;
        
        // Create dialog
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_category, null);
        builder.setView(dialogView);
        
        // Initialize dialog views
        TextInputLayout nameLayout = dialogView.findViewById(R.id.nameLayout);
        TextInputLayout descriptionLayout = dialogView.findViewById(R.id.descriptionLayout);
        Button saveButton = dialogView.findViewById(R.id.saveButton);
        Button cancelButton = dialogView.findViewById(R.id.cancelButton);
        Button selectIconButton = dialogView.findViewById(R.id.selectIconButton);
        categoryIconView = dialogView.findViewById(R.id.categoryIcon);
        iconUploadProgress = dialogView.findViewById(R.id.iconUploadProgress);
        
        EditText nameInput = nameLayout.getEditText();
        EditText descriptionInput = descriptionLayout.getEditText();
        
        // Set dialog title
        dialogView.findViewById(R.id.dialogTitle).setVisibility(View.VISIBLE);
        ((android.widget.TextView) dialogView.findViewById(R.id.dialogTitle))
            .setText(category == null ? R.string.add_category : R.string.edit_category);
        
        // Fill in existing data if editing
        if (category != null) {
            nameInput.setText(category.getName());
            descriptionInput.setText(category.getDescription());
            
            if (category.getIconUrl() != null && !category.getIconUrl().isEmpty()) {
                uploadedIconUrl = category.getIconUrl();
                Glide.with(requireContext())
                        .load(category.getIconUrl())
                        .placeholder(R.drawable.ic_exercise)
                        .into(categoryIconView);
            }
        }
        
        // Set up select icon button
        selectIconButton.setOnClickListener(v -> {
            Intent intent = new Intent();
            intent.setType("image/*");
            intent.setAction(Intent.ACTION_GET_CONTENT);
            startActivityForResult(Intent.createChooser(intent, "Select Category Icon"), PICK_IMAGE_REQUEST);
        });
        
        // Create and show dialog
        AlertDialog dialog = builder.create();
        dialog.show();
        
        // Set up button click listeners
        cancelButton.setOnClickListener(v -> dialog.dismiss());
        
        saveButton.setOnClickListener(v -> {
            // Validate inputs
            String name = nameInput.getText().toString().trim();
            String description = descriptionInput.getText().toString().trim();
            
            if (name.isEmpty()) {
                nameLayout.setError("Category name is required");
                return;
            } else {
                nameLayout.setError(null);
            }
            
            if (description.isEmpty()) {
                descriptionLayout.setError("Description is required");
                return;
            } else {
                descriptionLayout.setError(null);
            }
            
            // Check if icon is selected and not yet uploaded
            if (selectedIconUri != null && uploadedIconUrl == null) {
                // Upload image first
                uploadCategoryIcon(dialog, category, name, description);
                return;
            }
            
            // Save the category
            saveCategory(dialog, category, name, description, uploadedIconUrl);
        });
    }
    
    private void uploadCategoryIcon(AlertDialog dialog, FirebaseCategory category, String name, String description) {
        if (getContext() == null || selectedIconUri == null) {
            return;
        }
        
        iconUploadProgress.setVisibility(View.VISIBLE);
        
        try {
            // Make sure CloudinaryHelper is initialized
            CloudinaryHelper.initialize(requireContext());
            
            // Use the singleton instance and the new method signature
            CloudinaryHelper.getInstance().uploadImage(selectedIconUri, "categories", new CloudinaryHelper.UploadListener() {
                @Override
                public void onSuccess(String publicId, String url, Map<String, Object> metadata) {
                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            iconUploadProgress.setVisibility(View.GONE);
                            uploadedIconUrl = url;
                            saveCategory(dialog, category, name, description, url);
                        });
                    }
                }

                @Override
                public void onFailure(String error) {
                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            iconUploadProgress.setVisibility(View.GONE);
                            Toast.makeText(getContext(), "Failed to upload icon: " + error, Toast.LENGTH_SHORT).show();
                        });
                    }
                }

                @Override
                public void onProgress(int progress) {
                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> iconUploadProgress.setProgress(progress));
                    }
                }
            });
        } catch (Exception e) {
            Log.e("CategoryManagement", "Error uploading image: " + e.getMessage());
            Toast.makeText(getContext(), "Error uploading image: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            iconUploadProgress.setVisibility(View.GONE);
        }
    }
    
    private void saveCategory(AlertDialog dialog, FirebaseCategory category, String name, String description, String iconUrl) {
        progressIndicator.setVisibility(View.VISIBLE);
        
        if (category == null) {
            // Create new category
            FirebaseCategory newCategory = new FirebaseCategory(name, description, iconUrl);
            
            // Save to Firebase
            firebaseHelper.addCategory(newCategory, new FirebaseHelper.OnCategoryActionListener() {
                @Override
                public void onSuccess(FirebaseCategory savedCategory) {
                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            progressIndicator.setVisibility(View.GONE);
                            dialog.dismiss();
                            
                            // Add to list and refresh
                            categories.add(savedCategory);
                            filterCategories(searchInput.getText().toString());
                            
                            Toast.makeText(getContext(), "Category added successfully", 
                                Toast.LENGTH_SHORT).show();
                        });
                    }
                }

                @Override
                public void onFailure(String errorMessage) {
                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            progressIndicator.setVisibility(View.GONE);
                            Toast.makeText(getContext(), "Failed to add category: " + errorMessage, 
                                Toast.LENGTH_SHORT).show();
                        });
                    }
                }
            });
        } else {
            // Update existing category
            category.setName(name);
            category.setDescription(description);
            if (iconUrl != null) {
                category.setIconUrl(iconUrl);
            }
            category.updateTimestamp();
            
            // Save to Firebase
            firebaseHelper.updateCategory(category, new FirebaseHelper.OnCategoryActionListener() {
                @Override
                public void onSuccess(FirebaseCategory updatedCategory) {
                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            progressIndicator.setVisibility(View.GONE);
                            dialog.dismiss();
                            
                            // Update in list and refresh
                            int index = categories.indexOf(category);
                            if (index != -1) {
                                categories.set(index, updatedCategory);
                                filterCategories(searchInput.getText().toString());
                            }
                            
                            Toast.makeText(getContext(), "Category updated successfully", 
                                Toast.LENGTH_SHORT).show();
                        });
                    }
                }

                @Override
                public void onFailure(String errorMessage) {
                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            progressIndicator.setVisibility(View.GONE);
                            Toast.makeText(getContext(), "Failed to update category: " + errorMessage, 
                                Toast.LENGTH_SHORT).show();
                        });
                    }
                }
            });
        }
    }
    
    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        
        if (requestCode == PICK_IMAGE_REQUEST && resultCode == Activity.RESULT_OK && data != null && data.getData() != null) {
            selectedIconUri = data.getData();
            
            if (categoryIconView != null) {
                Glide.with(requireContext())
                        .load(selectedIconUri)
                        .into(categoryIconView);
            }
        }
    }

    @Override
    public void onEditCategory(FirebaseCategory category) {
        showCategoryDialog(category);
    }

    @Override
    public void onDeleteCategory(FirebaseCategory category) {
        if (getContext() == null) {
            return;
        }
        
        new AlertDialog.Builder(getContext())
                .setTitle(R.string.confirm_delete)
                .setMessage("Are you sure you want to delete the '" + category.getName() + "' category?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    progressIndicator.setVisibility(View.VISIBLE);
                    
                    firebaseHelper.deleteCategory(category.getCategoryId(), new FirebaseHelper.OnActionListener() {
                        @Override
                        public void onSuccess() {
                            if (getActivity() != null) {
                                getActivity().runOnUiThread(() -> {
                                    progressIndicator.setVisibility(View.GONE);
                                    
                                    // Remove from list and refresh
                                    categories.remove(category);
                                    filterCategories(searchInput.getText().toString());
                                    
                                    Toast.makeText(getContext(), "Category deleted successfully", 
                                        Toast.LENGTH_SHORT).show();
                                });
                            }
                        }

                        @Override
                        public void onFailure(String errorMessage) {
                            if (getActivity() != null) {
                                getActivity().runOnUiThread(() -> {
                                    progressIndicator.setVisibility(View.GONE);
                                    Toast.makeText(getContext(), "Failed to delete category: " + errorMessage, 
                                        Toast.LENGTH_SHORT).show();
                                });
                            }
                        }
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
} 
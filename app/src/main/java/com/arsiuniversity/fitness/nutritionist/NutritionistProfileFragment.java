package com.arsiuniversity.fitness.nutritionist;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.ProgressBar;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.arsiuniversity.fitness.NutritionistActivity;
import com.arsiuniversity.fitness.R;
import com.arsiuniversity.fitness.model.NutritionistData;
import com.arsiuniversity.fitness.model.User;
import com.arsiuniversity.fitness.utils.CloudinaryHelper;
import com.arsiuniversity.fitness.utils.FirebaseHelper;
import com.arsiuniversity.fitness.utils.MediaUploadHelper;
import com.bumptech.glide.Glide;
import com.bumptech.glide.request.RequestOptions;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.imageview.ShapeableImageView;
import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class NutritionistProfileFragment extends Fragment {
    
    private static final String TAG = "NutritionistProfileFrag";
    private static final int REQUEST_PICK_IMAGE = 101;
    
    private TextView emailTextView;
    private EditText fullNameEditText;
    private EditText ageEditText;
    private EditText qualificationEditText;
    private EditText experienceEditText;
    private Button saveButton;
    private CircularProgressIndicator progressIndicator;
    private ShapeableImageView profileImageView;
    private FloatingActionButton changePhotoButton;
    private ProgressBar photoUploadProgress;
    
    private FirebaseHelper firebaseHelper;
    private MediaUploadHelper mediaUploadHelper;
    private User currentUser;
    private String currentProfileImageUrl;
    private String currentCloudinaryPublicId;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_nutritionist_profile, container, false);
        
        // Initialize Firebase helper
        firebaseHelper = FirebaseHelper.getInstance();
        mediaUploadHelper = new MediaUploadHelper(requireContext());
        
        // Initialize Cloudinary helper
        CloudinaryHelper.initialize(requireContext());
        
        // Initialize views
        emailTextView = view.findViewById(R.id.emailTextView);
        fullNameEditText = view.findViewById(R.id.fullNameEditText);
        ageEditText = view.findViewById(R.id.ageEditText);
        qualificationEditText = view.findViewById(R.id.qualificationEditText);
        experienceEditText = view.findViewById(R.id.experienceEditText);
        saveButton = view.findViewById(R.id.saveButton);
        progressIndicator = view.findViewById(R.id.progressIndicator);
        profileImageView = view.findViewById(R.id.profileImageView);
        changePhotoButton = view.findViewById(R.id.changePhotoButton);
        photoUploadProgress = view.findViewById(R.id.photoUploadProgress);
        
        // Setup image change button
        changePhotoButton.setOnClickListener(v -> {
            // Launch image picker
            Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
            startActivityForResult(intent, REQUEST_PICK_IMAGE);
        });
        
        // Load profile data
        loadProfileData();
        
        // Setup save button
        saveButton.setOnClickListener(v -> saveProfileData());
        
        return view;
    }
    
    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        
        if (requestCode == REQUEST_PICK_IMAGE && resultCode == Activity.RESULT_OK && data != null) {
            Uri selectedImageUri = data.getData();
            if (selectedImageUri != null) {
                uploadProfileImage(selectedImageUri);
            }
        }
    }
    
    private void uploadProfileImage(Uri imageUri) {
        // Show progress bar
        photoUploadProgress.setVisibility(View.VISIBLE);
        changePhotoButton.setVisibility(View.GONE);
        
        // Try to upload to Cloudinary first
        try {
            // Use Cloudinary for upload
            Log.d(TAG, "Attempting to upload to Cloudinary");
            CloudinaryHelper.getInstance().uploadImage(imageUri, "nutritionist_profiles", new CloudinaryHelper.UploadListener() {
                @Override
                public void onSuccess(String publicId, String url, Map<String, Object> metadata) {
                    if (isAdded()) {
                        requireActivity().runOnUiThread(() -> {
                            // Store the Cloudinary public ID for future reference
                            currentCloudinaryPublicId = publicId;
                            
                            // Update profile image URL in Firebase
                            updateProfileImage(url, publicId);
                            
                            // Load the new image
                            loadProfileImage(url);
                            
                            // Hide progress bar
                            photoUploadProgress.setVisibility(View.GONE);
                            changePhotoButton.setVisibility(View.VISIBLE);
                            
                            // Show success message
                            Toast.makeText(requireContext(), "Profile image updated via Cloudinary", Toast.LENGTH_SHORT).show();
                        });
                    }
                }

                @Override
                public void onFailure(String error) {
                    Log.e(TAG, "Cloudinary upload failed: " + error);
                    // Fall back to Firebase Storage
                    fallbackToFirebaseUpload(imageUri);
                }

                @Override
                public void onProgress(int progress) {
                    // Update progress if needed
                    Log.d(TAG, "Cloudinary upload progress: " + progress + "%");
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "Error initializing Cloudinary upload: " + e.getMessage());
            // Fall back to Firebase Storage
            fallbackToFirebaseUpload(imageUri);
        }
    }
    
    private void fallbackToFirebaseUpload(Uri imageUri) {
        Log.d(TAG, "Falling back to Firebase Storage upload");
        
        // Use Firebase Storage as fallback
        mediaUploadHelper.uploadUserMedia(imageUri, "image", new MediaUploadHelper.OnMediaUploadListener() {
            @Override
            public void onSuccess(String downloadUrl) {
                if (isAdded()) {
                    requireActivity().runOnUiThread(() -> {
                        // Update profile image URL in Firebase
                        updateProfileImage(downloadUrl, null);
                        
                        // Load the new image
                        loadProfileImage(downloadUrl);
                        
                        // Hide progress bar
                        photoUploadProgress.setVisibility(View.GONE);
                        changePhotoButton.setVisibility(View.VISIBLE);
                        
                        // Show success message
                        Toast.makeText(requireContext(), "Profile image updated via Firebase (fallback)", Toast.LENGTH_SHORT).show();
                    });
                }
            }

            @Override
            public void onFailure(String errorMessage) {
                if (isAdded()) {
                    requireActivity().runOnUiThread(() -> {
                        // Hide progress bar
                        photoUploadProgress.setVisibility(View.GONE);
                        changePhotoButton.setVisibility(View.VISIBLE);
                        
                        // Show error message
                        Toast.makeText(requireContext(), "Failed to upload image: " + errorMessage, Toast.LENGTH_SHORT).show();
                    });
                }
            }

            @Override
            public void onProgress(int percentComplete) {
                // Update progress if needed
                Log.d(TAG, "Firebase upload progress: " + percentComplete + "%");
            }
        });
    }
    
    private void updateProfileImage(String imageUrl, String cloudinaryPublicId) {
        if (firebaseHelper.getCurrentUser() == null) return;
        
        String userId = firebaseHelper.getCurrentUser().getUid();
        currentProfileImageUrl = imageUrl;
        
        // Create a map for the update
        Map<String, Object> updates = new HashMap<>();
        updates.put("profileImageUrl", imageUrl);
        
        // Add Cloudinary public ID if available
        if (cloudinaryPublicId != null) {
            updates.put("profileImageCloudinaryId", cloudinaryPublicId);
            currentCloudinaryPublicId = cloudinaryPublicId;
        }
        
        // Update the image URL in user document
        FirebaseFirestore.getInstance()
            .collection("users")
            .document(userId)
            .update(updates)
            .addOnSuccessListener(aVoid -> {
                // Update nutritionist document too with the same updates
                FirebaseFirestore.getInstance()
                    .collection("nutritionists")
                    .document(userId)
                    .update(updates);
                
                // Update the drawer header image
                updateDrawerHeaderImage();
            })
            .addOnFailureListener(e -> 
                Log.e(TAG, "Error updating profile image URL", e));
    }
    
    private void loadProfileImage(String imageUrl) {
        if (imageUrl != null && !imageUrl.isEmpty()) {
            // Load image with Glide
            Glide.with(this)
                .load(imageUrl)
                .apply(RequestOptions.centerCropTransform())
                .into(profileImageView);
        }
    }
    
    private void loadProfileData() {
        progressIndicator.setVisibility(View.VISIBLE);
        
        // Get the current user ID and fetch user data
        if (firebaseHelper.getCurrentUser() != null) {
            String userId = firebaseHelper.getCurrentUser().getUid();
            
            // Load user data from Firestore
            firebaseHelper.getUserData(userId, new FirebaseHelper.OnLoginListener() {
                @Override
                public void onSuccess(User user) {
                    if (getActivity() != null && isAdded()) {
                        currentUser = user;
                        emailTextView.setText(user.getEmail());
                        fullNameEditText.setText(user.getFullName());
                        ageEditText.setText(String.valueOf(user.getAge()));
                        
                        // Get profile image URL
                        currentProfileImageUrl = user.getProfileImageUrl();
                        if (currentProfileImageUrl != null && !currentProfileImageUrl.isEmpty()) {
                            loadProfileImage(currentProfileImageUrl);
                        }
                        
                        // Get Cloudinary public ID
                        currentCloudinaryPublicId = user.getProfileImageCloudinaryId();
                        
                        // Load nutritionist-specific data
                        loadNutritionistData(userId);
                    }
                }
                
                @Override
                public void onFailure(String errorMessage) {
                    if (getActivity() != null && isAdded()) {
                        progressIndicator.setVisibility(View.GONE);
                        Toast.makeText(getContext(), "Failed to load user data: " + errorMessage, 
                                Toast.LENGTH_SHORT).show();
                    }
                }
            });
        } else {
            progressIndicator.setVisibility(View.GONE);
            Toast.makeText(getContext(), "User not authenticated", Toast.LENGTH_SHORT).show();
        }
    }
    
    private void loadNutritionistData(String userId) {
        // Get nutritionist-specific data from 'nutritionists' collection
        FirebaseFirestore.getInstance().collection("nutritionists").document(userId)
            .get()
            .addOnSuccessListener(documentSnapshot -> {
                if (getActivity() != null && isAdded()) {
                    if (documentSnapshot.exists()) {
                        NutritionistData nutritionistData = documentSnapshot.toObject(NutritionistData.class);
                        if (nutritionistData != null) {
                            qualificationEditText.setText(nutritionistData.getQualification());
                            experienceEditText.setText(String.valueOf(nutritionistData.getExperience()));
                            
                            // If we didn't get the Cloudinary public ID from the user document, try the nutritionist document
                            if (currentCloudinaryPublicId == null) {
                                currentCloudinaryPublicId = documentSnapshot.getString("profileImageCloudinaryId");
                            }
                            
                            // If we didn't get the profile image URL from the user, try the nutritionist document
                            if ((currentProfileImageUrl == null || currentProfileImageUrl.isEmpty()) && 
                                    documentSnapshot.getString("profileImageUrl") != null) {
                                currentProfileImageUrl = documentSnapshot.getString("profileImageUrl");
                                loadProfileImage(currentProfileImageUrl);
                            }
                        }
                    }
                    progressIndicator.setVisibility(View.GONE);
                }
            })
            .addOnFailureListener(e -> {
                if (getActivity() != null && isAdded()) {
                    progressIndicator.setVisibility(View.GONE);
                    Toast.makeText(getContext(), "Failed to load nutritionist data: " + e.getMessage(), 
                            Toast.LENGTH_SHORT).show();
                }
            });
    }
    
    private void saveProfileData() {
        // Validate inputs
        String fullName = fullNameEditText.getText().toString().trim();
        String ageStr = ageEditText.getText().toString().trim();
        String qualification = qualificationEditText.getText().toString().trim();
        String experienceStr = experienceEditText.getText().toString().trim();
        
        if (fullName.isEmpty() || ageStr.isEmpty() || qualification.isEmpty() || experienceStr.isEmpty()) {
            Toast.makeText(getContext(), "All fields are required", Toast.LENGTH_SHORT).show();
            return;
        }
        
        int age;
        try {
            age = Integer.parseInt(ageStr);
            if (age < 18 || age > 120) {
                Toast.makeText(getContext(), "Please enter a valid age (18-120)", Toast.LENGTH_SHORT).show();
                return;
            }
        } catch (NumberFormatException e) {
            Toast.makeText(getContext(), "Please enter a valid age", Toast.LENGTH_SHORT).show();
            return;
        }
        
        int experience;
        try {
            experience = Integer.parseInt(experienceStr);
            if (experience < 0 || experience > 70) {
                Toast.makeText(getContext(), "Please enter a valid experience (0-70 years)", 
                        Toast.LENGTH_SHORT).show();
                return;
            }
        } catch (NumberFormatException e) {
            Toast.makeText(getContext(), "Please enter a valid experience in years", 
                    Toast.LENGTH_SHORT).show();
            return;
        }
        
        // Show progress
        progressIndicator.setVisibility(View.VISIBLE);
        saveButton.setEnabled(false);
        
        // Check if current user is available
        if (currentUser != null && firebaseHelper.getCurrentUser() != null) {
            String userId = firebaseHelper.getCurrentUser().getUid();
            
            // Update user properties
            currentUser.setFullName(fullName);
            currentUser.setAge(age);
            currentUser.setProfileImageUrl(currentProfileImageUrl);
            currentUser.setProfileImageCloudinaryId(currentCloudinaryPublicId);
            
            // Update user in Firestore
            FirebaseFirestore db = FirebaseFirestore.getInstance();
            db.collection("users").document(userId)
                .set(currentUser)
                .addOnSuccessListener(aVoid -> {
                    // Update nutritionist-specific data
                    Map<String, Object> nutritionistUpdates = new HashMap<>();
                    nutritionistUpdates.put("qualification", qualification);
                    nutritionistUpdates.put("experience", experience);
                    nutritionistUpdates.put("profileImageUrl", currentProfileImageUrl);
                    
                    if (currentCloudinaryPublicId != null) {
                        nutritionistUpdates.put("profileImageCloudinaryId", currentCloudinaryPublicId);
                    }
                    
                    db.collection("nutritionists").document(userId)
                        .update(nutritionistUpdates)
                        .addOnSuccessListener(aVoid2 -> {
                            if (getActivity() != null && isAdded()) {
                                progressIndicator.setVisibility(View.GONE);
                                saveButton.setEnabled(true);
                                Toast.makeText(getContext(), "Profile updated successfully", 
                                        Toast.LENGTH_SHORT).show();
                                
                                // Update drawer header
                                updateDrawerHeader();
                            }
                        })
                        .addOnFailureListener(e -> {
                            if (getActivity() != null && isAdded()) {
                                progressIndicator.setVisibility(View.GONE);
                                saveButton.setEnabled(true);
                                Toast.makeText(getContext(), "Failed to update nutritionist data: " + 
                                        e.getMessage(), Toast.LENGTH_SHORT).show();
                            }
                        });
                })
                .addOnFailureListener(e -> {
                    if (getActivity() != null && isAdded()) {
                        progressIndicator.setVisibility(View.GONE);
                        saveButton.setEnabled(true);
                        Toast.makeText(getContext(), "Failed to update user data: " + 
                                e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
        } else {
            progressIndicator.setVisibility(View.GONE);
            saveButton.setEnabled(true);
            Toast.makeText(getContext(), "User not authenticated", Toast.LENGTH_SHORT).show();
        }
    }
    
    private void updateDrawerHeader() {
        if (getActivity() instanceof NutritionistActivity) {
            NutritionistActivity activity = (NutritionistActivity) getActivity();
            String name = fullNameEditText.getText().toString().trim();
            String specialization = qualificationEditText.getText().toString().trim();
            activity.updateDrawerHeader(name, specialization, currentProfileImageUrl);
        }
    }
    
    private void updateDrawerHeaderImage() {
        if (getActivity() instanceof NutritionistActivity) {
            NutritionistActivity activity = (NutritionistActivity) getActivity();
            String name = fullNameEditText.getText().toString().trim();
            String specialization = qualificationEditText.getText().toString().trim();
            activity.updateDrawerHeader(name, specialization, currentProfileImageUrl);
        }
    }
}
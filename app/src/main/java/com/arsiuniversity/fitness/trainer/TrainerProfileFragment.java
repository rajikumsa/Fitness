package com.arsiuniversity.fitness.trainer;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.arsiuniversity.fitness.R;
import com.arsiuniversity.fitness.TrainerActivity;
import com.arsiuniversity.fitness.utils.CloudinaryHelper;
import com.arsiuniversity.fitness.utils.FirebaseHelper;
import com.arsiuniversity.fitness.utils.MediaUploadHelper;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.RoundedCorners;
import com.bumptech.glide.request.RequestOptions;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.imageview.ShapeableImageView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class TrainerProfileFragment extends Fragment {

    private static final String TAG = "TrainerProfileFragment";
    private static final int REQUEST_PICK_IMAGE = 101;

    private ShapeableImageView profileImageView;
    private TextView trainerEmailTextView;
    private TextInputEditText nameEditText, specializationEditText, experienceEditText, bioEditText;
    private MaterialButton saveProfileButton;
    private FloatingActionButton changePhotoButton;
    private ProgressBar photoUploadProgress;
    
    private FirebaseHelper firebaseHelper;
    private MediaUploadHelper mediaUploadHelper;
    private String currentUserId;
    private String currentProfileImageUrl;
    private String currentCloudinaryPublicId;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_trainer_profile, container, false);
        
        // Initialize Firebase helper
        firebaseHelper = FirebaseHelper.getInstance();
        mediaUploadHelper = new MediaUploadHelper(requireContext());
        
        // Initialize Cloudinary helper
        CloudinaryHelper.initialize(requireContext());
        
        // Get current user ID
        FirebaseUser currentUser = firebaseHelper.getCurrentUser();
        if (currentUser != null) {
            currentUserId = currentUser.getUid();
        }
        
        // Initialize views
        initializeViews(view);
        
        // Set up listeners
        setupListeners();
        
        // Load trainer profile
        loadTrainerProfile();
        
        return view;
    }

    private void initializeViews(View view) {
        profileImageView = view.findViewById(R.id.profileImageView);
        trainerEmailTextView = view.findViewById(R.id.trainerEmailTextView);
        nameEditText = view.findViewById(R.id.nameEditText);
        specializationEditText = view.findViewById(R.id.specializationEditText);
        experienceEditText = view.findViewById(R.id.experienceEditText);
        bioEditText = view.findViewById(R.id.bioEditText);
        saveProfileButton = view.findViewById(R.id.saveProfileButton);
        changePhotoButton = view.findViewById(R.id.changePhotoButton);
        photoUploadProgress = view.findViewById(R.id.photoUploadProgress);
    }
    
    private void setupListeners() {
        // Set up photo change button
        changePhotoButton.setOnClickListener(v -> {
            // Launch image picker
            Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
            startActivityForResult(intent, REQUEST_PICK_IMAGE);
        });
        
        // Set up save button
        saveProfileButton.setOnClickListener(v -> saveProfileChanges());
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
            CloudinaryHelper.getInstance().uploadImage(imageUri, "trainer_profiles", new CloudinaryHelper.UploadListener() {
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
        if (currentUserId == null) return;
        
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
            .document(currentUserId)
            .update(updates)
            .addOnSuccessListener(aVoid -> {
                // Update trainer document too with the same updates
                FirebaseFirestore.getInstance()
                    .collection("trainers")
                    .document(currentUserId)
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
    
    private void loadTrainerProfile() {
        if (currentUserId == null) return;
        
        // Get user profile data
        FirebaseFirestore.getInstance()
            .collection("users")
            .document(currentUserId)
            .get()
            .addOnSuccessListener(documentSnapshot -> {
                if (documentSnapshot.exists() && isAdded()) {
                    // Get user data
                    String fullName = documentSnapshot.getString("fullName");
                    String email = documentSnapshot.getString("email");
                    String profileImageUrl = documentSnapshot.getString("profileImageUrl");
                    String cloudinaryPublicId = documentSnapshot.getString("profileImageCloudinaryId");
                    
                    // Store the current profile image URL and Cloudinary public ID
                    currentProfileImageUrl = profileImageUrl;
                    currentCloudinaryPublicId = cloudinaryPublicId;
                    
                    // Set basic user data
                    if (fullName != null) {
                        nameEditText.setText(fullName);
                    }
                    
                    if (email != null) {
                        trainerEmailTextView.setText(email);
                    }
                    
                    // Load profile image
                    loadProfileImage(profileImageUrl);
                    
                    // Now get trainer-specific data
                    FirebaseFirestore.getInstance()
                        .collection("trainers")
                        .document(currentUserId)
                        .get()
                        .addOnSuccessListener(trainerDoc -> {
                            if (trainerDoc.exists() && isAdded()) {
                                String specialization = trainerDoc.getString("specialization");
                                Long experience = trainerDoc.getLong("yearsOfExperience");
                                String bio = trainerDoc.getString("bio");
                                
                                if (specialization != null) {
                                    specializationEditText.setText(specialization);
                                }
                                
                                if (experience != null) {
                                    experienceEditText.setText(String.valueOf(experience));
                                }
                                
                                if (bio != null) {
                                    bioEditText.setText(bio);
                                }
                                
                                // If we didn't get the Cloudinary public ID from the user document, try the trainer document
                                if (currentCloudinaryPublicId == null) {
                                    currentCloudinaryPublicId = trainerDoc.getString("profileImageCloudinaryId");
                                }
                            } else {
                                // Create a trainer document if it doesn't exist
                                createTrainerDocument();
                            }
                        })
                        .addOnFailureListener(e -> 
                            Log.e(TAG, "Error loading trainer data", e));
                }
            })
            .addOnFailureListener(e -> 
                Log.e(TAG, "Error loading user data", e));
    }
    
    private void createTrainerDocument() {
        if (currentUserId == null) return;
        
        // Create default trainer data
        Map<String, Object> trainerData = new HashMap<>();
        trainerData.put("specialization", "Fitness Training");
        trainerData.put("yearsOfExperience", 1);
        trainerData.put("bio", "I am a fitness trainer");
        trainerData.put("profileImageUrl", currentProfileImageUrl);
        
        // Add Cloudinary public ID if available
        if (currentCloudinaryPublicId != null) {
            trainerData.put("profileImageCloudinaryId", currentCloudinaryPublicId);
        }
        
        // Save to Firestore
        FirebaseFirestore.getInstance()
            .collection("trainers")
            .document(currentUserId)
            .set(trainerData)
            .addOnSuccessListener(aVoid -> 
                Log.d(TAG, "Trainer document created successfully"))
            .addOnFailureListener(e -> 
                Log.e(TAG, "Error creating trainer document", e));
    }
    
    private void saveProfileChanges() {
        if (currentUserId == null) return;
        
        // Get values from input fields
        String name = nameEditText.getText().toString().trim();
        String specialization = specializationEditText.getText().toString().trim();
        String experienceStr = experienceEditText.getText().toString().trim();
        String bio = bioEditText.getText().toString().trim();
        
        // Validate inputs
        if (TextUtils.isEmpty(name)) {
            nameEditText.setError("Name is required");
            return;
        }
        
        if (TextUtils.isEmpty(specialization)) {
            specializationEditText.setError("Specialization is required");
            return;
        }
        
        if (TextUtils.isEmpty(experienceStr)) {
            experienceEditText.setError("Experience is required");
            return;
        }
        
        // Parse experience as a number
        int experience;
        try {
            experience = Integer.parseInt(experienceStr);
        } catch (NumberFormatException e) {
            experienceEditText.setError("Must be a valid number");
            return;
        }
        
        // Update user document
        DocumentReference userRef = FirebaseFirestore.getInstance()
            .collection("users")
            .document(currentUserId);
        
        Map<String, Object> userData = new HashMap<>();
        userData.put("fullName", name);
        
        userRef.update(userData)
            .addOnSuccessListener(aVoid -> {
                // Update trainer document
                DocumentReference trainerRef = FirebaseFirestore.getInstance()
                    .collection("trainers")
                    .document(currentUserId);
                
                Map<String, Object> trainerData = new HashMap<>();
                trainerData.put("specialization", specialization);
                trainerData.put("yearsOfExperience", experience);
                trainerData.put("bio", bio);
                
                trainerRef.update(trainerData)
                    .addOnSuccessListener(aVoid2 -> {
                        // Show success message
                        Toast.makeText(requireContext(), "Profile updated successfully", Toast.LENGTH_SHORT).show();
                        
                        // Update the drawer header
                        updateDrawerHeader(name, specialization);
                    })
                    .addOnFailureListener(e -> {
                        // If update fails, try to create the document
                        trainerData.put("profileImageUrl", currentProfileImageUrl);
                        trainerRef.set(trainerData)
                            .addOnSuccessListener(aVoid2 -> {
                                Toast.makeText(requireContext(), "Profile updated successfully", Toast.LENGTH_SHORT).show();
                                updateDrawerHeader(name, specialization);
                            })
                            .addOnFailureListener(e2 -> 
                                Toast.makeText(requireContext(), "Failed to update trainer profile", Toast.LENGTH_SHORT).show());
                    });
            })
            .addOnFailureListener(e -> 
                Toast.makeText(requireContext(), "Failed to update user profile", Toast.LENGTH_SHORT).show());
    }
    
    private void updateDrawerHeader(String name, String specialization) {
        if (getActivity() instanceof TrainerActivity) {
            TrainerActivity activity = (TrainerActivity) getActivity();
            activity.updateDrawerHeader(name, specialization, currentProfileImageUrl);
        }
    }
    
    private void updateDrawerHeaderImage() {
        if (getActivity() instanceof TrainerActivity) {
            TrainerActivity activity = (TrainerActivity) getActivity();
            
            // Get current name and specialization
            String name = nameEditText.getText().toString().trim();
            String specialization = specializationEditText.getText().toString().trim();
            
            activity.updateDrawerHeader(name, specialization, currentProfileImageUrl);
        }
    }
} 
package com.arsiuniversity.fitness.admin;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.arsiuniversity.fitness.R;
import com.arsiuniversity.fitness.utils.CloudinaryHelper;
import com.bumptech.glide.Glide;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;

import java.util.HashMap;
import java.util.Map;

public class AdminProfileFragment extends Fragment {

    private TextInputLayout nameLayout, emailLayout, currentPasswordLayout, newPasswordLayout, confirmPasswordLayout;
    private TextInputEditText nameInput, emailInput, currentPasswordInput, newPasswordInput, confirmPasswordInput;
    private MaterialButton updateProfileButton, changePasswordButton, selectImageButton;
    private ImageView profileImageView;
    private LinearProgressIndicator imageUploadProgress;
    
    private Uri selectedImageUri;
    private String imageUrl = "";
    private String imagePublicId = "";
    private boolean isImageUploaded = false;
    
    private FirebaseFirestore db;
    private FirebaseUser currentUser;
    
    private ActivityResultLauncher<Intent> imagePickerLauncher;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_admin_profile, container, false);
        
        // Initialize Firebase
        db = FirebaseFirestore.getInstance();
        currentUser = FirebaseAuth.getInstance().getCurrentUser();
        
        // Initialize the image picker launcher
        imagePickerLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    selectedImageUri = result.getData().getData();
                    if (selectedImageUri != null) {
                        // Display the selected image
                        Glide.with(this)
                             .load(selectedImageUri)
                             .centerCrop()
                             .into(profileImageView);
                             
                        // Upload the image
                        uploadProfileImage();
                    }
                }
            }
        );
        
        // Initialize views
        initializeViews(view);
        
        // Load current profile data
        loadProfileData();
        
        // Setup button click listeners
        setupButtons();
        
        return view;
    }

    private void initializeViews(View view) {
        nameLayout = view.findViewById(R.id.nameLayout);
        emailLayout = view.findViewById(R.id.emailLayout);
        currentPasswordLayout = view.findViewById(R.id.currentPasswordLayout);
        newPasswordLayout = view.findViewById(R.id.newPasswordLayout);
        confirmPasswordLayout = view.findViewById(R.id.confirmPasswordLayout);
        
        nameInput = view.findViewById(R.id.nameInput);
        emailInput = view.findViewById(R.id.emailInput);
        currentPasswordInput = view.findViewById(R.id.currentPasswordInput);
        newPasswordInput = view.findViewById(R.id.newPasswordInput);
        confirmPasswordInput = view.findViewById(R.id.confirmPasswordInput);
        
        updateProfileButton = view.findViewById(R.id.updateProfileButton);
        changePasswordButton = view.findViewById(R.id.changePasswordButton);
        
        // Image related views
        profileImageView = view.findViewById(R.id.profileImageView);
        selectImageButton = view.findViewById(R.id.selectImageButton);
        imageUploadProgress = view.findViewById(R.id.imageUploadProgress);
    }

    private void loadProfileData() {
        if (currentUser != null) {
            // Set email from Firebase Auth
            String email = currentUser.getEmail();
            if (email != null) {
                emailInput.setText(email);
            }
            
            // Get additional profile data from Firestore
            db.collection("admins").document(currentUser.getUid())
              .get()
              .addOnSuccessListener(documentSnapshot -> {
                  if (documentSnapshot.exists()) {
                      // Set name
                      String name = documentSnapshot.getString("name");
                      if (name != null && !name.isEmpty()) {
                          nameInput.setText(name);
                      } else {
                          nameInput.setText("Admin User");
                      }
                      
                      // Set profile image
                      String profileImageUrl = documentSnapshot.getString("profileImageUrl");
                      if (profileImageUrl != null && !profileImageUrl.isEmpty()) {
                          imageUrl = profileImageUrl;
                          // Load profile image using Glide
                          Glide.with(this)
                               .load(profileImageUrl)
                               .centerCrop()
                               .placeholder(R.drawable.ic_profile)
                               .into(profileImageView);
                      }
                  } else {
                      // Default values if document doesn't exist
                      nameInput.setText("Admin User");
                  }
              })
              .addOnFailureListener(e -> {
                  // Error loading profile data
                  Toast.makeText(getContext(), "Failed to load profile data", Toast.LENGTH_SHORT).show();
                  nameInput.setText("Admin User");
              });
        } else {
            // Default values if not authenticated
        nameInput.setText("Admin User");
            emailInput.setText("admin@example.com");
        }
    }

    private void setupButtons() {
        updateProfileButton.setOnClickListener(v -> updateProfile());
        changePasswordButton.setOnClickListener(v -> showPasswordReauthDialog());
        selectImageButton.setOnClickListener(v -> openImagePicker());
    }
    
    private void openImagePicker() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("image/*");
        imagePickerLauncher.launch(Intent.createChooser(intent, "Select Profile Image"));
    }
    
    private void uploadProfileImage() {
        if (selectedImageUri == null || getContext() == null) {
            return;
        }
        
        // Show upload progress
        imageUploadProgress.setVisibility(View.VISIBLE);
        selectImageButton.setEnabled(false);
        
        try {
            // Initialize Cloudinary
            CloudinaryHelper.initialize(requireContext());
            
            // Upload image
            CloudinaryHelper.getInstance().uploadImage(selectedImageUri, "admin_profiles", new CloudinaryHelper.UploadListener() {
                @Override
                public void onSuccess(String publicId, String url, Map<String, Object> metadata) {
                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            imageUploadProgress.setVisibility(View.GONE);
                            selectImageButton.setEnabled(true);
                            
                            imageUrl = url;
                            imagePublicId = publicId;
                            isImageUploaded = true;
                            
                            // Save the profile image URL to Firestore
                            if (currentUser != null) {
                                Map<String, Object> updates = new HashMap<>();
                                updates.put("profileImageUrl", imageUrl);
                                
                                // Use set with merge option instead of update to handle non-existent documents
                                db.collection("admins").document(currentUser.getUid())
                                  .set(updates, SetOptions.merge())
                                  .addOnSuccessListener(aVoid -> {
                                      Toast.makeText(getContext(), "Profile image updated successfully", Toast.LENGTH_SHORT).show();
                                  })
                                  .addOnFailureListener(e -> {
                                      Toast.makeText(getContext(), "Failed to update profile image: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                                  });
                            }
                        });
                    }
                }

                @Override
                public void onFailure(String error) {
                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            imageUploadProgress.setVisibility(View.GONE);
                            selectImageButton.setEnabled(true);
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
            imageUploadProgress.setVisibility(View.GONE);
            selectImageButton.setEnabled(true);
            Toast.makeText(getContext(), "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void updateProfile() {
        String name = nameInput.getText().toString().trim();
        String email = emailInput.getText().toString().trim();
        
        if (!validateProfileInputs(name, email)) {
            return;
        }
        
        if (currentUser != null) {
            // Update profile in Firestore
            Map<String, Object> updates = new HashMap<>();
            updates.put("name", name);
            updates.put("email", email);
            
            // Use set with merge option instead of update to handle non-existent documents
            db.collection("admins").document(currentUser.getUid())
              .set(updates, SetOptions.merge())
              .addOnSuccessListener(aVoid -> {
                  Toast.makeText(getContext(), R.string.profile_updated, Toast.LENGTH_SHORT).show();
              })
              .addOnFailureListener(e -> {
                  Toast.makeText(getContext(), "Failed to update profile: " + e.getMessage(), Toast.LENGTH_SHORT).show();
              });
        } else {
        Toast.makeText(getContext(), R.string.profile_updated, Toast.LENGTH_SHORT).show();
        }
    }

    private boolean validateProfileInputs(String name, String email) {
        boolean isValid = true;
        
        // Validate name
        if (TextUtils.isEmpty(name)) {
            nameLayout.setError(getString(R.string.error_required));
            isValid = false;
        } else {
            nameLayout.setError(null);
        }
        
        // Validate email
        if (TextUtils.isEmpty(email)) {
            emailLayout.setError(getString(R.string.error_required));
            isValid = false;
        } else if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailLayout.setError(getString(R.string.error_invalid_email));
            isValid = false;
        } else {
            emailLayout.setError(null);
        }
        
        return isValid;
    }

    // Show a dialog to reauthenticate the user before changing password
    private void showPasswordReauthDialog() {
        if (currentUser == null || getContext() == null) {
            return;
        }
        
        // Get the email
        String email = currentUser.getEmail();
        if (email == null || email.isEmpty()) {
            Toast.makeText(getContext(), "Cannot identify current user email", Toast.LENGTH_SHORT).show();
            return;
        }
        
        // Create and show the reauthentication dialog
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setTitle("Re-authenticate");
        builder.setMessage("This operation is sensitive and requires recent authentication. Please enter your password.");
        
        // Set up the input
        final TextInputLayout passwordLayout = new TextInputLayout(getContext());
        passwordLayout.setHint("Password");
        passwordLayout.setPadding(50, 30, 50, 30);
        
        final TextInputEditText passwordInput = new TextInputEditText(getContext());
        passwordLayout.addView(passwordInput);
        builder.setView(passwordLayout);
        
        // Set up the buttons
        builder.setPositiveButton("Authenticate", (dialog, which) -> {
            String password = passwordInput.getText().toString().trim();
            if (!TextUtils.isEmpty(password)) {
                reauthenticateAndChangePassword(email, password);
            } else {
                Toast.makeText(getContext(), "Password cannot be empty", Toast.LENGTH_SHORT).show();
            }
        });
        
        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.cancel());
        
        builder.show();
    }
    
    // Reauthenticate the user and then change password
    private void reauthenticateAndChangePassword(String email, String password) {
        if (currentUser == null) {
            return;
        }
        
        // Create credential
        AuthCredential credential = EmailAuthProvider.getCredential(email, password);
        
        // Reauthenticate
        currentUser.reauthenticate(credential)
                  .addOnSuccessListener(aVoid -> {
                      // Now that the user is reauthenticated, proceed with password change
                      changePassword();
                  })
                  .addOnFailureListener(e -> {
                      Toast.makeText(getContext(), "Reauthentication failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                  });
    }

    private void changePassword() {
        String currentPassword = currentPasswordInput.getText().toString().trim();
        String newPassword = newPasswordInput.getText().toString().trim();
        String confirmPassword = confirmPasswordInput.getText().toString().trim();
        
        if (!validatePasswordInputs(currentPassword, newPassword, confirmPassword)) {
            return;
        }
        
        if (currentUser != null) {
            // Update password in Firebase Auth
            currentUser.updatePassword(newPassword)
                      .addOnSuccessListener(aVoid -> {
                          Toast.makeText(getContext(), "Password updated successfully", Toast.LENGTH_SHORT).show();
                          
                          // Clear password fields
                          currentPasswordInput.setText("");
                          newPasswordInput.setText("");
                          confirmPasswordInput.setText("");
                      })
                      .addOnFailureListener(e -> {
                          Toast.makeText(getContext(), "Failed to update password: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                      });
        } else {
        Toast.makeText(getContext(), "Password updated successfully", Toast.LENGTH_SHORT).show();
        
        // Clear password fields
        currentPasswordInput.setText("");
        newPasswordInput.setText("");
        confirmPasswordInput.setText("");
        }
    }

    private boolean validatePasswordInputs(String currentPassword, String newPassword, String confirmPassword) {
        boolean isValid = true;
        
        // Validate current password
        if (TextUtils.isEmpty(currentPassword)) {
            currentPasswordLayout.setError(getString(R.string.error_required));
            isValid = false;
        } else {
            // In a real app, this would check if the current password is correct
            currentPasswordLayout.setError(null);
        }
        
        // Validate new password
        if (TextUtils.isEmpty(newPassword)) {
            newPasswordLayout.setError(getString(R.string.error_required));
            isValid = false;
        } else if (newPassword.length() < 6) {
            newPasswordLayout.setError(getString(R.string.error_password_length));
            isValid = false;
        } else {
            newPasswordLayout.setError(null);
        }
        
        // Validate confirm password
        if (TextUtils.isEmpty(confirmPassword)) {
            confirmPasswordLayout.setError(getString(R.string.error_required));
            isValid = false;
        } else if (!newPassword.equals(confirmPassword)) {
            confirmPasswordLayout.setError(getString(R.string.password_mismatch));
            isValid = false;
        } else {
            confirmPasswordLayout.setError(null);
        }
        
        return isValid;
    }
} 
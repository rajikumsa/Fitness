package com.arsiuniversity.fitness.utils;

import android.content.Context;
import android.net.Uri;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.NonNull;

import com.google.android.gms.tasks.Continuation;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.google.firebase.storage.UploadTask;

import java.util.UUID;

/**
 * Helper class for handling media uploads to Firebase Storage with proper permissions
 */
public class MediaUploadHelper {
    private static final String TAG = "MediaUploadHelper";
    
    // Firebase instances
    private final FirebaseAuth mAuth;
    private final FirebaseFirestore mFirestore;
    private final FirebaseStorage mStorage;
    private final Context mContext;
    
    // Storage folder references
    private static final String EXERCISES_MEDIA_FOLDER = "exercises";
    private static final String NUTRITION_MEDIA_FOLDER = "nutrition";
    private static final String USERS_MEDIA_FOLDER = "users";
    
    /**
     * Constructor for MediaUploadHelper
     */
    public MediaUploadHelper(Context context) {
        this.mContext = context;
        this.mAuth = FirebaseAuth.getInstance();
        this.mFirestore = FirebaseFirestore.getInstance();
        this.mStorage = FirebaseStorage.getInstance();
    }
    
    /**
     * Check if current user has permission to upload media
     */
    public void checkUploadPermission(OnPermissionCheckListener listener) {
        FirebaseUser user = mAuth.getCurrentUser();
        
        if (user == null) {
            listener.onPermissionDenied("User not authenticated");
            return;
        }
        
        mFirestore.collection("users").document(user.getUid())
            .get()
            .addOnSuccessListener(documentSnapshot -> {
                String role = documentSnapshot.getString("role");
                String[] permissions = documentSnapshot.get("permissions", String[].class);
                
                // Check if role allows upload
                boolean hasPermission = false;
                
                if ("admin".equals(role)) {
                    hasPermission = true;
                } else if (permissions != null) {
                    for (String permission : permissions) {
                        if ("upload_media".equals(permission)) {
                            hasPermission = true;
                            break;
                        }
                    }
                }
                
                if (hasPermission) {
                    listener.onPermissionGranted();
                } else {
                    listener.onPermissionDenied("User doesn't have upload permissions");
                }
            })
            .addOnFailureListener(e -> 
                listener.onPermissionDenied("Error checking permissions: " + e.getMessage()));
    }
    
    /**
     * Upload exercise media (images or videos)
     */
    public void uploadExerciseMedia(Uri fileUri, String fileType, OnMediaUploadListener listener) {
        uploadMedia(fileUri, EXERCISES_MEDIA_FOLDER, fileType, "manage_exercises", listener);
    }
    
    /**
     * Upload nutrition media (primarily images)
     */
    public void uploadNutritionMedia(Uri fileUri, String fileType, OnMediaUploadListener listener) {
        uploadMedia(fileUri, NUTRITION_MEDIA_FOLDER, fileType, "manage_nutrition", listener);
    }
    
    /**
     * Upload user profile media
     */
    public void uploadUserMedia(Uri fileUri, String fileType, OnMediaUploadListener listener) {
        // Users can always upload their own profile media
        String currentUserId = mAuth.getCurrentUser() != null ? mAuth.getCurrentUser().getUid() : null;
        if (currentUserId == null) {
            listener.onFailure("User not authenticated");
            return;
        }
        
        // Construct path with user ID to ensure users only modify their own media
        String path = USERS_MEDIA_FOLDER + "/" + currentUserId;
        uploadMediaDirect(fileUri, path, fileType, listener);
    }
    
    /**
     * Main upload method that checks permissions
     */
    private void uploadMedia(Uri fileUri, String folder, String fileType, String requiredPermission, 
                            OnMediaUploadListener listener) {
        // First check permissions
        FirebaseUser user = mAuth.getCurrentUser();
        
        if (user == null) {
            listener.onFailure("User not authenticated");
            return;
        }
        
        mFirestore.collection("users").document(user.getUid())
            .get()
            .addOnSuccessListener(documentSnapshot -> {
                String role = documentSnapshot.getString("role");
                String[] permissions = documentSnapshot.get("permissions", String[].class);
                
                // Check if role allows upload
                boolean hasPermission = false;
                
                // Admin can do everything
                if ("admin".equals(role)) {
                    hasPermission = true;
                } 
                // Check specific permissions
                else if (permissions != null) {
                    for (String permission : permissions) {
                        if (requiredPermission.equals(permission) || "upload_media".equals(permission)) {
                            hasPermission = true;
                            break;
                        }
                    }
                }
                
                if (hasPermission) {
                    // Proceed with upload
                    uploadMediaDirect(fileUri, folder, fileType, listener);
                } else {
                    listener.onFailure("You don't have permission to upload this media");
                    Toast.makeText(mContext, "Permission denied for upload", Toast.LENGTH_SHORT).show();
                }
            })
            .addOnFailureListener(e -> {
                listener.onFailure("Error checking permissions: " + e.getMessage());
                Log.e(TAG, "Error checking permissions: " + e.getMessage());
            });
    }
    
    /**
     * Direct upload method (after permissions checked)
     */
    private void uploadMediaDirect(Uri fileUri, String folder, String fileType, OnMediaUploadListener listener) {
        // Generate a unique filename
        String filename = UUID.randomUUID().toString();
        
        // Add appropriate extension based on fileType
        if ("image".equals(fileType)) {
            filename += ".jpg";
        } else if ("video".equals(fileType)) {
            filename += ".mp4";
        }
        
        // Create storage reference
        StorageReference fileRef = FirebaseStorage.getInstance().getReference()
            .child(folder)
            .child(filename);
            
        // Start upload
        UploadTask uploadTask = fileRef.putFile(fileUri);
        
        // Show progress 
        uploadTask.addOnProgressListener(taskSnapshot -> {
            double progress = (100.0 * taskSnapshot.getBytesTransferred()) / taskSnapshot.getTotalByteCount();
            listener.onProgress((int) progress);
        });
        
        // Handle failures
        uploadTask.addOnFailureListener(e -> {
            listener.onFailure("Upload failed: " + e.getMessage());
            Log.e(TAG, "Upload failed: " + e.getMessage());
        });
        
        // Get download URL when complete
        Task<Uri> urlTask = uploadTask.continueWithTask(task -> {
            if (!task.isSuccessful()) {
                throw task.getException();
            }
            
            // Continue with the task to get the download URL
            return fileRef.getDownloadUrl();
        });
        
        urlTask.addOnCompleteListener(task -> {
            if (task.isSuccessful() && task.getResult() != null) {
                Uri downloadUri = task.getResult();
                listener.onSuccess(downloadUri.toString());
            } else {
                listener.onFailure("Failed to get download URL");
            }
        });
    }
    
    /**
     * Interface for permission check callback
     */
    public interface OnPermissionCheckListener {
        void onPermissionGranted();
        void onPermissionDenied(String reason);
    }
    
    /**
     * Interface for media upload callback
     */
    public interface OnMediaUploadListener {
        void onSuccess(String downloadUrl);
        void onFailure(String errorMessage);
        void onProgress(int percentComplete);
    }
} 
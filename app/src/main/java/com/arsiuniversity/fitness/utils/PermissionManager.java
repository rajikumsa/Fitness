package com.arsiuniversity.fitness.utils;

import android.app.AlertDialog;
import android.content.Context;
import android.util.Log;
import android.widget.Toast;

import com.arsiuniversity.fitness.model.User;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

/**
 * Utility class for checking and requesting permissions
 */
public class PermissionManager {
    private static final String TAG = "PermissionManager";
    
    private final Context context;
    private final FirebaseHelper firebaseHelper;
    
    public PermissionManager(Context context) {
        this.context = context;
        this.firebaseHelper = FirebaseHelper.getInstance();
        Log.d(TAG, "PermissionManager initialized");
    }
    
    /**
     * Check if the current user has the required permission
     * @param permission The permission to check
     * @param permissionListener Callback for the result
     */
    public void checkPermission(String permission, PermissionListener permissionListener) {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        
        if (currentUser == null) {
            Log.e(TAG, "checkPermission: User not authenticated");
            permissionListener.onPermissionDenied("User not authenticated");
            return;
        }
        
        Log.d(TAG, "Checking permission: " + permission + " for user: " + currentUser.getUid());
        
        firebaseHelper.checkUserPermission(permission, new FirebaseHelper.OnPermissionCheckListener() {
            @Override
            public void onPermissionCheckComplete(boolean hasPermission) {
                Log.d(TAG, "Permission check result for " + permission + ": " + hasPermission);
                if (hasPermission) {
                    permissionListener.onPermissionGranted();
                } else {
                    permissionListener.onPermissionDenied("You don't have permission to perform this action");
                }
            }
            
            @Override
            public void onPermissionCheckFailed(String errorMessage) {
                Log.e(TAG, "Permission check failed: " + errorMessage);
                permissionListener.onPermissionDenied(errorMessage);
            }
        });
    }
    
    /**
     * Show a permission denied dialog with an option to request access
     * @param featureName The name of the feature being accessed
     * @param permission The permission required
     * @param onRequestSent Callback when request is sent successfully
     */
    public void showPermissionRequestDialog(String featureName, String permission, Runnable onRequestSent) {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        
        if (currentUser == null || context == null) {
            Log.e(TAG, "showPermissionRequestDialog: User not authenticated or context is null");
            return;
        }
        
        Log.d(TAG, "Showing permission request dialog for: " + permission);
        
        // Get the current user's data
        FirebaseFirestore.getInstance().collection("users")
            .document(currentUser.getUid())
            .get()
            .addOnSuccessListener(document -> {
                if (document.exists()) {
                    String userName = document.getString("fullName");
                    String userEmail = document.getString("email");
                    String userRole = document.getString("role");
                    
                    Log.d(TAG, "User data for permission request - Name: " + userName + ", Role: " + userRole);
                    
                    // Create the permission request dialog
                    try {
                        new AlertDialog.Builder(context)
                            .setTitle("Permission Required")
                            .setMessage("You need permission to access " + featureName + ". Would you like to request this permission from an administrator?")
                            .setPositiveButton("Request Permission", (dialog, which) -> {
                                // Send permission request
                                sendPermissionRequest(
                                    currentUser.getUid(),
                                    userName != null ? userName : "Unknown User",
                                    userEmail != null ? userEmail : "Unknown Email",
                                    userRole != null ? userRole : "Unknown Role",
                                    permission,
                                    featureName,
                                    onRequestSent
                                );
                            })
                            .setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss())
                            .show();
                    } catch (Exception e) {
                        Log.e(TAG, "Error showing permission dialog: " + e.getMessage());
                        Toast.makeText(context, "Error showing permission dialog", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Log.e(TAG, "User document does not exist");
                }
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "Failed to get user data: " + e.getMessage());
            });
    }
    
    /**
     * Send a permission request to administrators
     */
    private void sendPermissionRequest(String userId, String userName, String userEmail, 
                                     String userRole, String permission, String featureName,
                                     Runnable onRequestSent) {
        Log.d(TAG, "Sending permission request for: " + permission);
        
        // Create a permission request document
        Map<String, Object> requestData = new HashMap<>();
        requestData.put("userId", userId);
        requestData.put("userName", userName);
        requestData.put("userEmail", userEmail);
        requestData.put("userRole", userRole);
        requestData.put("permission", permission);
        requestData.put("featureName", featureName);
        requestData.put("status", "pending");
        requestData.put("requestDate", System.currentTimeMillis());
        requestData.put("explanation", "Requested permission to access " + featureName);
        
        // Add the request to Firestore
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        DocumentReference requestRef = db.collection("permissionRequests").document();
        
        requestRef.set(requestData)
            .addOnSuccessListener(aVoid -> {
                Log.d(TAG, "Permission request sent successfully");
                Toast.makeText(context, 
                    "Permission request sent to administrators", 
                    Toast.LENGTH_LONG).show();
                
                if (onRequestSent != null) {
                    onRequestSent.run();
                }
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "Failed to send permission request: " + e.getMessage());
                Toast.makeText(context, 
                    "Failed to send permission request: " + e.getMessage(), 
                    Toast.LENGTH_SHORT).show();
            });
    }
    
    /**
     * Interface for permission check results
     */
    public interface PermissionListener {
        void onPermissionGranted();
        void onPermissionDenied(String reason);
    }
} 
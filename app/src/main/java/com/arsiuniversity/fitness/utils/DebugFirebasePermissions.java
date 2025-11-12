package com.arsiuniversity.fitness.utils;

import android.content.Context;
import android.util.Log;
import android.widget.Toast;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

/**
 * Helper class to debug Firebase permissions.
 * This class should be used ONLY for debugging and removed before release.
 */
public class DebugFirebasePermissions {
    private static final String TAG = "FirebaseDebug";
    private final Context context;
    private final FirebaseFirestore db;
    private final FirebaseAuth auth;

    public DebugFirebasePermissions(Context context) {
        this.context = context;
        this.db = FirebaseFirestore.getInstance();
        this.auth = FirebaseAuth.getInstance();
    }

    /**
     * Prints the current user's authentication info to logs
     */
    public void debugAuthState() {
        FirebaseUser user = auth.getCurrentUser();
        if (user != null) {
            Log.d(TAG, "User is authenticated: " + user.getUid());
            Log.d(TAG, "Email: " + user.getEmail());
            Log.d(TAG, "Email verified: " + user.isEmailVerified());
            
            user.getIdToken(false).addOnSuccessListener(result -> {
                Log.d(TAG, "Token: " + result.getToken());
                Toast.makeText(context, "User authenticated with token", Toast.LENGTH_SHORT).show();
            }).addOnFailureListener(e -> {
                Log.e(TAG, "Could not get token: " + e.getMessage());
                Toast.makeText(context, "Failed to get auth token", Toast.LENGTH_SHORT).show();
            });
        } else {
            Log.d(TAG, "User is NOT authenticated");
            Toast.makeText(context, "User is NOT authenticated", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * Tests reading from various collections to debug permissions
     */
    public void testCollectionAccess() {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) {
            Log.e(TAG, "Cannot test permissions - user not authenticated");
            Toast.makeText(context, "Cannot test - not authenticated", Toast.LENGTH_SHORT).show();
            return;
        }

        // Test users collection
        db.collection("users").document(user.getUid()).get()
            .addOnSuccessListener(this::logDocumentSuccess)
            .addOnFailureListener(e -> logFailure("users/" + user.getUid(), e));

        // Test users collection (listing)
        db.collection("users").limit(1).get()
            .addOnSuccessListener(result -> Log.d(TAG, "users collection access: SUCCESS - count: " + result.size()))
            .addOnFailureListener(e -> logFailure("users (listing)", e));

        // Test statistics collection
        db.collection("statistics").limit(1).get()
            .addOnSuccessListener(result -> Log.d(TAG, "statistics collection access: SUCCESS - count: " + result.size()))
            .addOnFailureListener(e -> logFailure("statistics", e));

        // Test categories collection
        db.collection("categories").limit(1).get()
            .addOnSuccessListener(result -> Log.d(TAG, "categories collection access: SUCCESS - count: " + result.size()))
            .addOnFailureListener(e -> logFailure("categories", e));

        // Test exercises collection
        db.collection("exercises").limit(1).get()
            .addOnSuccessListener(result -> Log.d(TAG, "exercises collection access: SUCCESS - count: " + result.size()))
            .addOnFailureListener(e -> logFailure("exercises", e));
    }

    private void logDocumentSuccess(DocumentSnapshot document) {
        if (document.exists()) {
            Log.d(TAG, document.getReference().getPath() + " access: SUCCESS - document exists");
        } else {
            Log.d(TAG, document.getReference().getPath() + " access: SUCCESS - document does not exist");
        }
    }

    private void logFailure(String collection, Exception e) {
        Log.e(TAG, collection + " access: FAILURE - " + e.getMessage());
        Toast.makeText(context, "Failed to access " + collection, Toast.LENGTH_SHORT).show();
    }
} 
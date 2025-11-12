package com.arsiuniversity.fitness.admin;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.arsiuniversity.fitness.R;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.Query;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class PermissionRequestsFragment extends Fragment {
    
    private RecyclerView recyclerView;
    private ProgressBar progressBar;
    private TextView emptyView;
    private PermissionRequestAdapter adapter;
    private List<PermissionRequest> permissionRequests = new ArrayList<>();
    
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_permission_requests, container, false);
        
        recyclerView = view.findViewById(R.id.requestsRecyclerView);
        progressBar = view.findViewById(R.id.progressIndicator);
        emptyView = view.findViewById(R.id.emptyStateTextView);
        
        // Set up RecyclerView
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new PermissionRequestAdapter(permissionRequests);
        recyclerView.setAdapter(adapter);
        
        // Load permission requests
        loadPermissionRequests();
        
        return view;
    }
    
    @Override
    public void onStart() {
        super.onStart();
        // Show a helpful message about permissions the first time
        try {
            boolean firstUse = requireContext().getSharedPreferences("permission_prefs", 0)
                    .getBoolean("first_use_permission_requests", true);
            if (firstUse) {
                Toast.makeText(getContext(), 
                    "Showing pending permission requests from trainers and nutritionists", 
                    Toast.LENGTH_LONG).show();
                requireContext().getSharedPreferences("permission_prefs", 0)
                    .edit()
                    .putBoolean("first_use_permission_requests", false)
                    .apply();
            }
        } catch (Exception e) {
            // Ignore preference errors
        }
    }
    
    private void loadPermissionRequests() {
        progressBar.setVisibility(View.VISIBLE);
        emptyView.setVisibility(View.GONE);
        
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        
        // Use a simpler query that doesn't require a composite index
        db.collection("permissionRequests")
            .whereEqualTo("status", "pending")
            .get()
            .addOnSuccessListener(queryDocumentSnapshots -> {
                permissionRequests.clear();
                
                if (queryDocumentSnapshots.isEmpty()) {
                    emptyView.setVisibility(View.VISIBLE);
                } else {
                    for (DocumentSnapshot document : queryDocumentSnapshots) {
                        PermissionRequest request = new PermissionRequest();
                        request.setRequestId(document.getId());
                        request.setUserId(document.getString("userId"));
                        request.setUserName(document.getString("userName"));
                        request.setUserEmail(document.getString("userEmail"));
                        request.setUserRole(document.getString("userRole"));
                        request.setPermission(document.getString("permission"));
                        request.setFeatureName(document.getString("featureName"));
                        request.setStatus(document.getString("status"));
                        request.setExplanation(document.getString("explanation"));
                        
                        // Convert timestamp to Date
                        if (document.contains("requestDate")) {
                            Long timestamp = document.getLong("requestDate");
                            if (timestamp != null) {
                                request.setRequestDate(new Date(timestamp));
                            }
                        }
                        
                        permissionRequests.add(request);
                    }
                    
                    // Sort the list manually by request date (newest first)
                    // Using Collections.sort instead of List.sort for API compatibility
                    Collections.sort(permissionRequests, new Comparator<PermissionRequest>() {
                        @Override
                        public int compare(PermissionRequest r1, PermissionRequest r2) {
                            if (r1.getRequestDate() == null) return 1;
                            if (r2.getRequestDate() == null) return -1;
                            return r2.getRequestDate().compareTo(r1.getRequestDate());
                        }
                    });
                }
                
                adapter.notifyDataSetChanged();
                progressBar.setVisibility(View.GONE);
            })
            .addOnFailureListener(e -> {
                progressBar.setVisibility(View.GONE);
                Toast.makeText(getContext(), "Error loading requests: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            });
    }
    
    private void updatePermissionStatus(String requestId, String userId, String permission, boolean approved) {
        progressBar.setVisibility(View.VISIBLE);
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        
        // Update request status
        db.collection("permissionRequests").document(requestId)
            .update("status", approved ? "approved" : "denied", 
                    "processedBy", FirebaseAuth.getInstance().getCurrentUser().getUid(),
                    "processedDate", System.currentTimeMillis())
            .addOnSuccessListener(aVoid -> {
                if (approved) {
                    // Grant permission to the user
                    grantPermissionToUser(userId, permission);
                } else {
                    // Just refresh the list
                    progressBar.setVisibility(View.GONE);
                    loadPermissionRequests();
                }
            })
            .addOnFailureListener(e -> {
                progressBar.setVisibility(View.GONE);
                Toast.makeText(getContext(), "Error updating request: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            });
    }
    
    private void grantPermissionToUser(String userId, String permission) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        
        // Get the user document first
        db.collection("users").document(userId)
            .get()
            .addOnSuccessListener(documentSnapshot -> {
                if (documentSnapshot.exists()) {
                    // Get current permissions
                    List<String> currentPermissions = new ArrayList<>();
                    if (documentSnapshot.contains("permissions")) {
                        List<Object> permissionsObj = (List<Object>) documentSnapshot.get("permissions");
                        if (permissionsObj != null) {
                            for (Object perm : permissionsObj) {
                                if (perm instanceof String) {
                                    currentPermissions.add((String) perm);
                                }
                            }
                        }
                    }
                    
                    // Add the new permission if it doesn't exist
                    if (!currentPermissions.contains(permission)) {
                        currentPermissions.add(permission);
                        
                        // Update user permissions
                        db.collection("users").document(userId)
                            .update("permissions", currentPermissions)
                            .addOnSuccessListener(aVoid -> {
                                progressBar.setVisibility(View.GONE);
                                Toast.makeText(getContext(), "Permission granted successfully", Toast.LENGTH_SHORT).show();
                                loadPermissionRequests();
                            })
                            .addOnFailureListener(e -> {
                                progressBar.setVisibility(View.GONE);
                                Toast.makeText(getContext(), "Error granting permission: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                            });
                    } else {
                        // Permission already exists
                        progressBar.setVisibility(View.GONE);
                        Toast.makeText(getContext(), "User already has this permission", Toast.LENGTH_SHORT).show();
                        loadPermissionRequests();
                    }
                } else {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(getContext(), "User not found", Toast.LENGTH_SHORT).show();
                }
            })
            .addOnFailureListener(e -> {
                progressBar.setVisibility(View.GONE);
                Toast.makeText(getContext(), "Error retrieving user: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            });
    }
    
    /**
     * Model class for permission requests
     */
    public static class PermissionRequest {
        private String requestId;
        private String userId;
        private String userName;
        private String userEmail;
        private String userRole;
        private String permission;
        private String featureName;
        private String status;
        private Date requestDate;
        private String explanation;
        
        public String getRequestId() { return requestId; }
        public void setRequestId(String requestId) { this.requestId = requestId; }
        
        public String getUserId() { return userId; }
        public void setUserId(String userId) { this.userId = userId; }
        
        public String getUserName() { return userName; }
        public void setUserName(String userName) { this.userName = userName; }
        
        public String getUserEmail() { return userEmail; }
        public void setUserEmail(String userEmail) { this.userEmail = userEmail; }
        
        public String getUserRole() { return userRole; }
        public void setUserRole(String userRole) { this.userRole = userRole; }
        
        public String getPermission() { return permission; }
        public void setPermission(String permission) { this.permission = permission; }
        
        public String getFeatureName() { return featureName; }
        public void setFeatureName(String featureName) { this.featureName = featureName; }
        
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        
        public Date getRequestDate() { return requestDate; }
        public void setRequestDate(Date requestDate) { this.requestDate = requestDate; }
        
        public String getExplanation() { return explanation; }
        public void setExplanation(String explanation) { this.explanation = explanation; }
        
        /**
         * Convert permission string to readable form
         */
        public String getReadablePermission() {
            switch (permission) {
                case "manage_exercises":
                    return "Manage Exercises";
                case "manage_clients":
                    return "Manage Clients";
                case "upload_media":
                    return "Upload Media";
                case "manage_music":
                    return "Manage Music";
                default:
                    return permission;
            }
        }
    }
    
    /**
     * Adapter for permission requests
     */
    private class PermissionRequestAdapter extends RecyclerView.Adapter<PermissionRequestAdapter.ViewHolder> {
        
        private List<PermissionRequest> requests;
        private SimpleDateFormat dateFormat = new SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault());
        
        public PermissionRequestAdapter(List<PermissionRequest> requests) {
            this.requests = requests;
        }
        
        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_permission_request, parent, false);
            return new ViewHolder(view);
        }
        
        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            PermissionRequest request = requests.get(position);
            
            holder.userNameText.setText(request.getUserName());
            holder.userRoleText.setText("Role: " + request.getUserRole());
            holder.permissionText.setText("Permission: " + request.getReadablePermission());
            holder.featureText.setText("Feature: " + request.getFeatureName());
            
            if (request.getRequestDate() != null) {
                holder.dateText.setText("Requested: " + dateFormat.format(request.getRequestDate()));
            } else {
                holder.dateText.setText("Requested: Unknown");
            }
            
            holder.explanationText.setText(request.getExplanation());
            
            // Set button click listeners
            holder.approveButton.setOnClickListener(v -> 
                updatePermissionStatus(request.getRequestId(), request.getUserId(), request.getPermission(), true));
            
            holder.denyButton.setOnClickListener(v -> 
                updatePermissionStatus(request.getRequestId(), request.getUserId(), request.getPermission(), false));
        }
        
        @Override
        public int getItemCount() {
            return requests.size();
        }
        
        class ViewHolder extends RecyclerView.ViewHolder {
            TextView userNameText;
            TextView userRoleText;
            TextView permissionText;
            TextView featureText;
            TextView dateText;
            TextView explanationText;
            Button approveButton;
            Button denyButton;
            MaterialCardView cardView;
            
            ViewHolder(View itemView) {
                super(itemView);
                cardView = (MaterialCardView) itemView;
                userNameText = itemView.findViewById(R.id.userNameTextView);
                userRoleText = itemView.findViewById(R.id.userRoleTextView);
                permissionText = itemView.findViewById(R.id.permissionNameTextView);
                featureText = itemView.findViewById(R.id.featureNameTextView);
                dateText = itemView.findViewById(R.id.requestDateTextView);
                explanationText = itemView.findViewById(R.id.explanationTextView);
                approveButton = itemView.findViewById(R.id.approveButton);
                denyButton = itemView.findViewById(R.id.denyButton);
            }
        }
    }
} 
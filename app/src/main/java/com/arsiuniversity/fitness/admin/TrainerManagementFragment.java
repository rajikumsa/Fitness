package com.arsiuniversity.fitness.admin;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.arsiuniversity.fitness.R;
import com.arsiuniversity.fitness.model.User;
import com.arsiuniversity.fitness.utils.FirebaseHelper;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TrainerManagementFragment extends Fragment {

    private RecyclerView trainersRecyclerView;
    private CircularProgressIndicator progressIndicator;
    private TextView emptyStateTextView;
    private TrainerAdapter trainerAdapter;
    private FirebaseHelper firebaseHelper;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_trainer_management, container, false);
        
        // Initialize Firebase helper
        firebaseHelper = FirebaseHelper.getInstance();
        
        // Initialize views
        initializeViews(view);
        
        // Setup RecyclerView
        setupRecyclerView();
        
        // Load trainers
        loadTrainers();
        
        return view;
    }

    private void initializeViews(View view) {
        trainersRecyclerView = view.findViewById(R.id.trainersRecyclerView);
        progressIndicator = view.findViewById(R.id.trainersProgressIndicator);
        emptyStateTextView = view.findViewById(R.id.emptyStateTextView);
    }
    
    private void setupRecyclerView() {
        trainersRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        trainerAdapter = new TrainerAdapter(new ArrayList<>());
        trainersRecyclerView.setAdapter(trainerAdapter);
    }
    
    private void loadTrainers() {
        // Show loading state
        progressIndicator.setVisibility(View.VISIBLE);
        trainersRecyclerView.setVisibility(View.GONE);
        emptyStateTextView.setVisibility(View.GONE);
        
        // Check if Firebase is authenticated
        if (!firebaseHelper.isUserAuthenticated()) {
            showEmptyState("Authentication required to view trainers");
            progressIndicator.setVisibility(View.GONE);
            return;
        }
        
        // Query Firestore for trainers
        FirebaseFirestore.getInstance()
            .collection("users")
            .whereEqualTo("role", "trainer")
            .orderBy("fullName", Query.Direction.ASCENDING)
            .get()
            .addOnSuccessListener(queryDocumentSnapshots -> {
                List<Map<String, Object>> trainers = new ArrayList<>();
                
                for (DocumentSnapshot document : queryDocumentSnapshots.getDocuments()) {
                    Map<String, Object> trainerData = document.getData();
                    if (trainerData != null) {
                        trainerData.put("id", document.getId());
                        trainers.add(trainerData);
                    }
                }
                
                if (isAdded() && getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        progressIndicator.setVisibility(View.GONE);
                        
                        if (trainers.isEmpty()) {
                            showEmptyState("No trainers found");
                        } else {
                            emptyStateTextView.setVisibility(View.GONE);
                            trainersRecyclerView.setVisibility(View.VISIBLE);
                            trainerAdapter.updateTrainers(trainers);
                        }
                    });
                }
            })
            .addOnFailureListener(e -> {
                if (isAdded() && getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        progressIndicator.setVisibility(View.GONE);
                        showEmptyState("Failed to load trainers: " + e.getMessage());
                    });
                }
            });
    }
    
    private void showEmptyState(String message) {
        trainersRecyclerView.setVisibility(View.GONE);
        emptyStateTextView.setVisibility(View.VISIBLE);
        emptyStateTextView.setText(message);
    }
    
    /**
     * Show dialog to manage trainer permissions
     * @param trainerId The ID of the trainer
     * @param trainerName The name of the trainer
     * @param currentPermissions The current permissions array
     */
    private void showPermissionsDialog(String trainerId, String trainerName, String[] currentPermissions) {
        if (getContext() == null) return;
        
        // Inflate dialog view
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_trainer_permissions, null);
        
        // Get references to views
        TextView trainerNameTextView = dialogView.findViewById(R.id.trainerNameTextView);
        CheckBox manageExercisesCheckbox = dialogView.findViewById(R.id.manageExercisesCheckbox);
        CheckBox manageClientsCheckbox = dialogView.findViewById(R.id.manageClientsCheckbox);
        CheckBox uploadMediaCheckbox = dialogView.findViewById(R.id.uploadMediaCheckbox);
        CheckBox manageMusicCheckbox = dialogView.findViewById(R.id.manageMusicCheckbox);
        TextInputEditText explanationEditText = dialogView.findViewById(R.id.explanationEditText);
        MaterialButton cancelButton = dialogView.findViewById(R.id.cancelButton);
        MaterialButton saveButton = dialogView.findViewById(R.id.saveButton);
        
        // Set trainer name
        trainerNameTextView.setText("Trainer: " + trainerName);
        
        // Set current permissions
        List<String> permissions = currentPermissions != null 
            ? Arrays.asList(currentPermissions) 
            : new ArrayList<>();
            
        manageExercisesCheckbox.setChecked(permissions.contains("manage_exercises"));
        manageClientsCheckbox.setChecked(permissions.contains("manage_clients"));
        uploadMediaCheckbox.setChecked(permissions.contains("upload_media"));
        manageMusicCheckbox.setChecked(permissions.contains("manage_music"));
        
        // Create dialog
        AlertDialog dialog = new AlertDialog.Builder(getContext())
            .setView(dialogView)
            .create();
            
        // Set button click listeners
        cancelButton.setOnClickListener(v -> dialog.dismiss());
        
        saveButton.setOnClickListener(v -> {
            // Show loading
            progressIndicator.setVisibility(View.VISIBLE);
            
            // Collect selected permissions
            List<String> newPermissions = new ArrayList<>();
            
            if (manageExercisesCheckbox.isChecked()) {
                newPermissions.add("manage_exercises");
            }
            
            if (manageClientsCheckbox.isChecked()) {
                newPermissions.add("manage_clients");
            }
            
            if (uploadMediaCheckbox.isChecked()) {
                newPermissions.add("upload_media");
            }
            
            if (manageMusicCheckbox.isChecked()) {
                newPermissions.add("manage_music");
            }
            
            // Get explanation
            String explanation = explanationEditText.getText() != null 
                ? explanationEditText.getText().toString()
                : "";
            
            // Save explanation to database if provided
            Map<String, Object> updates = new HashMap<>();
            
            if (!explanation.isEmpty()) {
                updates.put("permissionExplanation", explanation);
            }
            
            // Update permissions
            String[] permissionsArray = newPermissions.toArray(new String[0]);
            
            // Update database
            firebaseHelper.updateUserPermissions(trainerId, permissionsArray, new FirebaseHelper.OnUserActionListener() {
                @Override
                public void onSuccess() {
                    if (isAdded() && getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            progressIndicator.setVisibility(View.GONE);
                            dialog.dismiss();
                            Toast.makeText(getContext(), 
                                "Permissions updated for " + trainerName, 
                                Toast.LENGTH_SHORT).show();
                            
                            // Update the permissions
                            if (!explanation.isEmpty()) {
                                FirebaseFirestore.getInstance()
                                    .collection("users")
                                    .document(trainerId)
                                    .update(updates);
                            }
                            
                            // Refresh the trainer list
                            loadTrainers();
                        });
                    }
                }
                
                @Override
                public void onFailure(String errorMessage) {
                    if (isAdded() && getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            progressIndicator.setVisibility(View.GONE);
                            Toast.makeText(getContext(),
                                "Failed to update permissions: " + errorMessage,
                                Toast.LENGTH_SHORT).show();
                        });
                    }
                }
            });
        });
        
        // Show dialog
        dialog.show();
    }
    
    /**
     * Delete a trainer from the system
     * @param trainerId The ID of the trainer to delete
     * @param trainerName The name of the trainer (for confirmation message)
     */
    private void deleteTrainer(String trainerId, String trainerName) {
        if (getContext() == null) return;
        
        // Show confirmation dialog
        new AlertDialog.Builder(getContext())
            .setTitle("Delete Trainer")
            .setMessage("Are you sure you want to delete trainer " + trainerName + "?\nThis action cannot be undone.")
            .setPositiveButton("Delete", (dialog, which) -> {
                // Show loading
                progressIndicator.setVisibility(View.VISIBLE);
                
                FirebaseFirestore db = FirebaseFirestore.getInstance();
                
                // First delete from trainers collection
                db.collection("trainers").document(trainerId)
                    .delete()
                    .addOnSuccessListener(aVoid -> {
                        // Then delete or update the user document
                        db.collection("users").document(trainerId)
                            .delete()
                            .addOnSuccessListener(aVoid2 -> {
                                if (isAdded() && getActivity() != null) {
                                    getActivity().runOnUiThread(() -> {
                                        progressIndicator.setVisibility(View.GONE);
                                        Toast.makeText(getContext(),
                                            "Trainer " + trainerName + " deleted successfully",
                                            Toast.LENGTH_SHORT).show();
                                        
                                        // Refresh the trainer list
                                        loadTrainers();
                                    });
                                }
                            })
                            .addOnFailureListener(e -> {
                                if (isAdded() && getActivity() != null) {
                                    getActivity().runOnUiThread(() -> {
                                        progressIndicator.setVisibility(View.GONE);
                                        Toast.makeText(getContext(),
                                            "Failed to delete user account: " + e.getMessage(),
                                            Toast.LENGTH_SHORT).show();
                                    });
                                }
                            });
                    })
                    .addOnFailureListener(e -> {
                        if (isAdded() && getActivity() != null) {
                            getActivity().runOnUiThread(() -> {
                                progressIndicator.setVisibility(View.GONE);
                                Toast.makeText(getContext(),
                                    "Failed to delete trainer data: " + e.getMessage(),
                                    Toast.LENGTH_SHORT).show();
                            });
                        }
                    });
            })
            .setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss())
            .show();
    }
    
    /**
     * Adapter for trainers RecyclerView
     */
    private class TrainerAdapter extends RecyclerView.Adapter<TrainerAdapter.TrainerViewHolder> {
        
        private List<Map<String, Object>> trainers;
        
        public TrainerAdapter(List<Map<String, Object>> trainers) {
            this.trainers = trainers;
        }
        
        public void updateTrainers(List<Map<String, Object>> newTrainers) {
            this.trainers = newTrainers;
            notifyDataSetChanged();
        }
        
        @NonNull
        @Override
        public TrainerViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_trainer, parent, false);
            return new TrainerViewHolder(view);
        }
        
        @Override
        public void onBindViewHolder(@NonNull TrainerViewHolder holder, int position) {
            Map<String, Object> trainer = trainers.get(position);
            
            String fullName = (String) trainer.get("fullName");
            String email = (String) trainer.get("email");
            
            holder.nameTextView.setText(fullName);
            holder.emailTextView.setText(email);
            
            // Get permissions if available
            Object permissionsObj = trainer.get("permissions");
            String[] permissions = null;
            
            if (permissionsObj instanceof List) {
                @SuppressWarnings("unchecked")
                List<String> permissionsList = (List<String>) permissionsObj;
                permissions = permissionsList.toArray(new String[0]);
            }
            
            // Set up delete button
            holder.deleteButton.setOnClickListener(v -> {
                String trainerId = (String) trainer.get("id");
                deleteTrainer(trainerId, fullName);
            });
            
            // Set up permissions button
            final String[] finalPermissions = permissions;
            holder.permissionsButton.setOnClickListener(v -> {
                String trainerId = (String) trainer.get("id");
                showPermissionsDialog(trainerId, fullName, finalPermissions);
            });
            
            // Load additional trainer details from the trainers collection
            String trainerId = (String) trainer.get("id");
            FirebaseFirestore.getInstance()
                .collection("trainers")
                .document(trainerId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists() && isAdded()) {
                        String specialization = documentSnapshot.getString("specialization");
                        Long experience = documentSnapshot.getLong("yearsOfExperience");
                        
                        if (specialization != null) {
                            holder.specializationTextView.setText("Specialization: " + specialization);
                            holder.specializationTextView.setVisibility(View.VISIBLE);
                        }
                        
                        if (experience != null) {
                            holder.experienceTextView.setText("Experience: " + experience + " years");
                            holder.experienceTextView.setVisibility(View.VISIBLE);
                        }
                    }
                });
        }
        
        @Override
        public int getItemCount() {
            return trainers.size();
        }
        
        class TrainerViewHolder extends RecyclerView.ViewHolder {
            MaterialCardView trainerCard;
            TextView nameTextView;
            TextView emailTextView;
            TextView specializationTextView;
            TextView experienceTextView;
            ImageButton deleteButton;
            ImageButton permissionsButton;
            
            public TrainerViewHolder(@NonNull View itemView) {
                super(itemView);
                trainerCard = (MaterialCardView) itemView;
                nameTextView = itemView.findViewById(R.id.trainerNameTextView);
                emailTextView = itemView.findViewById(R.id.trainerEmailTextView);
                specializationTextView = itemView.findViewById(R.id.trainerSpecializationTextView);
                experienceTextView = itemView.findViewById(R.id.trainerExperienceTextView);
                deleteButton = itemView.findViewById(R.id.deleteTrainerButton);
                permissionsButton = itemView.findViewById(R.id.permissionsButton);
            }
        }
    }
} 
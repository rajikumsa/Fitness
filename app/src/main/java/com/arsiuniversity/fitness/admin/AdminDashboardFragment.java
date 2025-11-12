package com.arsiuniversity.fitness.admin;

import android.animation.ValueAnimator;
import android.app.AlertDialog;
import android.content.Context;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.arsiuniversity.fitness.R;
import com.arsiuniversity.fitness.model.User;
import com.arsiuniversity.fitness.utils.EthiopianNutritionSeeder;
import com.arsiuniversity.fitness.utils.FirebaseHelper;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.google.firebase.firestore.FirebaseFirestore;

public class AdminDashboardFragment extends Fragment {

    private TextView totalUsersCount, activeUsersCount, newRegistrationsCount;
    private CircularProgressIndicator progressIndicator;
    private FirebaseHelper firebaseHelper;
    private View[] statBars;
    private FloatingActionButton createTrainerFab;
    private FloatingActionButton createNutritionistFab;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_admin_dashboard, container, false);
        
        // Initialize Firebase helper
        firebaseHelper = FirebaseHelper.getInstance();
        
        // Initialize views
        initializeViews(view);
        
        // Setup click listeners
        setupClickListeners();
        
        // Load statistics
        loadStatistics();
        
        return view;
    }

    private void initializeViews(View view) {
        totalUsersCount = view.findViewById(R.id.totalUsersCount);
        activeUsersCount = view.findViewById(R.id.activeUsersCount);
        newRegistrationsCount = view.findViewById(R.id.newRegistrationsCount);
        createTrainerFab = view.findViewById(R.id.createTrainerFab);
        
        // Make sure to initialize the nutritionist FAB
        try {
            createNutritionistFab = view.findViewById(R.id.createNutritionistFab);
        } catch (Exception e) {
            e.printStackTrace();
            // If there's an issue finding the view, create a fallback
            Toast.makeText(getContext(), "Failed to initialize nutritionist button", Toast.LENGTH_SHORT).show();
        }
        
        // Find the stat bars for animation
        statBars = new View[3];
        // Find the bars by looking at the layout
        // These might need to be updated if the layout changes
        try {
            ViewGroup totalUsersCard = (ViewGroup) totalUsersCount.getParent();
            ViewGroup activeUsersCard = (ViewGroup) activeUsersCount.getParent();
            ViewGroup newRegsCard = (ViewGroup) newRegistrationsCount.getParent();
            
            // Find the bar views (should be the second child in each card)
            statBars[0] = totalUsersCard.getChildAt(1);
            statBars[1] = activeUsersCard.getChildAt(1);
            statBars[2] = newRegsCard.getChildAt(1);
            
            // Initially set width to 0
            for (View bar : statBars) {
                if (bar != null) {
                    bar.getLayoutParams().width = 0;
                    bar.requestLayout();
                }
            }
        } catch (Exception e) {
            // If there's an issue, just log it and continue
            e.printStackTrace();
        }
        
        progressIndicator = view.findViewById(R.id.statsProgressIndicator);
        if (progressIndicator == null) {
            // If the layout doesn't have a progress indicator, we'll need to handle that
            // This is just a fallback in case the layout file needs updating
        }
    }
    
    private void setupClickListeners() {
        // Set up create trainer FAB click listener
        if (createTrainerFab != null) {
            createTrainerFab.setOnClickListener(v -> {
                showCreateTrainerDialog();
            });
        }
        
        // Set up create nutritionist FAB click listener
        if (createNutritionistFab != null) {
            createNutritionistFab.setOnClickListener(v -> {
                showCreateNutritionistDialog();
            });
        }
    }
    
    private void showCreateTrainerDialog() {
        // Check if Firebase is authenticated first
        if (!firebaseHelper.isUserAuthenticated()) {
            Toast.makeText(getContext(), "Authentication required to create trainer", 
                Toast.LENGTH_SHORT).show();
            return;
        }
        
        // Create a layout for the dialog
        Context context = getContext();
        if (context == null) return;
        
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(50, 30, 50, 30);
        
        // Email field
        final EditText emailInput = new EditText(context);
        emailInput.setHint("Email");
        emailInput.setInputType(android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        LinearLayout.LayoutParams emailParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        emailParams.setMargins(0, 10, 0, 10);
        emailInput.setLayoutParams(emailParams);
        layout.addView(emailInput);
        
        // Password field
        final EditText passwordInput = new EditText(context);
        passwordInput.setHint("Password (min 6 characters)");
        passwordInput.setInputType(android.text.InputType.TYPE_CLASS_TEXT | 
                                  android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        LinearLayout.LayoutParams passwordParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        passwordParams.setMargins(0, 10, 0, 10);
        passwordInput.setLayoutParams(passwordParams);
        layout.addView(passwordInput);
        
        // Full name field
        final EditText nameInput = new EditText(context);
        nameInput.setHint("Full Name");
        LinearLayout.LayoutParams nameParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        nameParams.setMargins(0, 10, 0, 10);
        nameInput.setLayoutParams(nameParams);
        layout.addView(nameInput);
        
        // Age field
        final EditText ageInput = new EditText(context);
        ageInput.setHint("Age");
        ageInput.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        LinearLayout.LayoutParams ageParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        ageParams.setMargins(0, 10, 0, 10);
        ageInput.setLayoutParams(ageParams);
        layout.addView(ageInput);
        
        // Specialization field
        final EditText specializationInput = new EditText(context);
        specializationInput.setHint("Specialization (e.g., Yoga, Strength Training)");
        LinearLayout.LayoutParams specializationParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        specializationParams.setMargins(0, 10, 0, 10);
        specializationInput.setLayoutParams(specializationParams);
        layout.addView(specializationInput);
        
        // Experience field
        final EditText experienceInput = new EditText(context);
        experienceInput.setHint("Years of Experience");
        experienceInput.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        LinearLayout.LayoutParams experienceParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        experienceParams.setMargins(0, 10, 0, 10);
        experienceInput.setLayoutParams(experienceParams);
        layout.addView(experienceInput);
        
        // Build and show the dialog
        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle("Create New Trainer")
               .setView(layout)
               .setPositiveButton("Create", (dialog, which) -> {
                   // Validate inputs
                   String email = emailInput.getText().toString().trim();
                   String password = passwordInput.getText().toString().trim();
                   String fullName = nameInput.getText().toString().trim();
                   String ageStr = ageInput.getText().toString().trim();
                   String specialization = specializationInput.getText().toString().trim();
                   String experienceStr = experienceInput.getText().toString().trim();
                   
                   if (TextUtils.isEmpty(email) || TextUtils.isEmpty(password) || 
                       TextUtils.isEmpty(fullName) || TextUtils.isEmpty(ageStr) ||
                       TextUtils.isEmpty(specialization) || TextUtils.isEmpty(experienceStr)) {
                       Toast.makeText(context, "All fields are required", Toast.LENGTH_SHORT).show();
                       return;
                   }
                   
                   if (password.length() < 6) {
                       Toast.makeText(context, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show();
                       return;
                   }
                   
                   if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                       Toast.makeText(context, "Please enter a valid email address", Toast.LENGTH_SHORT).show();
                       return;
                   }
                   
                   int age;
                   try {
                       age = Integer.parseInt(ageStr);
                       if (age < 18 || age > 120) {
                           Toast.makeText(context, "Please enter a valid age (18-120)", Toast.LENGTH_SHORT).show();
                           return;
                       }
                   } catch (NumberFormatException e) {
                       Toast.makeText(context, "Please enter a valid age", Toast.LENGTH_SHORT).show();
                       return;
                   }
                   
                   int experience;
                   try {
                       experience = Integer.parseInt(experienceStr);
                       if (experience < 0 || experience > 70) {
                           Toast.makeText(context, "Please enter a valid experience (0-70 years)", Toast.LENGTH_SHORT).show();
                           return;
                       }
                   } catch (NumberFormatException e) {
                       Toast.makeText(context, "Please enter a valid experience in years", Toast.LENGTH_SHORT).show();
                       return;
                   }
                   
                   // All inputs are valid, create the trainer
                   createTrainer(email, password, fullName, age, specialization, experience);
               })
               .setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss())
               .show();
    }
    
    private void createTrainer(String email, String password, String fullName, int age, 
                              String specialization, int experience) {
        if (getActivity() == null) return;
        
        // Show loading
        Toast.makeText(getContext(), "Creating trainer account...", Toast.LENGTH_SHORT).show();
        
        firebaseHelper.registerUser(email, password, fullName, age, 
            new FirebaseHelper.OnUserRegistrationListener() {
                @Override
                public void onSuccess(User user) {
                    // Update the user role to trainer and add trainer-specific fields
                    user.setRole("trainer");
                    
                    // Add trainer-specific fields to the user document
                    FirebaseFirestore db = FirebaseFirestore.getInstance();
                    db.collection("users").document(user.getUserId())
                        .set(user)
                        .addOnSuccessListener(aVoid -> {
                            // Now add additional trainer data in a separate trainers collection
                            db.collection("trainers").document(user.getUserId())
                                .set(new TrainerData(user.getUserId(), specialization, experience))
                                .addOnSuccessListener(aVoid2 -> {
                                    if (getActivity() != null) {
                                        getActivity().runOnUiThread(() -> {
                                            Toast.makeText(getContext(), 
                                                "Trainer account created successfully", 
                                                Toast.LENGTH_LONG).show();
                                            
                                            // Refresh statistics to reflect the new trainer
                                            loadStatistics();
                                        });
                                    }
                                })
                                .addOnFailureListener(e -> {
                                    if (getActivity() != null) {
                                        getActivity().runOnUiThread(() -> {
                                            Toast.makeText(getContext(), 
                                                "Failed to set trainer details: " + e.getMessage(), 
                                                Toast.LENGTH_SHORT).show();
                                        });
                                    }
                                });
                        })
                        .addOnFailureListener(e -> {
                            if (getActivity() != null) {
                                getActivity().runOnUiThread(() -> {
                                    Toast.makeText(getContext(), 
                                        "Failed to set trainer role: " + e.getMessage(), 
                                        Toast.LENGTH_SHORT).show();
                                });
                            }
                        });
                }

                @Override
                public void onFailure(String errorMessage) {
                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            Toast.makeText(getContext(), 
                                "Failed to create trainer: " + errorMessage, 
                                Toast.LENGTH_SHORT).show();
                        });
                    }
                }
            });
    }
    
    private void showCreateNutritionistDialog() {
        // Check if Firebase is authenticated first
        if (!firebaseHelper.isUserAuthenticated()) {
            Toast.makeText(getContext(), "Authentication required to create nutritionist", 
                Toast.LENGTH_SHORT).show();
            return;
        }
        
        // Create a layout for the dialog
        Context context = getContext();
        if (context == null) return;
        
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(50, 30, 50, 30);
        
        // Email field
        final EditText emailInput = new EditText(context);
        emailInput.setHint("Email");
        emailInput.setInputType(android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        LinearLayout.LayoutParams emailParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        emailParams.setMargins(0, 10, 0, 10);
        emailInput.setLayoutParams(emailParams);
        layout.addView(emailInput);
        
        // Password field
        final EditText passwordInput = new EditText(context);
        passwordInput.setHint("Password (min 6 characters)");
        passwordInput.setInputType(android.text.InputType.TYPE_CLASS_TEXT | 
                                  android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        LinearLayout.LayoutParams passwordParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        passwordParams.setMargins(0, 10, 0, 10);
        passwordInput.setLayoutParams(passwordParams);
        layout.addView(passwordInput);
        
        // Full name field
        final EditText nameInput = new EditText(context);
        nameInput.setHint("Full Name");
        LinearLayout.LayoutParams nameParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        nameParams.setMargins(0, 10, 0, 10);
        nameInput.setLayoutParams(nameParams);
        layout.addView(nameInput);
        
        // Age field
        final EditText ageInput = new EditText(context);
        ageInput.setHint("Age");
        ageInput.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        LinearLayout.LayoutParams ageParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        ageParams.setMargins(0, 10, 0, 10);
        ageInput.setLayoutParams(ageParams);
        layout.addView(ageInput);
        
        // Qualification field
        final EditText qualificationInput = new EditText(context);
        qualificationInput.setHint("Qualification (e.g., Dietitian, Nutritionist)");
        LinearLayout.LayoutParams qualificationParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        qualificationParams.setMargins(0, 10, 0, 10);
        qualificationInput.setLayoutParams(qualificationParams);
        layout.addView(qualificationInput);
        
        // Experience field
        final EditText experienceInput = new EditText(context);
        experienceInput.setHint("Years of Experience");
        experienceInput.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        LinearLayout.LayoutParams experienceParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        experienceParams.setMargins(0, 10, 0, 10);
        experienceInput.setLayoutParams(experienceParams);
        layout.addView(experienceInput);
        
        // Build and show the dialog
        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle("Create New Nutritionist")
               .setView(layout)
               .setPositiveButton("Create", (dialog, which) -> {
                   // Validate inputs
                   String email = emailInput.getText().toString().trim();
                   String password = passwordInput.getText().toString().trim();
                   String fullName = nameInput.getText().toString().trim();
                   String ageStr = ageInput.getText().toString().trim();
                   String qualification = qualificationInput.getText().toString().trim();
                   String experienceStr = experienceInput.getText().toString().trim();
                   
                   if (TextUtils.isEmpty(email) || TextUtils.isEmpty(password) || 
                       TextUtils.isEmpty(fullName) || TextUtils.isEmpty(ageStr) ||
                       TextUtils.isEmpty(qualification) || TextUtils.isEmpty(experienceStr)) {
                       Toast.makeText(context, "All fields are required", Toast.LENGTH_SHORT).show();
                       return;
                   }
                   
                   if (password.length() < 6) {
                       Toast.makeText(context, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show();
                       return;
                   }
                   
                   if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                       Toast.makeText(context, "Please enter a valid email address", Toast.LENGTH_SHORT).show();
                       return;
                   }
                   
                   int age;
                   try {
                       age = Integer.parseInt(ageStr);
                       if (age < 18 || age > 120) {
                           Toast.makeText(context, "Please enter a valid age (18-120)", Toast.LENGTH_SHORT).show();
                           return;
                       }
                   } catch (NumberFormatException e) {
                       Toast.makeText(context, "Please enter a valid age", Toast.LENGTH_SHORT).show();
                       return;
                   }
                   
                   int experience;
                   try {
                       experience = Integer.parseInt(experienceStr);
                       if (experience < 0 || experience > 70) {
                           Toast.makeText(context, "Please enter a valid experience (0-70 years)", Toast.LENGTH_SHORT).show();
                           return;
                       }
                   } catch (NumberFormatException e) {
                       Toast.makeText(context, "Please enter a valid experience in years", Toast.LENGTH_SHORT).show();
                       return;
                   }
                   
                   // All inputs are valid, create the nutritionist
                   createNutritionist(email, password, fullName, age, qualification, experience);
               })
               .setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss())
               .show();
    }
    
    private void createNutritionist(String email, String password, String fullName, int age, 
                              String qualification, int experience) {
        if (getActivity() == null) return;
        
        // Show loading
        Toast.makeText(getContext(), "Creating nutritionist account...", Toast.LENGTH_SHORT).show();
        
        firebaseHelper.registerUser(email, password, fullName, age, 
            new FirebaseHelper.OnUserRegistrationListener() {
                @Override
                public void onSuccess(User user) {
                    // Update the user role to nutritionist and add nutritionist-specific fields
                    user.setRole("nutritionist");
                    
                    // Add nutritionist-specific fields to the user document
                    FirebaseFirestore db = FirebaseFirestore.getInstance();
                    db.collection("users").document(user.getUserId())
                        .set(user)
                        .addOnSuccessListener(aVoid -> {
                            // Now add additional nutritionist data in a separate nutritionists collection
                            db.collection("nutritionists").document(user.getUserId())
                                .set(new NutritionistData(user.getUserId(), qualification, experience))
                                .addOnSuccessListener(aVoid2 -> {
                                    if (getActivity() != null) {
                                        getActivity().runOnUiThread(() -> {
                                            Toast.makeText(getContext(), 
                                                "Nutritionist account created successfully", 
                                                Toast.LENGTH_LONG).show();
                                            
                                            // Refresh statistics to reflect the new nutritionist
                                            loadStatistics();
                                        });
                                    }
                                })
                                .addOnFailureListener(e -> {
                                    if (getActivity() != null) {
                                        getActivity().runOnUiThread(() -> {
                                            Toast.makeText(getContext(), 
                                                "Failed to set nutritionist details: " + e.getMessage(), 
                                                Toast.LENGTH_SHORT).show();
                                        });
                                    }
                                });
                        })
                        .addOnFailureListener(e -> {
                            if (getActivity() != null) {
                                getActivity().runOnUiThread(() -> {
                                    Toast.makeText(getContext(), 
                                        "Failed to set nutritionist role: " + e.getMessage(), 
                                        Toast.LENGTH_SHORT).show();
                                });
                            }
                        });
                }

                @Override
                public void onFailure(String errorMessage) {
                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            Toast.makeText(getContext(), 
                                "Failed to create nutritionist: " + errorMessage, 
                                Toast.LENGTH_SHORT).show();
                        });
                    }
                }
            });
    }
    
    // Helper class for trainer-specific data
    private static class TrainerData {
        private String userId;
        private String specialization;
        private int yearsOfExperience;
        private long createdAt;
        
        // Required no-args constructor for Firestore
        public TrainerData() {}
        
        public TrainerData(String userId, String specialization, int yearsOfExperience) {
            this.userId = userId;
            this.specialization = specialization;
            this.yearsOfExperience = yearsOfExperience;
            this.createdAt = System.currentTimeMillis();
        }
        
        public String getUserId() { return userId; }
        public void setUserId(String userId) { this.userId = userId; }
        
        public String getSpecialization() { return specialization; }
        public void setSpecialization(String specialization) { this.specialization = specialization; }
        
        public int getYearsOfExperience() { return yearsOfExperience; }
        public void setYearsOfExperience(int yearsOfExperience) { this.yearsOfExperience = yearsOfExperience; }
        
        public long getCreatedAt() { return createdAt; }
        public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
    }
    
    // Helper class for nutritionist-specific data
    private static class NutritionistData {
        private String userId;
        private String qualification;
        private int yearsOfExperience;
        private long createdAt;
        
        // Required no-args constructor for Firestore
        public NutritionistData() {}
        
        public NutritionistData(String userId, String qualification, int yearsOfExperience) {
            this.userId = userId;
            this.qualification = qualification;
            this.yearsOfExperience = yearsOfExperience;
            this.createdAt = System.currentTimeMillis();
        }
        
        public String getUserId() { return userId; }
        public void setUserId(String userId) { this.userId = userId; }
        
        public String getQualification() { return qualification; }
        public void setQualification(String qualification) { this.qualification = qualification; }
        
        public int getYearsOfExperience() { return yearsOfExperience; }
        public void setYearsOfExperience(int yearsOfExperience) { this.yearsOfExperience = yearsOfExperience; }
        
        public long getCreatedAt() { return createdAt; }
        public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
    }

    private void loadStatistics() {
        // Show loading state
        if (progressIndicator != null) {
            progressIndicator.setVisibility(View.VISIBLE);
        }
        
        // Set default/placeholder values while loading
        totalUsersCount.setText("--");
        activeUsersCount.setText("--");
        newRegistrationsCount.setText("--");
        
        // Check if Firebase is authenticated
        if (!firebaseHelper.isUserAuthenticated()) {
            // If not authenticated, show placeholder data
            showPlaceholderStats();
            if (progressIndicator != null) {
                progressIndicator.setVisibility(View.GONE);
            }
            return;
        }
        
        // Get statistics from Firebase
        firebaseHelper.getUserStats(new FirebaseHelper.OnStatsLoadedListener() {
            @Override
            public void onStatsLoaded(int totalUsers, int activeUsers) {
                if (isAdded() && getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        // Calculate new registrations (10% of total as an example)
                        int newRegs = Math.max(1, totalUsers / 10);
                        
                        // Animate the numbers
                        animateTextCounter(totalUsersCount, 0, totalUsers);
                        animateTextCounter(activeUsersCount, 0, activeUsers);
                        animateTextCounter(newRegistrationsCount, 0, newRegs);
                        
                        // Animate the bars
                        animateStatBars(new int[]{totalUsers, activeUsers, newRegs});
                        
                        // Hide loading indicator
                        if (progressIndicator != null) {
                            progressIndicator.setVisibility(View.GONE);
                        }
                    });
                }
            }

            @Override
            public void onFailure(String errorMessage) {
                if (isAdded() && getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        // Show fallback data
                        showPlaceholderStats();
                        
                        // Hide loading indicator
                        if (progressIndicator != null) {
                            progressIndicator.setVisibility(View.GONE);
                        }
                        
                        // Only show error message for non-authentication errors
                        if (!errorMessage.contains("permission") && !errorMessage.contains("auth")) {
                        Toast.makeText(getContext(), 
                                "Failed to load statistics: " + errorMessage, 
                            Toast.LENGTH_SHORT).show();
                        }
                    });
                }
            }
        });
    }

    /**
     * Shows placeholder statistics when real data can't be loaded
     */
    private void showPlaceholderStats() {
        // Use animation even for placeholders for a better visual effect
        animateTextCounter(totalUsersCount, 0, 0);
        animateTextCounter(activeUsersCount, 0, 0);
        animateTextCounter(newRegistrationsCount, 0, 0);
        
        // Set all bars to minimal widths
        for (View bar : statBars) {
            if (bar != null) {
                animateBarWidth(bar, 0, 30); // Small width for visual indication
            }
        }
    }
    
    /**
     * Animates a counter from start to end value
     */
    private void animateTextCounter(final TextView textView, int startValue, int endValue) {
        ValueAnimator animator = ValueAnimator.ofInt(startValue, endValue);
        animator.setDuration(1500); // Animation duration in milliseconds
        animator.setInterpolator(new AccelerateDecelerateInterpolator());
        
        animator.addUpdateListener(animation -> {
            int animatedValue = (int) animation.getAnimatedValue();
            textView.setText(String.valueOf(animatedValue));
        });
        
        animator.start();
    }
    
    /**
     * Animates the statistics bars
     */
    private void animateStatBars(int[] values) {
        // Find the maximum value for scaling
        int maxValue = 1; // Default to avoid division by zero
        for (int value : values) {
            maxValue = Math.max(maxValue, value);
        }
        
        // Calculate relative widths (as a percentage of the maximum)
        for (int i = 0; i < values.length && i < statBars.length; i++) {
            if (statBars[i] != null) {
                // Calculate target width (max is parent width)
                View parent = (View) statBars[i].getParent();
                int parentWidth = parent.getWidth() - parent.getPaddingLeft() - parent.getPaddingRight();
                
                // Ensure a minimum width for visibility
                float percentage = values[i] / (float) maxValue;
                int targetWidth = Math.max(
                    (int) (parentWidth * percentage),
                    (int) (parentWidth * 0.15f) // Minimum width (15% of parent)
                );
                
                // Animate the width change
                animateBarWidth(statBars[i], 0, targetWidth);
            }
        }
    }
    
    /**
     * Animates a view's width from start to end value
     */
    private void animateBarWidth(final View view, int startWidth, int endWidth) {
        ValueAnimator animator = ValueAnimator.ofInt(startWidth, endWidth);
        animator.setDuration(1000); // Animation duration
        animator.setStartDelay(500); // Delay start for better visual effect
        animator.setInterpolator(new AccelerateDecelerateInterpolator());
        
        animator.addUpdateListener(animation -> {
            int width = (int) animation.getAnimatedValue();
            ViewGroup.LayoutParams params = view.getLayoutParams();
            params.width = width;
            view.setLayoutParams(params);
        });
        
        animator.start();
    }
    
    /**
     * Seeds the database with Ethiopian nutrition data
     */
    private void seedEthiopianNutritionData() {
        // Check if Firebase is authenticated first
        if (!firebaseHelper.isUserAuthenticated()) {
            Toast.makeText(getContext(), "Cannot seed data: Authentication required", 
                Toast.LENGTH_SHORT).show();
            return;
        }
        
        Toast.makeText(getContext(), "Adding Ethiopian nutrition data...", Toast.LENGTH_SHORT).show();
        
        EthiopianNutritionSeeder.seedEthiopianNutrition(firebaseHelper, new FirebaseHelper.OnActionListener() {
            @Override
            public void onSuccess() {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        Toast.makeText(getContext(), "Ethiopian nutrition data added successfully", 
                            Toast.LENGTH_SHORT).show();
                        
                        // Navigate to nutrition management to view the new data
                        getActivity().getSupportFragmentManager()
                            .beginTransaction()
                            .replace(R.id.adminFragmentContainer, new NutritionManagementFragment())
                            .addToBackStack(null)
                            .commit();
                    });
                }
            }

            @Override
            public void onFailure(String errorMessage) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        Toast.makeText(getContext(), "Failed to add nutrition data: " + errorMessage, 
                            Toast.LENGTH_SHORT).show();
                    });
                }
            }
        });
    }
} 
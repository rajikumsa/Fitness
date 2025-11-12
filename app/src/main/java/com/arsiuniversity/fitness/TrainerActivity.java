package com.arsiuniversity.fitness;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;

import com.arsiuniversity.fitness.base.BaseActivity;
import com.arsiuniversity.fitness.trainer.TrainerDashboardFragment;
import com.arsiuniversity.fitness.trainer.TrainerExerciseManagementFragment;
import com.arsiuniversity.fitness.trainer.TrainerMusicManagementFragment;
import com.arsiuniversity.fitness.trainer.TrainerProfileFragment;
import com.arsiuniversity.fitness.trainer.TrainerUserListFragment;
import com.arsiuniversity.fitness.utils.FirebaseHelper;
import com.bumptech.glide.Glide;
import com.bumptech.glide.request.RequestOptions;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.navigation.NavigationView;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

public class TrainerActivity extends BaseActivity implements 
        BottomNavigationView.OnNavigationItemSelectedListener,
        NavigationView.OnNavigationItemSelectedListener {

    private static final String TAG = "TrainerActivity";
    private static final int PERMISSIONS_REQUEST_CODE = 100;

    private BottomNavigationView bottomNavigationView;
    private FirebaseHelper firebaseHelper;
    private DrawerLayout drawerLayout;
    private NavigationView navigationView;
    private ActionBarDrawerToggle actionBarDrawerToggle;
    
    // Drawer header views
    private ImageView headerImageView;
    private TextView headerNameTextView;
    private TextView headerSpecializationTextView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        try {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_trainer);
        
        // Initialize Firebase helper
        firebaseHelper = FirebaseHelper.getInstance();

        // Check authentication status without showing errors
        checkAuthenticationQuietly();
        
        // Setup ActionBar
        setSupportActionBar(findViewById(R.id.toolbar));
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Trainer Dashboard");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setHomeButtonEnabled(true);
        }

        // Initialize views
        initializeViews();
        
        // Set up navigation drawer
        setupDrawer();
            
        // Request permissions needed for media uploads
        requestRequiredPermissions();
        
        // Load the default fragment
        loadFragment(new TrainerDashboardFragment());
        
        // Load trainer data for navigation drawer header
        loadTrainerDataForHeader();
        } catch (Exception e) {
            // Log the exception
            Log.e(TAG, "Fatal error in onCreate: " + e.getMessage(), e);
            
            // Show a toast to inform the user
            Toast.makeText(this, "An error occurred: " + e.getMessage(), Toast.LENGTH_LONG).show();
            
            // Return to login screen
            Intent intent = new Intent(this, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        }
    }

    @Override
    protected void onPostCreate(Bundle savedInstanceState) {
        super.onPostCreate(savedInstanceState);
        // Sync the toggle state after onRestoreInstanceState has occurred.
        actionBarDrawerToggle.syncState();
    }

    @Override
    public void onConfigurationChanged(@NonNull Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        actionBarDrawerToggle.onConfigurationChanged(newConfig);
    }

    private void initializeViews() {
        bottomNavigationView = findViewById(R.id.trainerBottomNavigation);
        bottomNavigationView.setOnNavigationItemSelectedListener(this);
        
        // Hide the bottom navigation since it's now empty (dashboard was removed)
        bottomNavigationView.setVisibility(View.GONE);
        
        drawerLayout = findViewById(R.id.trainer_drawer_layout);
        navigationView = findViewById(R.id.trainer_nav_view);
        
        // Get drawer header views
        View headerView = navigationView.getHeaderView(0);
        if (headerView != null) {
            headerImageView = headerView.findViewById(R.id.trainerHeaderImage);
            headerNameTextView = headerView.findViewById(R.id.trainerName);
            headerSpecializationTextView = headerView.findViewById(R.id.trainerSpecialization);
        }
    }
    
    private void setupDrawer() {
        actionBarDrawerToggle = new ActionBarDrawerToggle(
                this, drawerLayout, findViewById(R.id.toolbar), 
                R.string.navigation_drawer_open, R.string.navigation_drawer_close);
        
        // Set a custom hamburger icon
        if (getSupportActionBar() != null) {
            getSupportActionBar().setHomeAsUpIndicator(R.drawable.ic_menu_hamburger);
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        
        drawerLayout.addDrawerListener(actionBarDrawerToggle);
        actionBarDrawerToggle.syncState();
        
        navigationView.setNavigationItemSelectedListener(this);
    }
    
    /**
     * Load trainer data for the navigation drawer header
     */
    private void loadTrainerDataForHeader() {
        FirebaseUser currentUser = firebaseHelper.getCurrentUser();
        if (currentUser == null) return;
        
        String userId = currentUser.getUid();
        
        // First get basic user data
        FirebaseFirestore.getInstance()
            .collection("users")
            .document(userId)
            .get()
            .addOnSuccessListener(userDoc -> {
                if (userDoc.exists()) {
                    String fullName = userDoc.getString("fullName");
                    String profileImageUrl = userDoc.getString("profileImageUrl");
                    
                    // Then get trainer-specific data
                    FirebaseFirestore.getInstance()
                        .collection("trainers")
                        .document(userId)
                        .get()
                        .addOnSuccessListener(trainerDoc -> {
                            String specialization = "Fitness Trainer"; // Default value
                            
                            if (trainerDoc.exists()) {
                                String trainerSpecialization = trainerDoc.getString("specialization");
                                if (trainerSpecialization != null && !trainerSpecialization.isEmpty()) {
                                    specialization = trainerSpecialization;
                                }
                            }
                            
                            // Update the header
                            updateDrawerHeader(fullName, specialization, profileImageUrl);
                        })
                        .addOnFailureListener(e -> 
                            Log.e(TAG, "Error loading trainer data for header", e));
                }
            })
            .addOnFailureListener(e -> 
                Log.e(TAG, "Error loading user data for header", e));
    }
    
    /**
     * Update the navigation drawer header with trainer information
     * @param name Trainer's name
     * @param specialization Trainer's specialization
     * @param imageUrl Trainer's profile image URL
     */
    public void updateDrawerHeader(String name, String specialization, String imageUrl) {
        if (headerNameTextView != null && name != null && !name.isEmpty()) {
            headerNameTextView.setText(name);
        }
        
        if (headerSpecializationTextView != null && specialization != null && !specialization.isEmpty()) {
            headerSpecializationTextView.setText(specialization);
        }
        
        if (headerImageView != null && imageUrl != null && !imageUrl.isEmpty()) {
            // Load image with Glide
            Glide.with(this)
                .load(imageUrl)
                .apply(RequestOptions.circleCropTransform())
                .placeholder(android.R.drawable.ic_menu_camera)
                .into(headerImageView);
        }
    }

    @Override
    public boolean onNavigationItemSelected(@NonNull MenuItem item) {
        Fragment fragment = null;
        int itemId = item.getItemId();
        
        // Note: Bottom navigation items have been removed, so we only handle drawer items now
        
        // Drawer navigation items
        if (itemId == R.id.nav_profile) {
            fragment = new TrainerProfileFragment();
            if (getSupportActionBar() != null) {
                getSupportActionBar().setTitle("My Profile");
            }
        } else if (itemId == R.id.nav_dashboard) {
            fragment = new TrainerDashboardFragment();
            if (getSupportActionBar() != null) {
                getSupportActionBar().setTitle("Trainer Dashboard");
            }
        } else if (itemId == R.id.nav_clients) {
            fragment = new TrainerUserListFragment();
            if (getSupportActionBar() != null) {
                getSupportActionBar().setTitle("My Clients");
            }
        } else if (itemId == R.id.nav_exercises) {
            fragment = new TrainerExerciseManagementFragment();
            if (getSupportActionBar() != null) {
                getSupportActionBar().setTitle("Exercise Management");
            }
        } else if (itemId == R.id.nav_music_management) {
            fragment = new TrainerMusicManagementFragment();
            if (getSupportActionBar() != null) {
                getSupportActionBar().setTitle("Music Management");
            }
        }
        
        // Close drawer if it's open
        if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
            drawerLayout.closeDrawer(GravityCompat.START);
        }
        
        return loadFragment(fragment);
    }
    
    private boolean loadFragment(Fragment fragment) {
        if (fragment != null) {
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.trainerFragmentContainer, fragment)
                    .setTransition(FragmentTransaction.TRANSIT_FRAGMENT_FADE)
                    .commit();
            return true;
        }
        return false;
    }
    
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.trainer_menu, menu);
        return true;
    }
    
    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        // Handle action bar item clicks
        if (actionBarDrawerToggle.onOptionsItemSelected(item)) {
            return true;
        }
        
        // Handle home button (hamburger menu) click
        if (item.getItemId() == android.R.id.home) {
            if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
                drawerLayout.closeDrawer(GravityCompat.START);
            } else {
                drawerLayout.openDrawer(GravityCompat.START);
            }
            return true;
        }
        
        int itemId = item.getItemId();
        if (itemId == R.id.action_logout) {
            logout();
            return true;
        }
        
        return super.onOptionsItemSelected(item);
    }
    
    @Override
    public void onBackPressed() {
        if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
            drawerLayout.closeDrawer(GravityCompat.START);
        } else {
            super.onBackPressed();
        }
    }
    
    private void logout() {
        // Log out the user
        firebaseHelper.logoutUser();
        
        // Redirect to login screen
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
    
    @Override
    protected void onResume() {
        super.onResume();
        // Check authentication status
        if (!firebaseHelper.isUserAuthenticated()) {
            // If not authenticated, go back to login
            Intent intent = new Intent(this, LoginActivity.class);
            startActivity(intent);
            finish();
            return;
        }
        
        // Verify that the user has trainer role
        firebaseHelper.checkUserRole("trainer", new FirebaseHelper.OnRoleCheckListener() {
            @Override
            public void onRoleCheckComplete(boolean hasRole) {
                if (!hasRole) {
                    // If user is not a trainer, log them out and redirect to login
                    Toast.makeText(TrainerActivity.this, 
                        "You don't have permission to access this area", 
                        Toast.LENGTH_LONG).show();
                    logout();
                }
            }

            @Override
            public void onRoleCheckFailed(String errorMessage) {
                // Handle error, perhaps show a message and continue
                Log.e(TAG, "Error checking role: " + errorMessage);
            }
        });
    }
    
    private void checkAuthenticationQuietly() {
        if (!firebaseHelper.isUserAuthenticated()) {
            Intent intent = new Intent(this, LoginActivity.class);
            startActivity(intent);
            finish();
        }
    }
    
    private void requestRequiredPermissions() {
        List<String> permissionsNeeded = new ArrayList<>();
        
        // Check for storage permissions based on SDK version
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // Android 13+ requires these specific permissions
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_IMAGES) 
                    != PackageManager.PERMISSION_GRANTED) {
                permissionsNeeded.add(Manifest.permission.READ_MEDIA_IMAGES);
            }
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_VIDEO) 
                    != PackageManager.PERMISSION_GRANTED) {
                permissionsNeeded.add(Manifest.permission.READ_MEDIA_VIDEO);
            }
        } else {
            // Older versions use READ_EXTERNAL_STORAGE
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE) 
                    != PackageManager.PERMISSION_GRANTED) {
                permissionsNeeded.add(Manifest.permission.READ_EXTERNAL_STORAGE);
            }
        }
        
        // Request any needed permissions
        if (!permissionsNeeded.isEmpty()) {
            ActivityCompat.requestPermissions(this, 
                permissionsNeeded.toArray(new String[0]), 
                PERMISSIONS_REQUEST_CODE);
        }
    }
    
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSIONS_REQUEST_CODE) {
            for (int i = 0; i < permissions.length; i++) {
                if (grantResults[i] != PackageManager.PERMISSION_GRANTED) {
                    // Permission was denied
                    Toast.makeText(this, 
                        "This permission is required for media uploads: " + permissions[i], 
                        Toast.LENGTH_LONG).show();
                }
            }
        }
    }
} 
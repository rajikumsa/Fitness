package com.arsiuniversity.fitness;

import android.content.Intent;
import android.content.res.Configuration;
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
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;

import com.arsiuniversity.fitness.base.BaseActivity;
import com.arsiuniversity.fitness.fragments.NutritionFragment;
import com.arsiuniversity.fitness.nutritionist.NutritionistDashboardFragment;
import com.arsiuniversity.fitness.nutritionist.NutritionistNutritionManagementFragment;
import com.arsiuniversity.fitness.nutritionist.NutritionistProfileFragment;
import com.arsiuniversity.fitness.utils.FirebaseHelper;
import com.bumptech.glide.Glide;
import com.bumptech.glide.request.RequestOptions;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.navigation.NavigationView;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class NutritionistActivity extends BaseActivity implements 
        BottomNavigationView.OnNavigationItemSelectedListener,
        NavigationView.OnNavigationItemSelectedListener {

    private static final String TAG = "NutritionistActivity";
    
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
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_nutritionist);
        
        // Initialize Firebase helper
        firebaseHelper = FirebaseHelper.getInstance();

        // Check authentication status without showing errors
        checkAuthenticationQuietly();
        
        // Setup ActionBar
        setSupportActionBar(findViewById(R.id.toolbar));
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Nutritionist Dashboard");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setHomeButtonEnabled(true);
        }

        // Initialize views
        initializeViews();
        
        // Set up navigation drawer
        setupDrawer();
        
        // Load the default fragment
        loadFragment(new NutritionistDashboardFragment());
        
        // Load nutritionist data for header
        loadNutritionistDataForHeader();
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
        bottomNavigationView = findViewById(R.id.nutritionistBottomNavigation);
        bottomNavigationView.setOnNavigationItemSelectedListener(this);
        
        drawerLayout = findViewById(R.id.nutritionist_drawer_layout);
        navigationView = findViewById(R.id.nutritionist_nav_view);
        
        // Get drawer header views
        View headerView = navigationView.getHeaderView(0);
        if (headerView != null) {
            headerImageView = headerView.findViewById(R.id.nutritionistHeaderImage);
            headerNameTextView = headerView.findViewById(R.id.nutritionistName);
            headerSpecializationTextView = headerView.findViewById(R.id.nutritionistSpecialization);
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

    @Override
    public boolean onNavigationItemSelected(@NonNull MenuItem item) {
        Fragment fragment = null;
        int itemId = item.getItemId();
        
        // Bottom navigation items
        if (itemId == R.id.navigation_dashboard) {
            fragment = new NutritionistDashboardFragment();
        } else if (itemId == R.id.navigation_nutrition_management) {
            fragment = new NutritionistNutritionManagementFragment();
        }
        // Drawer navigation items
        else if (itemId == R.id.nav_profile) {
            fragment = new NutritionistProfileFragment();
        } else if (itemId == R.id.nav_dashboard) {
            fragment = new NutritionistDashboardFragment();
        } else if (itemId == R.id.nav_nutrition_management) {
            fragment = new NutritionistNutritionManagementFragment();
        } else if (itemId == R.id.nav_feedback ||
                   itemId == R.id.nav_about ||
                   itemId == R.id.nav_settings) {
            // These are placeholder menu items
            Toast.makeText(this, "Feature coming soon: " + item.getTitle(), Toast.LENGTH_SHORT).show();
            drawerLayout.closeDrawer(GravityCompat.START);
            return true;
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
                    .replace(R.id.nutritionistFragmentContainer, fragment)
                    .setTransition(FragmentTransaction.TRANSIT_FRAGMENT_FADE)
                    .commit();
            return true;
        }
        return false;
    }
    
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.nutritionist_menu, menu);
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
        
        if (item.getItemId() == R.id.action_logout) {
            logout();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
    
    @Override
    public void onBackPressed() {
        // Close drawer if open when back is pressed
        if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
            drawerLayout.closeDrawer(GravityCompat.START);
        } else {
            super.onBackPressed();
        }
    }
    
    private void logout() {
        // Use Firebase to logout
        firebaseHelper.logoutUser();
        
        // Show logout message
        Toast.makeText(this, "Logged out successfully", Toast.LENGTH_SHORT).show();
        
        // Navigate back to login screen
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    @Override
    protected void onResume() {
        super.onResume();
        
        // A simple animation to draw attention to the hamburger menu on first launch
        if (getSupportActionBar() != null) {
            // Use shared preferences to track if this is the first time
            boolean isFirstLaunch = getPreferences(MODE_PRIVATE).getBoolean("first_launch", true);
            
            if (isFirstLaunch) {
                // Show a toast instruction
                Toast.makeText(this, 
                    "Tap the menu icon in the top left to access all nutritionist features", 
                    Toast.LENGTH_LONG).show();
                
                // Briefly show and hide the drawer on first launch to hint at its existence
                drawerLayout.postDelayed(() -> {
                    drawerLayout.openDrawer(GravityCompat.START);
                    drawerLayout.postDelayed(() -> {
                        if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
                            drawerLayout.closeDrawer(GravityCompat.START);
                        }
                    }, 1500); // Close after 1.5 seconds to give user time to see it
                }, 500); // Open after 500ms
                
                // Save that we've shown this
                getPreferences(MODE_PRIVATE).edit().putBoolean("first_launch", false).apply();
            }
        }
    }

    /**
     * Check authentication status without showing toasts
     */
    private void checkAuthenticationQuietly() {
        if (!firebaseHelper.isUserAuthenticated()) {
            // Log authentication issue but don't show to user
            Log.d("NutritionistActivity", "User is not authenticated with Firebase");
        }
    }

    /**
     * Load nutritionist data for the navigation drawer header
     */
    private void loadNutritionistDataForHeader() {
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
                    
                    // Then get nutritionist-specific data
                    FirebaseFirestore.getInstance()
                        .collection("nutritionists")
                        .document(userId)
                        .get()
                        .addOnSuccessListener(nutritionistDoc -> {
                            String qualification = "Nutrition Expert"; // Default value
                            
                            if (nutritionistDoc.exists()) {
                                String nutritionistQualification = nutritionistDoc.getString("qualification");
                                if (nutritionistQualification != null && !nutritionistQualification.isEmpty()) {
                                    qualification = nutritionistQualification;
                                }
                            }
                            
                            // Update the header
                            updateDrawerHeader(fullName, qualification, profileImageUrl);
                        })
                        .addOnFailureListener(e -> 
                            Log.e(TAG, "Error loading nutritionist data for header", e));
                }
            })
            .addOnFailureListener(e -> 
                Log.e(TAG, "Error loading user data for header", e));
    }
    
    /**
     * Update the navigation drawer header with nutritionist information
     * @param name Nutritionist's name
     * @param specialization Nutritionist's qualification/specialization
     * @param imageUrl Nutritionist's profile image URL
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
} 
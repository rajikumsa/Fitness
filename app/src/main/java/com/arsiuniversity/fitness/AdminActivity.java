package com.arsiuniversity.fitness;

import android.content.Intent;
import android.content.res.Configuration;
import android.os.Bundle;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ImageView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;

import com.arsiuniversity.fitness.admin.AdminDashboardFragment;
import com.arsiuniversity.fitness.admin.AdminProfileFragment;
import com.arsiuniversity.fitness.admin.PermissionRequestsFragment;
import com.arsiuniversity.fitness.admin.SettingsFragment;
import com.arsiuniversity.fitness.admin.StatisticsFragment;
import com.arsiuniversity.fitness.admin.UsersManagementFragment;
import com.arsiuniversity.fitness.base.BaseActivity;
import com.arsiuniversity.fitness.dialogs.LanguageSelectionDialog;
import com.arsiuniversity.fitness.utils.FirebaseHelper;
import com.arsiuniversity.fitness.utils.LocaleHelper;
import com.bumptech.glide.Glide;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.navigation.NavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.Locale;

public class AdminActivity extends BaseActivity implements 
        BottomNavigationView.OnNavigationItemSelectedListener,
        NavigationView.OnNavigationItemSelectedListener,
        LanguageSelectionDialog.OnLanguageSelectedListener {

    private BottomNavigationView bottomNavigationView;
    private FirebaseHelper firebaseHelper;
    private DrawerLayout drawerLayout;
    private NavigationView navigationView;
    private ActionBarDrawerToggle actionBarDrawerToggle;
    private ImageView profileImageView;
    private ListenerRegistration profileListener;
    private FirebaseUser currentUser;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin);
        
        // Initialize Firebase helper and Firestore
        firebaseHelper = FirebaseHelper.getInstance();
        db = FirebaseFirestore.getInstance();
        currentUser = FirebaseAuth.getInstance().getCurrentUser();

        // Check authentication status without showing errors
        checkAuthenticationQuietly();
        
        // Setup ActionBar
        setSupportActionBar(findViewById(R.id.toolbar));
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Admin Management");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setHomeButtonEnabled(true);
        }

        // Initialize views
        initializeViews();
        
        // Set up navigation drawer
        setupDrawer();
        
        // Load the default fragment
        loadFragment(new AdminDashboardFragment());
        
        // Load profile image for nav header
        loadProfileImage();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (profileListener != null) {
            profileListener.remove();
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
        bottomNavigationView = findViewById(R.id.adminBottomNavigation);
        bottomNavigationView.setOnNavigationItemSelectedListener(this);
        
        drawerLayout = findViewById(R.id.admin_drawer_layout);
        navigationView = findViewById(R.id.admin_nav_view);
        
        // Get the header view to access the profile image
        View headerView = navigationView.getHeaderView(0);
        if (headerView != null) {
            profileImageView = headerView.findViewById(R.id.adminProfileImage);
        }
    }
    
    private void loadProfileImage() {
        if (currentUser == null || profileImageView == null) {
            return;
        }
        
        // Set up a listener to get real-time updates on the profile image
        profileListener = db.collection("admins").document(currentUser.getUid())
            .addSnapshotListener((documentSnapshot, e) -> {
                if (e != null) {
                    Log.w("AdminActivity", "Listen failed.", e);
                    return;
                }

                if (documentSnapshot != null && documentSnapshot.exists()) {
                    String profileImageUrl = documentSnapshot.getString("profileImageUrl");
                    if (profileImageUrl != null && !profileImageUrl.isEmpty()) {
                        // Load profile image using Glide
                        Glide.with(this)
                             .load(profileImageUrl)
                             .centerCrop()
                             .placeholder(R.drawable.ic_profile)
                             .into(profileImageView);
                    }
                }
            });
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
            fragment = new AdminDashboardFragment();
        }
        // Drawer navigation items
        else if (itemId == R.id.nav_profile) {
            fragment = new AdminProfileFragment();
        } else if (itemId == R.id.nav_dashboard) {
            fragment = new AdminDashboardFragment();
        } else if (itemId == R.id.nav_user_management) {
            fragment = new UsersManagementFragment();
        } else if (itemId == R.id.nav_permission_requests) {
            fragment = new PermissionRequestsFragment();
        } else if (itemId == R.id.nav_statistics) {
            fragment = new StatisticsFragment();
        } else if (itemId == R.id.nav_settings) {
            fragment = new SettingsFragment();
        } else if (itemId == R.id.nav_feedback ||
                   itemId == R.id.nav_about) {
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
                    .replace(R.id.adminFragmentContainer, fragment)
                    .setTransition(FragmentTransaction.TRANSIT_FRAGMENT_FADE)
                    .commit();
            return true;
        }
        return false;
    }
    
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.admin_menu, menu);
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
                    "Tap the menu icon in the top left to access all management features", 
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
            Log.d("AdminActivity", "User is not authenticated with Firebase");
        }
    }

    @Override
    public void onLanguageSelected(String languageCode) {
        LocaleHelper.setLocale(this, languageCode);
        // Force configuration update
        Configuration configuration = getResources().getConfiguration();
        configuration.setLocale(new Locale(languageCode));
        getResources().updateConfiguration(configuration, getResources().getDisplayMetrics());
        // Recreate the activity
        recreate();
    }
} 
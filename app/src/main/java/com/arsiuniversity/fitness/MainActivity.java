package com.arsiuniversity.fitness;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.Bundle;
import android.os.IBinder;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.navigation.NavigationBarView;
import com.arsiuniversity.fitness.base.BaseActivity;
import com.arsiuniversity.fitness.fragments.HomeFragment;
import com.arsiuniversity.fitness.fragments.ExercisesFragment;
import com.arsiuniversity.fitness.fragments.NutritionFragment;
import com.arsiuniversity.fitness.fragments.ProgressFragment;
import com.arsiuniversity.fitness.fragments.MoreFragment;
import com.arsiuniversity.fitness.services.MusicService;
import java.util.List;

public class MainActivity extends BaseActivity implements NavigationBarView.OnItemSelectedListener {
    private BottomNavigationView bottomNavigationView;
    
    // Music service
    private MusicService musicService;
    private boolean musicServiceBound = false;
    private Intent musicServiceIntent;
    
    // Service connection
    private ServiceConnection musicServiceConnection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            MusicService.MusicBinder binder = (MusicService.MusicBinder) service;
            musicService = binder.getService();
            musicServiceBound = true;
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            musicServiceBound = false;
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Check authentication
        if (!com.arsiuniversity.fitness.utils.FirebaseHelper.getInstance().isUserAuthenticated()) {
            // Not authenticated, redirect to LoginActivity
            Intent intent = new Intent(this, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
            return;
        }

        setContentView(R.layout.activity_main);

        // Setup ActionBar
        setSupportActionBar(findViewById(R.id.toolbar));
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(R.string.home);
        }

        // Setup Bottom Navigation
        bottomNavigationView = findViewById(R.id.bottom_navigation);
        
        // Replace deprecated setOnNavigationItemSelectedListener with setOnItemSelectedListener
        bottomNavigationView.setOnItemSelectedListener(this);

        // Check if we need to navigate to a specific section (for nutritionist)
        String navigateTo = getIntent().getStringExtra("navigateTo");
        if (navigateTo != null && navigateTo.equals("nutrition")) {
            // Load Nutrition Fragment for nutritionist
            loadFragment(new NutritionFragment());
            bottomNavigationView.setSelectedItemId(R.id.navigation_nutrition);
            if (getSupportActionBar() != null) {
                getSupportActionBar().setTitle(R.string.nutrition);
            }
        } else if (savedInstanceState == null) {
            // Load Home Fragment by default
            loadFragment(new HomeFragment());
        }
        
        // Start and bind to the music service
        if (musicServiceIntent == null) {
            musicServiceIntent = new Intent(this, MusicService.class);
            bindService(musicServiceIntent, musicServiceConnection, Context.BIND_AUTO_CREATE);
            startService(musicServiceIntent);
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);
        // Debug menu item removed
        return true;
    }
    
    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.action_logout) {
            logout();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
    
    private void logout() {
        // Clear any saved login data here (if you have any)
        
        // Show logout message
        Toast.makeText(this, "Logged out successfully", Toast.LENGTH_SHORT).show();
        
        // Navigate back to login screen
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private boolean loadFragment(Fragment fragment) {
        if (fragment != null) {
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragment_container, fragment)
                    .commit();
            return true;
        }
        return false;
    }

    @Override
    public boolean onNavigationItemSelected(@NonNull MenuItem item) {
        Fragment fragment = null;
        String title = getString(R.string.app_name);

        int itemId = item.getItemId();
        if (itemId == R.id.navigation_home) {
            fragment = new HomeFragment();
            title = getString(R.string.home);
        } else if (itemId == R.id.navigation_exercises) {
            fragment = new ExercisesFragment();
            title = getString(R.string.exercises);
        } else if (itemId == R.id.navigation_nutrition) {
            fragment = new NutritionFragment();
            title = getString(R.string.nutrition);
        } else if (itemId == R.id.navigation_progress) {
            fragment = new ProgressFragment();
            title = getString(R.string.progress);
        } else if (itemId == R.id.navigation_more) {
            fragment = new MoreFragment();
            title = getString(R.string.more);
        }

        // Update toolbar title
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(title);
        }

        return loadFragment(fragment);
    }
    
    /**
     * Public method to navigate to the Progress fragment
     * This can be called from any fragment to show the progress page
     */
    public void navigateToProgressTab() {
        bottomNavigationView.setSelectedItemId(R.id.navigation_progress);
    }
    
    /**
     * Navigate to the nutrition tab with pre-selected category
     * @param args Bundle containing filter parameters like "exerciseCategory"
     */
    public void navigateToNutritionTab(Bundle args) {
        // First navigate to the nutrition tab
        bottomNavigationView.setSelectedItemId(R.id.navigation_nutrition);
        
        // Then pass the arguments to the fragment
        Fragment currentFragment = getSupportFragmentManager().findFragmentById(R.id.fragment_container);
        if (currentFragment instanceof NutritionFragment) {
            ((NutritionFragment) currentFragment).applyFilters(args);
        }
    }

    /**
     * Debug method to check workout plans assigned to the current user
     */
    private void debugWorkoutPlans() {
        if (!com.arsiuniversity.fitness.utils.FirebaseHelper.getInstance().isUserAuthenticated()) {
            Toast.makeText(this, "No user logged in", Toast.LENGTH_SHORT).show();
            return;
        }
        
        String userId = com.arsiuniversity.fitness.utils.FirebaseHelper.getInstance().getCurrentUser().getUid();
        Toast.makeText(this, "Checking workout plans for user: " + userId, Toast.LENGTH_SHORT).show();
        
        // First check all workout plans
        com.arsiuniversity.fitness.utils.FirebaseHelper.getInstance().getAllThirtyDayWorkoutPlans(
            new com.arsiuniversity.fitness.utils.FirebaseHelper.OnThirtyDayWorkoutPlansLoadedListener() {
                @Override
                public void onPlansLoaded(List<com.arsiuniversity.fitness.model.ThirtyDayWorkoutPlan> plans) {
                    StringBuilder sb = new StringBuilder();
                    sb.append("Found ").append(plans.size()).append(" total workout plans:\n\n");
                    
                    for (com.arsiuniversity.fitness.model.ThirtyDayWorkoutPlan plan : plans) {
                        sb.append("Plan: ").append(plan.getPlanName())
                          .append("\nID: ").append(plan.getPlanId())
                          .append("\nAssigned to: ").append(plan.getAssignedUserId() != null ? plan.getAssignedUserId() : "nobody")
                          .append("\n\n");
                    }
                    
                    // Now check plans assigned to this user
                    checkUserAssignedPlans(userId, sb.toString());
                }

                @Override
                public void onFailure(String errorMessage) {
                    Toast.makeText(MainActivity.this, "Error: " + errorMessage, Toast.LENGTH_LONG).show();
                }
            }
        );
    }
    
    /**
     * Check plans specifically assigned to the current user
     */
    private void checkUserAssignedPlans(String userId, final String allPlansInfo) {
        com.arsiuniversity.fitness.utils.FirebaseHelper.getInstance().getUserAssignedThirtyDayWorkoutPlans(
            userId, 
            new com.arsiuniversity.fitness.utils.FirebaseHelper.OnThirtyDayWorkoutPlansLoadedListener() {
                @Override
                public void onPlansLoaded(List<com.arsiuniversity.fitness.model.ThirtyDayWorkoutPlan> plans) {
                    StringBuilder sb = new StringBuilder();
                    sb.append("Found ").append(plans.size()).append(" plans assigned to current user:\n\n");
                    
                    for (com.arsiuniversity.fitness.model.ThirtyDayWorkoutPlan plan : plans) {
                        sb.append("Plan: ").append(plan.getPlanName())
                          .append("\nID: ").append(plan.getPlanId())
                          .append("\nDays with workouts: ").append(countWorkoutDays(plan))
                          .append("\n\n");
                    }
                    
                    // Display complete diagnostic information
                    displayDiagnosticInfo(allPlansInfo, sb.toString());
                }

                @Override
                public void onFailure(String errorMessage) {
                    displayDiagnosticInfo(allPlansInfo, "Error getting user plans: " + errorMessage);
                }
            }
        );
    }
    
    /**
     * Count the number of days that have workouts defined in a plan
     */
    private int countWorkoutDays(com.arsiuniversity.fitness.model.ThirtyDayWorkoutPlan plan) {
        int count = 0;
        for (int i = 1; i <= 30; i++) {
            if (plan.hasDayWorkout(i)) {
                count++;
            }
        }
        return count;
    }
    
    /**
     * Display diagnostic information in an alert dialog
     */
    private void displayDiagnosticInfo(String allPlansInfo, String userPlansInfo) {
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(this);
        builder.setTitle("Workout Plans Diagnostic");
        
        // Create scrollable view for the text
        android.widget.TextView textView = new android.widget.TextView(this);
        textView.setText(userPlansInfo + "\n\nALL PLANS:\n\n" + allPlansInfo);
        textView.setPadding(30, 30, 30, 30);
        
        android.widget.ScrollView scrollView = new android.widget.ScrollView(this);
        scrollView.addView(textView);
        
        builder.setView(scrollView);
        builder.setPositiveButton("OK", null);
        builder.setNeutralButton("Assign Selected Plan", (dialog, which) -> {
            promptAssignPlan();
        });
        builder.show();
    }
    
    /**
     * Prompt user to enter a plan ID to assign to themselves
     */
    private void promptAssignPlan() {
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(this);
        builder.setTitle("Assign Workout Plan");
        
        // Create input field
        final android.widget.EditText input = new android.widget.EditText(this);
        input.setHint("Enter plan ID to assign");
        builder.setView(input);
        
        builder.setPositiveButton("Assign", (dialog, which) -> {
            String planId = input.getText().toString().trim();
            if (!planId.isEmpty()) {
                assignPlanToCurrentUser(planId);
            }
        });
        builder.setNegativeButton("Cancel", null);
        builder.show();
    }
    
    /**
     * Assign a workout plan to the current user
     */
    private void assignPlanToCurrentUser(String planId) {
        String userId = com.arsiuniversity.fitness.utils.FirebaseHelper.getInstance().getCurrentUser().getUid();
        String userName = com.arsiuniversity.fitness.utils.FirebaseHelper.getInstance().getCurrentUser().getDisplayName();
        
        com.arsiuniversity.fitness.utils.FirebaseHelper.getInstance().assignWorkoutPlanToUser(
            planId, userId, userName, 
            new com.arsiuniversity.fitness.utils.FirebaseHelper.OnActionListener() {
                @Override
                public void onSuccess() {
                    Toast.makeText(MainActivity.this, "Successfully assigned plan to you!", Toast.LENGTH_SHORT).show();
                    // Refresh the home fragment to load the new plan
                    if (getSupportFragmentManager().findFragmentById(R.id.fragment_container) instanceof HomeFragment) {
                        loadFragment(new HomeFragment());
                    }
                }

                @Override
                public void onFailure(String errorMessage) {
                    Toast.makeText(MainActivity.this, "Error: " + errorMessage, Toast.LENGTH_LONG).show();
                }
            }
        );
    }

    @Override
    protected void onStart() {
        super.onStart();
        // Bind to the music service if not already bound
        if (musicServiceIntent == null) {
            musicServiceIntent = new Intent(this, MusicService.class);
            bindService(musicServiceIntent, musicServiceConnection, Context.BIND_AUTO_CREATE);
            startService(musicServiceIntent);
        }
    }
    
    @Override
    protected void onDestroy() {
        // Unbind from the music service
        if (musicServiceBound) {
            unbindService(musicServiceConnection);
            musicServiceBound = false;
        }
        super.onDestroy();
    }
    
    // Getter for music service (so fragments can access it)
    public MusicService getMusicService() {
        return musicService;
    }
    
    public boolean isMusicServiceBound() {
        return musicServiceBound;
    }
}

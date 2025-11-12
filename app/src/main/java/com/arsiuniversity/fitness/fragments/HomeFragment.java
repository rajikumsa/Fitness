package com.arsiuniversity.fitness.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.app.TimePickerDialog;
import android.app.DatePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.widget.TimePicker;
import android.widget.DatePicker;
import android.content.SharedPreferences;
import android.os.Handler;
import android.util.DisplayMetrics;
import android.widget.Button;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.core.app.NotificationCompat;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.LinearSmoothScroller;
import androidx.recyclerview.widget.SnapHelper;
import androidx.recyclerview.widget.PagerSnapHelper;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.arsiuniversity.fitness.R;
import com.arsiuniversity.fitness.model.Category;
import com.arsiuniversity.fitness.adapters.CategoryAdapter;
import com.arsiuniversity.fitness.fragments.TimerFragment;
import com.arsiuniversity.fitness.fragments.MusicFragment;
import com.arsiuniversity.fitness.fragments.ExercisesFragment;
import com.arsiuniversity.fitness.fragments.BrowseWorkoutPlansFragment;
import com.arsiuniversity.fitness.utils.AnimationUtils;
import com.arsiuniversity.fitness.utils.FirebaseHelper;
import com.arsiuniversity.fitness.model.Motivation;
import com.arsiuniversity.fitness.adapters.MotivationAdapter;
import com.arsiuniversity.fitness.model.ThirtyDayWorkoutPlan;
import com.arsiuniversity.fitness.model.WorkoutSession;
import com.arsiuniversity.fitness.fragments.WorkoutSessionFragment;
import com.arsiuniversity.fitness.fragments.UserWorkoutPlansFragment;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Random;

public class HomeFragment extends Fragment {

    private TextView greetingText;
    private ImageButton notificationButton;
    private LinearLayout timerButton, musicButton, chatButton;
    private RecyclerView categoryRecycler;
    private RecyclerView recommendedRecycler;
    private TextView recommendedTitle;
    private TextView viewAllButton;
    private Button startWorkoutButton;
    
    // We'll find ImageViews by their parent layout in case of ID issues
    private ImageView timerCircleImage, musicCircleImage, chatCircleImage;
    
    private FirebaseHelper firebaseHelper;
    private List<Motivation> motivationList = new ArrayList<>();
    private MotivationAdapter motivationAdapter;
    private Handler autoScrollHandler;
    private Runnable autoScrollRunnable;
    
    // Fields for workout plan
    private TextView workoutNameTextView;
    private TextView workoutStatsTextView;
    private ThirtyDayWorkoutPlan currentWorkoutPlan;
    private int currentDay = 1;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);

        // Initialize Firebase helper
        firebaseHelper = FirebaseHelper.getInstance();
        
        // Initialize views
        initViews(view);

        // Set greeting based on time of day
        setGreeting();

        // Set up categories RecyclerView
        setupCategoryRecycler(view);

        // Apply animations to circle backgrounds
        applyCircleAnimations();

        // Set up click listeners
        setupClickListeners();
        
        // Set up motivation recycler view
        setupMotivationRecycler();
        
        // Load user's workout plan
        loadUserWorkoutPlan();

        return view;
    }

    private void initViews(View view) {
        greetingText = view.findViewById(R.id.greeting_text);
        notificationButton = view.findViewById(R.id.notification_button);
        timerButton = view.findViewById(R.id.timer_button);
        musicButton = view.findViewById(R.id.music_button);
        chatButton = view.findViewById(R.id.chat_button);
        categoryRecycler = view.findViewById(R.id.category_recycler);
        recommendedRecycler = view.findViewById(R.id.recommended_recycler);
        recommendedTitle = view.findViewById(R.id.recommended_title);
        viewAllButton = view.findViewById(R.id.view_all_button);
        startWorkoutButton = view.findViewById(R.id.start_workout_button);
        
        // Set the title to Motivation
        if (recommendedTitle != null) {
            recommendedTitle.setText("Motivation");
        }
        
        // Find circle images safely without relying on specific IDs
        findCircleImages();
        
        // Initialize workout plan views
        workoutNameTextView = view.findViewById(R.id.workout_name);
        workoutStatsTextView = view.findViewById(R.id.workout_stats);
        
        // Disable start button until we load a plan
        if (startWorkoutButton != null) {
            startWorkoutButton.setEnabled(false);
            startWorkoutButton.setText("No Plan Available");
        }
    }
    
    private void findCircleImages() {
        // Find the first ImageView in each layout
        timerCircleImage = findFirstImageViewInLayout(timerButton);
        musicCircleImage = findFirstImageViewInLayout(musicButton);
        chatCircleImage = findFirstImageViewInLayout(chatButton);
    }
    
    private ImageView findFirstImageViewInLayout(ViewGroup layout) {
        if (layout == null) return null;
        
        // Check each child of the layout to find an ImageView
        for (int i = 0; i < layout.getChildCount(); i++) {
            View child = layout.getChildAt(i);
            if (child instanceof ImageView) {
                return (ImageView) child;
            }
        }
        return null;
    }
    
    private void applyCircleAnimations() {
        // Apply animations to each circle safely
        if (timerCircleImage != null) {
            AnimationUtils.setGlowingCircleBackgroundAndAnimate(timerCircleImage);
        }
        
        if (musicCircleImage != null) {
            // Add a slight delay for visual interest
            musicCircleImage.postDelayed(() -> {
                AnimationUtils.setGlowingCircleBackgroundAndAnimate(musicCircleImage);
            }, 300);
        }
        
        if (chatCircleImage != null) {
            // Add a longer delay for the third icon
            chatCircleImage.postDelayed(() -> {
                AnimationUtils.setGlowingCircleBackgroundAndAnimate(chatCircleImage);
            }, 600);
        }
        
        // If any image wasn't found, use the fallback approach
        if (timerCircleImage == null || musicCircleImage == null || chatCircleImage == null) {
            findAndAnimateCircleImages(timerButton);
            findAndAnimateCircleImages(musicButton);
            findAndAnimateCircleImages(chatButton);
        }
    }
    
    private void findAndAnimateCircleImages(ViewGroup parentView) {
        if (parentView == null) return;
        
        for (int i = 0; i < parentView.getChildCount(); i++) {
            View child = parentView.getChildAt(i);
            if (child instanceof ImageView) {
                // Apply rotation animation with slight delay for staggered effect
                int delay = new Random().nextInt(600); // Random delay up to 600ms
                child.postDelayed(() -> {
                    AnimationUtils.setCircleBackgroundAndAnimate(child);
                }, delay);
                break;
            }
        }
    }

    private void setupCategoryRecycler(View view) {
        categoryRecycler = view.findViewById(R.id.category_recycler);

        List<Category> categoryList = new ArrayList<>();
        // Add categories with their names and icon resource IDs
        categoryList.add(new Category("Strength", R.drawable.ic_exercise, new ArrayList<>()));
        categoryList.add(new Category("Obesity", R.drawable.ic_profile, new ArrayList<>()));
        categoryList.add(new Category("Health Problem", R.drawable.ic_help, new ArrayList<>()));
        // Add more categories as needed, with their own icons

        CategoryAdapter categoryAdapter = new CategoryAdapter(categoryList, position -> {
            // Handle category click if needed
            Toast.makeText(getContext(), "Selected category: " + categoryList.get(position).getName(), 
                Toast.LENGTH_SHORT).show();
        });

        categoryRecycler.setAdapter(categoryAdapter);
    }
    
    private void setupMotivationRecycler() {
        // Create motivation data
        createMotivationData();
        
        // Set up adapter
        motivationAdapter = new MotivationAdapter(motivationList);
        recommendedRecycler.setAdapter(motivationAdapter);
        
        // Add snap helper for snapping to items
        SnapHelper snapHelper = new PagerSnapHelper();
        snapHelper.attachToRecyclerView(recommendedRecycler);
        
        // Add touch listener to pause auto-scrolling when user interacts
        recommendedRecycler.addOnItemTouchListener(new RecyclerView.OnItemTouchListener() {
            private boolean isScrolling = false;
            
            @Override
            public boolean onInterceptTouchEvent(@NonNull RecyclerView rv, @NonNull android.view.MotionEvent e) {
                switch (e.getAction()) {
                    case android.view.MotionEvent.ACTION_DOWN:
                        stopAutoScrolling();
                        isScrolling = true;
                        break;
                    case android.view.MotionEvent.ACTION_UP:
                    case android.view.MotionEvent.ACTION_CANCEL:
                        if (isScrolling) {
                            isScrolling = false;
                            // Resume auto-scrolling after a delay
                            autoScrollHandler.postDelayed(() -> {
                                if (isAdded()) {
                                    startAutoScrolling();
                                }
                            }, 4000); // Resume after 4 seconds of inactivity
                        }
                        break;
                }
                return false;
            }

            @Override
            public void onTouchEvent(@NonNull RecyclerView rv, @NonNull android.view.MotionEvent e) {
            }

            @Override
            public void onRequestDisallowInterceptTouchEvent(boolean disallowIntercept) {
            }
        });
        
        // Set click listener for "View All"
        viewAllButton.setOnClickListener(v -> {
            // Navigate to a full list of motivational quotes
            Toast.makeText(getContext(), "View all motivational quotes", Toast.LENGTH_SHORT).show();
        });
        
        // Set up auto-scrolling for motivation cards
        startAutoScrolling();
    }
    
    private void startAutoScrolling() {
        final int scrollInterval = 4000; // 4 seconds
        autoScrollHandler = new Handler();
        autoScrollRunnable = new Runnable() {
            int currentPosition = 0;
            boolean isScrollingForward = true;
            
            @Override
            public void run() {
                if (recommendedRecycler == null || !isAdded()) {
                    return;
                }
                
                // Determine direction of scrolling
                if (isScrollingForward) {
                    if (currentPosition >= motivationAdapter.getItemCount() - 1) {
                        isScrollingForward = false;
                        currentPosition = motivationAdapter.getItemCount() - 1;
                    }
                } else {
                    if (currentPosition <= 0) {
                        isScrollingForward = true;
                        currentPosition = 0;
                    }
                }
                
                // Use smooth scroller for better animation
                RecyclerView.SmoothScroller smoothScroller = new LinearSmoothScroller(requireContext()) {
                    @Override
                    protected int getHorizontalSnapPreference() {
                        return LinearSmoothScroller.SNAP_TO_START;
                    }
                    
                    @Override
                    protected float calculateSpeedPerPixel(DisplayMetrics displayMetrics) {
                        // Adjust the speed of scrolling (higher value = slower scroll)
                        return 200f / displayMetrics.densityDpi;
                    }
                };
                
                smoothScroller.setTargetPosition(currentPosition);
                recommendedRecycler.getLayoutManager().startSmoothScroll(smoothScroller);
                
                // Update position for next scroll
                if (isScrollingForward) {
                    currentPosition++;
                } else {
                    currentPosition--;
                }
                
                // Post with a delay for next scroll
                autoScrollHandler.postDelayed(this, scrollInterval);
            }
        };
        
        // Start the auto-scrolling
        autoScrollHandler.postDelayed(autoScrollRunnable, scrollInterval);
    }
    
    private void stopAutoScrolling() {
        if (autoScrollHandler != null && autoScrollRunnable != null) {
            autoScrollHandler.removeCallbacks(autoScrollRunnable);
        }
    }
    
    private void createMotivationData() {
        motivationList.clear();
        
        // Add the motivation quotes with different background colors
        motivationList.add(new Motivation(
            "Strengthening your body means strengthening your life!",
            "Qaama kee jabeessuun jireenya kee jabeessuudha!",
            "ሰውነትህን ማጠናከር ሕይወትህን ማጠናከር ነው!",
            0
        ));
        
        motivationList.add(new Motivation(
            "A healthy and strong body.",
            "Qaama fayyaa fi jabaa.",
            "ጤናማ እና ጠንካራ ሰውነት!",
            1
        ));
        
        motivationList.add(new Motivation(
            "Healthy body → Healthy life!",
            "Fayyaan qaamaa → Fayyaa lubbuu!",
            "ጤና ሰውነት → ጤና ሕይወት!",
            2
        ));
        
        motivationList.add(new Motivation(
            "Don't stop, keep going!",
            "Hin dhaabbatin, itti fufi!",
            "አትቁም፣ ቀጥል!",
            3
        ));
        
        motivationList.add(new Motivation(
            "Every step counts—keep pushing!",
            "Darbi tokko tokko hunda ni bal'ina! Itti fufi!",
            "እያንዳንዱ እርምጃ አስፈላጊ ነው፣ ተጋ!",
            0
        ));
    }
    
    private void setGreeting() {
        Calendar calendar = Calendar.getInstance();
        int hourOfDay = calendar.get(Calendar.HOUR_OF_DAY);
        
        String greeting;
        if (hourOfDay < 12) {
            greeting = "Good morning";
        } else if (hourOfDay < 18) {
            greeting = "Good afternoon";
        } else {
            greeting = "Good evening";
        }
        
        // Get user's name if available
        String userName = "User";
        if (firebaseHelper.getCurrentUser() != null) {
            String displayName = firebaseHelper.getCurrentUser().getDisplayName();
            if (displayName != null && !displayName.isEmpty()) {
                userName = displayName.split(" ")[0]; // Use just the first name
            }
        }
        
        greetingText.setText(String.format("%s, %s!", greeting, userName));
    }
    
    private void setupClickListeners() {
        // Set up notification button click listener
        notificationButton.setOnClickListener(v -> {
            // Long press to test notification immediately
            notificationButton.setOnLongClickListener(longClick -> {
                testNotificationNow(getContext());
                return true;
            });
            
            showDatePickerDialog();
        });
        
        // Set up timer button click listener
        timerButton.setOnClickListener(v -> {
            navigateToFragment(new TimerFragment());
        });
        
        // Set up music button click listener
        musicButton.setOnClickListener(v -> {
            navigateToFragment(new MusicFragment());
        });
        
        // Set up chat button click listener
        chatButton.setOnClickListener(v -> {
            // Navigate to chat support
            Toast.makeText(getContext(), "Chat Support", Toast.LENGTH_SHORT).show();
        });
        
        // Set up Start Workout button click listener
        if (startWorkoutButton != null) {
            startWorkoutButton.setOnClickListener(v -> {
                if (currentWorkoutPlan != null) {
                    startWorkoutSession();
                } else {
                    Toast.makeText(getContext(), "No workout plan available", Toast.LENGTH_SHORT).show();
                    navigateToWorkoutPlans();
                }
            });
        }
        
        // Set up View All (workout plans) button click
        if (viewAllButton != null) {
            viewAllButton.setOnClickListener(v -> navigateToWorkoutPlans());
        }
    }
    
    private void navigateToFragment(Fragment fragment) {
        if (getActivity() != null) {
            getActivity().getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragment_container, fragment)
                    .addToBackStack(null)
                    .commit();
        }
    }
    
    private void saveAlarmInfo(Context context, long alarmTimeMillis, String timeString) {
        SharedPreferences prefs = context.getSharedPreferences("workout_prefs", Context.MODE_PRIVATE);
        prefs.edit()
                .putLong("alarm_time_millis", alarmTimeMillis)
                .putString("alarm_time_string", timeString)
                .apply();
    }
    
    private void scheduleAlarm(Context context, long alarmTimeMillis) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) {
            Log.e("HomeFragment", "AlarmManager is null");
            return;
        }

        // Check for permission to schedule exact alarms (Android 12+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (!alarmManager.canScheduleExactAlarms()) {
                // We don't have permission to schedule exact alarms
                Log.w("HomeFragment", "No permission to schedule exact alarms");
                
                // Show an explanation to the user
                Toast.makeText(context, 
                    "Please grant permission to set workout reminders", 
                    Toast.LENGTH_LONG).show();
                
                // Open settings page for the user to grant the permission
                Intent intent = new Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(intent);
                return;
            }
        }
        
        // Use WorkoutAlarmReceiver instead of inner AlarmReceiver class
        Intent intent = new Intent(context, com.arsiuniversity.fitness.utils.WorkoutAlarmReceiver.class);
        intent.setAction("com.arsiuniversity.fitness.WORKOUT_ALARM");
        
        // Get the time string to display
        SharedPreferences prefs = context.getSharedPreferences("workout_prefs", Context.MODE_PRIVATE);
        String timeString = prefs.getString("alarm_time_string", "");
        
        intent.putExtra("message", "It's time for your workout!");
        intent.putExtra("workout_time", timeString);
        
        // Include special flags to ensure broadcast is received
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(intent);
        }
        
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }
        
        // Create a unique request code based on the time
        int requestCode = (int) (alarmTimeMillis % Integer.MAX_VALUE);
        
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context, requestCode, intent, flags);
        
        // Schedule the alarm
        try {
            // Cancel any existing alarms with the same intent
            alarmManager.cancel(pendingIntent);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                // For reliable alarms on newer Android versions
                alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        alarmTimeMillis,
                        pendingIntent
                );
                // Log for debugging
                Log.d("HomeFragment", "Alarm scheduled for: " + new java.util.Date(alarmTimeMillis).toString() 
                        + " with time string: " + timeString);
            } else {
                alarmManager.setExact(
                        AlarmManager.RTC_WAKEUP,
                        alarmTimeMillis,
                        pendingIntent
                );
                // Log for debugging
                Log.d("HomeFragment", "Alarm scheduled for: " + new java.util.Date(alarmTimeMillis).toString()
                        + " with time string: " + timeString);
            }
            
            // Show toast confirmation
            Toast.makeText(context, "Alarm scheduled successfully for " + timeString, Toast.LENGTH_SHORT).show();
        } catch (SecurityException e) {
            Log.e("HomeFragment", "SecurityException when scheduling alarm", e);
            Toast.makeText(context, "Could not schedule alarm - permission denied", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Log.e("HomeFragment", "Error scheduling alarm", e);
            Toast.makeText(context, "Could not schedule alarm", Toast.LENGTH_LONG).show();
        }
    }
    
    // Method to test notification immediately
    private void testNotificationNow(Context context) {
        // Get current time string
        Calendar now = Calendar.getInstance();
        String amPm = now.get(Calendar.AM_PM) == Calendar.AM ? "AM" : "PM";
        int hour = now.get(Calendar.HOUR);
        if (hour == 0) hour = 12;
        String timeString = String.format("%02d:%02d %s", hour, now.get(Calendar.MINUTE), amPm);
        
        // Save for reference
        saveAlarmInfo(context, System.currentTimeMillis(), timeString);
        
        // Create intent for immediate broadcast
        Intent intent = new Intent(context, com.arsiuniversity.fitness.utils.WorkoutAlarmReceiver.class);
        intent.putExtra("message", "Testing workout notification!");
        intent.putExtra("workout_time", timeString);
        
        // Send broadcast directly
        context.sendBroadcast(intent);
        
        // Also try with context start service
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                intent.setAction("com.arsiuniversity.fitness.TEST_NOTIFICATION");
                context.startForegroundService(intent);
            }
        } catch (Exception e) {
            Log.e("HomeFragment", "Error starting foreground service", e);
        }
        
        // Log the action
        Log.d("HomeFragment", "Test notification broadcast sent for time: " + timeString);
        
        Toast.makeText(context, "Testing notification now...", Toast.LENGTH_SHORT).show();
    }
    
    /**
     * Load the user's assigned workout plan
     */
    private void loadUserWorkoutPlan() {
        if (firebaseHelper.getCurrentUser() == null) {
            Log.d("HomeFragment", "No user logged in, can't load workout plan");
            updateWorkoutPlanUI(null);
            return;
        }
        
        String userId = firebaseHelper.getCurrentUser().getUid();
        Log.d("HomeFragment", "Loading workout plans for user: " + userId);
        
        // Show loading state
        if (workoutNameTextView != null) {
            workoutNameTextView.setText("Loading workout plan...");
        }
        if (workoutStatsTextView != null) {
            workoutStatsTextView.setText("");
        }
        
        try {
            // Get user's assigned 30-day workout plans
            Log.d("HomeFragment", "Starting query for assigned workout plans");
            firebaseHelper.getUserAssignedThirtyDayWorkoutPlans(userId, new FirebaseHelper.OnThirtyDayWorkoutPlansLoadedListener() {
                @Override
                public void onPlansLoaded(List<ThirtyDayWorkoutPlan> plans) {
                    if (getActivity() == null) return;
                    
                    getActivity().runOnUiThread(() -> {
                        try {
                            if (plans == null) {
                                Log.e("HomeFragment", "Received null plans list from Firebase");
                                updateWorkoutPlanUI(null);
                                return;
                            }
                            
                            Log.d("HomeFragment", "Received " + plans.size() + " workout plans");
                            
                            if (plans.isEmpty()) {
                                // No assigned plans found
                                Log.d("HomeFragment", "No workout plans assigned to this user");
                                updateWorkoutPlanUI(null);
                            } else {
                                // Use the first assigned plan (we could also add a UI to select from multiple plans)
                                ThirtyDayWorkoutPlan plan = plans.get(0);
                                if (plan == null) {
                                    Log.e("HomeFragment", "Received null plan in non-empty list");
                                    updateWorkoutPlanUI(null);
                                    return;
                                }
                                
                                Log.d("HomeFragment", "Found workout plan: " + plan.getPlanName() + 
                                      " (ID: " + plan.getPlanId() + 
                                      ", Assigned to user: " + plan.getAssignedUserId() + ")");
                                
                                currentWorkoutPlan = plan;
                                
                                // Find the current day (first incomplete day)
                                currentDay = findNextIncompleteDay(plan);
                                Log.d("HomeFragment", "Current day for workout: " + currentDay);
                                
                                // Update UI with plan details
                                updateWorkoutPlanUI(plan);
                            }
                        } catch (Exception e) {
                            Log.e("HomeFragment", "Error processing workout plans: " + e.getMessage(), e);
                            updateWorkoutPlanUI(null);
                            if (getContext() != null) {
                                Toast.makeText(getContext(), "Error loading workout plan: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                            }
                        }
                    });
                }

                @Override
                public void onFailure(String errorMessage) {
                    if (getActivity() == null) return;
                    
                    getActivity().runOnUiThread(() -> {
                        Log.e("HomeFragment", "Failed to load workout plans: " + errorMessage);
                        Toast.makeText(getContext(), "Failed to load workout plan: " + errorMessage, Toast.LENGTH_SHORT).show();
                        updateWorkoutPlanUI(null);
                    });
                }
            });
        } catch (Exception e) {
            Log.e("HomeFragment", "Exception while loading workout plans: " + e.getMessage(), e);
            updateWorkoutPlanUI(null);
            if (getContext() != null) {
                Toast.makeText(getContext(), "Error loading workout plan: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        }
    }
    
    /**
     * Find the next incomplete day in the workout plan
     */
    private int findNextIncompleteDay(ThirtyDayWorkoutPlan plan) {
        if (plan == null) return 1;
        
        for (int i = 1; i <= 30; i++) {
            ThirtyDayWorkoutPlan.WorkoutDay day = plan.getWorkoutDay(i);
            if (day.hasWorkout() && !day.isCompleted()) {
                return i;
            }
        }
        
        // If all days are complete, return day 1 (restart)
        return 1;
    }
    
    /**
     * Update the UI with workout plan details
     */
    private void updateWorkoutPlanUI(ThirtyDayWorkoutPlan plan) {
        if (plan == null) {
            // No plan available
            if (workoutNameTextView != null) {
                workoutNameTextView.setText("No Workout Plan");
            }
            if (workoutStatsTextView != null) {
                workoutStatsTextView.setText("Your trainer has not assigned a workout plan yet");
            }
            if (startWorkoutButton != null) {
                startWorkoutButton.setEnabled(false);
                startWorkoutButton.setText("No Plan Available");
            }
        } else {
            // Show plan details
            if (workoutNameTextView != null) {
                workoutNameTextView.setText(plan.getPlanName());
            }
            
            // Get current day's workout details
            ThirtyDayWorkoutPlan.WorkoutDay day = plan.getWorkoutDay(currentDay);
            
            if (workoutStatsTextView != null) {
                if (day.hasWorkout()) {
                    String stats = "Day " + currentDay + ": " + day.getCategory() + " (" + day.getDifficulty() + ")";
                    workoutStatsTextView.setText(stats);
                } else {
                    workoutStatsTextView.setText("Day " + currentDay + " is not yet defined by your trainer");
                }
            }
            
            if (startWorkoutButton != null) {
                if (day.hasWorkout()) {
                    startWorkoutButton.setEnabled(true);
                    startWorkoutButton.setText("Start Now");
                } else {
                    startWorkoutButton.setEnabled(false);
                    startWorkoutButton.setText("Not Available");
                }
            }
        }
    }
    
    /**
     * Start a workout session from the current plan and day
     */
    private void startWorkoutSession() {
        if (currentWorkoutPlan == null || getContext() == null) return;
        
        String userId = firebaseHelper.getCurrentUser().getUid();
        
        // Show loading state
        startWorkoutButton.setEnabled(false);
        startWorkoutButton.setText("Starting...");
        
        // Start the workout session
        firebaseHelper.startThirtyDayWorkoutSession(
                userId, 
                currentWorkoutPlan.getPlanId(), 
                currentDay, 
                new FirebaseHelper.OnSessionActionListener() {
                    @Override
                    public void onSuccess(WorkoutSession session) {
                        if (getActivity() == null) return;
                        
                        getActivity().runOnUiThread(() -> {
                            // Reset the button state
                            startWorkoutButton.setEnabled(true);
                            startWorkoutButton.setText("Start Now");
                            
                            // Show success message
                            Toast.makeText(getContext(), 
                                    "Workout session started: Day " + currentDay, 
                                    Toast.LENGTH_SHORT).show();
                            
                            // Navigate to a workout session fragment or activity
                            navigateToWorkoutSession(session);
                        });
                    }

                    @Override
                    public void onFailure(String errorMessage) {
                        if (getActivity() == null) return;
                        
                        getActivity().runOnUiThread(() -> {
                            // Reset the button state
                            startWorkoutButton.setEnabled(true);
                            startWorkoutButton.setText("Start Now");
                            
                            // Show error message
                            Toast.makeText(getContext(), 
                                    "Failed to start workout: " + errorMessage, 
                                    Toast.LENGTH_SHORT).show();
                        });
                    }
                });
    }
    
    /**
     * Navigate to the workout session screen
     */
    private void navigateToWorkoutSession(WorkoutSession session) {
        // Create bundle with session data
        Bundle args = new Bundle();
        args.putString("sessionId", session.getSessionId());
        
        // Create and navigate to workout session fragment
        WorkoutSessionFragment fragment = new WorkoutSessionFragment();
        fragment.setArguments(args);
        
        if (getActivity() != null) {
            getActivity().getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragment_container, fragment)
                    .addToBackStack(null)
                    .commit();
        }
    }
    
    /**
     * Navigate to the user's workout plans screen
     */
    private void navigateToWorkoutPlans() {
        if (getActivity() != null) {
            // Navigate to workout plans fragment
            getActivity().getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragment_container, new UserWorkoutPlansFragment())
                    .addToBackStack(null)
                    .commit();
        }
    }
    
    private void showDatePickerDialog() {
        if (getContext() == null) return;
        
        final Calendar calendar = Calendar.getInstance();
        int year = calendar.get(Calendar.YEAR);
        int month = calendar.get(Calendar.MONTH);
        int day = calendar.get(Calendar.DAY_OF_MONTH);
        
        DatePickerDialog datePickerDialog = new DatePickerDialog(
            getContext(),
            (view, selectedYear, selectedMonth, selectedDay) -> {
                // Save selected date
                Calendar selectedCalendar = Calendar.getInstance();
                selectedCalendar.set(Calendar.YEAR, selectedYear);
                selectedCalendar.set(Calendar.MONTH, selectedMonth);
                selectedCalendar.set(Calendar.DAY_OF_MONTH, selectedDay);
                
                // Show time picker after date is selected
                showTimePickerDialog(selectedCalendar);
            },
            year, month, day
        );
        
        // Show date picker
        datePickerDialog.show();
    }
    
    private void showTimePickerDialog(Calendar selectedDate) {
        if (getContext() == null) return;
        
        final Calendar calendar = Calendar.getInstance();
        int hour = calendar.get(Calendar.HOUR_OF_DAY);
        int minute = calendar.get(Calendar.MINUTE);
        
        TimePickerDialog timePickerDialog = new TimePickerDialog(
            getContext(),
            (view, hourOfDay, selectedMinute) -> {
                // Set the time on the selected date
                selectedDate.set(Calendar.HOUR_OF_DAY, hourOfDay);
                selectedDate.set(Calendar.MINUTE, selectedMinute);
                selectedDate.set(Calendar.SECOND, 0);
                
                // Format time for display with AM/PM
                String amPm = hourOfDay < 12 ? "AM" : "PM";
                int displayHour = hourOfDay % 12;
                if (displayHour == 0) displayHour = 12; // Convert 0 to 12 for 12 AM
                String timeString = String.format("%02d:%02d %s", displayHour, selectedMinute, amPm);
                
                // Schedule the notification
                long notificationTimeMillis = selectedDate.getTimeInMillis();
                
                // Only schedule if the time is in the future
                if (notificationTimeMillis > System.currentTimeMillis()) {
                    // Save alarm info
                    saveAlarmInfo(getContext(), notificationTimeMillis, timeString);
                    
                    // Schedule the alarm
                    scheduleAlarm(getContext(), notificationTimeMillis);
                    
                    // Show confirmation
                    String formattedDate = String.format("%02d/%02d/%04d", 
                        selectedDate.get(Calendar.DAY_OF_MONTH),
                        selectedDate.get(Calendar.MONTH) + 1,
                        selectedDate.get(Calendar.YEAR));
                    
                    Toast.makeText(getContext(), 
                        "Workout notification set for " + formattedDate + " at " + timeString, 
                        Toast.LENGTH_LONG).show();
                } else {
                    // Show error for past time
                    Toast.makeText(getContext(), "Please select a future time", Toast.LENGTH_SHORT).show();
                }
            },
            hour, minute, false // Changed to false to use 12-hour format
        );
        
        // Show time picker
        timePickerDialog.show();
    }
    
    @Override
    public void onResume() {
        super.onResume();
        // Reload user's workout plan when returning to this fragment
        loadUserWorkoutPlan();
        // Restart auto-scrolling
        startAutoScrolling();
    }

    @Override
    public void onPause() {
        super.onPause();
        // Stop auto-scrolling
        stopAutoScrolling();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        
        if (requestCode == 100) {  // Notification permission request code
            if (grantResults.length > 0 && grantResults[0] == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                // Permission granted
                Toast.makeText(getContext(), "Notification permission granted", Toast.LENGTH_SHORT).show();
            } else {
                // Permission denied
                Toast.makeText(getContext(), 
                    "Notification permission denied. You won't receive workout reminders.", 
                    Toast.LENGTH_LONG).show();
            }
        }
    }
}

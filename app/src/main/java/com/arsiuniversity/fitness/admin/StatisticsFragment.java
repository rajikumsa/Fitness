package com.arsiuniversity.fitness.admin;

import android.animation.ValueAnimator;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.arsiuniversity.fitness.R;
import com.arsiuniversity.fitness.utils.FirebaseHelper;
import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.util.Calendar;
import java.util.Date;
import java.util.concurrent.atomic.AtomicInteger;

public class StatisticsFragment extends Fragment {

    private TextView totalUsersCount, activeUsersCount, newUsersCount;
    private TextView totalTrainersCount, totalWorkoutsCount;
    private TextView totalSessionsCount, avgSessionDuration;
    private CircularProgressIndicator progressIndicator;
    private Button refreshStatsButton;
    private FirebaseHelper firebaseHelper;
    private FirebaseFirestore db;
    private View[] userBars, trainerBars, sessionBars;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_statistics, container, false);

        // Initialize Firebase helper and Firestore
        firebaseHelper = FirebaseHelper.getInstance();
        db = FirebaseFirestore.getInstance();

        // Initialize views
        initializeViews(view);

        // Setup click listener for refresh button
        refreshStatsButton.setOnClickListener(v -> loadStatistics());

        // Load statistics
        loadStatistics();

        return view;
    }

    private void initializeViews(View view) {
        totalUsersCount = view.findViewById(R.id.totalUsersCount);
        activeUsersCount = view.findViewById(R.id.activeUsersCount);
        newUsersCount = view.findViewById(R.id.newUsersCount);

        totalTrainersCount = view.findViewById(R.id.totalTrainersCount);
        totalWorkoutsCount = view.findViewById(R.id.totalWorkoutsCount);

        totalSessionsCount = view.findViewById(R.id.totalSessionsCount);
        avgSessionDuration = view.findViewById(R.id.avgSessionDuration);

        refreshStatsButton = view.findViewById(R.id.refreshStatsButton);
        progressIndicator = view.findViewById(R.id.statsProgressIndicator);

        // Find all the bar views for animations
        userBars = new View[3];
        userBars[0] = view.findViewById(R.id.totalUsersBar);
        userBars[1] = view.findViewById(R.id.activeUsersBar);
        userBars[2] = view.findViewById(R.id.newUsersBar);

        trainerBars = new View[2];
        trainerBars[0] = view.findViewById(R.id.totalTrainersBar);
        trainerBars[1] = view.findViewById(R.id.totalWorkoutsBar);

        sessionBars = new View[2];
        sessionBars[0] = view.findViewById(R.id.totalSessionsBar);
        sessionBars[1] = view.findViewById(R.id.avgSessionDurationBar);

        // Initially set all bar widths to 0
        for (View bar : userBars) {
            if (bar != null) {
                bar.getLayoutParams().width = 0;
                bar.requestLayout();
            }
        }
        for (View bar : trainerBars) {
            if (bar != null) {
                bar.getLayoutParams().width = 0;
                bar.requestLayout();
            }
        }
        for (View bar : sessionBars) {
            if (bar != null) {
                bar.getLayoutParams().width = 0;
                bar.requestLayout();
            }
        }
    }

    private void loadStatistics() {
        if (!isAdded() || getActivity() == null) {
            return;
        }

        // Show loading indicator
        progressIndicator.setVisibility(View.VISIBLE);

        // Calculate date 30 days ago for new users statistic
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.DAY_OF_YEAR, -30);
        Date thirtyDaysAgo = calendar.getTime();

        // Counter for parallel queries
        AtomicInteger pendingQueries = new AtomicInteger(7);
        int[] stats = new int[7]; // Store results in this array

        // 1. Get total users count
        db.collection("users").get().addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                stats[0] = task.getResult().size();
                animateTextCounter(totalUsersCount, 0, stats[0]);
            }
            if (pendingQueries.decrementAndGet() == 0) {
                completeStatsLoading(stats);
            }
        });

        // 2. Get active users count
        db.collection("users")
            .whereEqualTo("active", true)
            .get()
            .addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    stats[1] = task.getResult().size();
                    animateTextCounter(activeUsersCount, 0, stats[1]);
                }
                if (pendingQueries.decrementAndGet() == 0) {
                    completeStatsLoading(stats);
                }
            });

        // 3. Get new users in last 30 days
        db.collection("users")
            .whereGreaterThan("createdAt", thirtyDaysAgo)
            .get()
            .addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    stats[2] = task.getResult().size();
                    animateTextCounter(newUsersCount, 0, stats[2]);
                }
                if (pendingQueries.decrementAndGet() == 0) {
                    completeStatsLoading(stats);
                }
            });

        // 4. Get total trainers count
        db.collection("users")
            .whereEqualTo("role", "trainer")
            .get()
            .addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    stats[3] = task.getResult().size();
                    animateTextCounter(totalTrainersCount, 0, stats[3]);
                }
                if (pendingQueries.decrementAndGet() == 0) {
                    completeStatsLoading(stats);
                }
            });

        // 5. Get total workout plans
        db.collection("workoutPlans")
            .get()
            .addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    stats[4] = task.getResult().size();
                    animateTextCounter(totalWorkoutsCount, 0, stats[4]);
                }
                if (pendingQueries.decrementAndGet() == 0) {
                    completeStatsLoading(stats);
                }
            });

        // 6. Get total workout sessions
        db.collection("workoutSessions")
            .get()
            .addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    stats[5] = task.getResult().size();
                    animateTextCounter(totalSessionsCount, 0, stats[5]);
                }
                if (pendingQueries.decrementAndGet() == 0) {
                    completeStatsLoading(stats);
                }
            });

        // 7. Calculate average session duration
        db.collection("workoutSessions")
            .get()
            .addOnCompleteListener(task -> {
                if (task.isSuccessful() && !task.getResult().isEmpty()) {
                    int totalSessions = task.getResult().size();
                    int totalMinutes = 0;
                    
                    for (int i = 0; i < task.getResult().size(); i++) {
                        // Try to get duration field, default to 0 if not available
                        Object durationObj = task.getResult().getDocuments().get(i).get("durationMinutes");
                        if (durationObj instanceof Number) {
                            totalMinutes += ((Number) durationObj).intValue();
                        } else if (durationObj instanceof Long) {
                            totalMinutes += ((Long) durationObj).intValue();
                        }
                    }
                    
                    int avgMinutes = totalSessions > 0 ? totalMinutes / totalSessions : 0;
                    stats[6] = avgMinutes;
                    animateTextCounter(avgSessionDuration, 0, avgMinutes);
                } else {
                    stats[6] = 0;
                    avgSessionDuration.setText("0");
                }
                if (pendingQueries.decrementAndGet() == 0) {
                    completeStatsLoading(stats);
                }
            });
    }

    private void completeStatsLoading(int[] stats) {
        if (!isAdded() || getActivity() == null) {
            return;
        }

        getActivity().runOnUiThread(() -> {
            // Hide loading indicator
            progressIndicator.setVisibility(View.GONE);

            // Animate bars based on stats values
            animateUserBars(stats);
            animateTrainerBars(stats);
            animateSessionBars(stats);

            // Show toast to confirm stats are loaded
            Toast.makeText(getContext(), "Statistics updated", Toast.LENGTH_SHORT).show();
        });
    }

    private void animateUserBars(int[] stats) {
        // Calculate max width for scaling (adjust based on parent width)
        int parentWidth = ((View) userBars[0].getParent()).getWidth() - 32; // 32 for padding
        
        int totalUsers = stats[0];
        int activeUsers = stats[1];
        int newUsers = stats[2];
        
        // Scale values if totalUsers > 0
        if (totalUsers > 0) {
            animateBarWidth(userBars[0], 0, parentWidth);
            animateBarWidth(userBars[1], 0, (int)(parentWidth * (activeUsers / (float)totalUsers)));
            animateBarWidth(userBars[2], 0, (int)(parentWidth * (newUsers / (float)totalUsers)));
        }
    }
    
    private void animateTrainerBars(int[] stats) {
        // Calculate max width for scaling
        int parentWidth = ((View) trainerBars[0].getParent()).getWidth() - 32; // 32 for padding
        
        int totalTrainers = stats[3];
        int totalWorkouts = stats[4];
        int maxValue = Math.max(totalTrainers, totalWorkouts);
        
        // Scale values if maxValue > 0
        if (maxValue > 0) {
            animateBarWidth(trainerBars[0], 0, (int)(parentWidth * (totalTrainers / (float)maxValue)));
            animateBarWidth(trainerBars[1], 0, (int)(parentWidth * (totalWorkouts / (float)maxValue)));
        }
    }
    
    private void animateSessionBars(int[] stats) {
        // Calculate max width for scaling
        int parentWidth = ((View) sessionBars[0].getParent()).getWidth() - 32; // 32 for padding
        
        int totalSessions = stats[5];
        int avgDuration = stats[6];
        
        // Set arbitrary max duration for scaling the bar (e.g. 120 minutes)
        int maxDuration = 120;
        
        if (totalSessions > 0) {
            animateBarWidth(sessionBars[0], 0, parentWidth);
            animateBarWidth(sessionBars[1], 0, (int)(parentWidth * (Math.min(avgDuration, maxDuration) / (float)maxDuration)));
        }
    }

    private void animateTextCounter(final TextView textView, int startValue, int endValue) {
        if (textView == null || !isAdded()) return;

        ValueAnimator animator = ValueAnimator.ofInt(startValue, endValue);
        animator.setDuration(1000);
        animator.setInterpolator(new AccelerateDecelerateInterpolator());
        animator.addUpdateListener(animation -> {
            if (isAdded() && textView != null) {
                try {
                    int animatedValue = (int) animation.getAnimatedValue();
                    textView.setText(String.valueOf(animatedValue));
                } catch (Exception e) {
                    // Handle potential exceptions during animation
                    textView.setText(String.valueOf(endValue));
                }
            }
        });
        animator.start();
    }

    private void animateBarWidth(final View view, int startWidth, int endWidth) {
        if (view == null || !isAdded() || endWidth < 0) return;

        ValueAnimator animator = ValueAnimator.ofInt(startWidth, endWidth);
        animator.setDuration(1000);
        animator.setInterpolator(new AccelerateDecelerateInterpolator());
        animator.addUpdateListener(animation -> {
            if (isAdded() && view != null) {
                try {
                    int animatedValue = (int) animation.getAnimatedValue();
                    ViewGroup.LayoutParams params = view.getLayoutParams();
                    params.width = animatedValue;
                    view.setLayoutParams(params);
                } catch (Exception e) {
                    // Handle potential exceptions during animation
                    ViewGroup.LayoutParams params = view.getLayoutParams();
                    params.width = endWidth;
                    view.setLayoutParams(params);
                }
            }
        });
        animator.start();
    }
} 
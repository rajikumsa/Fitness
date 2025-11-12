package com.arsiuniversity.fitness.fragments;

import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.arsiuniversity.fitness.R;
import com.arsiuniversity.fitness.model.ThirtyDayWorkoutPlan;
import com.arsiuniversity.fitness.model.WorkoutSession;
import com.arsiuniversity.fitness.utils.FirebaseHelper;
import com.google.android.material.progressindicator.CircularProgressIndicator;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/**
 * Fragment for displaying and managing an active workout session
 */
public class WorkoutSessionFragment extends Fragment {
    
    private TextView sessionTitleTextView;
    private TextView sessionDescriptionTextView;
    private TextView timerTextView;
    private CircularProgressIndicator progressIndicator;
    private Button completeButton;
    private Button pauseResumeButton;
    
    private FirebaseHelper firebaseHelper;
    private String sessionId;
    private WorkoutSession workoutSession;
    
    private CountDownTimer timer;
    private long startTimeMillis;
    private long elapsedTimeMillis;
    private boolean isPaused = false;
    
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_workout_session, container, false);
        
        // Initialize Firebase helper
        firebaseHelper = FirebaseHelper.getInstance();
        
        // Get session ID from arguments
        if (getArguments() != null) {
            sessionId = getArguments().getString("sessionId");
        }
        
        // Initialize views
        initViews(view);
        
        // Load session data
        if (sessionId != null && !sessionId.isEmpty()) {
        loadSessionData();
        } else {
            // No session ID provided
            showError("No workout session ID provided");
        }
        
        return view;
    }

    private void initViews(View view) {
        sessionTitleTextView = view.findViewById(R.id.sessionTitleTextView);
        sessionDescriptionTextView = view.findViewById(R.id.sessionDescriptionTextView);
        timerTextView = view.findViewById(R.id.timerTextView);
        progressIndicator = view.findViewById(R.id.progressIndicator);
        completeButton = view.findViewById(R.id.completeButton);
        pauseResumeButton = view.findViewById(R.id.pauseResumeButton);
        
        // Set initial states
        completeButton.setEnabled(false);
        pauseResumeButton.setEnabled(false);
        
        // Set click listeners
        completeButton.setOnClickListener(v -> completeSession());
        pauseResumeButton.setOnClickListener(v -> togglePauseResume());
    }
    
    private void loadSessionData() {
        if (progressIndicator != null) {
            progressIndicator.setVisibility(View.VISIBLE);
        }
        
        firebaseHelper.getWorkoutSession(sessionId, new FirebaseHelper.OnSessionActionListener() {
            @Override
            public void onSuccess(WorkoutSession session) {
                if (getActivity() == null) return;
                
                    getActivity().runOnUiThread(() -> {
                    workoutSession = session;
                        updateUI();
                    startTimer();
                    
                    if (progressIndicator != null) {
                        progressIndicator.setVisibility(View.GONE);
                    }
                    });
            }

            @Override
            public void onFailure(String errorMessage) {
                if (getActivity() == null) return;
                
                    getActivity().runOnUiThread(() -> {
                    showError("Failed to load workout session: " + errorMessage);
                    
                    if (progressIndicator != null) {
                        progressIndicator.setVisibility(View.GONE);
                    }
                });
            }
        });
    }
    
    private void updateUI() {
        if (workoutSession == null) return;
        
        // Update the title
        if (sessionTitleTextView != null) {
            sessionTitleTextView.setText(workoutSession.getWorkoutType());
        }
        
        // Update the description
        if (sessionDescriptionTextView != null) {
            String details = workoutSession.getWorkoutDescription();
            if (workoutSession.getCategory() != null && !workoutSession.getCategory().isEmpty()) {
                details += "\nCategory: " + workoutSession.getCategory();
            }
            if (workoutSession.getDifficulty() != null && !workoutSession.getDifficulty().isEmpty()) {
                details += "\nDifficulty: " + workoutSession.getDifficulty();
            }
            sessionDescriptionTextView.setText(details);
        }
        
        // Enable buttons
        completeButton.setEnabled(true);
        pauseResumeButton.setEnabled(true);
    }
    
    private void startTimer() {
        // Record start time
        startTimeMillis = System.currentTimeMillis();
        elapsedTimeMillis = 0;
        
        // Start the timer
        timer = new CountDownTimer(Long.MAX_VALUE, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                if (!isPaused) {
                    elapsedTimeMillis = System.currentTimeMillis() - startTimeMillis;
                    updateTimerDisplay();
                }
            }

            @Override
            public void onFinish() {
                // This won't be called since we're using Long.MAX_VALUE
            }
        }.start();
    }
    
    private void updateTimerDisplay() {
        if (timerTextView == null) return;
        
        // Format the time as HH:MM:SS
        long hours = TimeUnit.MILLISECONDS.toHours(elapsedTimeMillis);
        long minutes = TimeUnit.MILLISECONDS.toMinutes(elapsedTimeMillis) % 60;
        long seconds = TimeUnit.MILLISECONDS.toSeconds(elapsedTimeMillis) % 60;
        
        String timeString = String.format(Locale.getDefault(), "%02d:%02d:%02d", hours, minutes, seconds);
        timerTextView.setText(timeString);
    }
    
    private void togglePauseResume() {
        isPaused = !isPaused;
        
        if (isPaused) {
            pauseResumeButton.setText("Resume");
        } else {
            pauseResumeButton.setText("Pause");
            // Adjust the start time to account for the paused duration
            startTimeMillis = System.currentTimeMillis() - elapsedTimeMillis;
        }
    }
    
    private void completeSession() {
        if (workoutSession == null) return;
        
        // Disable buttons to prevent multiple clicks
        completeButton.setEnabled(false);
        pauseResumeButton.setEnabled(false);
        
        // Stop the timer
        if (timer != null) {
            timer.cancel();
            timer = null;
        }
        
        // Update session with end time and duration
        Date endTime = new Date();
        workoutSession.setEndTime(endTime);
        
        // Calculate duration in minutes (rounded up)
        long durationMinutes = (long) Math.ceil(elapsedTimeMillis / 60000.0);
        workoutSession.setDurationMinutes((int) durationMinutes);
        
        // Calculate calories burned (simple estimation: 10 calories per minute)
        int estimatedCalories = (int) (durationMinutes * 10);
        workoutSession.setCaloriesBurned(estimatedCalories);
        
        // Set session status to completed
        workoutSession.setStatus("completed");
        workoutSession.setInProgress(false);
        
        // Show a loading indicator
        if (progressIndicator != null) {
            progressIndicator.setVisibility(View.VISIBLE);
        }
        
        // Save the completed session
        firebaseHelper.updateWorkoutSession(workoutSession, new FirebaseHelper.OnSessionActionListener() {
            @Override
            public void onSuccess(WorkoutSession session) {
                if (getActivity() == null) return;
                
                getActivity().runOnUiThread(() -> {
                    if (progressIndicator != null) {
                        progressIndicator.setVisibility(View.GONE);
                    }
                    
                    // Show success message with workout stats
                    String message = String.format(Locale.getDefault(),
                            "Great job! Workout completed.\nDuration: %d minutes\nCalories burned: %d",
                            durationMinutes, estimatedCalories);
                    
                    Toast.makeText(getContext(), message, Toast.LENGTH_LONG).show();
                    
                    // Mark the day as completed in the 30-day plan if applicable
                    if (workoutSession.getSourcePlanId() != null && workoutSession.getSourceDayNumber() > 0) {
                        markDayAsCompleted(workoutSession.getSourcePlanId(), workoutSession.getSourceDayNumber());
                    } else {
                        // No need to mark a day, just go back
                if (getActivity() != null) {
                            getActivity().getSupportFragmentManager().popBackStack();
                        }
                    }
                });
            }

            @Override
            public void onFailure(String errorMessage) {
                if (getActivity() == null) return;
                
                    getActivity().runOnUiThread(() -> {
                    if (progressIndicator != null) {
                        progressIndicator.setVisibility(View.GONE);
                    }
                    
                    // Re-enable buttons
                    completeButton.setEnabled(true);
                    pauseResumeButton.setEnabled(true);
                    
                    // Show error message
                    Toast.makeText(getContext(), "Failed to complete workout: " + errorMessage, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }
    
    private void markDayAsCompleted(String planId, int dayNumber) {
        firebaseHelper.getThirtyDayWorkoutPlan(planId, new FirebaseHelper.OnThirtyDayWorkoutPlanListener() {
            @Override
            public void onSuccess(ThirtyDayWorkoutPlan plan) {
                // Mark the day as completed
                ThirtyDayWorkoutPlan.WorkoutDay day = plan.getWorkoutDay(dayNumber);
                day.setCompleted(true);
                plan.setWorkoutDay(dayNumber, day);
                
                // Save the updated plan
                firebaseHelper.saveThirtyDayWorkoutPlan(plan, new FirebaseHelper.OnWorkoutPlanSavedListener() {
                    @Override
                    public void onSuccess(String planId) {
                        if (getActivity() == null) return;
                        
                        getActivity().runOnUiThread(() -> {
                            Toast.makeText(getContext(), "Day " + dayNumber + " marked as completed!", Toast.LENGTH_SHORT).show();
                            
                            // Go back to the home screen
                            if (getActivity() != null) {
                                getActivity().getSupportFragmentManager().popBackStack();
                            }
                        });
                    }

                    @Override
                    public void onFailure(String errorMessage) {
                        if (getActivity() == null) return;
                        
                        getActivity().runOnUiThread(() -> {
                            Toast.makeText(getContext(), "Note: Could not mark day as completed: " + errorMessage, Toast.LENGTH_SHORT).show();
                            
                            // Still go back to the home screen
                            if (getActivity() != null) {
                        getActivity().getSupportFragmentManager().popBackStack();
                            }
                    });
                }
                });
            }

            @Override
            public void onFailure(String errorMessage) {
                if (getActivity() == null) return;
                
                getActivity().runOnUiThread(() -> {
                    Toast.makeText(getContext(), "Note: Could not update workout plan: " + errorMessage, Toast.LENGTH_SHORT).show();
                    
                    // Still go back to the home screen
                if (getActivity() != null) {
                        getActivity().getSupportFragmentManager().popBackStack();
                    }
                });
            }
        });
    }
    
    private void showError(String message) {
        if (getContext() == null) return;
        
        // Show error message
        Toast.makeText(getContext(), message, Toast.LENGTH_SHORT).show();
        
        // Update UI to reflect error state
        if (sessionTitleTextView != null) {
            sessionTitleTextView.setText("Error");
        }
        if (sessionDescriptionTextView != null) {
            sessionDescriptionTextView.setText(message);
        }
        if (timerTextView != null) {
            timerTextView.setText("--:--:--");
        }
        
        // Disable buttons
        if (completeButton != null) {
            completeButton.setEnabled(false);
        }
        if (pauseResumeButton != null) {
            pauseResumeButton.setEnabled(false);
        }
    }
    
    @Override
    public void onDestroy() {
        super.onDestroy();
        
        // Cancel the timer to prevent memory leaks
        if (timer != null) {
            timer.cancel();
            timer = null;
        }
    }
} 
package com.arsiuniversity.fitness.fragments;

import android.content.Context;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.arsiuniversity.fitness.MainActivity;
import com.arsiuniversity.fitness.R;
import com.arsiuniversity.fitness.model.CompletedExercise;
import com.arsiuniversity.fitness.utils.FirebaseHelper;
import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.Locale;

public class TimerFragment extends Fragment {
    private static final String ARG_EXERCISE_NAME = "exercise_name";
    private static final String ARG_CATEGORY_NAME = "category_name";
    
    // Timer durations in milliseconds for different exercise types
    private static final long DURATION_SHORT = 5 * 60 * 1000; // 5 minutes
    private static final long DURATION_MEDIUM = 10 * 60 * 1000; // 10 minutes
    private static final long DURATION_LONG = 15 * 60 * 1000; // 15 minutes
    private static final long DURATION_CUSTOM = 20 * 60 * 1000; // 20 minutes as default for custom
    
    private String exerciseName;
    private String categoryName;
    private long selectedDuration = DURATION_MEDIUM; // Default to medium duration
    private long timeRemainingMillis;
    private long totalDurationMillis = DURATION_MEDIUM; // Store total duration for progress percentage
    
    private CountDownTimer countDownTimer;
    private boolean timerRunning = false;
    
    private TextView timerTextView;
    private TextView exerciseNameTextView;
    private Button startPauseButton;
    private Button resetButton;
    private Button doneButton;
    private Button backButton;
    private Button setCustomTimeButton;
    private Spinner durationSpinner;
    private CircularProgressIndicator progressIndicator;
    private LinearLayout customDurationLayout;
    private EditText hoursEditText;
    private EditText minutesEditText;
    private EditText secondsEditText;
    
    private FirebaseHelper firebaseHelper;
    
    public TimerFragment() {
        // Required empty public constructor
    }
    
    public static TimerFragment newInstance(String exerciseName, String categoryName) {
        TimerFragment fragment = new TimerFragment();
        Bundle args = new Bundle();
        args.putString(ARG_EXERCISE_NAME, exerciseName);
        args.putString(ARG_CATEGORY_NAME, categoryName);
        fragment.setArguments(args);
        return fragment;
    }
    
    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            exerciseName = getArguments().getString(ARG_EXERCISE_NAME);
            categoryName = getArguments().getString(ARG_CATEGORY_NAME);
        }
        
        firebaseHelper = FirebaseHelper.getInstance();
        
        // Enable options menu in this fragment
        setHasOptionsMenu(true);
    }
    
    @Override
    public void onCreateOptionsMenu(@NonNull Menu menu, @NonNull MenuInflater inflater) {
        super.onCreateOptionsMenu(menu, inflater);
        // Set the action bar title
        if (getActivity() != null && getActivity().getActionBar() != null) {
            getActivity().getActionBar().setTitle(R.string.exercise_timer);
        }
    }
    
    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            // Handle the back button press
            if (getActivity() != null) {
                getActivity().getSupportFragmentManager().popBackStack();
                return true;
            }
        }
        return super.onOptionsItemSelected(item);
    }
    
    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        return inflater.inflate(R.layout.fragment_timer, container, false);
    }
    
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        
        // Enable the back button in the action bar
        if (getActivity() != null && getActivity() instanceof androidx.appcompat.app.AppCompatActivity) {
            androidx.appcompat.app.ActionBar actionBar = ((androidx.appcompat.app.AppCompatActivity) getActivity()).getSupportActionBar();
            if (actionBar != null) {
                actionBar.setDisplayHomeAsUpEnabled(true);
                actionBar.setTitle(R.string.exercise_timer);
            }
        }
        
        // Initialize views
        timerTextView = view.findViewById(R.id.timerTextView);
        exerciseNameTextView = view.findViewById(R.id.exerciseNameTextView);
        startPauseButton = view.findViewById(R.id.startPauseButton);
        resetButton = view.findViewById(R.id.resetButton);
        doneButton = view.findViewById(R.id.doneButton);
        backButton = view.findViewById(R.id.backButton);
        durationSpinner = view.findViewById(R.id.durationSpinner);
        progressIndicator = view.findViewById(R.id.progressIndicator);
        
        // Custom time input views
        customDurationLayout = view.findViewById(R.id.customDurationLayout);
        hoursEditText = view.findViewById(R.id.hoursEditText);
        minutesEditText = view.findViewById(R.id.minutesEditText);
        secondsEditText = view.findViewById(R.id.secondsEditText);
        setCustomTimeButton = view.findViewById(R.id.setCustomTimeButton);
        
        // Set exercise name
        exerciseNameTextView.setText(exerciseName);
        
        // Setup duration spinner
        setupDurationSpinner();
        
        // Setup custom time input
        setupCustomTimeInput();
        
        // Initialize timer display
        timeRemainingMillis = selectedDuration;
        updateTimerText();
        updateProgressIndicator();
        
        // Setup button click listeners
        startPauseButton.setOnClickListener(v -> {
            if (timerRunning) {
                pauseTimer();
            } else {
                startTimer();
            }
        });
        
        resetButton.setOnClickListener(v -> resetTimer());
        
        doneButton.setOnClickListener(v -> completeExercise());
        
        // Setup back button
        backButton.setOnClickListener(v -> {
            if (getActivity() != null) {
                getActivity().getSupportFragmentManager().popBackStack();
            }
        });
    }
    
    private void setupCustomTimeInput() {
        setCustomTimeButton.setOnClickListener(v -> {
            long hours = 0;
            long minutes = 0;
            long seconds = 0;
            
            // Get hours
            if (!TextUtils.isEmpty(hoursEditText.getText())) {
                try {
                    hours = Long.parseLong(hoursEditText.getText().toString());
                } catch (NumberFormatException e) {
                    hours = 0;
                }
            }
            
            // Get minutes
            if (!TextUtils.isEmpty(minutesEditText.getText())) {
                try {
                    minutes = Long.parseLong(minutesEditText.getText().toString());
                    if (minutes > 59) minutes = 59;
                } catch (NumberFormatException e) {
                    minutes = 0;
                }
            }
            
            // Get seconds
            if (!TextUtils.isEmpty(secondsEditText.getText())) {
                try {
                    seconds = Long.parseLong(secondsEditText.getText().toString());
                    if (seconds > 59) seconds = 59;
                } catch (NumberFormatException e) {
                    seconds = 0;
                }
            }
            
            // Calculate total milliseconds
            long totalMillis = (hours * 60 * 60 * 1000) + 
                               (minutes * 60 * 1000) + 
                               (seconds * 1000);
            
            // Validate input
            if (totalMillis <= 0) {
                Toast.makeText(getContext(), R.string.invalid_time, Toast.LENGTH_SHORT).show();
                return;
            }
            
            // Set the custom duration
            selectedDuration = totalMillis;
            totalDurationMillis = totalMillis;
            timeRemainingMillis = totalMillis;
            
            // Update UI
            updateTimerText();
            updateProgressIndicator();
            
            Toast.makeText(getContext(), R.string.custom_time_set, Toast.LENGTH_SHORT).show();
        });
    }
    
    private void setupDurationSpinner() {
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                getContext(),
                R.array.exercise_durations,
                R.layout.spinner_item
        );
        adapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
        durationSpinner.setAdapter(adapter);
        
        durationSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                // Only allow changing duration when timer is not running
                if (!timerRunning) {
                    switch (position) {
                        case 0: // Short
                            selectedDuration = DURATION_SHORT;
                            customDurationLayout.setVisibility(View.GONE);
                            break;
                        case 1: // Medium
                            selectedDuration = DURATION_MEDIUM;
                            customDurationLayout.setVisibility(View.GONE);
                            break;
                        case 2: // Long
                            selectedDuration = DURATION_LONG;
                            customDurationLayout.setVisibility(View.GONE);
                            break;
                        case 3: // Custom
                            customDurationLayout.setVisibility(View.VISIBLE);
                            // Don't set selectedDuration here - wait for user to set custom time
                            return; // Skip setting timeRemainingMillis for now
                    }
                    totalDurationMillis = selectedDuration;
                    timeRemainingMillis = selectedDuration;
                    updateTimerText();
                    updateProgressIndicator();
                } else {
                    // Revert to previous selection if timer is running
                    Toast.makeText(getContext(), "Cannot change duration while timer is running", Toast.LENGTH_SHORT).show();
                    
                    // Don't show custom inputs when timer is running
                    customDurationLayout.setVisibility(View.GONE);
                }
            }
            
            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                // Do nothing
                customDurationLayout.setVisibility(View.GONE);
            }
        });
    }
    
    private void startTimer() {
        // If timer was paused, we use timeRemainingMillis, otherwise use selectedDuration
        countDownTimer = new CountDownTimer(timeRemainingMillis, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                timeRemainingMillis = millisUntilFinished;
                updateTimerText();
                updateProgressIndicator();
            }
            
            @Override
            public void onFinish() {
                timerRunning = false;
                startPauseButton.setText(R.string.start);
                timeRemainingMillis = 0;
                updateTimerText();
                updateProgressIndicator();
                Toast.makeText(getContext(), "Workout complete!", Toast.LENGTH_SHORT).show();
                
                // Automatically mark as completed when timer finishes
                completeExercise();
            }
        }.start();
        
        timerRunning = true;
        startPauseButton.setText(R.string.pause);
        durationSpinner.setEnabled(false);
        customDurationLayout.setVisibility(View.GONE); // Hide custom inputs when timer starts
    }
    
    private void pauseTimer() {
        if (countDownTimer != null) {
            countDownTimer.cancel();
        }
        timerRunning = false;
        startPauseButton.setText(R.string.resume);
    }
    
    private void resetTimer() {
        if (countDownTimer != null) {
            countDownTimer.cancel();
        }
        timerRunning = false;
        timeRemainingMillis = selectedDuration;
        updateTimerText();
        updateProgressIndicator();
        startPauseButton.setText(R.string.start);
        durationSpinner.setEnabled(true);
        
        // Show custom duration input if "Custom" is selected
        int spinnerPosition = durationSpinner.getSelectedItemPosition();
        if (spinnerPosition == 3) { // Custom option
            customDurationLayout.setVisibility(View.VISIBLE);
        }
    }
    
    private void updateTimerText() {
        int hours = (int) (timeRemainingMillis / 1000) / 3600;
        int minutes = (int) ((timeRemainingMillis / 1000) % 3600) / 60;
        int seconds = (int) (timeRemainingMillis / 1000) % 60;
        
        String timeFormatted;
        if (hours > 0) {
            timeFormatted = String.format(Locale.getDefault(), "%d:%02d:%02d", hours, minutes, seconds);
        } else {
            timeFormatted = String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds);
        }
        
        timerTextView.setText(timeFormatted);
    }
    
    private void updateProgressIndicator() {
        // Calculate progress as a percentage of total duration
        progressIndicator.setMax(100);
        int progress = (int) (100 - ((timeRemainingMillis * 100) / totalDurationMillis));
        progressIndicator.setProgress(progress);
    }
    
    private void completeExercise() {
        // Always consider the exercise complete when user presses Done
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        
        if (currentUser == null) {
            Toast.makeText(getContext(), "You must be logged in to track progress", Toast.LENGTH_SHORT).show();
            return;
        }
        
        // Add completed exercise to Firebase
        CompletedExercise completedExercise = new CompletedExercise(
                exerciseName,
                categoryName,
                currentUser.getUid()
        );
        
        // Calculate completion percentage for scoring
        int completionPercentage = (int) (100 - ((timeRemainingMillis * 100) / totalDurationMillis));
        
        // Add duration information to the completed exercise
        completedExercise.setDurationMillis(totalDurationMillis);
        completedExercise.setCompletedPercentage(completionPercentage);
        
        // Save the exercise to Firebase
        firebaseHelper.addCompletedExercise(completedExercise, new FirebaseHelper.OnCompletedExerciseListener() {
            @Override
            public void onSuccess(CompletedExercise exercise) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        Toast.makeText(getContext(), "Exercise marked as completed!", Toast.LENGTH_SHORT).show();
                        
                        // Navigate to progress tab to show updated progress
                        if (getActivity() instanceof MainActivity) {
                            ((MainActivity) getActivity()).navigateToProgressTab();
                        }
                    });
                }
            }
            
            @Override
            public void onFailure(String errorMessage) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        Toast.makeText(getContext(), "Error: " + errorMessage, Toast.LENGTH_SHORT).show();
                    });
                }
            }
        });
    }
    
    @Override
    public void onPause() {
        super.onPause();
        // Pause timer when fragment is not visible
        if (timerRunning) {
            pauseTimer();
        }
    }
    
    @Override
    public void onDestroyView() {
        super.onDestroyView();
        
        // Restore the action bar (hide back button) when this fragment is destroyed
        if (getActivity() != null && getActivity() instanceof androidx.appcompat.app.AppCompatActivity) {
            androidx.appcompat.app.ActionBar actionBar = ((androidx.appcompat.app.AppCompatActivity) getActivity()).getSupportActionBar();
            if (actionBar != null) {
                actionBar.setDisplayHomeAsUpEnabled(false);
            }
        }
    }
    
    @Override
    public void onDestroy() {
        super.onDestroy();
        // Cancel timer when fragment is destroyed
        if (countDownTimer != null) {
            countDownTimer.cancel();
        }
    }
} 
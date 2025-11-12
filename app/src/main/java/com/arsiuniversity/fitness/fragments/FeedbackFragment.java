package com.arsiuniversity.fitness.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.arsiuniversity.fitness.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class FeedbackFragment extends Fragment {

    private EditText feedbackEditText;
    private RadioGroup feedbackTypeRadioGroup;
    private Button submitFeedbackButton;
    
    private FirebaseFirestore db;
    private FirebaseAuth auth;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, 
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_feedback, container, false);
        
        // Set up the action bar
        if (getActivity() instanceof AppCompatActivity) {
            ActionBar actionBar = ((AppCompatActivity) getActivity()).getSupportActionBar();
            if (actionBar != null) {
                actionBar.setTitle("Send Feedback");
                actionBar.setDisplayHomeAsUpEnabled(true);
            }
        }
        
        // Initialize Firebase
        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();
        
        // Initialize views
        feedbackEditText = view.findViewById(R.id.feedbackEditText);
        feedbackTypeRadioGroup = view.findViewById(R.id.feedbackTypeRadioGroup);
        submitFeedbackButton = view.findViewById(R.id.submitFeedbackButton);
        
        // Set up submit button click listener
        submitFeedbackButton.setOnClickListener(v -> submitFeedback());
        
        // Enable options menu
        setHasOptionsMenu(true);
        
        return view;
    }
    
    private void submitFeedback() {
        String feedbackText = feedbackEditText.getText().toString().trim();
        
        // Validate input
        if (feedbackText.isEmpty()) {
            feedbackEditText.setError("Please enter your feedback");
            return;
        }
        
        // Get selected feedback type
        int selectedId = feedbackTypeRadioGroup.getCheckedRadioButtonId();
        if (selectedId == -1) {
            Toast.makeText(getContext(), "Please select a feedback type", Toast.LENGTH_SHORT).show();
            return;
        }
        
        RadioButton selectedRadioButton = getView().findViewById(selectedId);
        String feedbackType = selectedRadioButton.getText().toString();
        
        // Disable button to prevent multiple submissions
        submitFeedbackButton.setEnabled(false);
        
        // Create feedback data
        Map<String, Object> feedbackData = new HashMap<>();
        feedbackData.put("text", feedbackText);
        feedbackData.put("type", feedbackType);
        feedbackData.put("timestamp", System.currentTimeMillis());
        
        // Add user ID if logged in
        if (auth.getCurrentUser() != null) {
            feedbackData.put("userId", auth.getCurrentUser().getUid());
        }
        
        // Save to Firestore
        db.collection("feedback")
            .add(feedbackData)
            .addOnSuccessListener(documentReference -> {
                Toast.makeText(getContext(), "Feedback submitted successfully", Toast.LENGTH_SHORT).show();
                
                // Clear form
                feedbackEditText.setText("");
                feedbackTypeRadioGroup.clearCheck();
                
                // Re-enable button
                submitFeedbackButton.setEnabled(true);
                
                // Go back to previous screen
                if (getActivity() != null) {
                    getActivity().getSupportFragmentManager().popBackStack();
                }
            })
            .addOnFailureListener(e -> {
                Toast.makeText(getContext(), "Error submitting feedback: " + e.getMessage(), 
                               Toast.LENGTH_SHORT).show();
                submitFeedbackButton.setEnabled(true);
            });
    }
    
    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            // Handle back button
            if (getActivity() != null) {
                getActivity().getSupportFragmentManager().popBackStack();
                return true;
            }
        }
        return super.onOptionsItemSelected(item);
    }
} 
package com.arsiuniversity.fitness.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.arsiuniversity.fitness.R;
import com.arsiuniversity.fitness.adapters.SessionAdapter;
import com.arsiuniversity.fitness.model.WorkoutSession;

/**
 * This fragment is kept as a placeholder to prevent build errors.
 * Session history functionality has been removed from the app.
 */
public class SessionHistoryFragment extends Fragment implements SessionAdapter.OnSessionClickListener {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        // Create a simple view with a message
        TextView textView = new TextView(getContext());
        textView.setText("Session history has been removed");
        textView.setPadding(32, 32, 32, 32);
        return textView;
    }
    
    @Override
    public void onSessionClick(WorkoutSession session, int position) {
        // Do nothing - this is a placeholder implementation
    }
} 
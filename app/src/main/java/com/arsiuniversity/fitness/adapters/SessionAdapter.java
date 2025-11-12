package com.arsiuniversity.fitness.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.arsiuniversity.fitness.R;
import com.arsiuniversity.fitness.model.WorkoutSession;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

/**
 * This adapter is kept as a placeholder to prevent build errors.
 * It will be removed in a future update as session history functionality has been removed.
 */
public class SessionAdapter extends RecyclerView.Adapter<SessionAdapter.SessionViewHolder> {

    private final List<WorkoutSession> sessions;
    private final OnSessionClickListener listener;

    public SessionAdapter(List<WorkoutSession> sessions, OnSessionClickListener listener) {
        this.sessions = sessions;
        this.listener = listener;
    }

    @NonNull
    @Override
    public SessionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(android.R.layout.simple_list_item_1, parent, false);
        return new SessionViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull SessionViewHolder holder, int position) {
        // Do nothing - this adapter is a placeholder
    }

    @Override
    public int getItemCount() {
        return 0; // Return 0 since we don't want to display anything
    }

    class SessionViewHolder extends RecyclerView.ViewHolder {
        SessionViewHolder(@NonNull View itemView) {
            super(itemView);
        }
    }

    public interface OnSessionClickListener {
        void onSessionClick(WorkoutSession session, int position);
    }
} 
package com.arsiuniversity.fitness.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.arsiuniversity.fitness.R;
import com.arsiuniversity.fitness.model.ExerciseProgress;
import com.bumptech.glide.Glide;

import java.util.List;
import java.util.Locale;

public class ExerciseProgressAdapter extends RecyclerView.Adapter<ExerciseProgressAdapter.ProgressViewHolder> {
    
    private final List<ExerciseProgress> progressList;
    private final OnExerciseProgressClickListener listener;
    
    public interface OnExerciseProgressClickListener {
        void onExerciseProgressClick(ExerciseProgress exerciseProgress);
    }
    
    public ExerciseProgressAdapter(List<ExerciseProgress> progressList, OnExerciseProgressClickListener listener) {
        this.progressList = progressList;
        this.listener = listener;
    }
    
    @NonNull
    @Override
    public ProgressViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_exercise_progress, parent, false);
        return new ProgressViewHolder(view);
    }
    
    @Override
    public void onBindViewHolder(@NonNull ProgressViewHolder holder, int position) {
        ExerciseProgress progress = progressList.get(position);
        
        holder.exerciseName.setText(progress.getExerciseName());
        holder.completionCount.setText(holder.itemView.getContext().getString(
                R.string.completion_count_format, progress.getTotalCompletions()));
        holder.progressBar.setProgress(progress.getProgressPercentage());
        holder.progressPercentage.setText(holder.itemView.getContext().getString(
                R.string.percentage_format, progress.getProgressPercentage()));
        
        // Show duration info if available
        if (progress.getAverageDurationMillis() > 0) {
            holder.durationInfo.setVisibility(View.VISIBLE);
            holder.durationInfo.setText(formatDuration(progress.getAverageDurationMillis()));
        } else {
            holder.durationInfo.setVisibility(View.GONE);
        }
        
        // Load image if available
        if (progress.getImageUrl() != null && !progress.getImageUrl().isEmpty()) {
            Glide.with(holder.itemView.getContext())
                    .load(progress.getImageUrl())
                    .placeholder(R.drawable.placeholder_exercise)
                    .error(R.drawable.placeholder_exercise)
                    .into(holder.exerciseImage);
        } else {
            holder.exerciseImage.setImageResource(R.drawable.placeholder_exercise);
        }
        
        // Set click listener
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onExerciseProgressClick(progress);
            }
        });
    }
    
    /**
     * Format milliseconds into a readable duration string
     */
    private String formatDuration(long millis) {
        long totalSeconds = millis / 1000;
        long hours = totalSeconds / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long seconds = totalSeconds % 60;
        
        if (hours > 0) {
            return String.format(Locale.getDefault(), "Avg time: %d:%02d:%02d", hours, minutes, seconds);
        } else {
            return String.format(Locale.getDefault(), "Avg time: %02d:%02d", minutes, seconds);
        }
    }
    
    @Override
    public int getItemCount() {
        return progressList.size();
    }
    
    static class ProgressViewHolder extends RecyclerView.ViewHolder {
        TextView exerciseName;
        TextView completionCount;
        TextView progressPercentage;
        TextView durationInfo;
        ProgressBar progressBar;
        ImageView exerciseImage;
        
        public ProgressViewHolder(@NonNull View itemView) {
            super(itemView);
            exerciseName = itemView.findViewById(R.id.exerciseName);
            completionCount = itemView.findViewById(R.id.completionCount);
            progressPercentage = itemView.findViewById(R.id.progressPercentage);
            durationInfo = itemView.findViewById(R.id.durationInfo);
            progressBar = itemView.findViewById(R.id.exerciseProgressBar);
            exerciseImage = itemView.findViewById(R.id.exerciseImage);
        }
    }
} 
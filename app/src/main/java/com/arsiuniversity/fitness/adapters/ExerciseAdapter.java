package com.arsiuniversity.fitness.adapters;

import android.content.Intent;
import android.net.Uri;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.RequestOptions;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.arsiuniversity.fitness.R;
import com.arsiuniversity.fitness.model.CompletedExercise;
import com.arsiuniversity.fitness.model.Exercise;
import com.arsiuniversity.fitness.utils.FirebaseHelper;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ExerciseAdapter extends RecyclerView.Adapter<ExerciseAdapter.ExerciseViewHolder> {
    private static final String TAG = "ExerciseAdapter";

    private List<Exercise> exerciseList;
    private String currentCategoryName;
    // Map to track completed exercises
    private Map<String, CompletedExercise> completedExercises = new HashMap<>();
    private ExerciseCompletionListener completionListener;
    private ExerciseTimerListener timerListener;
    
    public interface ExerciseCompletionListener {
        void onExerciseCompleted(Exercise exercise, boolean isCompleted);
    }
    
    public interface ExerciseTimerListener {
        void onStartTimer(Exercise exercise, String categoryName);
    }

    public ExerciseAdapter(List<Exercise> exerciseList) {
        this.exerciseList = exerciseList;
        Log.d(TAG, "Created adapter with " + (exerciseList != null ? exerciseList.size() : 0) + " exercises");
    }
    
    public ExerciseAdapter(List<Exercise> exerciseList, ExerciseCompletionListener listener) {
        this.exerciseList = exerciseList;
        this.completionListener = listener;
        Log.d(TAG, "Created adapter with " + (exerciseList != null ? exerciseList.size() : 0) + " exercises and completion listener");
    }
    
    public void setTimerListener(ExerciseTimerListener listener) {
        this.timerListener = listener;
    }

    public void setExercises(List<Exercise> newExercises) {
        Log.d(TAG, "Setting " + (newExercises != null ? newExercises.size() : 0) + " exercises");
        if (newExercises != null) {
            for (Exercise exercise : newExercises) {
                Log.d(TAG, "- Exercise: " + exercise.getName() + 
                      ", Animation: " + (exercise.getAnimationAssetPath() != null ? exercise.getAnimationAssetPath() : "none"));
            }
        }
        this.exerciseList = newExercises;
        notifyDataSetChanged();
    }
    
    public void setCurrentCategoryName(String categoryName) {
        this.currentCategoryName = categoryName;
    }
    
    public void setCompletedExercises(List<CompletedExercise> exercises) {
        completedExercises.clear();
        if (exercises != null) {
            for (CompletedExercise exercise : exercises) {
                completedExercises.put(exercise.getExerciseName(), exercise);
            }
        }
        notifyDataSetChanged();
    }
    
    public void markExerciseCompleted(String exerciseName, CompletedExercise completedExercise) {
        completedExercises.put(exerciseName, completedExercise);
        notifyDataSetChanged();
    }
    
    public void markExerciseUncompleted(String exerciseName) {
        completedExercises.remove(exerciseName);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ExerciseViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_exercise, parent, false);
        return new ExerciseViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ExerciseViewHolder holder, int position) {
        Exercise exercise = exerciseList.get(position);
        holder.exerciseNameText.setText(exercise.getName());
        holder.exerciseDescriptionText.setText(exercise.getDescription());
        
        Log.d(TAG, "Binding exercise: " + exercise.getName() + 
              ", Animation path: " + (exercise.getAnimationAssetPath() != null ? exercise.getAnimationAssetPath() : "none"));
        
        // Set checkbox state based on whether exercise is completed
        boolean isCompleted = completedExercises.containsKey(exercise.getName());
        holder.exerciseCompletedCheckbox.setOnCheckedChangeListener(null); // Remove previous listener
        holder.exerciseCompletedCheckbox.setChecked(isCompleted);
        
        // Visual indicator for completed exercises
        if (isCompleted) {
            holder.itemView.setBackgroundResource(android.R.color.holo_green_light);
            holder.exerciseNameText.setTextColor(0xFF006400); // Dark Green
        } else {
            holder.itemView.setBackgroundResource(android.R.color.transparent);
            holder.exerciseNameText.setTextColor(0xFF000000); // Black
        }
        
        // Set up Timer button
        holder.startTimerButton.setOnClickListener(v -> {
            if (timerListener != null) {
                timerListener.onStartTimer(exercise, currentCategoryName);
            } else {
                Toast.makeText(v.getContext(), "Timer functionality not available", Toast.LENGTH_SHORT).show();
            }
        });
        
        // Set checkbox click listener
        holder.exerciseCompletedCheckbox.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (completionListener != null) {
                completionListener.onExerciseCompleted(exercise, isChecked);
            }
        });
        
        // Reset click listener and play indicator
        holder.exerciseAnimationView.setOnClickListener(null);
        holder.videoPlayIndicator.setVisibility(View.GONE);
        
        String animationPath = exercise.getAnimationAssetPath();
        
        // Handle different types of animation paths
        if (animationPath != null && !animationPath.isEmpty()) {
            Log.d(TAG, "Processing animation path: " + animationPath);
            
            if (animationPath.startsWith("http")) {
                // This is a remote URL (like Cloudinary)
                Log.d(TAG, "Remote URL detected");
                
                boolean isVideo = false;
                if (animationPath.endsWith(".mp4") || animationPath.endsWith(".mov") || 
                    animationPath.contains("/video/") || animationPath.contains("cloudinary")) {
                    isVideo = true;
                }
                
                Log.d(TAG, "Is video: " + isVideo);
                
                if (isVideo) {
                    // This is likely a video
                    Log.d(TAG, "Loading video thumbnail from: " + animationPath);
                    
                    try {
                        Glide.with(holder.exerciseAnimationView.getContext())
                            .load(animationPath)
                            .apply(RequestOptions.centerCropTransform()
                                .placeholder(R.drawable.ic_exercise))
                            .thumbnail(0.1f)
                            .into(holder.exerciseAnimationView);
                        
                        // Show video play indicator
                        holder.videoPlayIndicator.setVisibility(View.VISIBLE);
                        
                        // Set click listener to play video
                        View.OnClickListener videoClickListener = v -> {
                            Log.d(TAG, "Video clicked, opening: " + animationPath);
                            
                            // Show toast for debugging
                            Toast.makeText(v.getContext(), 
                                "Opening video: " + animationPath, 
                                Toast.LENGTH_SHORT).show();
                            
                            // Open video in a video player
                            try {
                                Intent intent = new Intent(Intent.ACTION_VIEW);
                                intent.setDataAndType(Uri.parse(animationPath), "video/*");
                                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                                if (intent.resolveActivity(v.getContext().getPackageManager()) != null) {
                                    v.getContext().startActivity(intent);
                                } else {
                                    Toast.makeText(v.getContext(), 
                                        "No app found to play video", 
                                        Toast.LENGTH_SHORT).show();
                                    Log.e(TAG, "No app found to play video: " + animationPath);
                                }
                            } catch (Exception e) {
                                Toast.makeText(v.getContext(), 
                                    "Error opening video: " + e.getMessage(), 
                                    Toast.LENGTH_SHORT).show();
                                Log.e(TAG, "Error opening video: " + e.getMessage(), e);
                            }
                        };
                        
                        holder.exerciseAnimationView.setOnClickListener(videoClickListener);
                        holder.videoPlayIndicator.setOnClickListener(videoClickListener);
                    } catch (Exception e) {
                        Log.e(TAG, "Error loading video thumbnail: " + e.getMessage(), e);
                        holder.exerciseAnimationView.setImageResource(exercise.getAnimationResId());
                    }
                    
                } else {
                    // This is likely an image
                    Log.d(TAG, "Loading image from: " + animationPath);
                    
                    try {
                        Glide.with(holder.exerciseAnimationView.getContext())
                            .load(animationPath)
                            .placeholder(R.drawable.ic_exercise)
                            .into(holder.exerciseAnimationView);
                    } catch (Exception e) {
                        Log.e(TAG, "Error loading image: " + e.getMessage(), e);
                        holder.exerciseAnimationView.setImageResource(exercise.getAnimationResId());
                    }
                }
            } else if (animationPath.endsWith(".gif")) {
                // This is a local GIF asset
                Log.d(TAG, "Loading local GIF asset: " + animationPath);
                
                try {
            Glide.with(holder.exerciseAnimationView.getContext())
                .asGif()
                        .load("file:///android_asset/" + animationPath)
                        .placeholder(R.drawable.ic_exercise)
                .into(holder.exerciseAnimationView);
                } catch (Exception e) {
                    Log.e(TAG, "Error loading GIF: " + e.getMessage(), e);
                    holder.exerciseAnimationView.setImageResource(exercise.getAnimationResId());
                }
            } else {
                // Default to showing resource ID
                Log.d(TAG, "Using default resource ID for unknown animation path type");
                holder.exerciseAnimationView.setImageResource(exercise.getAnimationResId());
            }
        } else {
            // No animation path, use resource ID
            Log.d(TAG, "No animation path, using resource ID");
            holder.exerciseAnimationView.setImageResource(exercise.getAnimationResId());
        }
    }

    @Override
    public int getItemCount() {
        return exerciseList.size();
    }

    static class ExerciseViewHolder extends RecyclerView.ViewHolder {
        ImageView exerciseAnimationView;
        ImageView videoPlayIndicator;
        TextView exerciseNameText;
        TextView exerciseDescriptionText;
        CheckBox exerciseCompletedCheckbox;
        Button startTimerButton;

        public ExerciseViewHolder(@NonNull View itemView) {
            super(itemView);
            exerciseAnimationView = itemView.findViewById(R.id.exerciseAnimationView);
            videoPlayIndicator = itemView.findViewById(R.id.videoPlayIndicator);
            exerciseNameText = itemView.findViewById(R.id.exerciseNameText);
            exerciseDescriptionText = itemView.findViewById(R.id.exerciseDescriptionText);
            exerciseCompletedCheckbox = itemView.findViewById(R.id.exerciseCompletedCheckbox);
            startTimerButton = itemView.findViewById(R.id.startTimerButton);
        }
    }
}

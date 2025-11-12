package com.arsiuniversity.fitness.model;

import java.util.List;

/**
 * Model class to represent the progress of a specific exercise
 */
public class ExerciseProgress {
    private String exerciseName;
    private int totalCompletions;
    private int progressPercentage;
    private String imageUrl;
    private String categoryId;
    private List<CompletedExercise> completions;
    private long averageDurationMillis; // Average duration of all completed exercises in milliseconds
    
    public ExerciseProgress() {
        // Required empty constructor for Firebase
    }
    
    public ExerciseProgress(String exerciseName, int totalCompletions, int progressPercentage,
                           String imageUrl, String categoryId, List<CompletedExercise> completions) {
        this.exerciseName = exerciseName;
        this.totalCompletions = totalCompletions;
        this.progressPercentage = progressPercentage;
        this.imageUrl = imageUrl;
        this.categoryId = categoryId;
        this.completions = completions;
        calculateAverageDuration();
    }
    
    public String getExerciseName() {
        return exerciseName;
    }
    
    public void setExerciseName(String exerciseName) {
        this.exerciseName = exerciseName;
    }
    
    public int getTotalCompletions() {
        return totalCompletions;
    }
    
    public void setTotalCompletions(int totalCompletions) {
        this.totalCompletions = totalCompletions;
    }
    
    public int getProgressPercentage() {
        return progressPercentage;
    }
    
    public void setProgressPercentage(int progressPercentage) {
        this.progressPercentage = progressPercentage;
    }
    
    public String getImageUrl() {
        return imageUrl;
    }
    
    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }
    
    public String getCategoryId() {
        return categoryId;
    }
    
    public void setCategoryId(String categoryId) {
        this.categoryId = categoryId;
    }
    
    public List<CompletedExercise> getCompletions() {
        return completions;
    }
    
    public void setCompletions(List<CompletedExercise> completions) {
        this.completions = completions;
        calculateAverageDuration();
    }
    
    public long getAverageDurationMillis() {
        return averageDurationMillis;
    }
    
    public void setAverageDurationMillis(long averageDurationMillis) {
        this.averageDurationMillis = averageDurationMillis;
    }
    
    /**
     * Calculate the average duration from all completions
     */
    private void calculateAverageDuration() {
        if (completions == null || completions.isEmpty()) {
            averageDurationMillis = 0;
            return;
        }
        
        long totalDuration = 0;
        int count = 0;
        
        for (CompletedExercise exercise : completions) {
            if (exercise.getDurationMillis() > 0) {
                totalDuration += exercise.getDurationMillis();
                count++;
            }
        }
        
        if (count > 0) {
            averageDurationMillis = totalDuration / count;
        } else {
            averageDurationMillis = 0;
        }
    }
} 
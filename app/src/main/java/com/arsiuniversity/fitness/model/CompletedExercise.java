package com.arsiuniversity.fitness.model;

import java.util.Date;

/**
 * Represents an exercise that has been completed by a user
 */
public class CompletedExercise {
    private String id;
    private String exerciseName;
    private String categoryName;
    private String userId;
    private Date completedDate;
    private long durationMillis; // Duration of the exercise in milliseconds
    private int completedPercentage; // Percentage of the exercise completed (0-100)

    // Empty constructor for Firebase
    public CompletedExercise() {
        this.completedDate = new Date();
        this.completedPercentage = 100; // Default to fully completed
    }

    public CompletedExercise(String exerciseName, String categoryName, String userId) {
        this.exerciseName = exerciseName;
        this.categoryName = categoryName;
        this.userId = userId;
        this.completedDate = new Date();
        this.completedPercentage = 100; // Default to fully completed
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getExerciseName() {
        return exerciseName;
    }

    public void setExerciseName(String exerciseName) {
        this.exerciseName = exerciseName;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public Date getCompletedDate() {
        return completedDate;
    }

    public void setCompletedDate(Date completedDate) {
        this.completedDate = completedDate;
    }
    
    public long getDurationMillis() {
        return durationMillis;
    }
    
    public void setDurationMillis(long durationMillis) {
        this.durationMillis = durationMillis;
    }
    
    public int getCompletedPercentage() {
        return completedPercentage;
    }
    
    public void setCompletedPercentage(int completedPercentage) {
        this.completedPercentage = completedPercentage;
    }
    
    /**
     * Format the duration as a readable string (HH:MM:SS)
     * @return Formatted duration string
     */
    public String getFormattedDuration() {
        long totalSeconds = durationMillis / 1000;
        long hours = totalSeconds / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long seconds = totalSeconds % 60;
        
        if (hours > 0) {
            return String.format("%d:%02d:%02d", hours, minutes, seconds);
        } else {
            return String.format("%02d:%02d", minutes, seconds);
        }
    }
} 
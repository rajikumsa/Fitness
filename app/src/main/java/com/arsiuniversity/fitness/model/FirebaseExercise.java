package com.arsiuniversity.fitness.model;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

public class FirebaseExercise {
    private String exerciseId;
    private String name;
    private String description;
    private String categoryId;
    private String categoryName;
    private String difficulty; // Beginner, Intermediate, Advanced
    private int durationMinutes;
    private int caloriesBurned;
    private String createdBy;
    private Date createdAt;
    private Date updatedAt;
    
    // Cloudinary media URLs
    private String imageUrl;
    private String videoUrl;
    private Map<String, Object> mediaMetadata; // For any additional Cloudinary info

    // Empty constructor required for Firestore
    public FirebaseExercise() {
        createdAt = new Date();
        updatedAt = new Date();
        mediaMetadata = new HashMap<>();
    }

    public FirebaseExercise(String name, String description, String categoryId, String categoryName, 
                          String difficulty, int durationMinutes, int caloriesBurned, String createdBy) {
        this.name = name;
        this.description = description;
        this.categoryId = categoryId;
        this.categoryName = categoryName;
        this.difficulty = difficulty;
        this.durationMinutes = durationMinutes;
        this.caloriesBurned = caloriesBurned;
        this.createdBy = createdBy;
        this.createdAt = new Date();
        this.updatedAt = new Date();
        this.mediaMetadata = new HashMap<>();
    }

    public String getExerciseId() {
        return exerciseId;
    }

    public void setExerciseId(String exerciseId) {
        this.exerciseId = exerciseId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(String categoryId) {
        this.categoryId = categoryId;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public String getDifficulty() {
        return difficulty;
    }

    public void setDifficulty(String difficulty) {
        this.difficulty = difficulty;
    }

    public int getDurationMinutes() {
        return durationMinutes;
    }

    public void setDurationMinutes(int durationMinutes) {
        this.durationMinutes = durationMinutes;
    }

    public int getCaloriesBurned() {
        return caloriesBurned;
    }

    public void setCaloriesBurned(int caloriesBurned) {
        this.caloriesBurned = caloriesBurned;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }

    public Date getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Date createdAt) {
        this.createdAt = createdAt;
    }

    public Date getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Date updatedAt) {
        this.updatedAt = updatedAt;
    }
    
    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public String getVideoUrl() {
        return videoUrl;
    }

    public void setVideoUrl(String videoUrl) {
        this.videoUrl = videoUrl;
    }

    public Map<String, Object> getMediaMetadata() {
        return mediaMetadata;
    }

    public void setMediaMetadata(Map<String, Object> mediaMetadata) {
        this.mediaMetadata = mediaMetadata;
    }
    
    // Helper method to update the timestamp when making changes
    public void updateTimestamp() {
        this.updatedAt = new Date();
    }
} 
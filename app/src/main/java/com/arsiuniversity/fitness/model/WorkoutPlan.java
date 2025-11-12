package com.arsiuniversity.fitness.model;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Model class to represent a workout plan created by trainers
 */
public class WorkoutPlan {
    private String planId;
    private String name;
    private String description;
    private String difficulty; // Beginner, Intermediate, Advanced
    private String category;
    private int estimatedDurationMinutes;
    private int estimatedCaloriesBurn;
    private String createdBy; // Trainer ID
    private Date createdAt;
    private Date updatedAt;
    private List<String> exerciseIds; // List of exercise IDs in the plan
    private Map<String, Object> exerciseDetails; // Additional details for each exercise (reps, sets, etc.)
    private boolean isPublic; // Whether the plan is public or private

    // Default constructor required for Firestore
    public WorkoutPlan() {
        createdAt = new Date();
        updatedAt = new Date();
        exerciseIds = new ArrayList<>();
        exerciseDetails = new HashMap<>();
        isPublic = true;
    }

    // Constructor with basic details
    public WorkoutPlan(String name, String description, String difficulty, String category, 
                      int estimatedDurationMinutes, int estimatedCaloriesBurn, String createdBy) {
        this.name = name;
        this.description = description;
        this.difficulty = difficulty;
        this.category = category;
        this.estimatedDurationMinutes = estimatedDurationMinutes;
        this.estimatedCaloriesBurn = estimatedCaloriesBurn;
        this.createdBy = createdBy;
        this.createdAt = new Date();
        this.updatedAt = new Date();
        this.exerciseIds = new ArrayList<>();
        this.exerciseDetails = new HashMap<>();
        this.isPublic = true;
    }

    // Add exercise to the plan
    public void addExercise(String exerciseId, Map<String, Object> details) {
        if (!exerciseIds.contains(exerciseId)) {
            exerciseIds.add(exerciseId);
        }
        exerciseDetails.put(exerciseId, details);
        updateTimestamp();
    }

    // Remove exercise from the plan
    public void removeExercise(String exerciseId) {
        exerciseIds.remove(exerciseId);
        exerciseDetails.remove(exerciseId);
        updateTimestamp();
    }

    // Update the timestamp when making changes
    public void updateTimestamp() {
        this.updatedAt = new Date();
    }

    // Getters and Setters
    public String getPlanId() {
        return planId;
    }

    public void setPlanId(String planId) {
        this.planId = planId;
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

    public String getDifficulty() {
        return difficulty;
    }

    public void setDifficulty(String difficulty) {
        this.difficulty = difficulty;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public int getEstimatedDurationMinutes() {
        return estimatedDurationMinutes;
    }

    public void setEstimatedDurationMinutes(int estimatedDurationMinutes) {
        this.estimatedDurationMinutes = estimatedDurationMinutes;
    }

    public int getEstimatedCaloriesBurn() {
        return estimatedCaloriesBurn;
    }

    public void setEstimatedCaloriesBurn(int estimatedCaloriesBurn) {
        this.estimatedCaloriesBurn = estimatedCaloriesBurn;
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

    public List<String> getExerciseIds() {
        return exerciseIds;
    }

    public void setExerciseIds(List<String> exerciseIds) {
        this.exerciseIds = exerciseIds;
    }

    public Map<String, Object> getExerciseDetails() {
        return exerciseDetails;
    }

    public void setExerciseDetails(Map<String, Object> exerciseDetails) {
        this.exerciseDetails = exerciseDetails;
    }

    public boolean isPublic() {
        return isPublic;
    }

    public void setPublic(boolean isPublic) {
        this.isPublic = isPublic;
    }
} 
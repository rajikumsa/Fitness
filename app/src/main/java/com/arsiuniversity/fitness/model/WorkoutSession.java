package com.arsiuniversity.fitness.model;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * Model class to track workout sessions data
 */
public class WorkoutSession {
    private String sessionId;
    private String userId;
    private Date startTime;
    private Date endTime;
    private int durationMinutes;
    private int caloriesBurned;
    private String workoutType;
    private String workoutDescription;
    private String category;
    private String difficulty;
    private Map<String, Object> exercises;
    private String notes;
    private String status;
    private boolean inProgress;
    private String sourcePlanId;
    private int sourceDayNumber;

    // Default constructor required for Firestore
    public WorkoutSession() {
        startTime = new Date();
        exercises = new HashMap<>();
        inProgress = true;
        status = "started";
    }

    // Constructor with userId and workoutType
    public WorkoutSession(String userId, String workoutType) {
        this.userId = userId;
        this.workoutType = workoutType;
        this.startTime = new Date();
        this.exercises = new HashMap<>();
        this.durationMinutes = 0;
        this.caloriesBurned = 0;
        this.inProgress = true;
        this.status = "started";
    }

    // Complete constructor
    public WorkoutSession(String userId, String workoutType, Date startTime, Date endTime, 
                        int durationMinutes, int caloriesBurned, Map<String, Object> exercises, String notes) {
        this.userId = userId;
        this.workoutType = workoutType;
        this.startTime = startTime;
        this.endTime = endTime;
        this.durationMinutes = durationMinutes;
        this.caloriesBurned = caloriesBurned;
        this.exercises = exercises != null ? exercises : new HashMap<>();
        this.notes = notes;
        this.inProgress = endTime == null;
        this.status = endTime == null ? "started" : "completed";
    }

    // Calculate duration in minutes
    public void calculateDuration() {
        if (startTime != null && endTime != null) {
            long durationMs = endTime.getTime() - startTime.getTime();
            this.durationMinutes = (int) (durationMs / (1000 * 60));
        }
    }

    // End the session
    public void endSession() {
        this.endTime = new Date();
        calculateDuration();
        this.inProgress = false;
        this.status = "completed";
    }

    // Add exercise to the session
    public void addExercise(String exerciseId, Map<String, Object> exerciseData) {
        if (exercises == null) {
            exercises = new HashMap<>();
        }
        exercises.put(exerciseId, exerciseData);
    }

    // Getters and Setters
    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public Date getStartTime() {
        return startTime;
    }

    public void setStartTime(Date startTime) {
        this.startTime = startTime;
    }

    public Date getEndTime() {
        return endTime;
    }

    public void setEndTime(Date endTime) {
        this.endTime = endTime;
        calculateDuration();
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

    public String getWorkoutType() {
        return workoutType;
    }

    public void setWorkoutType(String workoutType) {
        this.workoutType = workoutType;
    }

    public Map<String, Object> getExercises() {
        return exercises;
    }

    public void setExercises(Map<String, Object> exercises) {
        this.exercises = exercises;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public String getWorkoutDescription() {
        return workoutDescription;
    }

    public void setWorkoutDescription(String workoutDescription) {
        this.workoutDescription = workoutDescription;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getDifficulty() {
        return difficulty;
    }

    public void setDifficulty(String difficulty) {
        this.difficulty = difficulty;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public boolean isInProgress() {
        return inProgress;
    }

    public void setInProgress(boolean inProgress) {
        this.inProgress = inProgress;
    }

    public String getSourcePlanId() {
        return sourcePlanId;
    }

    public void setSourcePlanId(String sourcePlanId) {
        this.sourcePlanId = sourcePlanId;
    }

    public int getSourceDayNumber() {
        return sourceDayNumber;
    }

    public void setSourceDayNumber(int sourceDayNumber) {
        this.sourceDayNumber = sourceDayNumber;
    }
} 
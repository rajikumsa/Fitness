package com.arsiuniversity.fitness.model;

import com.google.firebase.firestore.DocumentId;

import java.util.HashMap;
import java.util.Map;

public class ThirtyDayWorkoutPlan {
    @DocumentId
    private String planId;
    private String trainerId;
    private String planName;
    private String planDescription;
    private Map<String, WorkoutDay> workoutDays;
    private long createdAt;
    private long updatedAt;
    private String assignedUserId; // ID of the user this plan is assigned to
    private String assignedUserName; // Name of the user this plan is assigned to

    // Default constructor required for Firestore
    public ThirtyDayWorkoutPlan() {
        this.workoutDays = new HashMap<>();
        this.createdAt = System.currentTimeMillis();
        this.updatedAt = System.currentTimeMillis();
    }

    public ThirtyDayWorkoutPlan(String trainerId, String planName, String planDescription) {
        this.trainerId = trainerId;
        this.planName = planName;
        this.planDescription = planDescription;
        this.workoutDays = new HashMap<>();
        this.createdAt = System.currentTimeMillis();
        this.updatedAt = System.currentTimeMillis();
        this.assignedUserId = null;
        this.assignedUserName = null;
        
        // Initialize empty workout days (1-30)
        for (int i = 1; i <= 30; i++) {
            workoutDays.put("day" + i, new WorkoutDay());
        }
    }

    // Nested class for each day's workout details
    public static class WorkoutDay {
        private String category;
        private String description;
        private String difficulty;
        private String restPeriod;
        private String notes;
        private boolean isCompleted;

        // Default constructor
        public WorkoutDay() {
            this.category = "";
            this.description = "";
            this.difficulty = "Beginner";
            this.restPeriod = "";
            this.notes = "";
            this.isCompleted = false;
        }

        public WorkoutDay(String category, String description, String difficulty, String restPeriod, String notes) {
            this.category = category;
            this.description = description;
            this.difficulty = difficulty;
            this.restPeriod = restPeriod;
            this.notes = notes;
            this.isCompleted = false;
        }

        // Getters and setters
        public String getCategory() {
            return category;
        }

        public void setCategory(String category) {
            this.category = category;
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

        public String getRestPeriod() {
            return restPeriod;
        }

        public void setRestPeriod(String restPeriod) {
            this.restPeriod = restPeriod;
        }

        public String getNotes() {
            return notes;
        }

        public void setNotes(String notes) {
            this.notes = notes;
        }

        public boolean isCompleted() {
            return isCompleted;
        }

        public void setCompleted(boolean completed) {
            isCompleted = completed;
        }
        
        // Check if this day has workout details set
        public boolean hasWorkout() {
            return !this.category.isEmpty() && !this.description.isEmpty();
        }
    }

    // Getters and setters
    public String getPlanId() {
        return planId;
    }

    public void setPlanId(String planId) {
        this.planId = planId;
    }

    public String getTrainerId() {
        return trainerId;
    }

    public void setTrainerId(String trainerId) {
        this.trainerId = trainerId;
    }

    public String getPlanName() {
        return planName;
    }

    public void setPlanName(String planName) {
        this.planName = planName;
    }

    public String getPlanDescription() {
        return planDescription;
    }

    public void setPlanDescription(String planDescription) {
        this.planDescription = planDescription;
    }

    public Map<String, WorkoutDay> getWorkoutDays() {
        return workoutDays;
    }

    public void setWorkoutDays(Map<String, WorkoutDay> workoutDays) {
        this.workoutDays = workoutDays;
    }
    
    public WorkoutDay getWorkoutDay(int day) {
        if (day < 1 || day > 30) {
            throw new IllegalArgumentException("Day must be between 1 and 30");
        }
        
        // Create the day if it doesn't exist
        if (!workoutDays.containsKey("day" + day)) {
            workoutDays.put("day" + day, new WorkoutDay());
        }
        
        return workoutDays.get("day" + day);
    }
    
    public void setWorkoutDay(int day, WorkoutDay workoutDay) {
        if (day < 1 || day > 30) {
            throw new IllegalArgumentException("Day must be between 1 and 30");
        }
        
        workoutDays.put("day" + day, workoutDay);
        this.updatedAt = System.currentTimeMillis();
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }

    public long getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(long updatedAt) {
        this.updatedAt = updatedAt;
    }
    
    // Get count of days that have workouts defined
    public int getCompletedDaysCount() {
        int count = 0;
        for (int i = 1; i <= 30; i++) {
            WorkoutDay day = getWorkoutDay(i);
            if (day.hasWorkout()) {
                count++;
            }
        }
        return count;
    }
    
    // Getters and setters for assigned user
    public String getAssignedUserId() {
        return assignedUserId;
    }
    
    public void setAssignedUserId(String assignedUserId) {
        this.assignedUserId = assignedUserId;
    }
    
    public String getAssignedUserName() {
        return assignedUserName;
    }
    
    public void setAssignedUserName(String assignedUserName) {
        this.assignedUserName = assignedUserName;
    }
    
    // Check if this plan is assigned to a specific user
    public boolean isAssigned() {
        return assignedUserId != null && !assignedUserId.isEmpty();
    }
    
    // Add alias method for getPlanDescription() to fix adapter compatibility
    public String getDescription() {
        return planDescription;
    }
    
    // Add method to get trainer name (currently not stored, can be enhanced later)
    public String getTrainerName() {
        return "Trainer"; // Placeholder - can be enhanced later to store/retrieve actual trainer name
    }
    
    // Add method to check if a specific day has workout details
    public boolean hasDayWorkout(int dayNumber) {
        if (dayNumber < 1 || dayNumber > 30) {
            return false;
        }
        WorkoutDay day = getWorkoutDay(dayNumber);
        return day != null && day.hasWorkout();
    }
} 
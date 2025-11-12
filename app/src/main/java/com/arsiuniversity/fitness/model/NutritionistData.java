package com.arsiuniversity.fitness.model;

import com.google.firebase.firestore.DocumentId;

/**
 * Represents nutritionist-specific data stored in Firestore
 */
public class NutritionistData {
    @DocumentId
    private String nutritionistId;
    private String userId;
    private String qualification;
    private int experience;

    // Default constructor required for Firestore
    public NutritionistData() {
    }

    public NutritionistData(String userId, String qualification, int experience) {
        this.userId = userId;
        this.qualification = qualification;
        this.experience = experience;
    }

    // Getters and setters
    public String getNutritionistId() {
        return nutritionistId;
    }

    public void setNutritionistId(String nutritionistId) {
        this.nutritionistId = nutritionistId;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getQualification() {
        return qualification;
    }

    public void setQualification(String qualification) {
        this.qualification = qualification;
    }

    public int getExperience() {
        return experience;
    }

    public void setExperience(int experience) {
        this.experience = experience;
    }
}
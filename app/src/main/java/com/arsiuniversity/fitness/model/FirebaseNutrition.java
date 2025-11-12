package com.arsiuniversity.fitness.model;

import com.google.firebase.firestore.DocumentId;

import java.util.Date;

/**
 * Firebase Nutrition model class for storing nutrition data in Firestore
 */
public class FirebaseNutrition {
    @DocumentId
    private String nutritionId;
    private String name;
    private String description;
    private String category; // "breakfast", "lunch", "dinner", "snack", "supplement"
    private String exerciseCategory; // "Strength", "Heart", "Obesity", "Yoga", "More", "All"
    private String imageUrl;
    private int calories;
    private int protein; // in grams
    private int carbs; // in grams
    private int fat; // in grams
    private String ingredients;
    private String preparation;
    private String healthBenefits;
    private String createdBy; // userId of admin who created
    private Date createdAt;
    private Date updatedAt;

    // Default constructor required for Firestore
    public FirebaseNutrition() {
    }

    public FirebaseNutrition(String name, String description, String category, String exerciseCategory,
                        int calories, int protein, int carbs, int fat,
                        String ingredients, String preparation, String healthBenefits, 
                        String createdBy) {
        this.name = name;
        this.description = description;
        this.category = category;
        this.exerciseCategory = exerciseCategory;
        this.calories = calories;
        this.protein = protein;
        this.carbs = carbs;
        this.fat = fat;
        this.ingredients = ingredients;
        this.preparation = preparation;
        this.healthBenefits = healthBenefits;
        this.createdBy = createdBy;
        this.createdAt = new Date();
        this.updatedAt = new Date();
    }

    // Getters and setters

    public String getNutritionId() {
        return nutritionId;
    }

    public void setNutritionId(String nutritionId) {
        this.nutritionId = nutritionId;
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

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }
    
    public String getExerciseCategory() {
        return exerciseCategory;
    }

    public void setExerciseCategory(String exerciseCategory) {
        this.exerciseCategory = exerciseCategory;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public int getCalories() {
        return calories;
    }

    public void setCalories(int calories) {
        this.calories = calories;
    }

    public int getProtein() {
        return protein;
    }

    public void setProtein(int protein) {
        this.protein = protein;
    }

    public int getCarbs() {
        return carbs;
    }

    public void setCarbs(int carbs) {
        this.carbs = carbs;
    }

    public int getFat() {
        return fat;
    }

    public void setFat(int fat) {
        this.fat = fat;
    }

    public String getIngredients() {
        return ingredients;
    }

    public void setIngredients(String ingredients) {
        this.ingredients = ingredients;
    }

    public String getPreparation() {
        return preparation;
    }

    public void setPreparation(String preparation) {
        this.preparation = preparation;
    }

    public String getHealthBenefits() {
        return healthBenefits;
    }

    public void setHealthBenefits(String healthBenefits) {
        this.healthBenefits = healthBenefits;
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

    public void updateTimestamp() {
        this.updatedAt = new Date();
    }
} 
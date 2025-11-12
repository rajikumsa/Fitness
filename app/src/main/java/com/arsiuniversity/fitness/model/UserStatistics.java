package com.arsiuniversity.fitness.model;

import com.google.firebase.firestore.DocumentId;

import java.util.Date;

/**
 * User Statistics model class for storing user fitness data in Firestore
 */
public class UserStatistics {
    @DocumentId
    private String statisticId;
    private String userId;
    private Date date;
    private float weight; // in kg
    private float height; // in cm
    private float bmi; // Body Mass Index
    private int steps;
    private float distance; // in km
    private int caloriesBurned;
    private int activeMinutes;
    private int waterIntake; // in ml
    private int sleepMinutes;
    private float bodyFatPercentage;
    private Date recordedAt;

    // Default constructor required for Firestore
    public UserStatistics() {
    }

    public UserStatistics(String userId, float weight, float height, 
                      int steps, float distance, int caloriesBurned, 
                      int activeMinutes, int waterIntake, int sleepMinutes) {
        this.userId = userId;
        this.date = new Date();
        this.weight = weight;
        this.height = height;
        this.bmi = calculateBMI(weight, height);
        this.steps = steps;
        this.distance = distance;
        this.caloriesBurned = caloriesBurned;
        this.activeMinutes = activeMinutes;
        this.waterIntake = waterIntake;
        this.sleepMinutes = sleepMinutes;
        this.recordedAt = new Date();
    }

    // Calculate BMI: weight(kg) / (height(m) * height(m))
    private float calculateBMI(float weight, float height) {
        float heightInMeters = height / 100; // convert cm to m
        return weight / (heightInMeters * heightInMeters);
    }

    // Getters and setters

    public String getStatisticId() {
        return statisticId;
    }

    public void setStatisticId(String statisticId) {
        this.statisticId = statisticId;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public Date getDate() {
        return date;
    }

    public void setDate(Date date) {
        this.date = date;
    }

    public float getWeight() {
        return weight;
    }

    public void setWeight(float weight) {
        this.weight = weight;
        this.bmi = calculateBMI(weight, this.height);
    }

    public float getHeight() {
        return height;
    }

    public void setHeight(float height) {
        this.height = height;
        this.bmi = calculateBMI(this.weight, height);
    }

    public float getBmi() {
        return bmi;
    }

    public void setBmi(float bmi) {
        this.bmi = bmi;
    }

    public int getSteps() {
        return steps;
    }

    public void setSteps(int steps) {
        this.steps = steps;
    }

    public float getDistance() {
        return distance;
    }

    public void setDistance(float distance) {
        this.distance = distance;
    }

    public int getCaloriesBurned() {
        return caloriesBurned;
    }

    public void setCaloriesBurned(int caloriesBurned) {
        this.caloriesBurned = caloriesBurned;
    }

    public int getActiveMinutes() {
        return activeMinutes;
    }

    public void setActiveMinutes(int activeMinutes) {
        this.activeMinutes = activeMinutes;
    }

    public int getWaterIntake() {
        return waterIntake;
    }

    public void setWaterIntake(int waterIntake) {
        this.waterIntake = waterIntake;
    }

    public int getSleepMinutes() {
        return sleepMinutes;
    }

    public void setSleepMinutes(int sleepMinutes) {
        this.sleepMinutes = sleepMinutes;
    }

    public float getBodyFatPercentage() {
        return bodyFatPercentage;
    }

    public void setBodyFatPercentage(float bodyFatPercentage) {
        this.bodyFatPercentage = bodyFatPercentage;
    }

    public Date getRecordedAt() {
        return recordedAt;
    }

    public void setRecordedAt(Date recordedAt) {
        this.recordedAt = recordedAt;
    }

    public String getBmiCategory() {
        if (bmi < 18.5) {
            return "Underweight";
        } else if (bmi < 25) {
            return "Normal";
        } else if (bmi < 30) {
            return "Overweight";
        } else {
            return "Obese";
        }
    }
} 
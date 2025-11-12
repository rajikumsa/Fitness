package com.arsiuniversity.fitness.model;

import java.util.Date;

public class FirebaseCategory {
    private String categoryId;
    private String name;
    private String description;
    private String iconUrl; // Cloudinary URL for category icon
    private Date createdAt;
    private Date updatedAt;

    // Empty constructor required for Firestore
    public FirebaseCategory() {
        createdAt = new Date();
        updatedAt = new Date();
    }

    public FirebaseCategory(String name, String description, String iconUrl) {
        this.name = name;
        this.description = description;
        this.iconUrl = iconUrl;
        this.createdAt = new Date();
        this.updatedAt = new Date();
    }

    public String getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(String categoryId) {
        this.categoryId = categoryId;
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

    public String getIconUrl() {
        return iconUrl;
    }

    public void setIconUrl(String iconUrl) {
        this.iconUrl = iconUrl;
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

    // Helper method to update the timestamp when making changes
    public void updateTimestamp() {
        this.updatedAt = new Date();
    }
} 
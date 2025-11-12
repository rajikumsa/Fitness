package com.arsiuniversity.fitness.model;

import com.google.firebase.firestore.DocumentId;

import java.util.Date;

/**
 * Model class representing a user rating
 */
public class Rating {
    @DocumentId
    private String ratingId;
    private String userId;
    private String userName;
    private float rating;
    private String comment;
    private Date createdAt;
    private Date updatedAt;

    // Default constructor for Firestore
    public Rating() {
    }

    public Rating(String userId, String userName, float rating, String comment) {
        this.userId = userId;
        this.userName = userName;
        this.rating = rating;
        this.comment = comment;
        this.createdAt = new Date();
        this.updatedAt = new Date();
    }

    // Getters and setters
    public String getRatingId() {
        return ratingId;
    }

    public void setRatingId(String ratingId) {
        this.ratingId = ratingId;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public float getRating() {
        return rating;
    }

    public void setRating(float rating) {
        this.rating = rating;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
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

    /**
     * Update the timestamp for this rating
     */
    public void updateTimestamp() {
        this.updatedAt = new Date();
    }
} 
package com.arsiuniversity.fitness.model;

import java.io.Serializable;

/**
 * Model class for music tracks with energy level categorization
 */
public class Music implements Serializable {
    
    public enum EnergyLevel {
        LOW("Low Energy"),
        MEDIUM("Medium Energy"),
        HIGH("High Energy");
        
        private final String displayName;
        
        EnergyLevel(String displayName) {
            this.displayName = displayName;
        }
        
        public String getDisplayName() {
            return displayName;
        }
    }
    
    private String id;
    private String title;
    private String artist;
    private String url;
    private String imageUrl;
    private EnergyLevel energyLevel;
    private boolean isFavorite;
    private long duration; // in seconds
    private boolean isInUserHome; // Indicates if music is stored in user's home
    private String cloudinaryPublicId; // Store Cloudinary public ID for management
    
    // Empty constructor for Firebase
    public Music() {
    }
    
    public Music(String id, String title, String artist, String url, String imageUrl, EnergyLevel energyLevel) {
        this.id = id;
        this.title = title;
        this.artist = artist;
        this.url = url;
        this.imageUrl = imageUrl;
        this.energyLevel = energyLevel;
        this.isFavorite = false;
        this.duration = 0;
        this.isInUserHome = false;
        this.cloudinaryPublicId = "";
    }
    
    // Getters and setters
    public String getId() {
        return id;
    }
    
    public void setId(String id) {
        this.id = id;
    }
    
    public String getTitle() {
        return title;
    }
    
    public void setTitle(String title) {
        this.title = title;
    }
    
    public String getArtist() {
        return artist;
    }
    
    public void setArtist(String artist) {
        this.artist = artist;
    }
    
    public String getUrl() {
        return url;
    }
    
    public void setUrl(String url) {
        this.url = url;
    }
    
    public String getImageUrl() {
        return imageUrl;
    }
    
    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }
    
    public EnergyLevel getEnergyLevel() {
        return energyLevel;
    }
    
    public void setEnergyLevel(EnergyLevel energyLevel) {
        this.energyLevel = energyLevel;
    }
    
    public boolean isFavorite() {
        return isFavorite;
    }
    
    public void setFavorite(boolean favorite) {
        isFavorite = favorite;
    }
    
    public long getDuration() {
        return duration;
    }
    
    public void setDuration(long duration) {
        this.duration = duration;
    }
    
    public boolean isInUserHome() {
        return isInUserHome;
    }
    
    public void setInUserHome(boolean inUserHome) {
        isInUserHome = inUserHome;
    }
    
    public String getCloudinaryPublicId() {
        return cloudinaryPublicId;
    }
    
    public void setCloudinaryPublicId(String cloudinaryPublicId) {
        this.cloudinaryPublicId = cloudinaryPublicId;
    }
    
    /**
     * Format duration from seconds to "mm:ss" format
     */
    public String getFormattedDuration() {
        long seconds = duration;
        long minutes = seconds / 60;
        seconds = seconds % 60;
        return String.format("%02d:%02d", minutes, seconds);
    }
    
    /**
     * Get duration in minutes (rounded)
     */
    public long getDurationInMinutes() {
        return Math.round((double) duration / 60);
    }
} 
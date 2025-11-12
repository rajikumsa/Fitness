package com.arsiuniversity.fitness.model;

public class Exercise {
    private String name;
    private String description;
    private int animationResId; // Drawable resource ID for fallback
    private String animationAssetPath; // Path to GIF or video asset (optional)
    private String videoUrl;
    private boolean isFavorite;

    public Exercise(String name, String description, int animationResId) {
        this(name, description, animationResId, null);
    }

    public Exercise(String name, String description, int animationResId, String animationAssetPath) {
        this.name = name;
        this.description = description;
        this.animationResId = animationResId;
        this.animationAssetPath = animationAssetPath;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public int getAnimationResId() {
        return animationResId;
    }

    public String getAnimationAssetPath() {
        return animationAssetPath;
    }

    public boolean isFavorite() {
        return isFavorite;
    }

    public void setFavorite(boolean favorite) {
        isFavorite = favorite;
    }
}

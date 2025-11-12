package com.arsiuniversity.fitness.model;

import java.util.List;

public class Category {
    private String name;
    private int iconResId;
    private List<Exercise> exercises;

    public Category(String name, int iconResId, List<Exercise> exercises) {
        this.name = name;
        this.iconResId = iconResId;
        this.exercises = exercises;
    }

    public String getName() {
        return name;
    }

    public int getIconResId() {
        return iconResId;
    }

    public List<Exercise> getExercises() {
        return exercises;
    }
}

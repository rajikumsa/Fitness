package com.arsiuniversity.fitness.model;

public class Motivation {
    private String english;
    private String oromo;
    private String amharic;
    private int colorIndex;

    public Motivation(String english, String oromo, String amharic, int colorIndex) {
        this.english = english;
        this.oromo = oromo;
        this.amharic = amharic;
        this.colorIndex = colorIndex;
    }

    public String getEnglish() {
        return english;
    }

    public void setEnglish(String english) {
        this.english = english;
    }

    public String getOromo() {
        return oromo;
    }

    public void setOromo(String oromo) {
        this.oromo = oromo;
    }

    public String getAmharic() {
        return amharic;
    }

    public void setAmharic(String amharic) {
        this.amharic = amharic;
    }

    public int getColorIndex() {
        return colorIndex;
    }

    public void setColorIndex(int colorIndex) {
        this.colorIndex = colorIndex;
    }
} 
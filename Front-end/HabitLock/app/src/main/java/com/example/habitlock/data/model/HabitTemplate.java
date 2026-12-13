package com.example.habitlock.data.model;

import java.io.Serializable;

public class HabitTemplate implements Serializable {
    public final String name;
    public final String description;
    public final String icon;
    public final String color;
    public final String category; // good, health, bad, todo
    public final String section;
    public final double targetValue;
    public final String unit;
    public final String proofType;

    public HabitTemplate(String name, String description, String icon, String color,
                         String category, String section, double targetValue, String unit, String proofType) {
        this.name = name;
        this.description = description;
        this.icon = icon;
        this.color = color;
        this.category = category;
        this.section = section;
        this.targetValue = targetValue;
        this.unit = unit;
        this.proofType = proofType;
    }
}

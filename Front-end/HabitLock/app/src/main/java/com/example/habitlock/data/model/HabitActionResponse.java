package com.example.habitlock.data.model;

import com.google.gson.annotations.SerializedName;

public class HabitActionResponse {
    @SerializedName("message")
    private String message;

    @SerializedName("id")
    private int id;

    @SerializedName("habit")
    private Habit habit;

    public String getMessage() { return message; }
    public int getId() {
        if (habit != null && habit.getId() > 0) return habit.getId();
        return id;
    }
    public Habit getHabit() { return habit; }
}

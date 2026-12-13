package com.example.habitlock.data.model;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class HabitsResponse {
    @SerializedName("habits")
    private List<Habit> habits;

    public List<Habit> getHabits() {
        return habits;
    }
}

package com.example.habitlock.data.model;

import com.google.gson.annotations.SerializedName;
import java.util.ArrayList;
import java.util.List;

public class AnalyticsResponse {
    @SerializedName("range")
    public String range;
    @SerializedName("days")
    public int days;
    @SerializedName("completionRate")
    public int completionRate;
    @SerializedName("totalCompletedInPeriod")
    public int totalCompletedInPeriod;
    @SerializedName("totalExpectedInPeriod")
    public int totalExpectedInPeriod;
    @SerializedName("totalCompletionsAllTime")
    public int totalCompletionsAllTime;
    @SerializedName("currentStreak")
    public int currentStreak;
    @SerializedName("bestStreak")
    public int bestStreak;
    @SerializedName("maxGapDays")
    public int maxGapDays;
    @SerializedName("dailyStats")
    public List<DailyStat> dailyStats;
    @SerializedName("achievements")
    public List<Achievement> achievements;
    @SerializedName("habits")
    public List<Habit> habits;

    public List<DailyStat> getDailyStats() {
        return dailyStats != null ? dailyStats : new ArrayList<>();
    }

    public List<Achievement> getAchievements() {
        return achievements != null ? achievements : new ArrayList<>();
    }

    public List<Habit> getHabits() {
        return habits != null ? habits : new ArrayList<>();
    }

    public static class DailyStat {
        @SerializedName("date")
        public String date;
        @SerializedName("completed")
        public int completed;
        @SerializedName("total")
        public int total;
        @SerializedName("rate")
        public int rate;
        @SerializedName("isVacation")
        public boolean isVacation;
    }

    public static class Achievement {
        @SerializedName("id")
        public String id;
        @SerializedName("category")
        public String category;
        @SerializedName("title")
        public String title;
        @SerializedName("icon")
        public String icon;
        @SerializedName("unlocked")
        public boolean unlocked;
        @SerializedName("progress")
        public int progress;
    }
}

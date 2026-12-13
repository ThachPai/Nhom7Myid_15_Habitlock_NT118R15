package com.example.habitlock.data.model;

import com.google.gson.annotations.SerializedName;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class Habit implements Serializable {
    @SerializedName("id")
    private int id;

    @SerializedName("name")
    private String name;

    @SerializedName("description")
    private String description;

    @SerializedName("frequency")
    private String frequency;

    @SerializedName("icon")
    private String icon;

    @SerializedName("color")
    private String color;

    @SerializedName("habitType")
    private String habitType; // good, health, bad, todo

    @SerializedName("groupName")
    private String groupName;

    @SerializedName("targetValue")
    private double targetValue = 1.0;

    @SerializedName("effectiveTarget")
    private double effectiveTarget = 1.0;

    @SerializedName("unit")
    private String unit = "lần";

    @SerializedName("startDate")
    private String startDate;

    @SerializedName("endDate")
    private String endDate;

    @SerializedName("reminderTime")
    private String reminderTime;

    @SerializedName("deadlineTime")
    private String deadlineTime;

    @SerializedName("blockApps")
    private boolean blockApps;

    @SerializedName("penaltyMinutes")
    private int penaltyMinutes = 15;

    @SerializedName("proofType")
    private String proofType = "none"; // none, qr, photo, both

    @SerializedName("qrSecret")
    private String qrSecret;

    @SerializedName("progressView")
    private String progressView = "default"; // default, off, grid, bar, line, circle

    @SerializedName("recoveryActive")
    private boolean recoveryActive;

    @SerializedName("recoveryTarget")
    private Double recoveryTarget;

    @SerializedName("needsRecovery")
    private boolean needsRecovery;

    @SerializedName("missedDaysCount")
    private int missedDaysCount;

    @SerializedName("suggestedRecoveryTarget")
    private double suggestedRecoveryTarget = 1.0;

    @SerializedName("blueprintId")
    private String blueprintId;

    @SerializedName("blueprintStage")
    private int blueprintStage = 1;

    @SerializedName("streak")
    private int streak;

    @SerializedName("currentStreak")
    private int currentStreak;

    @SerializedName("bestStreak")
    private int bestStreak;

    @SerializedName("totalCompletions")
    private int totalCompletions;

    @SerializedName("completed")
    private boolean completed;

    @SerializedName("todayProgress")
    private double todayProgress;

    @SerializedName("completedDates")
    private List<String> completedDates;

    @SerializedName("restDates")
    private List<String> restDates;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getName() { return name != null ? name : "Thói quen"; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description != null ? description : ""; }
    public void setDescription(String description) { this.description = description; }

    public String getFrequency() { return frequency != null && !frequency.isEmpty() ? frequency : "daily"; }
    public void setFrequency(String frequency) { this.frequency = frequency; }

    public String getIcon() { return icon != null && !icon.isEmpty() ? icon : "💧"; }
    public void setIcon(String icon) { this.icon = icon; }

    public String getColor() { return color != null && color.startsWith("#") ? color : "#0D9488"; }
    public void setColor(String color) { this.color = color; }

    public String getHabitType() { return habitType != null && !habitType.isEmpty() ? habitType : "good"; }
    public void setHabitType(String habitType) { this.habitType = habitType; }

    public String getGroupName() { return groupName != null ? groupName : ""; }
    public void setGroupName(String groupName) { this.groupName = groupName; }

    public double getTargetValue() { return targetValue > 0 ? targetValue : 1.0; }
    public void setTargetValue(double targetValue) { this.targetValue = targetValue; }

    public double getEffectiveTarget() {
        if (recoveryActive && recoveryTarget != null && recoveryTarget > 0) {
            return recoveryTarget;
        }
        return effectiveTarget > 0 ? effectiveTarget : getTargetValue();
    }
    public void setEffectiveTarget(double effectiveTarget) { this.effectiveTarget = effectiveTarget; }

    public String getUnit() { return unit != null && !unit.isEmpty() ? unit : "lần"; }
    public void setUnit(String unit) { this.unit = unit; }

    public String getStartDate() { return startDate != null ? startDate : ""; }
    public void setStartDate(String startDate) { this.startDate = startDate; }

    public String getEndDate() { return endDate != null ? endDate : ""; }
    public void setEndDate(String endDate) { this.endDate = endDate; }

    public String getReminderTime() { return reminderTime != null ? reminderTime : ""; }
    public void setReminderTime(String reminderTime) { this.reminderTime = reminderTime; }

    public String getDeadlineTime() { return deadlineTime != null ? deadlineTime : ""; }
    public void setDeadlineTime(String deadlineTime) { this.deadlineTime = deadlineTime; }

    public boolean isBlockApps() { return blockApps; }
    public void setBlockApps(boolean blockApps) { this.blockApps = blockApps; }

    public int getPenaltyMinutes() { return penaltyMinutes > 0 ? penaltyMinutes : 15; }
    public void setPenaltyMinutes(int penaltyMinutes) { this.penaltyMinutes = penaltyMinutes; }

    public String getProofType() {
        if ("both".equals(proofType)) return "photo";
        return proofType != null && !proofType.isEmpty() ? proofType : "none";
    }
    public void setProofType(String proofType) {
        this.proofType = "both".equals(proofType) ? "photo" : proofType;
    }

    public String getQrSecret() {
        return qrSecret != null && !qrSecret.isEmpty() ? qrSecret : ("HABITLOCK:" + id);
    }
    public void setQrSecret(String qrSecret) { this.qrSecret = qrSecret; }

    public String getProgressView() { return progressView != null ? progressView : "default"; }
    public void setProgressView(String progressView) { this.progressView = progressView; }

    public boolean isRecoveryActive() { return recoveryActive; }
    public void setRecoveryActive(boolean recoveryActive) { this.recoveryActive = recoveryActive; }

    public Double getRecoveryTarget() { return recoveryTarget; }
    public void setRecoveryTarget(Double recoveryTarget) { this.recoveryTarget = recoveryTarget; }

    public boolean isNeedsRecovery() { return needsRecovery; }
    public void setNeedsRecovery(boolean needsRecovery) { this.needsRecovery = needsRecovery; }

    public int getMissedDaysCount() { return missedDaysCount; }
    public void setMissedDaysCount(int missedDaysCount) { this.missedDaysCount = missedDaysCount; }

    public double getSuggestedRecoveryTarget() {
        return suggestedRecoveryTarget > 0 ? suggestedRecoveryTarget : Math.max(1.0, Math.round(getTargetValue() * 0.25));
    }
    public void setSuggestedRecoveryTarget(double suggestedRecoveryTarget) { this.suggestedRecoveryTarget = suggestedRecoveryTarget; }

    public String getBlueprintId() { return blueprintId != null ? blueprintId : ""; }
    public void setBlueprintId(String blueprintId) { this.blueprintId = blueprintId; }

    public int getBlueprintStage() { return blueprintStage > 0 ? blueprintStage : 1; }
    public void setBlueprintStage(int blueprintStage) { this.blueprintStage = blueprintStage; }

    public int getStreak() { return Math.max(streak, currentStreak); }
    public void setStreak(int streak) { this.streak = streak; }

    public int getCurrentStreak() { return Math.max(currentStreak, streak); }
    public void setCurrentStreak(int currentStreak) { this.currentStreak = currentStreak; }

    public int getBestStreak() { return Math.max(bestStreak, getCurrentStreak()); }
    public void setBestStreak(int bestStreak) { this.bestStreak = bestStreak; }

    public int getTotalCompletions() { return totalCompletions; }
    public void setTotalCompletions(int totalCompletions) { this.totalCompletions = totalCompletions; }

    public boolean isCompleted() { return completed; }
    public void setCompleted(boolean completed) { this.completed = completed; }

    public double getTodayProgress() { return todayProgress; }
    public void setTodayProgress(double todayProgress) { this.todayProgress = todayProgress; }

    public List<String> getCompletedDates() {
        return completedDates != null ? completedDates : new ArrayList<>();
    }
    public void setCompletedDates(List<String> completedDates) { this.completedDates = completedDates; }

    public List<String> getRestDates() {
        return restDates != null ? restDates : new ArrayList<>();
    }
    public void setRestDates(List<String> restDates) { this.restDates = restDates; }

    public boolean requiresProof() {
        String pt = getProofType();
        return "qr".equals(pt) || "photo".equals(pt);
    }

    public static String formatNumber(double val) {
        if (val == Math.floor(val)) {
            return String.valueOf((long) val);
        }
        return String.format(java.util.Locale.US, "%.1f", val);
    }
}

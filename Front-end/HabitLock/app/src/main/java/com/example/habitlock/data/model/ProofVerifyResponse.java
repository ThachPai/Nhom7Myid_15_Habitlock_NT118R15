package com.example.habitlock.data.model;

import com.google.gson.annotations.SerializedName;

public class ProofVerifyResponse {
    @SerializedName("verified")
    private boolean verified;

    @SerializedName("method")
    private String method;

    @SerializedName("aiMode")
    private String aiMode;

    @SerializedName("confidence")
    private double confidence;

    @SerializedName("explanation")
    private String explanation;

    @SerializedName("habit")
    private Habit habit;

    public boolean isVerified() { return verified; }
    public String getMethod() { return method; }
    public String getAiMode() { return aiMode; }
    public double getConfidence() { return confidence; }
    public String getExplanation() { return explanation != null ? explanation : ""; }
    public Habit getHabit() { return habit; }
}

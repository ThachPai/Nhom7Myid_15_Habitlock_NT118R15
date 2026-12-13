package com.example.habitlock.data.model;

import com.google.gson.annotations.SerializedName;

public class ForgotPasswordResponse {
    @SerializedName("message")
    private String message;

    @SerializedName("deliveryMode")
    private String deliveryMode;

    @SerializedName("devOtp")
    private String devOtp;

    @SerializedName("expiresInMinutes")
    private int expiresInMinutes;

    public String getMessage() { return message; }
    public String getDeliveryMode() { return deliveryMode; }
    public String getDevOtp() { return devOtp; }
    public int getExpiresInMinutes() { return expiresInMinutes; }
}

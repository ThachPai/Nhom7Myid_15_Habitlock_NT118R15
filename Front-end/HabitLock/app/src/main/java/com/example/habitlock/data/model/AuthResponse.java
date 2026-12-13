package com.example.habitlock.data.model;

import com.google.gson.annotations.SerializedName;

public class AuthResponse {
    @SerializedName("token")
    private String token;

    @SerializedName("accessToken")
    private String accessToken;

    @SerializedName("message")
    private String message;

    @SerializedName("error")
    private String error;

    @SerializedName("user")
    private User user;

    public String getToken() {
        return token != null ? token : accessToken;
    }

    public String getMessage() {
        return message;
    }

    public String getError() {
        return error;
    }

    public User getUser() {
        return user;
    }
}

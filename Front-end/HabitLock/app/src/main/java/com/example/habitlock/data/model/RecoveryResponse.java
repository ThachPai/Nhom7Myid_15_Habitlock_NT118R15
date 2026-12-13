package com.example.habitlock.data.model;

import com.google.gson.annotations.SerializedName;
import java.util.ArrayList;
import java.util.List;

public class RecoveryResponse {
    @SerializedName("recoveryItems")
    private List<RecoveryItem> recoveryItems;

    public List<RecoveryItem> getRecoveryItems() {
        return recoveryItems != null ? recoveryItems : new ArrayList<>();
    }

    public static class RecoveryItem {
        @SerializedName("habitId")
        public int habitId;
        @SerializedName("habitName")
        public String habitName;
        @SerializedName("icon")
        public String icon;
        @SerializedName("color")
        public String color;
        @SerializedName("missedDays")
        public int missedDays;
        @SerializedName("oldTarget")
        public double oldTarget;
        @SerializedName("suggestedTarget")
        public double suggestedTarget;
        @SerializedName("unit")
        public String unit;
        @SerializedName("totalCompletions")
        public int totalCompletions;
        @SerializedName("recoveryActive")
        public boolean recoveryActive;
        @SerializedName("suggestionMessage")
        public String suggestionMessage;
        @SerializedName("encouragement")
        public String encouragement;
    }
}

package com.example.habitlock.data.model;

import com.google.gson.annotations.SerializedName;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class BlueprintResponse {
    @SerializedName("blueprints")
    private List<HabitBlueprint> blueprints;

    public List<HabitBlueprint> getBlueprints() {
        return blueprints != null ? blueprints : new ArrayList<>();
    }

    public static class HabitBlueprint implements Serializable {
        @SerializedName("id")
        public String id;
        @SerializedName("title")
        public String title;
        @SerializedName("subtitle")
        public String subtitle;
        @SerializedName("icon")
        public String icon;
        @SerializedName("color")
        public String color;
        @SerializedName("habitType")
        public String habitType;
        @SerializedName("groupName")
        public String groupName;
        @SerializedName("defaultHabitName")
        public String defaultHabitName;
        @SerializedName("unit")
        public String unit;
        @SerializedName("initialTarget")
        public double initialTarget;
        @SerializedName("finalTarget")
        public double finalTarget;
        @SerializedName("proofType")
        public String proofType;
        @SerializedName("stages")
        public List<BlueprintStage> stages;

        public List<BlueprintStage> getStages() {
            return stages != null ? stages : new ArrayList<>();
        }
    }

    public static class BlueprintStage implements Serializable {
        @SerializedName("stage")
        public int stage;
        @SerializedName("title")
        public String title;
        @SerializedName("duration")
        public String duration;
        @SerializedName("targetValue")
        public double targetValue;
        @SerializedName("description")
        public String description;
    }
}

package com.example.habitlock.data.model;

import com.google.gson.annotations.SerializedName;
import java.util.ArrayList;
import java.util.List;

public class VacationResponse {
    @SerializedName("vacations")
    public List<VacationItem> vacations;

    public List<VacationItem> getVacations() {
        return vacations != null ? vacations : new ArrayList<>();
    }

    public static class VacationItem {
        @SerializedName("id")
        public int id;
        @SerializedName("startDate")
        public String startDate;
        @SerializedName("endDate")
        public String endDate;
        @SerializedName("reason")
        public String reason;
    }
}

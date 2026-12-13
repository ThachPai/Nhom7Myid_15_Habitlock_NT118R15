package com.example.habitlock.ui.main;

import java.time.LocalDate;

public class CalendarDay {
    private final LocalDate date;
    private final boolean isCurrentMonth;
    private boolean isSelected;
    private final boolean isToday;
    private int completionPercent; // 0..100
    private boolean isRestDay;

    public CalendarDay(LocalDate date, boolean isCurrentMonth, boolean isSelected, boolean isToday,
                       int completionPercent, boolean isRestDay) {
        this.date = date;
        this.isCurrentMonth = isCurrentMonth;
        this.isSelected = isSelected;
        this.isToday = isToday;
        this.completionPercent = completionPercent;
        this.isRestDay = isRestDay;
    }

    public LocalDate getDate() { return date; }
    public boolean isCurrentMonth() { return isCurrentMonth; }
    public boolean isSelected() { return isSelected; }
    public void setSelected(boolean selected) { isSelected = selected; }
    public boolean isToday() { return isToday; }
    public int getCompletionPercent() { return completionPercent; }
    public boolean isRestDay() { return isRestDay; }
}

package com.example.habitlock.utils;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class DateTimeManager {
    public static final ZoneId VIETNAM_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final Locale VIETNAM_LOCALE = new Locale("vi", "VN");

    public static LocalDate getCurrentVietnamDate() {
        return LocalDate.now(VIETNAM_ZONE);
    }

    public static LocalTime getCurrentVietnamTime() {
        return ZonedDateTime.now(VIETNAM_ZONE).toLocalTime();
    }

    public static ZonedDateTime getCurrentVietnamZonedDateTime() {
        return ZonedDateTime.now(VIETNAM_ZONE);
    }

    public static YearMonth getCurrentVietnamYearMonth() {
        return YearMonth.now(VIETNAM_ZONE);
    }

    public static String getFormattedDateForHeader(LocalDate date) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("EEEE, d 'thg' M, yyyy", VIETNAM_LOCALE);
        String raw = date.format(formatter);
        return raw.isEmpty() ? raw : raw.substring(0, 1).toUpperCase(VIETNAM_LOCALE) + raw.substring(1);
    }

    public static String getFormattedDateForDisplay(LocalDate date) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("EEEE, d 'tháng' M 'năm' yyyy", VIETNAM_LOCALE);
        String raw = date.format(formatter);
        return raw.isEmpty() ? raw : raw.substring(0, 1).toUpperCase(VIETNAM_LOCALE) + raw.substring(1);
    }

    public static String getShortWeekdayVi(DayOfWeek dow) {
        switch (dow) {
            case MONDAY: return "T2";
            case TUESDAY: return "T3";
            case WEDNESDAY: return "T4";
            case THURSDAY: return "T5";
            case FRIDAY: return "T6";
            case SATURDAY: return "T7";
            case SUNDAY: return "CN";
            default: return "";
        }
    }

    public static String getIsoDate(LocalDate date) {
        return date.format(DateTimeFormatter.ISO_LOCAL_DATE);
    }

    public static String getTimeAwareGreeting() {
        int hour = getCurrentVietnamZonedDateTime().getHour();
        if (hour >= 5 && hour < 12) {
            return "Chào buổi sáng";
        } else if (hour >= 12 && hour < 18) {
            return "Chào buổi chiều";
        } else {
            return "Chào buổi tối";
        }
    }

    public static int parseTimeToMinutes(String hhmm) {
        if (hhmm == null || !hhmm.contains(":")) return -1;
        try {
            String[] parts = hhmm.trim().split(":");
            int h = Integer.parseInt(parts[0]);
            int m = Integer.parseInt(parts[1]);
            if (h < 0 || h > 23 || m < 0 || m > 59) return -1;
            return h * 60 + m;
        } catch (Exception e) {
            return -1;
        }
    }
}

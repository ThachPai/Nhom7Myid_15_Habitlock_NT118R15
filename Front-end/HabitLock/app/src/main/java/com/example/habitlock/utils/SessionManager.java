package com.example.habitlock.utils;

import android.content.Context;
import android.content.SharedPreferences;
import com.example.habitlock.data.api.RetrofitClient;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class SessionManager {
    private static final String PREF_NAME = "HabitLockPrefs";
    private static final String KEY_TOKEN = "jwt_token";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_FULL_NAME = "full_name";
    private static final String KEY_EMAIL = "email";
    private static final String KEY_APPEARANCE = "app_appearance_mode"; // auto, light, dark
    private static final String KEY_PROGRESS_VIEW = "global_progress_view"; // off, grid, bar, line, circle
    private static final String KEY_SORT_MODE = "habit_sort_mode"; // default, progress, completed_last
    private static final String KEY_HIDE_COMPLETED = "hide_completed_habits";
    private static final String KEY_REMINDERS_ENABLED = "reminders_enabled";
    private static final String KEY_MONITOR_SERVICE = "monitor_service_enabled";
    private static final String KEY_BLOCKED_PACKAGES = "blocked_app_packages";
    private static final String KEY_SERVER_URL = "server_base_url";
    private static final String KEY_PENALTY_UNTIL = "penalty_locked_until_ms";
    private static final String KEY_PENALTY_HABIT_NAME = "penalty_habit_name";
    private static final String KEY_PENALTY_HABIT_ID = "penalty_habit_id";
    private static final String KEY_WARNING_MINUTES = "warning_minutes_before_deadline";
    private static final String KEY_DEFAULT_PENALTY_MINUTES = "default_penalty_minutes";
    private static final String KEY_SIMULATED_RECOVERY_HABIT_ID = "simulated_recovery_habit_id";

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public SharedPreferences getPrefs() {
        return prefs;
    }

    public void saveSession(String token, int userId, String fullName, String email) {
        String normalizedEmail = email != null ? email.trim().toLowerCase(Locale.ROOT) : "";
        prefs.edit()
                .putString(KEY_TOKEN, token)
                .putInt(KEY_USER_ID, userId)
                .putString(KEY_FULL_NAME, fullName != null ? fullName : "User")
                .putString(KEY_EMAIL, normalizedEmail)
                .apply();
    }

    public void saveToken(String token) {
        prefs.edit().putString(KEY_TOKEN, token).apply();
    }

    public void saveUserProfile(int userId, String fullName, String email) {
        String normalizedEmail = email != null ? email.trim().toLowerCase(Locale.ROOT) : "";
        prefs.edit()
                .putInt(KEY_USER_ID, userId)
                .putString(KEY_FULL_NAME, fullName != null ? fullName : "User")
                .putString(KEY_EMAIL, normalizedEmail)
                .apply();
    }

    public String getToken() { return prefs.getString(KEY_TOKEN, null); }
    public int getUserId() { return prefs.getInt(KEY_USER_ID, -1); }
    public String getFullName() { return prefs.getString(KEY_FULL_NAME, "Người dùng"); }
    public String getEmail() { return prefs.getString(KEY_EMAIL, ""); }

    // Theme: auto / light / dark
    public void saveAppearanceMode(String mode) {
        prefs.edit().putString(KEY_APPEARANCE, mode != null ? mode : "auto").apply();
    }
    public String getAppearanceMode() { return prefs.getString(KEY_APPEARANCE, "auto"); }

    // Grit-style Progress View mode: off, grid, bar, line, circle
    public void saveProgressViewMode(String mode) {
        prefs.edit().putString(KEY_PROGRESS_VIEW, mode != null ? mode : "circle").apply();
    }
    public String getProgressViewMode() { return prefs.getString(KEY_PROGRESS_VIEW, "circle"); }

    // Sort mode: default, progress, completed_last
    public void saveSortMode(String mode) {
        prefs.edit().putString(KEY_SORT_MODE, mode != null ? mode : "completed_last").apply();
    }
    public String getSortMode() { return prefs.getString(KEY_SORT_MODE, "completed_last"); }

    public void setHideCompleted(boolean hide) {
        prefs.edit().putBoolean(KEY_HIDE_COMPLETED, hide).apply();
    }
    public boolean isHideCompleted() { return prefs.getBoolean(KEY_HIDE_COMPLETED, false); }

    public void setRemindersEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_REMINDERS_ENABLED, enabled).apply();
    }
    public boolean isRemindersEnabled() { return prefs.getBoolean(KEY_REMINDERS_ENABLED, true); }

    public void setMonitorServiceEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_MONITOR_SERVICE, enabled).apply();
    }
    public boolean isMonitorServiceEnabled() { return prefs.getBoolean(KEY_MONITOR_SERVICE, true); }

    public void setWarningMinutesBeforeDeadline(int minutes) {
        prefs.edit().putInt(KEY_WARNING_MINUTES, Math.max(1, Math.min(360, minutes))).apply();
    }
    public int getWarningMinutesBeforeDeadline() {
        return prefs.getInt(KEY_WARNING_MINUTES, 30);
    }

    public void setDefaultPenaltyMinutes(int minutes) {
        prefs.edit().putInt(KEY_DEFAULT_PENALTY_MINUTES, Math.max(1, Math.min(360, minutes))).apply();
    }
    public int getDefaultPenaltyMinutes() {
        return prefs.getInt(KEY_DEFAULT_PENALTY_MINUTES, 15);
    }

    // Server URL (default VPS or custom local)
    public void saveServerBaseUrl(String url) {
        prefs.edit().putString(KEY_SERVER_URL, url != null && !url.trim().isEmpty() ? url.trim() : RetrofitClient.DEFAULT_BASE_URL).apply();
    }
    public String getServerBaseUrl() {
        return prefs.getString(KEY_SERVER_URL, RetrofitClient.DEFAULT_BASE_URL);
    }

    // Blocked apps for HabitLock Penalty
    public Set<String> getBlockedPackages() {
        Set<String> saved = prefs.getStringSet(KEY_BLOCKED_PACKAGES, null);
        if (saved == null) {
            return new HashSet<>(Arrays.asList(
                    "com.zhiliaoapp.musically",   // TikTok
                    "com.ss.android.ugc.trill",   // TikTok Asia
                    "com.facebook.katana",        // Facebook
                    "com.instagram.android",      // Instagram
                    "com.google.android.youtube"  // YouTube
            ));
        }
        return new HashSet<>(saved);
    }

    public void saveBlockedPackages(Set<String> packages) {
        prefs.edit().putStringSet(KEY_BLOCKED_PACKAGES, new HashSet<>(packages)).apply();
    }

    // Active Penalty Lock state
    public void setPenaltyLock(long untilMs, String habitId, String habitName) {
        prefs.edit()
                .putLong(KEY_PENALTY_UNTIL, untilMs)
                .putString(KEY_PENALTY_HABIT_ID, habitId != null ? habitId : "")
                .putString(KEY_PENALTY_HABIT_NAME, habitName != null ? habitName : "Thói quen quá hạn")
                .apply();
    }

    public long getPenaltyUntilMs() { return prefs.getLong(KEY_PENALTY_UNTIL, 0L); }
    public String getPenaltyHabitId() { return prefs.getString(KEY_PENALTY_HABIT_ID, ""); }
    public String getPenaltyHabitName() { return prefs.getString(KEY_PENALTY_HABIT_NAME, "Thói quen quá hạn"); }
    public void clearPenaltyLock() {
        prefs.edit().remove(KEY_PENALTY_UNTIL).remove(KEY_PENALTY_HABIT_ID).remove(KEY_PENALTY_HABIT_NAME).apply();
    }

    // Demo helper for simulating a missed habit in Habit Recovery
    public void setSimulatedRecoveryHabitId(String habitId) {
        prefs.edit().putString(KEY_SIMULATED_RECOVERY_HABIT_ID, habitId).apply();
    }
    public String getSimulatedRecoveryHabitId() {
        return prefs.getString(KEY_SIMULATED_RECOVERY_HABIT_ID, "");
    }

    public String getCanonicalAccountKey() {
        String email = getEmail();
        if (email != null && !email.trim().isEmpty()) {
            return email.trim().toLowerCase(Locale.ROOT);
        }
        int userId = getUserId();
        if (userId != -1) {
            return "id_" + userId;
        }
        return "guest";
    }

    private String getCompletionKey(String dateStr, String habitId) {
        return "habit_completed_" + getCanonicalAccountKey() + "_" + dateStr + "_" + habitId;
    }

    private String getProgressKey(String dateStr, String habitId) {
        return "habit_progress_" + getCanonicalAccountKey() + "_" + dateStr + "_" + habitId;
    }

    private String getRestKey(String dateStr, String habitId) {
        return "habit_rest_" + getCanonicalAccountKey() + "_" + dateStr + "_" + habitId;
    }

    public void setHabitCompletedOnDate(String habitId, LocalDate date, boolean completed, double progressValue) {
        String dateStr = DateTimeManager.getIsoDate(date);
        prefs.edit()
                .putBoolean(getCompletionKey(dateStr, habitId), completed)
                .putFloat(getProgressKey(dateStr, habitId), (float) progressValue)
                .apply();
    }

    public void setHabitCompletedToday(String habitId, boolean completed) {
        setHabitCompletedOnDate(habitId, DateTimeManager.getCurrentVietnamDate(), completed, completed ? 1.0 : 0.0);
    }

    public boolean isHabitCompletedToday(String habitId) {
        return isHabitCompletedOnDate(habitId, DateTimeManager.getCurrentVietnamDate());
    }

    public boolean isHabitCompletedOnDate(String habitId, LocalDate date) {
        String dateStr = DateTimeManager.getIsoDate(date);
        return prefs.getBoolean(getCompletionKey(dateStr, habitId), false);
    }

    public double getHabitProgressOnDate(String habitId, LocalDate date) {
        String dateStr = DateTimeManager.getIsoDate(date);
        return prefs.getFloat(getProgressKey(dateStr, habitId), isHabitCompletedOnDate(habitId, date) ? 1f : 0f);
    }

    public void setHabitRestDay(String habitId, LocalDate date, boolean isRest) {
        String dateStr = DateTimeManager.getIsoDate(date);
        prefs.edit().putBoolean(getRestKey(dateStr, habitId), isRest).apply();
    }

    public boolean isHabitRestDay(String habitId, LocalDate date) {
        String dateStr = DateTimeManager.getIsoDate(date);
        return prefs.getBoolean(getRestKey(dateStr, habitId), false);
    }

    public void saveHabitPreset(String habitId, String preset) {
        if (habitId != null && !habitId.isEmpty()) {
            prefs.edit().putString("habit_preset_" + getCanonicalAccountKey() + "_" + habitId,
                    preset != null ? preset : "💧").apply();
        }
    }

    public String getHabitPreset(String habitId) {
        if (habitId == null || habitId.isEmpty()) return "💧";
        return prefs.getString("habit_preset_" + getCanonicalAccountKey() + "_" + habitId, "💧");
    }

    public void deleteHabitMetadata(String habitId) {
        String account = getCanonicalAccountKey();
        if (habitId == null || habitId.isEmpty()) return;
        SharedPreferences.Editor editor = prefs.edit();
        editor.remove("habit_preset_" + account + "_" + habitId);
        editor.remove("habit_meta_" + account + "_" + habitId);
        Map<String, ?> allEntries = prefs.getAll();
        for (String key : allEntries.keySet()) {
            if (key != null && key.contains("_" + account + "_") && key.endsWith("_" + habitId)) {
                editor.remove(key);
            }
        }
        editor.apply();
    }

    public void clearAuthSession() {
        prefs.edit()
                .remove(KEY_TOKEN)
                .remove(KEY_USER_ID)
                .remove(KEY_FULL_NAME)
                .remove(KEY_EMAIL)
                .apply();
    }

    public void clearSession() {
        String currentAppearance = getAppearanceMode();
        String serverUrl = getServerBaseUrl();
        prefs.edit().clear().apply();
        saveAppearanceMode(currentAppearance);
        saveServerBaseUrl(serverUrl);
    }
}

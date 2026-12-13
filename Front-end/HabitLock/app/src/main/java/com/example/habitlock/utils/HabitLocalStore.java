package com.example.habitlock.utils;

import android.content.Context;
import android.graphics.Bitmap;
import com.example.habitlock.data.model.DailyProofRecord;
import com.example.habitlock.data.model.Habit;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.io.File;
import java.io.FileOutputStream;
import java.lang.reflect.Type;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Local hybrid cache & metadata merger.
 * Ensures full Grit + HabitLock features (colors, icons, targets, deadlines, QR secret,
 * app-lock flag, recovery targets, intentional rest days) work seamlessly whether the VPS
 * runs HabitLock-Backend v1 or v2.
 */
public class HabitLocalStore {
    private static final Gson GSON = new Gson();
    private final Context appContext;
    private final SessionManager sessionManager;

    public HabitLocalStore(Context context) {
        this.appContext = context.getApplicationContext();
        this.sessionManager = new SessionManager(this.appContext);
    }

    private String proofKey(String habitId, String dateIso) {
        return "habit_proof_" + sessionManager.getCanonicalAccountKey() + "_" + habitId + "_" + dateIso;
    }

    public String saveProofBitmap(String habitId, String dateIso, Bitmap bitmap) {
        if (bitmap == null || habitId == null || dateIso == null) return "";
        try {
            File dir = new File(appContext.getFilesDir(), "proofs");
            if (!dir.exists()) dir.mkdirs();
            String safeAcc = sessionManager.getCanonicalAccountKey().replaceAll("[^a-zA-Z0-9]", "_");
            File outFile = new File(dir, "proof_" + safeAcc + "_" + habitId + "_" + dateIso + ".jpg");
            try (FileOutputStream fos = new FileOutputStream(outFile)) {
                bitmap.compress(Bitmap.CompressFormat.JPEG, 82, fos);
            }
            return outFile.getAbsolutePath();
        } catch (Exception e) {
            return "";
        }
    }

    public void saveDailyProofRecord(String habitId, String dateIso, String method, String note, String imagePath) {
        if (habitId == null || dateIso == null) return;
        String timeStr = DateTimeManager.getCurrentVietnamTime().format(DateTimeFormatter.ofPattern("HH:mm"));
        DailyProofRecord record = new DailyProofRecord(dateIso, timeStr, method, note != null ? note : "", imagePath != null ? imagePath : "");
        sessionManager.getPrefs().edit()
                .putString(proofKey(habitId, dateIso), GSON.toJson(record))
                .apply();
    }

    public DailyProofRecord getDailyProofRecord(String habitId, String dateIso) {
        if (habitId == null || dateIso == null) return null;
        String json = sessionManager.getPrefs().getString(proofKey(habitId, dateIso), null);
        if (json == null || json.isEmpty()) return null;
        try {
            return GSON.fromJson(json, DailyProofRecord.class);
        } catch (Exception e) {
            return null;
        }
    }

    private String metaKey(String habitId) {
        return "habit_meta_" + sessionManager.getCanonicalAccountKey() + "_" + habitId;
    }

    private String cachedListKey() {
        return "cached_habits_list_" + sessionManager.getCanonicalAccountKey();
    }

    private String vacationDatesKey() {
        return "vacation_dates_" + sessionManager.getCanonicalAccountKey();
    }

    public void saveHabitMetadata(Habit habit) {
        if (habit == null || habit.getId() <= 0) return;
        String idStr = String.valueOf(habit.getId());
        sessionManager.saveHabitPreset(idStr, habit.getIcon());
        sessionManager.getPrefs().edit()
                .putString(metaKey(idStr), GSON.toJson(habit))
                .apply();
    }

    public Habit loadHabitMetadata(String habitId) {
        if (habitId == null || habitId.isEmpty()) return null;
        String json = sessionManager.getPrefs().getString(metaKey(habitId), null);
        if (json == null || json.isEmpty()) return null;
        try {
            return GSON.fromJson(json, Habit.class);
        } catch (Exception e) {
            return null;
        }
    }

    public void saveCachedHabits(List<Habit> habits) {
        if (habits == null) return;
        sessionManager.getPrefs().edit()
                .putString(cachedListKey(), GSON.toJson(habits))
                .apply();
    }

    public List<Habit> getCachedHabits() {
        String json = sessionManager.getPrefs().getString(cachedListKey(), null);
        if (json == null || json.isEmpty()) return new ArrayList<>();
        try {
            Type listType = new TypeToken<List<Habit>>() {}.getType();
            List<Habit> list = GSON.fromJson(json, listType);
            return list != null ? list : new ArrayList<>();
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    public void addVacationDate(String isoDate) {
        Set<String> dates = getVacationDates();
        dates.add(isoDate);
        sessionManager.getPrefs().edit().putStringSet(vacationDatesKey(), dates).apply();
    }

    public void removeVacationDate(String isoDate) {
        Set<String> dates = getVacationDates();
        dates.remove(isoDate);
        sessionManager.getPrefs().edit().putStringSet(vacationDatesKey(), dates).apply();
    }

    public Set<String> getVacationDates() {
        Set<String> set = sessionManager.getPrefs().getStringSet(vacationDatesKey(), null);
        return set != null ? new HashSet<>(set) : new HashSet<>();
    }

    /**
     * Merges server Habit object with local metadata & computes fallback streaks/recovery
     * if the server is running v1 without extended columns.
     */
    public Habit mergeWithLocal(Habit remote) {
        if (remote == null) return null;
        String idStr = String.valueOf(remote.getId());
        Habit local = loadHabitMetadata(idStr);

        if (local != null) {
            if ("💧".equals(remote.getIcon()) && !"💧".equals(local.getIcon())) {
                remote.setIcon(local.getIcon());
            }
            if ("#0D9488".equals(remote.getColor()) && !"#0D9488".equals(local.getColor())) {
                remote.setColor(local.getColor());
            }
            if ("good".equals(remote.getHabitType()) && !"good".equals(local.getHabitType())) {
                remote.setHabitType(local.getHabitType());
            }
            if (remote.getGroupName().isEmpty() && !local.getGroupName().isEmpty()) {
                remote.setGroupName(local.getGroupName());
            }
            if (remote.getTargetValue() <= 1.0 && local.getTargetValue() > 1.0) {
                remote.setTargetValue(local.getTargetValue());
            }
            if ("lần".equals(remote.getUnit()) && !"lần".equals(local.getUnit())) {
                remote.setUnit(local.getUnit());
            }
            if (remote.getStartDate().isEmpty() && !local.getStartDate().isEmpty()) {
                remote.setStartDate(local.getStartDate());
            }
            if (remote.getEndDate().isEmpty() && !local.getEndDate().isEmpty()) {
                remote.setEndDate(local.getEndDate());
            }
            if (remote.getReminderTime().isEmpty() && !local.getReminderTime().isEmpty()) {
                remote.setReminderTime(local.getReminderTime());
            }
            if (remote.getDeadlineTime().isEmpty() && !local.getDeadlineTime().isEmpty()) {
                remote.setDeadlineTime(local.getDeadlineTime());
            }
            if (!remote.isBlockApps() && local.isBlockApps()) {
                remote.setBlockApps(true);
                remote.setPenaltyMinutes(local.getPenaltyMinutes());
            }
            if ("none".equals(remote.getProofType()) && !"none".equals(local.getProofType())) {
                remote.setProofType(local.getProofType());
            }
            if (remote.getQrSecret().equals("HABITLOCK:" + remote.getId()) && local.getQrSecret() != null && !local.getQrSecret().isEmpty()) {
                remote.setQrSecret(local.getQrSecret());
            }
            if ("default".equals(remote.getProgressView()) && !"default".equals(local.getProgressView())) {
                remote.setProgressView(local.getProgressView());
            }
            if (!remote.isRecoveryActive() && local.isRecoveryActive()) {
                remote.setRecoveryActive(true);
                remote.setRecoveryTarget(local.getRecoveryTarget());
            }
            if (remote.getBlueprintId().isEmpty() && !local.getBlueprintId().isEmpty()) {
                remote.setBlueprintId(local.getBlueprintId());
                remote.setBlueprintStage(local.getBlueprintStage());
            }
        } else {
            String preset = sessionManager.getHabitPreset(idStr);
            if (preset != null && !preset.isEmpty() && "💧".equals(remote.getIcon())) {
                remote.setIcon(preset);
            }
        }

        // Sync completed dates between server & local SharedPreferences
        LocalDate today = DateTimeManager.getCurrentVietnamDate();
        Set<String> completedSet = new HashSet<>(remote.getCompletedDates());
        Set<String> restSet = new HashSet<>(remote.getRestDates());
        restSet.addAll(getVacationDates());

        for (int i = 0; i < 60; i++) {
            LocalDate d = today.minusDays(i);
            String iso = DateTimeManager.getIsoDate(d);
            if (sessionManager.isHabitCompletedOnDate(idStr, d)) {
                completedSet.add(iso);
            } else if (completedSet.contains(iso)) {
                sessionManager.setHabitCompletedOnDate(idStr, d, true, remote.getEffectiveTarget());
            }
            if (sessionManager.isHabitRestDay(idStr, d)) {
                restSet.add(iso);
            }
        }

        String todayIso = DateTimeManager.getIsoDate(today);
        boolean completedToday = remote.isCompleted() || completedSet.contains(todayIso);
        remote.setCompleted(completedToday);
        if (completedToday) {
            completedSet.add(todayIso);
            if (remote.getTodayProgress() < remote.getEffectiveTarget()) {
                remote.setTodayProgress(remote.getEffectiveTarget());
            }
        } else {
            double localProg = sessionManager.getHabitProgressOnDate(idStr, today);
            if (localProg > remote.getTodayProgress()) {
                remote.setTodayProgress(localProg);
            }
        }

        remote.setCompletedDates(new ArrayList<>(completedSet));
        remote.setRestDates(new ArrayList<>(restSet));

        // Compute streak locally if backend didn't send it
        if (remote.getCurrentStreak() == 0 && !completedSet.isEmpty()) {
            int streak = 0;
            LocalDate cur = completedSet.contains(todayIso) ? today : today.minusDays(1);
            for (int i = 0; i < 365; i++) {
                String iso = DateTimeManager.getIsoDate(cur);
                if (completedSet.contains(iso)) {
                    streak++;
                    cur = cur.minusDays(1);
                } else if (restSet.contains(iso)) {
                    cur = cur.minusDays(1);
                } else {
                    break;
                }
            }
            remote.setCurrentStreak(streak);
            remote.setStreak(streak);
            if (streak > remote.getBestStreak()) remote.setBestStreak(streak);
        }

        if (remote.getTotalCompletions() < completedSet.size()) {
            remote.setTotalCompletions(completedSet.size());
        }

        // Support simulated recovery habit for lecturer demo
        if (idStr.equals(sessionManager.getSimulatedRecoveryHabitId()) && !completedToday) {
            remote.setNeedsRecovery(true);
            if (remote.getMissedDaysCount() < 3) remote.setMissedDaysCount(3);
        }

        saveHabitMetadata(remote);
        return remote;
    }

    public List<Habit> mergeList(List<Habit> remoteList) {
        List<Habit> merged = new ArrayList<>();
        if (remoteList != null) {
            for (Habit h : remoteList) {
                merged.add(mergeWithLocal(h));
            }
        }
        saveCachedHabits(merged);
        return merged;
    }
}

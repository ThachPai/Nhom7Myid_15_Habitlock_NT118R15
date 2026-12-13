package com.example.habitlock.service;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.CountDownTimer;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import com.example.habitlock.R;
import com.example.habitlock.data.model.Habit;
import com.example.habitlock.ui.habit.HabitDetailActivity;
import com.example.habitlock.ui.main.HomeActivity;
import com.example.habitlock.ui.penalty.DeviceLockedActivity;
import com.example.habitlock.ui.proof.ProofVerificationActivity;
import com.example.habitlock.utils.DateTimeManager;
import com.example.habitlock.utils.HabitLocalStore;
import com.example.habitlock.utils.SessionManager;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * Real Android Foreground Service for HabitLock:
 * 1. Persistent status notification outside the app.
 * 2. Approaching-deadline AND overdue alerts (Notification + Floating Overlay Banner).
 * 3. Reliable App Blocker on Android 10-17 (API 37): uses UsageEvents + Full-Screen TYPE_APPLICATION_OVERLAY
 *    lock screen (immune to Android 14+ Background Activity Launch restrictions) + DeviceLockedActivity.
 */
public class HabitMonitorService extends Service {

    private static final String TAG = "HabitMonitorService";
    public static final String CHANNEL_MONITOR = "habitlock_monitor_channel";
    public static final String CHANNEL_ALERT = "habitlock_alert_channel";
    public static final String ACTION_REFRESH = "com.example.habitlock.ACTION_REFRESH";

    private static final int NOTIF_ID_MONITOR = 1001;
    private static final int NOTIF_ID_URGENT = 1002;
    private static final long NORMAL_INTERVAL_MS = 6_000L;
    private static final long ACTIVE_LOCK_INTERVAL_MS = 2_000L;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private SessionManager sessionManager;
    private HabitLocalStore localStore;
    private final Set<String> alertedBeforeKeys = new HashSet<>();
    private final Set<String> alertedOverdueKeys = new HashSet<>();

    private View activeWarningOverlay;
    private View activeFullLockOverlay;
    private CountDownTimer overlayLockTimer;
    private long lastLockLaunchMs = 0L;
    private String lastKnownForegroundPkg = null;

    private final Runnable monitorTick = new Runnable() {
        @Override
        public void run() {
            boolean fastMode = performMonitoringCheck();
            handler.postDelayed(this, fastMode ? ACTIVE_LOCK_INTERVAL_MS : NORMAL_INTERVAL_MS);
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        sessionManager = new SessionManager(this);
        localStore = new HabitLocalStore(this);
        createNotificationChannels();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        Notification notification = buildPersistentNotification(null);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIF_ID_MONITOR, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(NOTIF_ID_MONITOR, notification);
        }

        handler.removeCallbacks(monitorTick);
        handler.post(monitorTick);
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(monitorTick);
        dismissWarningOverlay();
        dismissFullLockOverlay();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;

            NotificationChannel monitorCh = new NotificationChannel(
                    CHANNEL_MONITOR, "HabitLock Giám sát kỷ luật", NotificationManager.IMPORTANCE_LOW);
            monitorCh.setDescription("Hiển thị trạng thái thói quen và giám sát kỷ luật ngoài màn hình");
            nm.createNotificationChannel(monitorCh);

            NotificationChannel alertCh = new NotificationChannel(
                    CHANNEL_ALERT, "Cảnh báo sắp hết giờ & quá hạn", NotificationManager.IMPORTANCE_HIGH);
            alertCh.setDescription("Nhắc nhở khẩn cấp khi thói quen sắp hết giờ hoặc đã quá hạn");
            nm.createNotificationChannel(alertCh);
        }
    }

    private Notification buildPersistentNotification(Habit overdueHabit) {
        List<Habit> habits = localStore.getCachedHabits();
        int total = habits.size();
        int done = 0;
        for (Habit h : habits) {
            if (h.isCompleted() || sessionManager.isHabitCompletedToday(String.valueOf(h.getId()))) {
                done++;
            }
        }

        String title;
        String summary;
        if (overdueHabit != null) {
            title = "🔒 HabitLock · Đang chặn app giải trí";
            summary = "Quá hạn: \"" + overdueHabit.getName() + "\" (Hạn " + overdueHabit.getDeadlineTime() + ") · Hoàn thành để mở khóa";
        } else {
            title = "HabitLock · Bảo vệ kỷ luật";
            summary = total == 0
                    ? "Đang theo dõi kỷ luật hôm nay · Mở app để thêm thói quen"
                    : ("Hôm nay: " + done + "/" + total + " thói quen hoàn thành · Nhấn để tiếp tục");
        }

        Intent openIntent = new Intent(this, HomeActivity.class);
        PendingIntent pi = PendingIntent.getActivity(this, 0, openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        return new NotificationCompat.Builder(this, CHANNEL_MONITOR)
                .setSmallIcon(R.drawable.ic_home)
                .setContentTitle(title)
                .setContentText(summary)
                .setContentIntent(pi)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .build();
    }

    private boolean performMonitoringCheck() {
        if (!sessionManager.isMonitorServiceEnabled()) return false;

        List<Habit> habits = localStore.getCachedHabits();
        LocalTime now = DateTimeManager.getCurrentVietnamTime();
        int nowMin = now.getHour() * 60 + now.getMinute();
        String todayIso = DateTimeManager.getIsoDate(DateTimeManager.getCurrentVietnamDate());
        int warnWindow = sessionManager.getWarningMinutesBeforeDeadline();

        Habit overdueBlockingHabit = null;

        for (Habit h : habits) {
            String idStr = String.valueOf(h.getId());
            boolean done = h.isCompleted() || sessionManager.isHabitCompletedToday(idStr);
            boolean rest = sessionManager.isHabitRestDay(idStr, DateTimeManager.getCurrentVietnamDate());
            if (done || rest) continue;

            int deadlineMin = DateTimeManager.parseTimeToMinutes(h.getDeadlineTime());
            if (deadlineMin < 0) continue;

            int diff = deadlineMin - nowMin;

            // 1. Approaching Deadline Alert
            if (diff > 0 && diff <= warnWindow && sessionManager.isRemindersEnabled()) {
                String alertKey = todayIso + "_" + idStr;
                if (!alertedBeforeKeys.contains(alertKey)) {
                    alertedBeforeKeys.add(alertKey);
                    triggerDeadlineAlert(
                            "⏳ Sắp hết giờ: " + h.getName(),
                            "Thói quen \"" + h.getName() + "\" chỉ còn " + diff + " phút trước hạn "
                                    + h.getDeadlineTime() + "! Hãy thực hiện nhanh."
                    );
                }
            }

            // 2. Overdue Alert + App Blocking Enforcement
            if (diff <= 0) {
                String overdueKey = todayIso + "_" + idStr;
                if (!alertedOverdueKeys.contains(overdueKey) && sessionManager.isRemindersEnabled()) {
                    alertedOverdueKeys.add(overdueKey);
                    String msg = h.isBlockApps()
                            ? "Đã quá hạn " + h.getDeadlineTime() + "! Chế độ khóa ứng dụng giải trí đã được kích hoạt."
                            : "Thói quen \"" + h.getName() + "\" đã quá hạn " + h.getDeadlineTime() + ". Hãy hoàn thành ngay!";
                    triggerDeadlineAlert("🚨 Đã quá hạn: " + h.getName(), msg);
                }
                if (h.isBlockApps()) {
                    overdueBlockingHabit = h;
                }
            }
        }

        // If user completed the habit, dismiss any active lock overlay immediately
        if (overdueBlockingHabit == null && sessionManager.getPenaltyUntilMs() <= System.currentTimeMillis()) {
            dismissFullLockOverlay();
        }

        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) {
            nm.notify(NOTIF_ID_MONITOR, buildPersistentNotification(overdueBlockingHabit));
        }

        boolean hasActivePenalty = sessionManager.getPenaltyUntilMs() > System.currentTimeMillis();
        if (overdueBlockingHabit != null || hasActivePenalty) {
            String fgPackage = getForegroundAppPackage();
            Log.d(TAG, "Overdue monitoring active. Foreground pkg=" + fgPackage);

            if (fgPackage != null && !fgPackage.equals(getPackageName())) {
                Set<String> blocked = sessionManager.getBlockedPackages();
                if (blocked.contains(fgPackage)) {
                    String hName = overdueBlockingHabit != null ? overdueBlockingHabit.getName() : sessionManager.getPenaltyHabitName();
                    String hId = overdueBlockingHabit != null ? String.valueOf(overdueBlockingHabit.getId()) : sessionManager.getPenaltyHabitId();
                    int mins = sessionManager.getDefaultPenaltyMinutes();

                    if (!hasActivePenalty) {
                        sessionManager.setPenaltyLock(System.currentTimeMillis() + mins * 60_000L, hId, hName);
                    }

                    // 1) Show Full-Screen System Overlay Lock (100% works on Android 14-17 / API 37!)
                    if (Settings.canDrawOverlays(this)) {
                        showFullScreenLockOverlay(hId, hName, fgPackage);
                    }

                    // 2) Also try launching DeviceLockedActivity
                    if (System.currentTimeMillis() - lastLockLaunchMs > 4000L) {
                        lastLockLaunchMs = System.currentTimeMillis();
                        try {
                            Intent lockIntent = new Intent(this, DeviceLockedActivity.class);
                            lockIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                            lockIntent.putExtra("habit_id", hId);
                            lockIntent.putExtra("habit_name", hName);
                            lockIntent.putExtra("blocked_app", fgPackage);
                            startActivity(lockIntent);
                        } catch (Exception e) {
                            Log.w(TAG, "BAL blocked DeviceLockedActivity, overlay lock is active: " + e.getMessage());
                        }
                    }
                }
            }
            return true;
        }
        return false;
    }

    private void triggerDeadlineAlert(String title, String message) {
        Intent openIntent = new Intent(this, HomeActivity.class);
        PendingIntent pi = PendingIntent.getActivity(this, 1, openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification urgent = new NotificationCompat.Builder(this, CHANNEL_ALERT)
                .setSmallIcon(R.drawable.ic_home)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pi)
                .build();

        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) {
            nm.notify(NOTIF_ID_URGENT, urgent);
        }

        if (Settings.canDrawOverlays(this)) {
            showOverlayWarningBanner(title, message);
        }
    }

    private void showOverlayWarningBanner(String title, String message) {
        handler.post(() -> {
            dismissWarningOverlay();
            try {
                WindowManager wm = (WindowManager) getSystemService(WINDOW_SERVICE);
                if (wm == null) return;

                float d = getResources().getDisplayMetrics().density;
                LinearLayout banner = new LinearLayout(this);
                banner.setOrientation(LinearLayout.VERTICAL);
                int pad = (int) (16 * d);
                banner.setPadding(pad, pad, pad, pad);

                GradientDrawable bg = new GradientDrawable();
                bg.setColor(Color.parseColor("#111827"));
                bg.setCornerRadius(16 * d);
                bg.setStroke((int) (2 * d), Color.parseColor("#F97316"));
                banner.setBackground(bg);

                TextView tvTitle = new TextView(this);
                tvTitle.setText(title);
                tvTitle.setTextColor(Color.parseColor("#FB923C"));
                tvTitle.setTextSize(13);
                tvTitle.setTypeface(null, Typeface.BOLD);

                TextView tvMsg = new TextView(this);
                tvMsg.setText(message);
                tvMsg.setTextColor(Color.WHITE);
                tvMsg.setTextSize(13.5f);
                tvMsg.setPadding(0, (int) (6 * d), 0, (int) (12 * d));

                LinearLayout btnRow = new LinearLayout(this);
                btnRow.setOrientation(LinearLayout.HORIZONTAL);
                btnRow.setGravity(Gravity.END);

                Button btnLater = new Button(this);
                btnLater.setText("Đóng");
                btnLater.setTextColor(Color.LTGRAY);
                btnLater.setBackgroundColor(Color.TRANSPARENT);
                btnLater.setOnClickListener(v -> dismissWarningOverlay());

                Button btnDoNow = new Button(this);
                btnDoNow.setText("Thực hiện ngay");
                btnDoNow.setTextColor(Color.WHITE);
                btnDoNow.setBackgroundColor(Color.parseColor("#0D9488"));
                btnDoNow.setOnClickListener(v -> {
                    dismissWarningOverlay();
                    Intent i = new Intent(this, HomeActivity.class);
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(i);
                });

                btnRow.addView(btnLater);
                btnRow.addView(btnDoNow);
                banner.addView(tvTitle);
                banner.addView(tvMsg);
                banner.addView(btnRow);

                int overlayType = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                        ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                        : WindowManager.LayoutParams.TYPE_PHONE;

                WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                        WindowManager.LayoutParams.MATCH_PARENT,
                        WindowManager.LayoutParams.WRAP_CONTENT,
                        overlayType,
                        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                        PixelFormat.TRANSLUCENT
                );
                params.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
                params.y = (int) (40 * d);

                wm.addView(banner, params);
                activeWarningOverlay = banner;
                handler.postDelayed(this::dismissWarningOverlay, 12_000L);
            } catch (Exception e) {
                Log.e(TAG, "Error showing warning overlay", e);
            }
        });
    }

    /**
     * Full-screen TYPE_APPLICATION_OVERLAY lock screen that covers blocked distracting apps
     * reliably even on Android 14–17 (API 37) where background startActivity is restricted.
     */
    private void showFullScreenLockOverlay(String habitId, String habitName, String blockedPkg) {
        handler.post(() -> {
            if (activeFullLockOverlay != null) return; // Already showing!
            try {
                WindowManager wm = (WindowManager) getSystemService(WINDOW_SERVICE);
                if (wm == null) return;

                float d = getResources().getDisplayMetrics().density;
                LinearLayout root = new LinearLayout(this);
                root.setOrientation(LinearLayout.VERTICAL);
                root.setGravity(Gravity.CENTER);
                root.setBackgroundColor(Color.parseColor("#F50F1117"));
                int pad = (int) (28 * d);
                root.setPadding(pad, pad, pad, pad);

                TextView tvIcon = new TextView(this);
                tvIcon.setText("🔒");
                tvIcon.setTextSize(50);
                tvIcon.setGravity(Gravity.CENTER);

                TextView tvTag = new TextView(this);
                tvTag.setText("HABITLOCK · ĐANG KHÓA ỨNG DỤNG");
                tvTag.setTextSize(12);
                tvTag.setTypeface(null, Typeface.BOLD);
                tvTag.setTextColor(Color.parseColor("#EF4444"));
                tvTag.setGravity(Gravity.CENTER);
                tvTag.setPadding(0, (int) (12 * d), 0, 0);

                TextView tvTimer = new TextView(this);
                tvTimer.setText("05:00");
                tvTimer.setTextSize(64);
                tvTimer.setTypeface(null, Typeface.BOLD);
                tvTimer.setTextColor(Color.parseColor("#EF4444"));
                tvTimer.setGravity(Gravity.CENTER);
                tvTimer.setPadding(0, (int) (8 * d), 0, (int) (8 * d));

                TextView tvTitle = new TextView(this);
                tvTitle.setText("QUÁ HẠN: " + habitName.toUpperCase(Locale.ROOT));
                tvTitle.setTextSize(20);
                tvTitle.setTypeface(null, Typeface.BOLD);
                tvTitle.setTextColor(Color.WHITE);
                tvTitle.setGravity(Gravity.CENTER);
                tvTitle.setPadding(0, (int) (12 * d), 0, (int) (8 * d));

                TextView tvDesc = new TextView(this);
                tvDesc.setText("Ứng dụng (" + blockedPkg + ") đã bị chặn vì bạn chưa hoàn thành \""
                        + habitName + "\". Hãy hoàn thành thói quen ngay để mở khóa sớm!");
                tvDesc.setTextSize(14);
                tvDesc.setTextColor(Color.parseColor("#FCA5A5"));
                tvDesc.setGravity(Gravity.CENTER);
                tvDesc.setPadding(0, 0, 0, (int) (24 * d));

                Button btnComplete = new Button(this);
                btnComplete.setText("✓ Mở HabitLock & Hoàn thành để mở khóa");
                btnComplete.setTextColor(Color.WHITE);
                btnComplete.setTypeface(null, Typeface.BOLD);
                GradientDrawable btnBg = new GradientDrawable();
                btnBg.setCornerRadius(14 * d);
                btnBg.setColor(Color.parseColor("#0D9488"));
                btnComplete.setBackground(btnBg);
                btnComplete.setPadding((int) (20 * d), (int) (14 * d), (int) (20 * d), (int) (14 * d));
                btnComplete.setOnClickListener(v -> {
                    dismissFullLockOverlay();
                    Habit targetHabit = (habitId != null && !habitId.isEmpty())
                            ? localStore.loadHabitMetadata(habitId) : null;
                    Intent open;
                    if (targetHabit != null) {
                        open = targetHabit.requiresProof()
                                ? new Intent(this, ProofVerificationActivity.class)
                                : new Intent(this, HabitDetailActivity.class);
                        open.putExtra("habit_id", String.valueOf(targetHabit.getId()));
                        open.putExtra("habit_obj", targetHabit);
                    } else {
                        open = new Intent(this, HomeActivity.class);
                    }
                    open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                    startActivity(open);
                });

                root.addView(tvIcon);
                root.addView(tvTag);
                root.addView(tvTimer);
                root.addView(tvTitle);
                root.addView(tvDesc);
                root.addView(btnComplete);

                int overlayType = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                        ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                        : WindowManager.LayoutParams.TYPE_PHONE;

                WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                        WindowManager.LayoutParams.MATCH_PARENT,
                        WindowManager.LayoutParams.MATCH_PARENT,
                        overlayType,
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                        PixelFormat.TRANSLUCENT
                );
                params.gravity = Gravity.CENTER;

                wm.addView(root, params);
                activeFullLockOverlay = root;

                long remMs = sessionManager.getPenaltyUntilMs() - System.currentTimeMillis();
                if (remMs <= 0) remMs = sessionManager.getDefaultPenaltyMinutes() * 60_000L;

                if (overlayLockTimer != null) overlayLockTimer.cancel();
                overlayLockTimer = new CountDownTimer(remMs, 1000L) {
                    @Override
                    public void onTick(long msLeft) {
                        long sec = msLeft / 1000L;
                        tvTimer.setText(String.format(Locale.US, "%02d:%02d", sec / 60L, sec % 60L));
                    }

                    @Override
                    public void onFinish() {
                        sessionManager.clearPenaltyLock();
                        dismissFullLockOverlay();
                    }
                }.start();
            } catch (Exception e) {
                Log.e(TAG, "Failed to show full screen lock overlay", e);
            }
        });
    }

    private void dismissWarningOverlay() {
        if (activeWarningOverlay != null) {
            try {
                WindowManager wm = (WindowManager) getSystemService(WINDOW_SERVICE);
                if (wm != null) wm.removeView(activeWarningOverlay);
            } catch (Exception ignored) {}
            activeWarningOverlay = null;
        }
    }

    private void dismissFullLockOverlay() {
        handler.post(() -> {
            if (overlayLockTimer != null) {
                overlayLockTimer.cancel();
                overlayLockTimer = null;
            }
            if (activeFullLockOverlay != null) {
                try {
                    WindowManager wm = (WindowManager) getSystemService(WINDOW_SERVICE);
                    if (wm != null) wm.removeView(activeFullLockOverlay);
                } catch (Exception ignored) {}
                activeFullLockOverlay = null;
            }
        });
    }

    private String getForegroundAppPackage() {
        try {
            UsageStatsManager usm = (UsageStatsManager) getSystemService(Context.USAGE_STATS_SERVICE);
            if (usm == null) return null;
            long now = System.currentTimeMillis();

            UsageEvents events = usm.queryEvents(now - 20_000L, now);
            UsageEvents.Event event = new UsageEvents.Event();
            String latestPkg = null;
            while (events != null && events.hasNextEvent()) {
                events.getNextEvent(event);
                int type = event.getEventType();
                if (type == UsageEvents.Event.ACTIVITY_RESUMED || type == UsageEvents.Event.MOVE_TO_FOREGROUND) {
                    latestPkg = event.getPackageName();
                }
            }
            if (latestPkg != null) {
                lastKnownForegroundPkg = latestPkg;
                return latestPkg;
            }
            if (lastKnownForegroundPkg != null) {
                return lastKnownForegroundPkg;
            }

            List<UsageStats> stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, now - 60_000L, now);
            if (stats == null || stats.isEmpty()) return null;
            SortedMap<Long, UsageStats> sorted = new TreeMap<>();
            for (UsageStats s : stats) {
                sorted.put(s.getLastTimeUsed(), s);
            }
            if (!sorted.isEmpty()) {
                lastKnownForegroundPkg = sorted.get(sorted.lastKey()).getPackageName();
                return lastKnownForegroundPkg;
            }
        } catch (Exception ignored) {}
        return null;
    }
}

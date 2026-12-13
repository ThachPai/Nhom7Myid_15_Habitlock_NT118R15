package com.example.habitlock.ui.main;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import com.example.habitlock.R;
import com.example.habitlock.data.api.RetrofitClient;
import com.example.habitlock.data.model.Habit;
import com.example.habitlock.data.model.HabitActionResponse;
import com.example.habitlock.data.model.HabitsResponse;
import com.example.habitlock.data.model.User;
import com.example.habitlock.ui.auth.SignInActivity;
import com.example.habitlock.ui.base.BaseActivity;
import com.example.habitlock.ui.habit.HabitDetailActivity;
import com.example.habitlock.ui.habit.HabitTemplatesActivity;
import com.example.habitlock.ui.proof.ProofVerificationActivity;
import com.example.habitlock.ui.recovery.HabitRecoveryActivity;
import com.example.habitlock.ui.views.HabitDayPopupHelper;
import com.example.habitlock.ui.views.HabitMonthlyCalendarView;
import com.example.habitlock.utils.BottomNavHelper;
import com.example.habitlock.utils.DateTimeManager;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class HomeActivity extends BaseActivity {

    private static final String TAG = "HomeActivity";

    private TextView tvGreeting, tvMoodEmoji, tvMoodCloud, tvProgressSummary, tvCompletionPercentage,
            tvHabitCountBadge, tvScheduleTitle, tvRecoveryBannerDesc;
    private ProgressBar pbDailyCompletion;
    private LinearLayout containerHabits, layoutWeekStrip, layoutEmptyHabits;
    private CardView cardRecoveryBanner;
    private EditText etSearchHabits;

    private LocalDate selectedDate;
    private List<Habit> currentHabits = new ArrayList<>();
    private final Set<Integer> expandedHabitIds = new HashSet<>();
    private String searchQuery = "";

    private final ActivityResultLauncher<String> notifPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    ensureMonitorServiceRunning();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireAuthOrRedirect()) return;

        setContentView(R.layout.activity_home);
        BottomNavHelper.setupBottomNav(this);

        selectedDate = DateTimeManager.getCurrentVietnamDate();

        tvGreeting = findViewById(R.id.tvGreeting);
        tvMoodEmoji = findViewById(R.id.tvMoodEmoji);
        tvMoodCloud = findViewById(R.id.tvMoodCloud);
        tvProgressSummary = findViewById(R.id.tvProgressSummary);
        tvCompletionPercentage = findViewById(R.id.tvCompletionPercentage);
        pbDailyCompletion = findViewById(R.id.pbDailyCompletion);
        tvHabitCountBadge = findViewById(R.id.tvHabitCountBadge);
        tvScheduleTitle = findViewById(R.id.tvScheduleTitle);
        tvRecoveryBannerDesc = findViewById(R.id.tvRecoveryBannerDesc);
        containerHabits = findViewById(R.id.containerHabits);
        layoutWeekStrip = findViewById(R.id.layoutWeekStrip);
        layoutEmptyHabits = findViewById(R.id.layoutEmptyHabits);
        cardRecoveryBanner = findViewById(R.id.cardRecoveryBanner);
        etSearchHabits = findViewById(R.id.etSearchHabits);

        TextView btnToggleSearch = findViewById(R.id.btnToggleSearch);
        Button btnEmptyAddHabit = findViewById(R.id.btnEmptyAddHabit);

        if (btnToggleSearch != null) {
            btnToggleSearch.setOnClickListener(v -> {
                if (etSearchHabits.getVisibility() == View.VISIBLE) {
                    etSearchHabits.setVisibility(View.GONE);
                    etSearchHabits.setText("");
                    searchQuery = "";
                    renderHabits(currentHabits);
                } else {
                    etSearchHabits.setVisibility(View.VISIBLE);
                    etSearchHabits.requestFocus();
                }
            });
        }

        if (etSearchHabits != null) {
            etSearchHabits.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                    searchQuery = s != null ? s.toString().trim().toLowerCase(Locale.ROOT) : "";
                    renderHabits(currentHabits);
                }
                @Override public void afterTextChanged(Editable s) {}
            });
        }

        if (cardRecoveryBanner != null) {
            cardRecoveryBanner.setOnClickListener(v -> startActivity(new Intent(this, HabitRecoveryActivity.class)));
        }
        if (btnEmptyAddHabit != null) {
            btnEmptyAddHabit.setOnClickListener(v -> startActivity(new Intent(this, HabitTemplatesActivity.class)));
        }

        updateGreeting(getSessionManager().getFullName());
        renderWeekStrip();

        // Request Android 13+ notification permission so background deadline alerts & foreground service work
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
        } else {
            ensureMonitorServiceRunning();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!requireAuthOrRedirect()) return;
        updateScheduleTitle();
        renderWeekStrip();

        List<Habit> cached = getHabitLocalStore().getCachedHabits();
        if (!cached.isEmpty()) {
            currentHabits = cached;
            renderHabits(currentHabits);
        }

        fetchUserProfile();
        fetchHomeData();
        fetchBackendHabits();
    }

    @Override
    protected void onPause() {
        super.onPause();
        HabitDayPopupHelper.dismissActivePopup();
    }

    private void updateScheduleTitle() {
        if (tvScheduleTitle != null) {
            LocalDate today = DateTimeManager.getCurrentVietnamDate();
            if (selectedDate.equals(today)) {
                tvScheduleTitle.setText("Thói quen hôm nay");
            } else {
                tvScheduleTitle.setText("Ngày " + selectedDate.getDayOfMonth() + "/" + selectedDate.getMonthValue());
            }
        }
    }

    private void renderWeekStrip() {
        if (layoutWeekStrip == null) return;
        layoutWeekStrip.removeAllViews();
        LocalDate today = DateTimeManager.getCurrentVietnamDate();
        float density = getResources().getDisplayMetrics().density;

        for (int i = -5; i <= 1; i++) {
            LocalDate day = today.plusDays(i);
            boolean isSelected = day.equals(selectedDate);
            boolean isToday = day.equals(today);

            LinearLayout cell = new LinearLayout(this);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f);
            cell.setLayoutParams(params);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER);
            int padV = (int) (6 * density);
            cell.setPadding(0, padV, 0, padV);

            TextView tvDow = new TextView(this);
            tvDow.setText(DateTimeManager.getShortWeekdayVi(day.getDayOfWeek()));
            tvDow.setTextSize(11);
            tvDow.setGravity(Gravity.CENTER);
            tvDow.setTextColor(ContextCompat.getColor(this, isToday ? R.color.primary_teal : R.color.text_secondary));
            if (isToday) tvDow.setTypeface(null, Typeface.BOLD);

            TextView tvNum = new TextView(this);
            tvNum.setText(String.valueOf(day.getDayOfMonth()));
            tvNum.setTextSize(14);
            tvNum.setGravity(Gravity.CENTER);
            int circleSize = (int) (32 * density);
            LinearLayout.LayoutParams numParams = new LinearLayout.LayoutParams(circleSize, circleSize);
            numParams.topMargin = (int) (4 * density);
            tvNum.setLayoutParams(numParams);

            if (isSelected) {
                GradientDrawable bg = new GradientDrawable();
                bg.setShape(GradientDrawable.OVAL);
                bg.setColor(ContextCompat.getColor(this, R.color.primary_teal));
                tvNum.setBackground(bg);
                tvNum.setTextColor(Color.WHITE);
                tvNum.setTypeface(null, Typeface.BOLD);
            } else if (isToday) {
                GradientDrawable bg = new GradientDrawable();
                bg.setShape(GradientDrawable.OVAL);
                bg.setStroke((int) (1.5f * density), ContextCompat.getColor(this, R.color.primary_teal));
                tvNum.setBackground(bg);
                tvNum.setTextColor(ContextCompat.getColor(this, R.color.primary_teal));
                tvNum.setTypeface(null, Typeface.BOLD);
            } else {
                tvNum.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
            }

            cell.addView(tvDow);
            cell.addView(tvNum);
            cell.setOnClickListener(v -> {
                selectedDate = day;
                updateScheduleTitle();
                renderWeekStrip();
                renderHabits(currentHabits);
            });
            layoutWeekStrip.addView(cell);
        }
    }

    private void fetchHomeData() {
        RetrofitClient.getApiService().getHomeData().enqueue(new Callback<Map<String, Object>>() {
            @Override
            public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                Log.d(TAG, "GET /api/home status=" + response.code());
            }
            @Override
            public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                Log.w(TAG, "GET /api/home failed: " + t.getMessage());
            }
        });
    }

    private void fetchBackendHabits() {
        RetrofitClient.getApiService().getHabits().enqueue(new Callback<HabitsResponse>() {
            @Override
            public void onResponse(Call<HabitsResponse> call, Response<HabitsResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<Habit> remote = response.body().getHabits();
                    currentHabits = getHabitLocalStore().mergeList(remote != null ? remote : Collections.emptyList());
                    renderHabits(currentHabits);
                } else if (response.code() == 401) {
                    getSessionManager().clearAuthSession();
                    showToast("Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.");
                    startActivity(new Intent(HomeActivity.this, SignInActivity.class));
                    finishAffinity();
                }
            }

            @Override
            public void onFailure(Call<HabitsResponse> call, Throwable t) {
                Log.e(TAG, "Failed fetching habits", t);
            }
        });
    }

    private void renderHabits(List<Habit> allHabits) {
        if (containerHabits == null) return;
        HabitDayPopupHelper.dismissActivePopup();
        containerHabits.removeAllViews();

        String selectedIso = DateTimeManager.getIsoDate(selectedDate);
        boolean isToday = selectedDate.equals(DateTimeManager.getCurrentVietnamDate());

        // Check Habit Recovery banner
        int recoveryCount = 0;
        String firstRecoveryName = "";
        for (Habit h : allHabits) {
            if (h.isNeedsRecovery()) {
                recoveryCount++;
                if (firstRecoveryName.isEmpty()) firstRecoveryName = h.getName();
            }
        }
        if (cardRecoveryBanner != null) {
            if (recoveryCount > 0) {
                cardRecoveryBanner.setVisibility(View.VISIBLE);
                if (tvRecoveryBannerDesc != null) {
                    tvRecoveryBannerDesc.setText("\"" + firstRecoveryName + "\"" +
                            (recoveryCount > 1 ? " và " + (recoveryCount - 1) + " thói quen khác" : "") +
                            " đang bị gián đoạn. Nhấn để giảm mục tiêu phục hồi nhẹ nhàng!");
                }
            } else {
                cardRecoveryBanner.setVisibility(View.GONE);
            }
        }

        // Filter & Sort
        List<Habit> visible = new ArrayList<>();
        boolean hideCompleted = getSessionManager().isHideCompleted();
        for (Habit h : allHabits) {
            if (!searchQuery.isEmpty() && !h.getName().toLowerCase(Locale.ROOT).contains(searchQuery)) {
                continue;
            }
            boolean doneOnDay = isHabitDoneOnDate(h, selectedDate, selectedIso);
            if (hideCompleted && doneOnDay) continue;
            visible.add(h);
        }

        String sortMode = getSessionManager().getSortMode();
        if ("completed_last".equals(sortMode)) {
            Collections.sort(visible, (a, b) -> {
                boolean da = isHabitDoneOnDate(a, selectedDate, selectedIso);
                boolean db = isHabitDoneOnDate(b, selectedDate, selectedIso);
                return Boolean.compare(da, db);
            });
        } else if ("progress".equals(sortMode)) {
            Collections.sort(visible, (a, b) -> Integer.compare(b.getCurrentStreak(), a.getCurrentStreak()));
        }

        if (tvHabitCountBadge != null) {
            tvHabitCountBadge.setText(visible.size() + " thói quen");
        }

        if (visible.isEmpty()) {
            if (layoutEmptyHabits != null) layoutEmptyHabits.setVisibility(View.VISIBLE);
            updateProgressBar(0, 0);
            return;
        }
        if (layoutEmptyHabits != null) layoutEmptyHabits.setVisibility(View.GONE);

        int completedCount = 0;
        float density = getResources().getDisplayMetrics().density;

        for (Habit habit : visible) {
            boolean doneOnDay = isHabitDoneOnDate(habit, selectedDate, selectedIso);
            boolean restOnDay = habit.getRestDates().contains(selectedIso)
                    || getSessionManager().isHabitRestDay(String.valueOf(habit.getId()), selectedDate);
            if (doneOnDay) completedCount++;

            int cardColor;
            try {
                cardColor = Color.parseColor(habit.getColor());
            } catch (Exception e) {
                cardColor = ContextCompat.getColor(this, R.color.primary_teal);
            }

            CardView card = new CardView(this);
            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            cardParams.setMargins(0, 0, 0, (int) (14 * density));
            card.setLayoutParams(cardParams);
            card.setRadius(18 * density);
            card.setCardElevation(3 * density);
            card.setCardBackgroundColor(doneOnDay ? adjustAlpha(cardColor, 0.92f) : cardColor);
            card.setClickable(true);
            card.setFocusable(true);

            LinearLayout rootCol = new LinearLayout(this);
            rootCol.setOrientation(LinearLayout.VERTICAL);
            int pad = (int) (14 * density);
            rootCol.setPadding(pad, pad, pad, pad);

            // Top Row: Icon + Name/Subtitle + Quick "+" / Check button
            LinearLayout topRow = new LinearLayout(this);
            topRow.setOrientation(LinearLayout.HORIZONTAL);
            topRow.setGravity(Gravity.CENTER_VERTICAL);

            TextView tvIcon = new TextView(this);
            int iconSz = (int) (44 * density);
            tvIcon.setLayoutParams(new LinearLayout.LayoutParams(iconSz, iconSz));
            tvIcon.setText(habit.getIcon());
            tvIcon.setTextSize(22);
            tvIcon.setGravity(Gravity.CENTER);
            GradientDrawable iconBg = new GradientDrawable();
            iconBg.setShape(GradientDrawable.OVAL);
            iconBg.setColor(Color.argb(55, 255, 255, 255));
            tvIcon.setBackground(iconBg);

            LinearLayout infoCol = new LinearLayout(this);
            LinearLayout.LayoutParams infoParams = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            infoParams.setMargins((int) (12 * density), 0, (int) (8 * density), 0);
            infoCol.setLayoutParams(infoParams);
            infoCol.setOrientation(LinearLayout.VERTICAL);

            TextView tvName = new TextView(this);
            tvName.setText(habit.getName());
            tvName.setTextSize(16);
            tvName.setTypeface(null, Typeface.BOLD);
            tvName.setTextColor(Color.WHITE);

            double progressVal = isToday ? habit.getTodayProgress()
                    : getSessionManager().getHabitProgressOnDate(String.valueOf(habit.getId()), selectedDate);
            if (doneOnDay && progressVal < habit.getEffectiveTarget()) {
                progressVal = habit.getEffectiveTarget();
            }

            StringBuilder sub = new StringBuilder();
            sub.append(formatFreqVi(habit.getFrequency()));
            sub.append(" · ");
            sub.append(Habit.formatNumber(progressVal)).append("/").append(Habit.formatNumber(habit.getEffectiveTarget()))
                    .append(" ").append(habit.getUnit());
            if (habit.isRecoveryActive()) {
                sub.append(" (Phục hồi)");
            }
            if (!habit.getDeadlineTime().isEmpty()) {
                sub.append(" · Hạn ").append(habit.getDeadlineTime());
            }

            TextView tvSub = new TextView(this);
            tvSub.setText(sub.toString());
            tvSub.setTextSize(12);
            tvSub.setTextColor(Color.argb(230, 255, 255, 255));
            tvSub.setPadding(0, (int) (2 * density), 0, 0);

            StringBuilder badges = new StringBuilder();
            badges.append("🔥 ").append(habit.getCurrentStreak()).append(" ngày");
            if (habit.getTotalCompletions() > 0) {
                badges.append("  ·  ✓ ").append(habit.getTotalCompletions());
            }
            if (habit.requiresProof()) {
                badges.append("  ·  ").append("qr".equals(habit.getProofType()) ? "📱 QR" : "🖼️ Ảnh");
            }
            if (habit.isBlockApps()) {
                badges.append("  ·  🔒 Khóa app");
            }
            if (restOnDay) {
                badges.append("  ·  🏖️ Ngày nghỉ");
            }

            TextView tvBadges = new TextView(this);
            tvBadges.setText(badges.toString());
            tvBadges.setTextSize(11);
            tvBadges.setTypeface(null, Typeface.BOLD);
            tvBadges.setTextColor(Color.argb(240, 255, 255, 255));
            tvBadges.setPadding(0, (int) (4 * density), 0, 0);

            infoCol.addView(tvName);
            infoCol.addView(tvSub);
            infoCol.addView(tvBadges);

            TextView btnQuickAction = new TextView(this);
            int btnSz = (int) (40 * density);
            btnQuickAction.setLayoutParams(new LinearLayout.LayoutParams(btnSz, btnSz));
            btnQuickAction.setGravity(Gravity.CENTER);
            btnQuickAction.setTextSize(20);
            btnQuickAction.setTypeface(null, Typeface.BOLD);
            GradientDrawable btnBg = new GradientDrawable();
            btnBg.setShape(GradientDrawable.OVAL);
            if (doneOnDay) {
                btnBg.setColor(Color.WHITE);
                btnQuickAction.setText("✓");
                btnQuickAction.setTextColor(cardColor);
            } else {
                btnBg.setColor(Color.argb(65, 255, 255, 255));
                btnQuickAction.setText("+");
                btnQuickAction.setTextColor(Color.WHITE);
            }
            btnQuickAction.setBackground(btnBg);
            final double finalProgressVal = progressVal;
            btnQuickAction.setOnClickListener(v -> handleQuickAction(habit, doneOnDay, finalProgressVal));

            topRow.addView(tvIcon);
            topRow.addView(infoCol);
            topRow.addView(btnQuickAction);
            rootCol.addView(topRow);

            // Collapsible Interactive Swipeable Monthly Calendar Grid
            HabitMonthlyCalendarView monthlyCalendar = new HabitMonthlyCalendarView(this);
            LinearLayout.LayoutParams calParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            calParams.topMargin = (int) (10 * density);
            monthlyCalendar.setLayoutParams(calParams);
            final int habitIntId = habit.getId();
            monthlyCalendar.configure(
                    cardColor,
                    habit.getCompletedDates(),
                    habit.getRestDates(),
                    selectedDate,
                    expandedHabitIds.contains(habitIntId),
                    new HabitMonthlyCalendarView.OnDayInteractionListener() {
                        @Override
                        public void onDayPreview(LocalDate date, View anchorView, boolean isCompleted, boolean isRestDay) {
                            HabitDayPopupHelper.showCompactPreview(
                                    HomeActivity.this, anchorView, habit, date, isCompleted, isRestDay, getHabitLocalStore());
                        }

                        @Override
                        public void onDayDoubleTap(LocalDate date, boolean isCompleted, boolean isRestDay) {
                            if (isCompleted) {
                                HabitDayPopupHelper.showFullDayDetailDialog(
                                        HomeActivity.this, habit, date, true, isRestDay, getHabitLocalStore());
                            } else {
                                showToast("Ngày " + HabitDayPopupHelper.formatShortDate(date) + " chưa có dữ liệu hoàn thành");
                            }
                        }
                    },
                    expanded -> {
                        if (expanded) expandedHabitIds.add(habitIntId);
                        else expandedHabitIds.remove(habitIntId);
                    }
            );
            rootCol.addView(monthlyCalendar);

            card.addView(rootCol);
            card.setOnClickListener(v -> {
                Intent intent = new Intent(HomeActivity.this, HabitDetailActivity.class);
                intent.putExtra("habit_id", String.valueOf(habit.getId()));
                intent.putExtra("habit_obj", habit);
                startActivity(intent);
            });

            containerHabits.addView(card);
        }

        updateProgressBar(completedCount, visible.size());
    }

    private void updateProgressBar(int completed, int total) {
        int pct = total == 0 ? 0 : (completed * 100) / total;
        if (tvCompletionPercentage != null) {
            tvCompletionPercentage.setText(pct + "%");
        }
        if (pbDailyCompletion != null) {
            pbDailyCompletion.setProgress(pct);
        }
        if (tvProgressSummary != null) {
            String dayPrefix = selectedDate.equals(DateTimeManager.getCurrentVietnamDate())
                    ? "Tiến độ hôm nay"
                    : ("Tiến độ ngày " + HabitDayPopupHelper.formatShortDate(selectedDate));
            tvProgressSummary.setText(dayPrefix + " · " + completed + "/" + total + " thói quen");
        }
        // 3 Mood states + 3 matching cloud messages above the progress bar
        if (tvMoodEmoji != null && tvMoodCloud != null) {
            if (total > 0 && pct >= 100) {
                tvMoodEmoji.setText("😄");
                tvMoodCloud.setText("☁️ Xuất sắc! Hôm nay bạn đã hoàn thành trọn vẹn 100%!");
            } else if (pct >= 40) {
                tvMoodEmoji.setText("🙂");
                tvMoodCloud.setText("☁️ Đang làm rất tốt, cố thêm chút nữa để đạt 100% nhé!");
            } else {
                tvMoodEmoji.setText("😔");
                tvMoodCloud.setText("☁️ Chưa xong nhiều lắm, bắt đầu ngay một thói quen nhỏ nào!");
            }
        }
    }

    private void handleQuickAction(Habit habit, boolean alreadyDone, double currentProgress) {
        if (alreadyDone) {
            showToast("Bạn đã hoàn thành \"" + habit.getName() + "\" cho ngày này!");
            return;
        }
        if (habit.requiresProof() && selectedDate.equals(DateTimeManager.getCurrentVietnamDate())) {
            Intent intent = new Intent(this, ProofVerificationActivity.class);
            intent.putExtra("habit_obj", habit);
            startActivity(intent);
            return;
        }

        double target = habit.getEffectiveTarget();
        double nextVal = Math.min(target, currentProgress + 1.0);
        boolean completedNow = nextVal >= target;
        String dateIso = DateTimeManager.getIsoDate(selectedDate);
        String idStr = String.valueOf(habit.getId());

        getSessionManager().setHabitCompletedOnDate(idStr, selectedDate, completedNow, nextVal);
        habit.setTodayProgress(nextVal);
        if (completedNow) {
            habit.setCompleted(true);
            List<String> dates = new ArrayList<>(habit.getCompletedDates());
            if (!dates.contains(dateIso)) dates.add(dateIso);
            habit.setCompletedDates(dates);
            habit.setCurrentStreak(habit.getCurrentStreak() + 1);
            habit.setTotalCompletions(habit.getTotalCompletions() + 1);
            getHabitLocalStore().saveDailyProofRecord(idStr, dateIso, "manual", "Hoàn thành thủ công", "");
            if (idStr.equals(getSessionManager().getPenaltyHabitId())) {
                getSessionManager().clearPenaltyLock();
            }
        }
        getHabitLocalStore().saveHabitMetadata(habit);
        renderHabits(currentHabits);

        Map<String, Object> body = new HashMap<>();
        body.put("date", dateIso);
        body.put("progressValue", nextVal);
        body.put("status", "completed");
        body.put("proofMethod", "manual");

        RetrofitClient.getApiService().completeHabit(idStr, body).enqueue(new Callback<HabitActionResponse>() {
            @Override
            public void onResponse(Call<HabitActionResponse> call, Response<HabitActionResponse> response) {
                if (completedNow) {
                    showToast("🎉 Tuyệt vời! Đã hoàn thành \"" + habit.getName() + "\"");
                } else {
                    showToast("Tiến độ: " + Habit.formatNumber(nextVal) + "/" + Habit.formatNumber(target) + " " + habit.getUnit());
                }
                fetchBackendHabits();
            }
            @Override
            public void onFailure(Call<HabitActionResponse> call, Throwable t) {
                showToast("Đã lưu tạm trên máy (ngoại tuyến)");
            }
        });
    }

    private boolean isHabitDoneOnDate(Habit habit, LocalDate date, String iso) {
        if (habit.getCompletedDates().contains(iso)) return true;
        if (date.equals(DateTimeManager.getCurrentVietnamDate()) && habit.isCompleted()) return true;
        return getSessionManager().isHabitCompletedOnDate(String.valueOf(habit.getId()), date);
    }

    private static String formatFreqVi(String freq) {
        if ("weekly".equals(freq)) return "Hàng tuần";
        if ("weekdays".equals(freq)) return "Thứ 2 – Thứ 6";
        return "Mỗi ngày";
    }

    private static int adjustAlpha(int color, float factor) {
        int alpha = Math.round(Color.alpha(color) * factor);
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color));
    }

    private void fetchUserProfile() {
        RetrofitClient.getApiService().getProfile().enqueue(new Callback<User>() {
            @Override
            public void onResponse(Call<User> call, Response<User> response) {
                if (response.isSuccessful() && response.body() != null) {
                    User user = response.body();
                    String fullName = user.getFullName() != null ? user.getFullName() : "Bạn";
                    String email = user.getEmail() != null ? user.getEmail() : "";
                    getSessionManager().saveUserProfile(user.getId(), fullName, email);
                    updateGreeting(fullName);
                }
            }
            @Override public void onFailure(Call<User> call, Throwable t) {}
        });
    }

    private void updateGreeting(String fullName) {
        String display = "Bạn";
        if (fullName != null && !fullName.trim().isEmpty()) {
            String[] parts = fullName.trim().split("\\s+");
            display = parts[parts.length - 1];
        }
        if (tvGreeting != null) {
            tvGreeting.setText(DateTimeManager.getTimeAwareGreeting() + ", " + display + "!");
        }
    }
}

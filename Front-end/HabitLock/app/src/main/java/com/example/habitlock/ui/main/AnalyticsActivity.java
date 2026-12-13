package com.example.habitlock.ui.main;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import com.example.habitlock.R;
import com.example.habitlock.data.api.RetrofitClient;
import com.example.habitlock.data.model.AnalyticsResponse;
import com.example.habitlock.data.model.Habit;
import com.example.habitlock.data.model.HabitsResponse;
import com.example.habitlock.ui.base.BaseActivity;
import com.example.habitlock.utils.BottomNavHelper;
import com.example.habitlock.utils.DateTimeManager;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AnalyticsActivity extends BaseActivity {

    private TextView tvDateRange, tvCompletionPercentage, tvCompletionSubtitle,
            tvCurrentStreak, tvBestStreak, tvWeeklySummary, tvSeeAll;
    private LinearLayout layoutWeeklyChart, layoutMonthlyChart, containerHabitPerformance;
    private String selectedRange = "28d";
    private String selectedRangeLabel = "28 ngày qua ▾";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireAuthOrRedirect()) return;

        setContentView(R.layout.activity_analytics);
        BottomNavHelper.setupBottomNav(this);

        tvDateRange = findViewById(R.id.tvDateRange);
        tvCompletionPercentage = findViewById(R.id.tvCompletionPercentage);
        tvCompletionSubtitle = findViewById(R.id.tvCompletionSubtitle);
        tvCurrentStreak = findViewById(R.id.tvCurrentStreak);
        tvBestStreak = findViewById(R.id.tvBestStreak);
        tvWeeklySummary = findViewById(R.id.tvWeeklySummary);
        layoutWeeklyChart = findViewById(R.id.layoutWeeklyChart);
        layoutMonthlyChart = findViewById(R.id.layoutMonthlyChart);
        containerHabitPerformance = findViewById(R.id.containerHabitPerformance);
        tvSeeAll = findViewById(R.id.tvSeeAll);

        if (tvDateRange != null) {
            tvDateRange.setText(selectedRangeLabel);
            tvDateRange.setTextColor(ContextCompat.getColor(this, R.color.primary_teal));
            tvDateRange.setTypeface(null, Typeface.BOLD);
            tvDateRange.setOnClickListener(v -> showRangePicker());
        }

        if (tvSeeAll != null) {
            tvSeeAll.setText("🏆 Thành tích ›");
            tvSeeAll.setOnClickListener(v -> startActivity(new Intent(this, AchievementsActivity.class)));
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        fetchAnalytics();
    }

    private void showRangePicker() {
        String[] labels = {"Hôm nay", "7 ngày qua", "28 ngày qua", "3 tháng gần nhất", "1 năm gần nhất"};
        String[] values = {"today", "7d", "28d", "3m", "1y"};
        new AlertDialog.Builder(this)
                .setTitle("Khoảng thời gian thống kê")
                .setItems(labels, (d, which) -> {
                    selectedRange = values[which];
                    selectedRangeLabel = labels[which] + " ▾";
                    if (tvDateRange != null) tvDateRange.setText(selectedRangeLabel);
                    fetchAnalytics();
                })
                .show();
    }

    private void fetchAnalytics() {
        RetrofitClient.getApiService().getAnalytics(selectedRange).enqueue(new Callback<AnalyticsResponse>() {
            @Override
            public void onResponse(Call<AnalyticsResponse> call, Response<AnalyticsResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    AnalyticsResponse data = response.body();
                    List<Habit> merged = getHabitLocalStore().mergeList(data.getHabits());
                    renderFromLocalAndServer(merged, data);
                } else {
                    fallbackFetchHabits();
                }
            }

            @Override
            public void onFailure(Call<AnalyticsResponse> call, Throwable t) {
                fallbackFetchHabits();
            }
        });
    }

    private void fallbackFetchHabits() {
        RetrofitClient.getApiService().getHabits().enqueue(new Callback<HabitsResponse>() {
            @Override
            public void onResponse(Call<HabitsResponse> call, Response<HabitsResponse> response) {
                List<Habit> remote = (response.isSuccessful() && response.body() != null)
                        ? response.body().getHabits() : Collections.emptyList();
                List<Habit> merged = getHabitLocalStore().mergeList(remote);
                renderFromLocalAndServer(merged, null);
            }
            @Override
            public void onFailure(Call<HabitsResponse> call, Throwable t) {
                renderFromLocalAndServer(getHabitLocalStore().getCachedHabits(), null);
            }
        });
    }

    private void renderFromLocalAndServer(List<Habit> habits, AnalyticsResponse serverData) {
        LocalDate today = DateTimeManager.getCurrentVietnamDate();
        int days = "today".equals(selectedRange) ? 1 : ("7d".equals(selectedRange) ? 7 : ("3m".equals(selectedRange) ? 90 : ("1y".equals(selectedRange) ? 365 : 28)));
        int totalHabits = habits.size();

        int completedPeriod = 0;
        int expectedPeriod = totalHabits * days;
        int maxStreak = 0;
        int bestStreak = 0;
        int totalAllTime = 0;

        for (Habit h : habits) {
            if (h.getCurrentStreak() > maxStreak) maxStreak = h.getCurrentStreak();
            if (h.getBestStreak() > bestStreak) bestStreak = h.getBestStreak();
            totalAllTime += h.getTotalCompletions();
            for (int i = 0; i < days; i++) {
                LocalDate d = today.minusDays(i);
                String iso = DateTimeManager.getIsoDate(d);
                if (h.getCompletedDates().contains(iso) || getSessionManager().isHabitCompletedOnDate(String.valueOf(h.getId()), d)) {
                    completedPeriod++;
                }
            }
        }

        int rate = serverData != null ? serverData.completionRate
                : (expectedPeriod == 0 ? 0 : (completedPeriod * 100) / expectedPeriod);
        int curStreak = serverData != null ? Math.max(serverData.currentStreak, maxStreak) : maxStreak;
        int best = serverData != null ? Math.max(serverData.bestStreak, bestStreak) : bestStreak;
        int gapDays = serverData != null ? serverData.maxGapDays : 0;

        if (tvCompletionPercentage != null) tvCompletionPercentage.setText(rate + "%");
        if (tvCompletionSubtitle != null) {
            tvCompletionSubtitle.setText(completedPeriod + "/" + expectedPeriod + " lượt · Tổng " + totalAllTime);
        }
        if (tvCurrentStreak != null) tvCurrentStreak.setText(curStreak > 0 ? curStreak + " 🔥" : "0");
        if (tvBestStreak != null) tvBestStreak.setText(best > 0 ? best + " 🏆" : "0");

        float density = getResources().getDisplayMetrics().density;

        // Weekly Completion Chart (7 days)
        if (layoutWeeklyChart != null) {
            layoutWeeklyChart.removeAllViews();
            int weekDone = 0;
            for (int i = 6; i >= 0; i--) {
                LocalDate day = today.minusDays(i);
                String iso = DateTimeManager.getIsoDate(day);
                int dayDone = 0;
                for (Habit h : habits) {
                    if (h.getCompletedDates().contains(iso) || getSessionManager().isHabitCompletedOnDate(String.valueOf(h.getId()), day)) {
                        dayDone++;
                    }
                }
                weekDone += dayDone;
                int pct = totalHabits == 0 ? 0 : (dayDone * 100) / totalHabits;

                LinearLayout col = new LinearLayout(this);
                LinearLayout.LayoutParams colLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
                col.setLayoutParams(colLp);
                col.setOrientation(LinearLayout.VERTICAL);
                col.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);

                View bar = new View(this);
                int barH = Math.max((int) (8 * density), (int) ((pct / 100f) * (76 * density)));
                bar.setLayoutParams(new LinearLayout.LayoutParams((int) (16 * density), barH));
                GradientDrawable bg = new GradientDrawable();
                bg.setCornerRadius(6 * density);
                bg.setColor(pct > 0 ? ContextCompat.getColor(this, R.color.primary_teal) : ContextCompat.getColor(this, R.color.border_color));
                bar.setBackground(bg);

                TextView lbl = new TextView(this);
                lbl.setText(DateTimeManager.getShortWeekdayVi(day.getDayOfWeek()));
                lbl.setTextSize(11);
                lbl.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
                lbl.setPadding(0, (int) (4 * density), 0, 0);

                col.addView(bar);
                col.addView(lbl);
                layoutWeeklyChart.addView(col);
            }
            if (tvWeeklySummary != null) {
                String gapTxt = gapDays > 0 ? (" · Gián đoạn tối đa: " + gapDays + " ngày") : " · Duy trì ổn định!";
                tvWeeklySummary.setText(weekDone + "/" + (7 * totalHabits) + " lượt trong 7 ngày qua" + gapTxt);
            }
        }

        // 28-day Heatmap Trend (12 recent columns)
        if (layoutMonthlyChart != null) {
            layoutMonthlyChart.removeAllViews();
            for (int i = 11; i >= 0; i--) {
                LocalDate past = today.minusDays(i);
                String iso = DateTimeManager.getIsoDate(past);
                int c = 0;
                for (Habit h : habits) {
                    if (h.getCompletedDates().contains(iso) || getSessionManager().isHabitCompletedOnDate(String.valueOf(h.getId()), past)) {
                        c++;
                    }
                }
                int pct = totalHabits == 0 ? 0 : (c * 100) / totalHabits;
                LinearLayout col = new LinearLayout(this);
                col.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
                col.setOrientation(LinearLayout.VERTICAL);
                col.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);

                View bar = new View(this);
                int barH = Math.max((int) (8 * density), (int) ((pct / 100f) * (62 * density)));
                bar.setLayoutParams(new LinearLayout.LayoutParams((int) (10 * density), barH));
                GradientDrawable bg = new GradientDrawable();
                bg.setCornerRadius(5 * density);
                bg.setColor(pct >= 100 ? ContextCompat.getColor(this, R.color.success_green)
                        : (pct > 0 ? ContextCompat.getColor(this, R.color.primary_blue) : ContextCompat.getColor(this, R.color.border_color)));
                bar.setBackground(bg);

                col.addView(bar);
                layoutMonthlyChart.addView(col);
            }
        }

        // Per-Habit Performance Breakdown
        if (containerHabitPerformance != null) {
            containerHabitPerformance.removeAllViews();
            if (habits.isEmpty()) {
                TextView empty = new TextView(this);
                empty.setText("Chưa có dữ liệu thói quen để thống kê.");
                empty.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
                containerHabitPerformance.addView(empty);
                return;
            }

            for (Habit h : habits) {
                int hDone = 0;
                for (int i = 0; i < days; i++) {
                    LocalDate d = today.minusDays(i);
                    String iso = DateTimeManager.getIsoDate(d);
                    if (h.getCompletedDates().contains(iso) || getSessionManager().isHabitCompletedOnDate(String.valueOf(h.getId()), d)) {
                        hDone++;
                    }
                }
                int hPct = (hDone * 100) / days;
                int accentColor;
                try { accentColor = Color.parseColor(h.getColor()); }
                catch (Exception e) { accentColor = ContextCompat.getColor(this, R.color.primary_teal); }

                LinearLayout rowBox = new LinearLayout(this);
                rowBox.setOrientation(LinearLayout.VERTICAL);
                rowBox.setPadding(0, (int) (8 * density), 0, (int) (12 * density));

                LinearLayout top = new LinearLayout(this);
                top.setOrientation(LinearLayout.HORIZONTAL);
                top.setGravity(Gravity.CENTER_VERTICAL);

                TextView tvName = new TextView(this);
                tvName.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                tvName.setText(h.getIcon() + "  " + h.getName() + "  (🔥" + h.getCurrentStreak() + ")");
                tvName.setTextSize(14);
                tvName.setTypeface(null, Typeface.BOLD);
                tvName.setTextColor(ContextCompat.getColor(this, R.color.text_primary));

                TextView tvPct = new TextView(this);
                tvPct.setText(hDone + "/" + days + " · " + hPct + "%");
                tvPct.setTextSize(13);
                tvPct.setTypeface(null, Typeface.BOLD);
                tvPct.setTextColor(accentColor);

                top.addView(tvName);
                top.addView(tvPct);
                rowBox.addView(top);

                // Track + Fill bar
                LinearLayout track = new LinearLayout(this);
                LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, (int) (7 * density));
                tLp.topMargin = (int) (6 * density);
                track.setLayoutParams(tLp);
                track.setOrientation(LinearLayout.HORIZONTAL);
                GradientDrawable trackBg = new GradientDrawable();
                trackBg.setCornerRadius(4 * density);
                trackBg.setColor(ContextCompat.getColor(this, R.color.surface_variant));
                track.setBackground(trackBg);

                if (hPct > 0) {
                    View fill = new View(this);
                    fill.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, Math.max(5, hPct)));
                    GradientDrawable fillBg = new GradientDrawable();
                    fillBg.setCornerRadius(4 * density);
                    fillBg.setColor(accentColor);
                    fill.setBackground(fillBg);
                    track.addView(fill);

                    if (hPct < 100) {
                        View rem = new View(this);
                        rem.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 100 - hPct));
                        track.addView(rem);
                    }
                }

                rowBox.addView(track);
                containerHabitPerformance.addView(rowBox);
            }
        }
    }
}

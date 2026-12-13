package com.example.habitlock.ui.main;

import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import com.example.habitlock.R;
import com.example.habitlock.data.model.Habit;
import com.example.habitlock.ui.base.BaseActivity;
import java.util.ArrayList;
import java.util.List;

public class AchievementsActivity extends BaseActivity {

    private static class Badge {
        final String category, title, icon;
        final boolean unlocked;
        Badge(String category, String title, String icon, boolean unlocked) {
            this.category = category;
            this.title = title;
            this.icon = icon;
            this.unlocked = unlocked;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_achievements);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        TextView tvUnlockedCount = findViewById(R.id.tvUnlockedCount);
        LinearLayout container = findViewById(R.id.containerAchievements);

        List<Habit> habits = getHabitLocalStore().getCachedHabits();
        int maxStreak = 0, totalDone = 0;
        boolean hasGood = false, hasBad = false, hasHealth = false, hasTodo = false, hasBp = false;
        for (Habit h : habits) {
            if (h.getBestStreak() > maxStreak) maxStreak = h.getBestStreak();
            totalDone += h.getTotalCompletions();
            if ("good".equals(h.getHabitType())) hasGood = true;
            if ("bad".equals(h.getHabitType())) hasBad = true;
            if ("health".equals(h.getHabitType())) hasHealth = true;
            if ("todo".equals(h.getHabitType())) hasTodo = true;
            if (!h.getBlueprintId().isEmpty()) hasBp = true;
        }

        List<Badge> badges = new ArrayList<>();
        int[] streakDays = {2, 5, 7, 14, 30, 60, 90, 180, 365};
        for (int d : streakDays) {
            badges.add(new Badge("Chuỗi dài nhất", d + " ngày", "🔥", maxStreak >= d));
        }

        int[] totals = {1, 10, 25, 50, 100, 300};
        for (int t : totals) {
            badges.add(new Badge("Mục tiêu tích lũy", t + " lượt", "🏁", totalDone >= t));
        }

        badges.add(new Badge("Các thói quen", "Thói quen tốt", "👍", hasGood));
        badges.add(new Badge("Các thói quen", "Thói quen xấu", "✋", hasBad));
        badges.add(new Badge("Các thói quen", "Sức khỏe", "❤️", hasHealth));
        badges.add(new Badge("Các thói quen", "Việc cần làm", "📋", hasTodo));
        badges.add(new Badge("Các thói quen", "Habit Blueprint", "🗺️", hasBp));

        int unlockedCount = 0;
        for (Badge b : badges) if (b.unlocked) unlockedCount++;
        tvUnlockedCount.setText(unlockedCount + "/" + badges.size());

        renderCategory(container, "Chuỗi dài nhất", badges);
        renderCategory(container, "Mục tiêu tích lũy", badges);
        renderCategory(container, "Các thói quen", badges);
    }

    private void renderCategory(LinearLayout container, String category, List<Badge> all) {
        float d = getResources().getDisplayMetrics().density;
        TextView header = new TextView(this);
        header.setText(category);
        header.setTextSize(16);
        header.setTypeface(null, Typeface.BOLD);
        header.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
        header.setPadding(0, (int) (12 * d), 0, (int) (10 * d));
        container.addView(header);

        List<Badge> items = new ArrayList<>();
        for (Badge b : all) if (b.category.equals(category)) items.add(b);

        LinearLayout row = null;
        for (int i = 0; i < items.size(); i++) {
            if (i % 3 == 0) {
                row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setWeightSum(3);
                LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                rLp.bottomMargin = (int) (12 * d);
                row.setLayoutParams(rLp);
                container.addView(row);
            }
            Badge b = items.get(i);
            LinearLayout cell = new LinearLayout(this);
            cell.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER);
            cell.setPadding((int) (4 * d), (int) (6 * d), (int) (4 * d), (int) (6 * d));

            TextView tvCircle = new TextView(this);
            int sz = (int) (62 * d);
            tvCircle.setLayoutParams(new LinearLayout.LayoutParams(sz, sz));
            tvCircle.setText(b.icon);
            tvCircle.setTextSize(26);
            tvCircle.setGravity(Gravity.CENTER);
            GradientDrawable gd = new GradientDrawable();
            gd.setShape(GradientDrawable.OVAL);
            if (b.unlocked) {
                gd.setColor(ContextCompat.getColor(this, R.color.success_green));
                tvCircle.setAlpha(1.0f);
            } else {
                gd.setColor(ContextCompat.getColor(this, R.color.surface_variant));
                tvCircle.setAlpha(0.45f);
            }
            tvCircle.setBackground(gd);

            TextView tvTitle = new TextView(this);
            tvTitle.setText(b.title);
            tvTitle.setTextSize(12);
            tvTitle.setGravity(Gravity.CENTER);
            tvTitle.setTextColor(b.unlocked
                    ? ContextCompat.getColor(this, R.color.text_primary)
                    : ContextCompat.getColor(this, R.color.text_secondary));
            if (b.unlocked) tvTitle.setTypeface(null, Typeface.BOLD);
            tvTitle.setPadding(0, (int) (6 * d), 0, 0);

            cell.addView(tvCircle);
            cell.addView(tvTitle);
            row.addView(cell);
        }
    }
}

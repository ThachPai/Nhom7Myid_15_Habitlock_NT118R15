package com.example.habitlock.ui.recovery;

import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import com.example.habitlock.R;
import com.example.habitlock.data.api.RetrofitClient;
import com.example.habitlock.data.model.Habit;
import com.example.habitlock.data.model.HabitActionResponse;
import com.example.habitlock.data.model.RecoveryResponse;
import com.example.habitlock.ui.base.BaseActivity;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class HabitRecoveryActivity extends BaseActivity {

    private LinearLayout containerRecoveryItems;
    private CardView cardAllHealthy;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_habit_recovery);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        containerRecoveryItems = findViewById(R.id.containerRecoveryItems);
        cardAllHealthy = findViewById(R.id.cardAllHealthy);
        Button btnDemoRecovery = findViewById(R.id.btnDemoRecovery);

        btnDemoRecovery.setOnClickListener(v -> {
            List<Habit> cached = getHabitLocalStore().getCachedHabits();
            if (!cached.isEmpty()) {
                Habit first = cached.get(0);
                getSessionManager().setSimulatedRecoveryHabitId(String.valueOf(first.getId()));
                first.setNeedsRecovery(true);
                first.setMissedDaysCount(3);
                getHabitLocalStore().saveHabitMetadata(first);
                loadRecoveryData();
            } else {
                // Show built-in sample card ("Reading – Đọc sách", 3 ngày, 20 trang -> 5 trang) directly from PDF!
                List<RecoveryResponse.RecoveryItem> sample = new ArrayList<>();
                RecoveryResponse.RecoveryItem item = new RecoveryResponse.RecoveryItem();
                item.habitId = -1;
                item.habitName = "Reading – Đọc sách (Mẫu minh họa)";
                item.icon = "📖";
                item.missedDays = 3;
                item.oldTarget = 20;
                item.suggestedTarget = 5;
                item.unit = "trang";
                item.totalCompletions = 14;
                item.suggestionMessage = "Có vẻ bạn đang gặp khó khăn trong việc duy trì thói quen đọc sách. Hôm nay, hãy thử đọc chỉ 5 trang thay vì 20 trang nhé.";
                sample.add(item);
                renderRecoveryItems(sample);
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadRecoveryData();
    }

    private void loadRecoveryData() {
        RetrofitClient.getApiService().getRecoveryItems().enqueue(new Callback<RecoveryResponse>() {
            @Override
            public void onResponse(Call<RecoveryResponse> call, Response<RecoveryResponse> response) {
                List<RecoveryResponse.RecoveryItem> items = new ArrayList<>();
                if (response.isSuccessful() && response.body() != null) {
                    items.addAll(response.body().getRecoveryItems());
                }
                appendLocalRecoveryItems(items);
                renderRecoveryItems(items);
            }

            @Override
            public void onFailure(Call<RecoveryResponse> call, Throwable t) {
                List<RecoveryResponse.RecoveryItem> items = new ArrayList<>();
                appendLocalRecoveryItems(items);
                renderRecoveryItems(items);
            }
        });
    }

    private void appendLocalRecoveryItems(List<RecoveryResponse.RecoveryItem> items) {
        String simId = getSessionManager().getSimulatedRecoveryHabitId();
        List<Habit> cached = getHabitLocalStore().getCachedHabits();
        for (Habit h : cached) {
            boolean already = false;
            for (RecoveryResponse.RecoveryItem it : items) {
                if (it.habitId == h.getId()) { already = true; break; }
            }
            if (already) continue;
            if (h.isNeedsRecovery() || String.valueOf(h.getId()).equals(simId)) {
                RecoveryResponse.RecoveryItem item = new RecoveryResponse.RecoveryItem();
                item.habitId = h.getId();
                item.habitName = h.getName();
                item.icon = h.getIcon();
                item.missedDays = Math.max(3, h.getMissedDaysCount());
                item.oldTarget = Math.max(1, h.getTargetValue());
                item.suggestedTarget = h.getTargetValue() > 1 ? Math.max(1, Math.round(h.getTargetValue() * 0.25)) : 1;
                item.unit = h.getUnit();
                item.totalCompletions = h.getTotalCompletions();
                item.recoveryActive = h.isRecoveryActive();
                item.suggestionMessage = "Có vẻ bạn đang gặp khó khăn trong việc duy trì \"" + h.getName()
                        + "\". Hôm nay, hãy thử thực hiện " + Habit.formatNumber(item.suggestedTarget) + " " + item.unit
                        + " thay vì " + Habit.formatNumber(item.oldTarget) + " " + item.unit + " nhé!";
                items.add(item);
            }
        }
    }

    private void renderRecoveryItems(List<RecoveryResponse.RecoveryItem> items) {
        containerRecoveryItems.removeAllViews();
        if (items.isEmpty()) {
            cardAllHealthy.setVisibility(View.VISIBLE);
            return;
        }
        cardAllHealthy.setVisibility(View.GONE);
        float d = getResources().getDisplayMetrics().density;

        for (RecoveryResponse.RecoveryItem item : items) {
            CardView card = new CardView(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = (int) (14 * d);
            card.setLayoutParams(lp);
            card.setRadius(16 * d);
            card.setCardElevation(2 * d);
            card.setCardBackgroundColor(ContextCompat.getColor(this, R.color.card_background));

            LinearLayout box = new LinearLayout(this);
            box.setOrientation(LinearLayout.VERTICAL);
            int pad = (int) (16 * d);
            box.setPadding(pad, pad, pad, pad);

            // Header row: Habit name + "Cần phục hồi" badge
            LinearLayout topRow = new LinearLayout(this);
            topRow.setOrientation(LinearLayout.HORIZONTAL);
            topRow.setGravity(Gravity.CENTER_VERTICAL);

            TextView tvName = new TextView(this);
            tvName.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            tvName.setText((item.icon != null ? item.icon : "🌱") + "  " + item.habitName);
            tvName.setTextSize(16);
            tvName.setTypeface(null, Typeface.BOLD);
            tvName.setTextColor(ContextCompat.getColor(this, R.color.text_primary));

            TextView tvBadge = new TextView(this);
            tvBadge.setText("Cần phục hồi");
            tvBadge.setTextSize(11);
            tvBadge.setTypeface(null, Typeface.BOLD);
            tvBadge.setTextColor(ContextCompat.getColor(this, R.color.danger_red));
            tvBadge.setBackgroundColor(ContextCompat.getColor(this, R.color.danger_bg));
            tvBadge.setPadding((int) (10 * d), (int) (4 * d), (int) (10 * d), (int) (4 * d));

            topRow.addView(tvName);
            topRow.addView(tvBadge);
            box.addView(topRow);

            // Missed days highlight (like PDF page 2: "3 ngày / Số ngày liên tiếp đã bỏ lỡ")
            TextView tvDays = new TextView(this);
            tvDays.setText(item.missedDays + " ngày");
            tvDays.setTextSize(26);
            tvDays.setTypeface(null, Typeface.BOLD);
            tvDays.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
            tvDays.setPadding(0, (int) (10 * d), 0, 0);
            box.addView(tvDays);

            TextView tvSub = new TextView(this);
            tvSub.setText("Số ngày liên tiếp đã bỏ lỡ · Tổng lượt đã hoàn thành trước đây: " + item.totalCompletions);
            tvSub.setTextSize(12);
            tvSub.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
            box.addView(tvSub);

            // Suggestion quote
            TextView tvSugTitle = new TextView(this);
            tvSugTitle.setText("Ứng dụng gợi ý:");
            tvSugTitle.setTextSize(13);
            tvSugTitle.setTypeface(null, Typeface.BOLD);
            tvSugTitle.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
            tvSugTitle.setPadding(0, (int) (14 * d), 0, (int) (4 * d));
            box.addView(tvSugTitle);

            TextView tvSug = new TextView(this);
            tvSug.setText("“" + item.suggestionMessage + "”");
            tvSug.setTextSize(13);
            tvSug.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
            box.addView(tvSug);

            // Old vs New Target comparison row (exact match to PDF page 2!)
            LinearLayout compareRow = new LinearLayout(this);
            compareRow.setOrientation(LinearLayout.HORIZONTAL);
            compareRow.setWeightSum(2);
            LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            cLp.topMargin = (int) (12 * d);
            compareRow.setLayoutParams(cLp);

            LinearLayout oldBox = buildTargetBox("Mục tiêu cũ",
                    Habit.formatNumber(item.oldTarget) + " " + item.unit, false);
            LinearLayout.LayoutParams oLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            oLp.rightMargin = (int) (6 * d);
            oldBox.setLayoutParams(oLp);

            LinearLayout newBox = buildTargetBox("Mục tiêu mới (Đề xuất)",
                    Habit.formatNumber(item.suggestedTarget) + " " + item.unit, true);
            LinearLayout.LayoutParams nLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            nLp.leftMargin = (int) (6 * d);
            newBox.setLayoutParams(nLp);

            compareRow.addView(oldBox);
            compareRow.addView(newBox);
            box.addView(compareRow);

            // Action Buttons
            LinearLayout btnRow = new LinearLayout(this);
            btnRow.setOrientation(LinearLayout.HORIZONTAL);
            btnRow.setWeightSum(2);
            LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            bLp.topMargin = (int) (14 * d);
            btnRow.setLayoutParams(bLp);

            Button btnAccept = new Button(this);
            LinearLayout.LayoutParams aLp = new LinearLayout.LayoutParams(0, (int) (44 * d), 1.3f);
            aLp.rightMargin = (int) (6 * d);
            btnAccept.setLayoutParams(aLp);
            btnAccept.setText("✓ Áp dụng mục tiêu mới");
            btnAccept.setTextSize(12);
            btnAccept.setTextColor(ContextCompat.getColor(this, R.color.white));
            btnAccept.setBackgroundResource(R.drawable.bg_gradient_button);
            btnAccept.setOnClickListener(v -> acceptRecovery(item));

            Button btnKeep = new Button(this);
            LinearLayout.LayoutParams kLp = new LinearLayout.LayoutParams(0, (int) (44 * d), 0.7f);
            btnKeep.setLayoutParams(kLp);
            btnKeep.setText("Giữ cũ");
            btnKeep.setTextSize(12);
            btnKeep.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
            btnKeep.setBackgroundResource(R.drawable.bg_pill_outline);
            btnKeep.setOnClickListener(v -> dismissRecovery(item));

            btnRow.addView(btnAccept);
            btnRow.addView(btnKeep);
            box.addView(btnRow);

            card.addView(box);
            containerRecoveryItems.addView(card);
        }
    }

    private LinearLayout buildTargetBox(String label, String value, boolean highlight) {
        float d = getResources().getDisplayMetrics().density;
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (12 * d);
        box.setPadding(pad, pad, pad, pad);
        box.setBackgroundResource(highlight ? R.drawable.bg_pill : R.drawable.bg_pill_outline);

        TextView tvL = new TextView(this);
        tvL.setText(label);
        tvL.setTextSize(11);
        tvL.setTextColor(ContextCompat.getColor(this, highlight ? R.color.primary_teal : R.color.text_secondary));

        TextView tvV = new TextView(this);
        tvV.setText(value);
        tvV.setTextSize(16);
        tvV.setTypeface(null, Typeface.BOLD);
        tvV.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
        tvV.setPadding(0, (int) (4 * d), 0, 0);

        box.addView(tvL);
        box.addView(tvV);
        return box;
    }

    private void acceptRecovery(RecoveryResponse.RecoveryItem item) {
        if (item.habitId <= 0) {
            showToast("🎉 Đã áp dụng mục tiêu phục hồi mẫu (5 trang)!");
            finish();
            return;
        }
        String idStr = String.valueOf(item.habitId);
        Habit local = getHabitLocalStore().loadHabitMetadata(idStr);
        if (local != null) {
            local.setRecoveryActive(true);
            local.setRecoveryTarget(item.suggestedTarget);
            local.setEffectiveTarget(item.suggestedTarget);
            local.setNeedsRecovery(false);
            getHabitLocalStore().saveHabitMetadata(local);
        }
        getSessionManager().setSimulatedRecoveryHabitId("");

        Map<String, Object> body = new HashMap<>();
        body.put("newTarget", item.suggestedTarget);
        RetrofitClient.getApiService().acceptRecovery(idStr, body).enqueue(new Callback<HabitActionResponse>() {
            @Override public void onResponse(Call<HabitActionResponse> call, Response<HabitActionResponse> response) {}
            @Override public void onFailure(Call<HabitActionResponse> call, Throwable t) {}
        });

        showLongToast("💚 Đã giảm mục tiêu \"" + item.habitName + "\" xuống " + Habit.formatNumber(item.suggestedTarget) + " " + item.unit + " hôm nay. Cố lên nhé!");
        finish();
    }

    private void dismissRecovery(RecoveryResponse.RecoveryItem item) {
        if (item.habitId > 0) {
            String idStr = String.valueOf(item.habitId);
            getSessionManager().setSimulatedRecoveryHabitId("");
            Habit local = getHabitLocalStore().loadHabitMetadata(idStr);
            if (local != null) {
                local.setRecoveryActive(false);
                local.setNeedsRecovery(false);
                getHabitLocalStore().saveHabitMetadata(local);
            }
            RetrofitClient.getApiService().dismissRecovery(idStr).enqueue(new Callback<HabitActionResponse>() {
                @Override public void onResponse(Call<HabitActionResponse> call, Response<HabitActionResponse> response) {}
                @Override public void onFailure(Call<HabitActionResponse> call, Throwable t) {}
            });
        }
        showToast("Đã giữ nguyên mục tiêu ban đầu");
        finish();
    }
}

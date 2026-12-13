package com.example.habitlock.ui.blueprint;

import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import com.example.habitlock.R;
import com.example.habitlock.data.api.RetrofitClient;
import com.example.habitlock.data.model.BlueprintResponse;
import com.example.habitlock.data.model.Habit;
import com.example.habitlock.data.model.HabitActionResponse;
import com.example.habitlock.data.model.HabitTemplateRepository;
import com.example.habitlock.ui.base.BaseActivity;
import com.example.habitlock.utils.DateTimeManager;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class HabitBlueprintActivity extends BaseActivity {

    private LinearLayout containerBlueprints;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_habit_blueprint);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        containerBlueprints = findViewById(R.id.containerBlueprints);

        // Render immediately with curated blueprints, then refresh from backend if available
        renderBlueprints(HabitTemplateRepository.getOfflineBlueprints());
        fetchServerBlueprints();
    }

    private void fetchServerBlueprints() {
        RetrofitClient.getApiService().getBlueprints().enqueue(new Callback<BlueprintResponse>() {
            @Override
            public void onResponse(Call<BlueprintResponse> call, Response<BlueprintResponse> response) {
                if (response.isSuccessful() && response.body() != null && !response.body().getBlueprints().isEmpty()) {
                    renderBlueprints(response.body().getBlueprints());
                }
            }
            @Override public void onFailure(Call<BlueprintResponse> call, Throwable t) {}
        });
    }

    private void renderBlueprints(List<BlueprintResponse.HabitBlueprint> blueprints) {
        containerBlueprints.removeAllViews();
        float d = getResources().getDisplayMetrics().density;

        for (BlueprintResponse.HabitBlueprint bp : blueprints) {
            int accent;
            try { accent = Color.parseColor(bp.color); }
            catch (Exception e) { accent = ContextCompat.getColor(this, R.color.primary_teal); }

            CardView card = new CardView(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = (int) (16 * d);
            card.setLayoutParams(lp);
            card.setRadius(18 * d);
            card.setCardElevation(2 * d);
            card.setCardBackgroundColor(ContextCompat.getColor(this, R.color.card_background));

            LinearLayout box = new LinearLayout(this);
            box.setOrientation(LinearLayout.VERTICAL);
            int pad = (int) (16 * d);
            box.setPadding(pad, pad, pad, pad);

            // Title Row
            LinearLayout header = new LinearLayout(this);
            header.setOrientation(LinearLayout.HORIZONTAL);
            header.setGravity(Gravity.CENTER_VERTICAL);

            TextView tvIcon = new TextView(this);
            int iSz = (int) (44 * d);
            tvIcon.setLayoutParams(new LinearLayout.LayoutParams(iSz, iSz));
            tvIcon.setText(bp.icon != null ? bp.icon : "🎯");
            tvIcon.setTextSize(22);
            tvIcon.setGravity(Gravity.CENTER);
            GradientDrawable iBg = new GradientDrawable();
            iBg.setShape(GradientDrawable.OVAL);
            iBg.setColor(Color.argb(38, Color.red(accent), Color.green(accent), Color.blue(accent)));
            tvIcon.setBackground(iBg);

            LinearLayout hText = new LinearLayout(this);
            LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            hLp.leftMargin = (int) (12 * d);
            hText.setLayoutParams(hLp);
            hText.setOrientation(LinearLayout.VERTICAL);

            TextView tvTitle = new TextView(this);
            tvTitle.setText("Habit Blueprint: " + bp.title);
            tvTitle.setTextSize(15);
            tvTitle.setTypeface(null, Typeface.BOLD);
            tvTitle.setTextColor(ContextCompat.getColor(this, R.color.text_primary));

            TextView tvSub = new TextView(this);
            tvSub.setText(bp.subtitle);
            tvSub.setTextSize(12);
            tvSub.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));

            hText.addView(tvTitle);
            hText.addView(tvSub);
            header.addView(tvIcon);
            header.addView(hText);
            box.addView(header);

            // 4 Numbered Stages (matching PDF Page 3!)
            LinearLayout stagesCol = new LinearLayout(this);
            stagesCol.setOrientation(LinearLayout.VERTICAL);
            stagesCol.setPadding(0, (int) (12 * d), 0, (int) (10 * d));

            for (BlueprintResponse.BlueprintStage st : bp.getStages()) {
                LinearLayout stRow = new LinearLayout(this);
                stRow.setOrientation(LinearLayout.HORIZONTAL);
                stRow.setPadding(0, (int) (5 * d), 0, (int) (5 * d));

                TextView tvNum = new TextView(this);
                int nSz = (int) (24 * d);
                tvNum.setLayoutParams(new LinearLayout.LayoutParams(nSz, nSz));
                tvNum.setText(String.valueOf(st.stage));
                tvNum.setTextSize(12);
                tvNum.setTypeface(null, Typeface.BOLD);
                tvNum.setGravity(Gravity.CENTER);
                tvNum.setTextColor(Color.WHITE);
                GradientDrawable nBg = new GradientDrawable();
                nBg.setShape(GradientDrawable.OVAL);
                nBg.setColor(accent);
                tvNum.setBackground(nBg);

                LinearLayout stInfo = new LinearLayout(this);
                LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                sLp.leftMargin = (int) (10 * d);
                stInfo.setLayoutParams(sLp);
                stInfo.setOrientation(LinearLayout.VERTICAL);

                TextView tvStTitle = new TextView(this);
                tvStTitle.setText(st.title + " (" + st.duration + ")");
                tvStTitle.setTextSize(13);
                tvStTitle.setTypeface(null, Typeface.BOLD);
                tvStTitle.setTextColor(ContextCompat.getColor(this, R.color.text_primary));

                TextView tvStDesc = new TextView(this);
                tvStDesc.setText(st.description);
                tvStDesc.setTextSize(12);
                tvStDesc.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));

                stInfo.addView(tvStTitle);
                stInfo.addView(tvStDesc);
                stRow.addView(tvNum);
                stRow.addView(stInfo);
                stagesCol.addView(stRow);
            }
            box.addView(stagesCol);

            // Apply Blueprint Button
            Button btnApply = new Button(this);
            LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, (int) (46 * d));
            btnLp.topMargin = (int) (4 * d);
            btnApply.setLayoutParams(btnLp);
            btnApply.setText("🚀 Bắt đầu lộ trình từ Giai đoạn 1 (" + Habit.formatNumber(bp.initialTarget) + " " + bp.unit + ")");
            btnApply.setTextSize(13);
            btnApply.setTypeface(null, Typeface.BOLD);
            btnApply.setTextColor(Color.WHITE);
            btnApply.setBackgroundResource(R.drawable.bg_gradient_button);
            btnApply.setOnClickListener(v -> applyBlueprint(bp, btnApply));

            box.addView(btnApply);
            card.addView(box);
            containerBlueprints.addView(card);
        }
    }

    private void applyBlueprint(BlueprintResponse.HabitBlueprint bp, Button btn) {
        btn.setEnabled(false);
        btn.setText("Đang tạo lộ trình...");

        Map<String, Object> body = new HashMap<>();
        body.put("name", bp.defaultHabitName);

        RetrofitClient.getApiService().applyBlueprint(bp.id, body).enqueue(new Callback<HabitActionResponse>() {
            @Override
            public void onResponse(Call<HabitActionResponse> call, Response<HabitActionResponse> response) {
                if (response.isSuccessful()) {
                    if (response.body() != null && response.body().getHabit() != null) {
                        getHabitLocalStore().saveHabitMetadata(response.body().getHabit());
                    }
                    showLongToast("🎉 Đã khởi động lộ trình \"" + bp.title + "\" ở Giai đoạn 1!");
                    finish();
                } else {
                    // Fallback to standard POST /api/habits when VPS is still running v1
                    fallbackCreateHabit(bp, btn);
                }
            }

            @Override
            public void onFailure(Call<HabitActionResponse> call, Throwable t) {
                fallbackCreateHabit(bp, btn);
            }
        });
    }

    private void fallbackCreateHabit(BlueprintResponse.HabitBlueprint bp, Button btn) {
        String stageDesc = !bp.getStages().isEmpty()
                ? bp.getStages().get(0).title + ": " + bp.getStages().get(0).description
                : bp.subtitle;

        Map<String, Object> payload = new HashMap<>();
        payload.put("name", bp.defaultHabitName);
        payload.put("description", stageDesc);
        payload.put("frequency", "daily");
        payload.put("icon", bp.icon);
        payload.put("color", bp.color);
        payload.put("habitType", bp.habitType);
        payload.put("targetValue", bp.initialTarget);
        payload.put("unit", bp.unit);
        payload.put("proofType", bp.proofType);
        payload.put("blueprintId", bp.id);
        payload.put("blueprintStage", 1);

        RetrofitClient.getApiService().createHabit(payload).enqueue(new Callback<HabitActionResponse>() {
            @Override
            public void onResponse(Call<HabitActionResponse> call, Response<HabitActionResponse> response) {
                if (response.isSuccessful()) {
                    int newId = response.body() != null ? response.body().getId() : 0;
                    if (newId > 0) {
                        Habit meta = new Habit();
                        meta.setId(newId);
                        meta.setName(bp.defaultHabitName);
                        meta.setDescription(stageDesc);
                        meta.setFrequency("daily");
                        meta.setIcon(bp.icon);
                        meta.setColor(bp.color);
                        meta.setHabitType(bp.habitType);
                        meta.setTargetValue(bp.initialTarget);
                        meta.setEffectiveTarget(bp.initialTarget);
                        meta.setUnit(bp.unit);
                        meta.setProofType(bp.proofType);
                        meta.setBlueprintId(bp.id);
                        meta.setBlueprintStage(1);
                        meta.setStartDate(DateTimeManager.getIsoDate(DateTimeManager.getCurrentVietnamDate()));
                        getHabitLocalStore().saveHabitMetadata(meta);
                    }
                    showLongToast("🎉 Đã khởi động lộ trình \"" + bp.title + "\"!");
                    finish();
                } else {
                    btn.setEnabled(true);
                    btn.setText("🚀 Bắt đầu lộ trình từ Giai đoạn 1");
                    showToast("Không thể tạo lộ trình (" + response.code() + ")");
                }
            }
            @Override
            public void onFailure(Call<HabitActionResponse> call, Throwable t) {
                btn.setEnabled(true);
                btn.setText("🚀 Bắt đầu lộ trình từ Giai đoạn 1");
                showToast("Lỗi mạng: " + t.getMessage());
            }
        });
    }
}

package com.example.habitlock.ui.habit;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import androidx.appcompat.app.AlertDialog;
import androidx.cardview.widget.CardView;
import com.example.habitlock.R;
import com.example.habitlock.data.api.RetrofitClient;
import com.example.habitlock.data.model.Habit;
import com.example.habitlock.data.model.HabitActionResponse;
import com.example.habitlock.ui.base.BaseActivity;
import com.example.habitlock.ui.proof.ProofVerificationActivity;
import com.example.habitlock.ui.recovery.HabitRecoveryActivity;
import com.example.habitlock.utils.DateTimeManager;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class HabitDetailActivity extends BaseActivity {

    private String habitId;
    private Habit habit;

    private CardView cardHero;
    private Button btnMarkComplete, btnEditHabit, btnDeleteHabit, btnRestDay, btnSimulateRecovery;
    private TextView tvHabitName, tvHabitSubtitle, tvHabitIcon, tvHabitDescription, tvDisciplineMeta;
    private TextView tvProgressStatusLabel, tvProgressMessage, tvProgressPercentage;
    private TextView tvDetailCurrentStreak, tvDetailBestStreak, tvDetailTotalDone;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_habit_detail);

        habit = (Habit) getIntent().getSerializableExtra("habit_obj");
        habitId = getIntent().getStringExtra("habit_id");
        if (habit == null && habitId != null) {
            habit = getHabitLocalStore().loadHabitMetadata(habitId);
        }
        if (habit == null) {
            habit = new Habit();
            try { habit.setId(Integer.parseInt(habitId)); } catch (Exception ignored) {}
            habit.setName(getIntent().getStringExtra("habit_name"));
        }
        habitId = String.valueOf(habit.getId());

        cardHero = findViewById(R.id.cardHero);
        TextView btnBack = findViewById(R.id.btnBack);
        btnMarkComplete = findViewById(R.id.btnMarkComplete);
        btnEditHabit = findViewById(R.id.btnEditHabit);
        btnDeleteHabit = findViewById(R.id.btnDeleteHabit);
        btnRestDay = findViewById(R.id.btnRestDay);
        btnSimulateRecovery = findViewById(R.id.btnSimulateRecovery);
        tvHabitName = findViewById(R.id.tvHabitName);
        tvHabitSubtitle = findViewById(R.id.tvHabitSubtitle);
        tvHabitIcon = findViewById(R.id.tvHabitIcon);
        tvHabitDescription = findViewById(R.id.tvHabitDescription);
        tvDisciplineMeta = findViewById(R.id.tvDisciplineMeta);
        tvProgressStatusLabel = findViewById(R.id.tvProgressStatusLabel);
        tvProgressMessage = findViewById(R.id.tvProgressMessage);
        tvProgressPercentage = findViewById(R.id.tvProgressPercentage);
        tvDetailCurrentStreak = findViewById(R.id.tvDetailCurrentStreak);
        tvDetailBestStreak = findViewById(R.id.tvDetailBestStreak);
        tvDetailTotalDone = findViewById(R.id.tvDetailTotalDone);

        btnBack.setOnClickListener(v -> finish());

        btnEditHabit.setOnClickListener(v -> {
            Intent intent = new Intent(this, CreateHabitActivity.class);
            intent.putExtra("is_edit_mode", true);
            intent.putExtra("habit_id", habitId);
            intent.putExtra("habit_obj", habit);
            startActivity(intent);
        });

        btnMarkComplete.setOnClickListener(v -> {
            if (habit.requiresProof() && !getSessionManager().isHabitCompletedToday(habitId)) {
                Intent intent = new Intent(this, ProofVerificationActivity.class);
                intent.putExtra("habit_obj", habit);
                startActivity(intent);
                return;
            }
            markCompleteToday();
        });

        btnRestDay.setOnClickListener(v -> markIntentionalRestDay());

        btnSimulateRecovery.setOnClickListener(v -> {
            getSessionManager().setSimulatedRecoveryHabitId(habitId);
            showToast("Đã kích hoạt trạng thái Cần phục hồi (3 ngày bỏ lỡ) cho \"" + habit.getName() + "\"");
            startActivity(new Intent(this, HabitRecoveryActivity.class));
        });

        btnDeleteHabit.setOnClickListener(v -> confirmDelete());

        bindHabitUI();
    }

    @Override
    protected void onResume() {
        super.onResume();
        Habit refreshed = getHabitLocalStore().loadHabitMetadata(habitId);
        if (refreshed != null) habit = refreshed;
        bindHabitUI();
    }

    private void bindHabitUI() {
        try {
            cardHero.setCardBackgroundColor(Color.parseColor(habit.getColor()));
        } catch (Exception ignored) {}

        tvHabitName.setText(habit.getName());
        String freqVi = "weekly".equals(habit.getFrequency()) ? "Hàng tuần" : "Mỗi ngày";
        tvHabitSubtitle.setText(freqVi + " · Mục tiêu " + Habit.formatNumber(habit.getEffectiveTarget()) + " " + habit.getUnit());
        tvHabitIcon.setText(habit.getIcon());

        if (!habit.getDescription().isEmpty()) {
            tvHabitDescription.setVisibility(View.VISIBLE);
            tvHabitDescription.setText(habit.getDescription());
        } else {
            tvHabitDescription.setVisibility(View.GONE);
        }

        StringBuilder meta = new StringBuilder();
        if (!habit.getReminderTime().isEmpty()) meta.append("🔔 Nhắc: ").append(habit.getReminderTime());
        if (!habit.getDeadlineTime().isEmpty()) {
            if (meta.length() > 0) meta.append("  ·  ");
            meta.append("⏳ Hạn: ").append(habit.getDeadlineTime());
        }
        if (habit.isBlockApps()) {
            if (meta.length() > 0) meta.append("  ·  ");
            meta.append("🔒 Khóa app");
        }
        if (habit.requiresProof()) {
            if (meta.length() > 0) meta.append("  ·  ");
            meta.append("qr".equals(habit.getProofType()) ? "📱 Bằng chứng: Quét mã QR" : "🖼️ Bằng chứng: Upload ảnh");
        }
        tvDisciplineMeta.setText(meta.length() > 0 ? meta.toString() : "Chưa đặt hạn chót phạt");

        tvDetailCurrentStreak.setText("🔥 " + habit.getCurrentStreak());
        tvDetailBestStreak.setText("🏆 " + habit.getBestStreak());
        tvDetailTotalDone.setText("✓ " + habit.getTotalCompletions());

        boolean doneToday = getSessionManager().isHabitCompletedToday(habitId) || habit.isCompleted();
        boolean restToday = getSessionManager().isHabitRestDay(habitId, DateTimeManager.getCurrentVietnamDate());
        double target = habit.getEffectiveTarget();

        if (doneToday) {
            tvProgressStatusLabel.setText("HÔM NAY · ĐÃ HOÀN THÀNH");
            tvProgressMessage.setText(Habit.formatNumber(target) + " / " + Habit.formatNumber(target) + " " + habit.getUnit());
            tvProgressPercentage.setText("100%");
            btnMarkComplete.setText("✓ Đã hoàn thành hôm nay");
            btnMarkComplete.setEnabled(false);
        } else if (restToday) {
            tvProgressStatusLabel.setText("HÔM NAY · NGÀY NGHỈ CÓ CHỦ ĐÍCH");
            tvProgressMessage.setText("Chuỗi streak vẫn được bảo toàn");
            tvProgressPercentage.setText("🏖️");
            btnMarkComplete.setText("✓ Vẫn đánh dấu hoàn thành");
            btnMarkComplete.setEnabled(true);
        } else {
            tvProgressStatusLabel.setText(habit.isRecoveryActive() ? "CHẾ ĐỘ PHỤC HỒI · ĐANG CHỜ" : "HÔM NAY · CHƯA HOÀN THÀNH");
            tvProgressMessage.setText(Habit.formatNumber(habit.getTodayProgress()) + " / " + Habit.formatNumber(target) + " " + habit.getUnit());
            int pct = (int) Math.min(100, Math.round((habit.getTodayProgress() * 100.0) / Math.max(1.0, target)));
            tvProgressPercentage.setText(pct + "%");
            if ("qr".equals(habit.getProofType())) {
                btnMarkComplete.setText("📱 Quét mã QR để hoàn thành");
            } else if ("photo".equals(habit.getProofType())) {
                btnMarkComplete.setText("🖼️ Upload ảnh bằng chứng để hoàn thành");
            } else {
                btnMarkComplete.setText("✓ Đánh dấu hoàn thành hôm nay");
            }
            btnMarkComplete.setEnabled(true);
        }
    }

    private void markCompleteToday() {
        btnMarkComplete.setEnabled(false);
        btnMarkComplete.setText("Đang lưu...");

        LocalDate today = DateTimeManager.getCurrentVietnamDate();
        Map<String, Object> body = new HashMap<>();
        body.put("date", DateTimeManager.getIsoDate(today));
        body.put("progressValue", habit.getEffectiveTarget());
        body.put("status", "completed");
        body.put("proofMethod", "manual");

        RetrofitClient.getApiService().completeHabit(habitId, body).enqueue(new Callback<HabitActionResponse>() {
            @Override
            public void onResponse(Call<HabitActionResponse> call, Response<HabitActionResponse> response) {
                if (response.isSuccessful()) {
                    getSessionManager().setHabitCompletedOnDate(habitId, today, true, habit.getEffectiveTarget());
                    getHabitLocalStore().saveDailyProofRecord(habitId, DateTimeManager.getIsoDate(today),
                            "manual", "Hoàn thành thủ công", "");
                    habit.setCompleted(true);
                    habit.setTodayProgress(habit.getEffectiveTarget());
                    habit.setCurrentStreak(habit.getCurrentStreak() + 1);
                    habit.setTotalCompletions(habit.getTotalCompletions() + 1);
                    getHabitLocalStore().saveHabitMetadata(habit);
                    if (habitId.equals(getSessionManager().getPenaltyHabitId())) {
                        getSessionManager().clearPenaltyLock();
                    }
                    showToast("🎉 Hoàn thành thói quen thành công!");
                    bindHabitUI();
                    setResult(RESULT_OK);
                } else {
                    btnMarkComplete.setEnabled(true);
                    btnMarkComplete.setText("✓ Đánh dấu hoàn thành hôm nay");
                    showToast("Lỗi đánh dấu hoàn thành (" + response.code() + ")");
                }
            }
            @Override
            public void onFailure(Call<HabitActionResponse> call, Throwable t) {
                btnMarkComplete.setEnabled(true);
                btnMarkComplete.setText("✓ Đánh dấu hoàn thành hôm nay");
                showToast("Lỗi mạng: " + t.getMessage());
            }
        });
    }

    private void markIntentionalRestDay() {
        LocalDate today = DateTimeManager.getCurrentVietnamDate();
        getSessionManager().setHabitRestDay(habitId, today, true);
        Map<String, Object> body = new HashMap<>();
        body.put("date", DateTimeManager.getIsoDate(today));
        body.put("status", "rest_day");
        body.put("progressValue", 0);

        RetrofitClient.getApiService().completeHabit(habitId, body).enqueue(new Callback<HabitActionResponse>() {
            @Override public void onResponse(Call<HabitActionResponse> call, Response<HabitActionResponse> response) {}
            @Override public void onFailure(Call<HabitActionResponse> call, Throwable t) {}
        });
        showToast("🏖️ Đã đánh dấu Ngày nghỉ có chủ đích — không làm gãy chuỗi!");
        bindHabitUI();
    }

    private void confirmDelete() {
        new AlertDialog.Builder(this)
                .setTitle("Xóa thói quen?")
                .setMessage("Bạn có chắc muốn xóa \"" + habit.getName() + "\" không? Thao tác này không thể hoàn tác.")
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Xóa", (d, w) -> {
                    btnDeleteHabit.setEnabled(false);
                    btnDeleteHabit.setText("Đang xóa...");
                    RetrofitClient.getApiService().deleteHabit(habitId).enqueue(new Callback<Void>() {
                        @Override
                        public void onResponse(Call<Void> call, Response<Void> response) {
                            if (response.isSuccessful()) {
                                getSessionManager().deleteHabitMetadata(habitId);
                                showToast("Đã xóa thói quen");
                                setResult(RESULT_OK);
                                finish();
                            } else {
                                btnDeleteHabit.setEnabled(true);
                                btnDeleteHabit.setText("🗑️ Xóa thói quen");
                                showToast("Không thể xóa (" + response.code() + ")");
                            }
                        }
                        @Override
                        public void onFailure(Call<Void> call, Throwable t) {
                            btnDeleteHabit.setEnabled(true);
                            btnDeleteHabit.setText("🗑️ Xóa thói quen");
                            showToast("Lỗi mạng: " + t.getMessage());
                        }
                    });
                })
                .show();
    }
}

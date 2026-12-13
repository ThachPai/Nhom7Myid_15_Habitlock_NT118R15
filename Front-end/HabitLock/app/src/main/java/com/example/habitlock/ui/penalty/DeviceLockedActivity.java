package com.example.habitlock.ui.penalty;

import android.content.Intent;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.widget.Button;
import android.widget.TextView;
import androidx.activity.OnBackPressedCallback;
import com.example.habitlock.R;
import com.example.habitlock.data.model.Habit;
import com.example.habitlock.ui.base.BaseActivity;
import com.example.habitlock.ui.habit.HabitDetailActivity;
import com.example.habitlock.ui.main.HomeActivity;
import com.example.habitlock.ui.proof.ProofVerificationActivity;
import java.util.List;
import java.util.Locale;

public class DeviceLockedActivity extends BaseActivity {

    private TextView tvPenaltyTimer, tvLockedHabitTitle, tvLockedReason;
    private CountDownTimer timer;
    private String habitId = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_device_locked);

        tvPenaltyTimer = findViewById(R.id.tvPenaltyTimer);
        tvLockedHabitTitle = findViewById(R.id.tvLockedHabitTitle);
        tvLockedReason = findViewById(R.id.tvLockedReason);
        Button btnUnlockWithProof = findViewById(R.id.btnUnlockWithProof);

        habitId = getIntent().getStringExtra("habit_id");
        String habitName = getIntent().getStringExtra("habit_name");
        String blockedApp = getIntent().getStringExtra("blocked_app");

        if (habitName == null || habitName.isEmpty()) {
            habitName = getSessionManager().getPenaltyHabitName();
        }
        if (habitId == null || habitId.isEmpty()) {
            habitId = getSessionManager().getPenaltyHabitId();
        }

        tvLockedHabitTitle.setText("QUÁ HẠN: " + habitName.toUpperCase(Locale.ROOT));
        if (blockedApp != null && !blockedApp.isEmpty()) {
            tvLockedReason.setText("Ứng dụng giải trí (" + blockedApp + ") đã bị chặn vì bạn chưa hoàn thành \""
                    + habitName + "\". Kỷ luật tạo nên tự do — hãy hoàn thành thói quen ngay để mở khóa sớm!");
        } else {
            tvLockedReason.setText("Bạn đã bỏ lỡ hạn chót cho \"" + habitName
                    + "\". Màn hình sẽ tự mở khóa khi hết giờ phạt, hoặc bạn có thể hoàn thành thói quen ngay để mở khóa.");
        }

        btnUnlockWithProof.setOnClickListener(v -> {
            Habit targetHabit = (habitId != null && !habitId.isEmpty())
                    ? getHabitLocalStore().loadHabitMetadata(habitId) : null;
            if (targetHabit == null) {
                List<Habit> cached = getHabitLocalStore().getCachedHabits();
                if (!cached.isEmpty()) targetHabit = cached.get(0);
            }
            if (targetHabit != null) {
                Intent intent = targetHabit.requiresProof()
                        ? new Intent(this, ProofVerificationActivity.class)
                        : new Intent(this, HabitDetailActivity.class);
                intent.putExtra("habit_id", String.valueOf(targetHabit.getId()));
                intent.putExtra("habit_obj", targetHabit);
                startActivity(intent);
                finish();
            } else {
                startActivity(new Intent(this, HomeActivity.class));
                finish();
            }
        });

        // Prevent going back during active penalty lock
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                showToast("Không thể thoát khi đang trong thời gian khóa phạt kỷ luật!");
            }
        });

        long untilMs = getSessionManager().getPenaltyUntilMs();
        long remainingMs = untilMs - System.currentTimeMillis();
        if (remainingMs <= 0) {
            remainingMs = getSessionManager().getDefaultPenaltyMinutes() * 60_000L;
        }
        startCountdown(remainingMs);
    }

    private void startCountdown(long millis) {
        if (timer != null) timer.cancel();
        timer = new CountDownTimer(millis, 1000L) {
            @Override
            public void onTick(long msLeft) {
                long totalSec = msLeft / 1000L;
                long mins = totalSec / 60L;
                long secs = totalSec % 60L;
                tvPenaltyTimer.setText(String.format(Locale.US, "%02d:%02d", mins, secs));
            }

            @Override
            public void onFinish() {
                tvPenaltyTimer.setText("00:00");
                getSessionManager().clearPenaltyLock();
                showToast("🔓 Hết thời gian phạt! Hãy quay lại hoàn thành thói quen nhé.");
                finish();
            }
        }.start();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (timer != null) timer.cancel();
    }
}

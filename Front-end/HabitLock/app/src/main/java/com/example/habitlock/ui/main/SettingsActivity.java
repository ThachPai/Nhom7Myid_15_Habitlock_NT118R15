package com.example.habitlock.ui.main;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.TextView;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.content.ContextCompat;
import com.example.habitlock.R;
import com.example.habitlock.data.api.RetrofitClient;
import com.example.habitlock.data.model.User;
import com.example.habitlock.service.HabitMonitorService;
import com.example.habitlock.ui.auth.SignInActivity;
import com.example.habitlock.ui.base.BaseActivity;
import com.example.habitlock.ui.blueprint.HabitBlueprintActivity;
import com.example.habitlock.ui.habit.HabitTemplatesActivity;
import com.example.habitlock.ui.penalty.AppBlockerSelectionActivity;
import com.example.habitlock.ui.profile.EditProfileActivity;
import com.example.habitlock.ui.recovery.HabitRecoveryActivity;
import com.example.habitlock.utils.BottomNavHelper;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class SettingsActivity extends BaseActivity {

    private TextView tvAvatarInitials, tvProfileName, tvProfileEmail,
            tvAppearanceValue, tvSortModeSetting, tvWarningMinutesValue, tvPenaltyMinutesValue, tvServerUrlShort;
    private SwitchCompat switchMonitorService;

    private final ActivityResultLauncher<String> notifPermLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    ensureMonitorServiceRunning();
                    showToast("🛡️ Đã bật Dịch vụ giám sát & cảnh báo HabitLock!");
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireAuthOrRedirect()) return;

        setContentView(R.layout.activity_settings);
        BottomNavHelper.setupBottomNav(this);

        tvAvatarInitials = findViewById(R.id.tvAvatarInitials);
        tvProfileName = findViewById(R.id.tvProfileName);
        tvProfileEmail = findViewById(R.id.tvProfileEmail);
        tvAppearanceValue = findViewById(R.id.tvAppearanceValue);
        tvSortModeSetting = findViewById(R.id.tvSortModeSetting);
        tvWarningMinutesValue = findViewById(R.id.tvWarningMinutesValue);
        tvPenaltyMinutesValue = findViewById(R.id.tvPenaltyMinutesValue);
        tvServerUrlShort = findViewById(R.id.tvServerUrlShort);
        switchMonitorService = findViewById(R.id.switchMonitorService);

        findViewById(R.id.cardProfile).setOnClickListener(v ->
                startActivity(new Intent(this, EditProfileActivity.class)));

        findViewById(R.id.layoutAppearance).setOnClickListener(v -> showAppearanceDialog());
        findViewById(R.id.layoutSortMode).setOnClickListener(v -> showSortModeDialog());
        findViewById(R.id.layoutWarningMinutes).setOnClickListener(v -> showWarningMinutesDialog());
        findViewById(R.id.layoutPenaltyMinutes).setOnClickListener(v -> showPenaltyMinutesDialog());

        switchMonitorService.setChecked(getSessionManager().isMonitorServiceEnabled());
        switchMonitorService.setOnCheckedChangeListener((btn, checked) -> {
            getSessionManager().setMonitorServiceEnabled(checked);
            if (checked) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                        && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                    notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
                } else {
                    ensureMonitorServiceRunning();
                    showToast("🛡️ Đã bật Dịch vụ giám sát & khóa app nền");
                }
            } else {
                stopService(new Intent(this, HabitMonitorService.class));
                showToast("Đã tắt Dịch vụ giám sát nền");
            }
        });

        findViewById(R.id.layoutBlockedApps).setOnClickListener(v ->
                startActivity(new Intent(this, AppBlockerSelectionActivity.class)));

        findViewById(R.id.layoutOpenTemplates).setOnClickListener(v ->
                startActivity(new Intent(this, HabitTemplatesActivity.class)));
        findViewById(R.id.layoutOpenBlueprint).setOnClickListener(v ->
                startActivity(new Intent(this, HabitBlueprintActivity.class)));
        findViewById(R.id.layoutOpenRecovery).setOnClickListener(v ->
                startActivity(new Intent(this, HabitRecoveryActivity.class)));
        findViewById(R.id.layoutOpenAchievements).setOnClickListener(v ->
                startActivity(new Intent(this, AchievementsActivity.class)));
        findViewById(R.id.layoutServerUrl).setOnClickListener(v -> showServerUrlDialog());

        findViewById(R.id.layoutSignOut).setOnClickListener(v -> {
            stopService(new Intent(this, HabitMonitorService.class));
            getSessionManager().clearAuthSession();
            Intent intent = new Intent(this, SignInActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        });

        refreshSettingLabels();
        displayProfile(getSessionManager().getFullName(), getSessionManager().getEmail());
        fetchUserProfile();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshSettingLabels();
        fetchUserProfile();
    }

    private void refreshSettingLabels() {
        String mode = getSessionManager().getAppearanceMode();
        tvAppearanceValue.setText(("dark".equals(mode) ? "Tối" : ("light".equals(mode) ? "Sáng" : "Tự động")) + " ›");

        String sort = getSessionManager().getSortMode();
        String sortLabel = "default".equals(sort) ? "Mặc định" : ("progress".equals(sort) ? "Theo chuỗi" : "Đã xong ở cuối");
        tvSortModeSetting.setText(sortLabel + " ›");

        tvWarningMinutesValue.setText(getSessionManager().getWarningMinutesBeforeDeadline() + " phút ›");
        tvPenaltyMinutesValue.setText(getSessionManager().getDefaultPenaltyMinutes() + " phút ›");

        String url = getSessionManager().getServerBaseUrl();
        tvServerUrlShort.setText((url.contains("10.0.2.2") || url.contains("localhost") ? "Local" : "VPS") + " ›");
    }

    private void showAppearanceDialog() {
        String[] options = {"Tự động (Theo hệ thống)", "Sáng (Light)", "Tối (Dark)"};
        String[] values = {"auto", "light", "dark"};
        String cur = getSessionManager().getAppearanceMode();
        int checked = "light".equals(cur) ? 1 : ("dark".equals(cur) ? 2 : 0);

        new AlertDialog.Builder(this)
                .setTitle("Chọn giao diện hệ thống")
                .setSingleChoiceItems(options, checked, (dialog, which) -> {
                    String newMode = values[which];
                    getSessionManager().saveAppearanceMode(newMode);
                    if ("dark".equals(newMode)) {
                        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
                    } else if ("light".equals(newMode)) {
                        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
                    } else {
                        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
                    }
                    dialog.dismiss();
                    recreate();
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void showSortModeDialog() {
        String[] labels = {"Đã hoàn thành ở cuối", "Theo chuỗi streak cao nhất", "Mặc định"};
        String[] values = {"completed_last", "progress", "default"};
        new AlertDialog.Builder(this)
                .setTitle("Sắp xếp danh sách thói quen")
                .setItems(labels, (d, which) -> {
                    getSessionManager().saveSortMode(values[which]);
                    refreshSettingLabels();
                }).show();
    }

    private void showWarningMinutesDialog() {
        showCustomMinutesDialog(
                "Cảnh báo trước hạn chót (phút)",
                "Nhập số phút tùy thích (1 – 360 phút) để nhận thông báo & cảnh báo trước khi hết giờ:",
                getSessionManager().getWarningMinutesBeforeDeadline(),
                new int[]{5, 15, 30, 60},
                minutes -> {
                    getSessionManager().setWarningMinutesBeforeDeadline(minutes);
                    refreshSettingLabels();
                    showToast("Sẽ tự động cảnh báo trước hạn " + minutes + " phút");
                }
        );
    }

    private void showPenaltyMinutesDialog() {
        showCustomMinutesDialog(
                "Thời gian khóa phạt mặc định (phút)",
                "Nhập số phút khóa phạt tùy thích (1 – 360 phút) khi quá hạn thói quen:",
                getSessionManager().getDefaultPenaltyMinutes(),
                new int[]{1, 5, 15, 30},
                minutes -> {
                    getSessionManager().setDefaultPenaltyMinutes(minutes);
                    refreshSettingLabels();
                    showToast("Đã đặt thời gian khóa phạt mặc định " + minutes + " phút");
                }
        );
    }

    private interface OnMinutesConfirmed {
        void onConfirmed(int minutes);
    }

    private void showCustomMinutesDialog(String title, String message, int currentMinutes,
                                         int[] quickPresets, OnMinutesConfirmed callback) {
        float d = getResources().getDisplayMetrics().density;
        android.widget.LinearLayout container = new android.widget.LinearLayout(this);
        container.setOrientation(android.widget.LinearLayout.VERTICAL);
        int pad = (int) (18 * d);
        container.setPadding(pad, (int) (8 * d), pad, (int) (4 * d));

        EditText etMinutes = new EditText(this);
        etMinutes.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        etMinutes.setText(String.valueOf(currentMinutes));
        etMinutes.setSelection(etMinutes.getText().length());
        etMinutes.setHint("Nhập số phút (VD: 10, 25, 45...)");
        etMinutes.setBackgroundResource(R.drawable.bg_pill_outline);
        etMinutes.setPadding((int) (14 * d), (int) (12 * d), (int) (14 * d), (int) (12 * d));
        etMinutes.setTextColor(ContextCompat.getColor(this, R.color.input_text_color));
        etMinutes.setHintTextColor(ContextCompat.getColor(this, R.color.text_hint));
        container.addView(etMinutes);

        // Quick preset chips row for convenience
        android.widget.LinearLayout chipRow = new android.widget.LinearLayout(this);
        chipRow.setOrientation(android.widget.LinearLayout.HORIZONTAL);
        android.widget.LinearLayout.LayoutParams rLp = new android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT);
        rLp.topMargin = (int) (12 * d);
        chipRow.setLayoutParams(rLp);

        for (int preset : quickPresets) {
            TextView chip = new TextView(this);
            android.widget.LinearLayout.LayoutParams cLp = new android.widget.LinearLayout.LayoutParams(
                    0, (int) (36 * d), 1f);
            cLp.setMargins((int) (3 * d), 0, (int) (3 * d), 0);
            chip.setLayoutParams(cLp);
            chip.setText(preset + "p");
            chip.setGravity(android.view.Gravity.CENTER);
            chip.setTextSize(12.5f);
            chip.setTypeface(null, android.graphics.Typeface.BOLD);
            chip.setTextColor(ContextCompat.getColor(this, R.color.primary_teal));
            chip.setBackgroundResource(R.drawable.bg_pill);
            chip.setOnClickListener(v -> {
                etMinutes.setText(String.valueOf(preset));
                etMinutes.setSelection(etMinutes.getText().length());
            });
            chipRow.addView(chip);
        }
        container.addView(chipRow);

        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(message)
                .setView(container)
                .setPositiveButton("Lưu", (dialog, which) -> {
                    String raw = etMinutes.getText().toString().trim();
                    if (raw.isEmpty()) {
                        showToast("Vui lòng nhập số phút hợp lệ");
                        return;
                    }
                    try {
                        int val = Integer.parseInt(raw);
                        if (val < 1 || val > 360) {
                            showToast("Vui lòng nhập từ 1 đến 360 phút");
                            return;
                        }
                        callback.onConfirmed(val);
                    } catch (NumberFormatException e) {
                        showToast("Số phút không hợp lệ");
                    }
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void showServerUrlDialog() {
        EditText et = new EditText(this);
        et.setText(getSessionManager().getServerBaseUrl());
        et.setHint("https://habitlock-api.duckdns.org/");
        int pad = (int) (18 * getResources().getDisplayMetrics().density);
        et.setPadding(pad, pad, pad, pad);

        new AlertDialog.Builder(this)
                .setTitle("Cấu hình địa chỉ Backend API")
                .setMessage("Mặc định dùng VPS (https://habitlock-api.duckdns.org/). Nếu chạy backend local trên máy tính cho Android Emulator, dùng http://10.0.2.2:3000/")
                .setView(et)
                .setPositiveButton("Lưu", (d, w) -> {
                    getSessionManager().saveServerBaseUrl(et.getText().toString().trim());
                    RetrofitClient.resetClient();
                    refreshSettingLabels();
                    showToast("Đã cập nhật Server URL!");
                })
                .setNeutralButton("Về mặc định VPS", (d, w) -> {
                    getSessionManager().saveServerBaseUrl(RetrofitClient.DEFAULT_BASE_URL);
                    RetrofitClient.resetClient();
                    refreshSettingLabels();
                    showToast("Đã khôi phục VPS mặc định");
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void displayProfile(String fullName, String email) {
        if (tvProfileName != null) tvProfileName.setText(fullName != null ? fullName : "Người dùng");
        if (tvProfileEmail != null) tvProfileEmail.setText(email != null ? email : "");
        if (tvAvatarInitials != null) tvAvatarInitials.setText(getInitials(fullName));
    }

    private void fetchUserProfile() {
        RetrofitClient.getApiService().getProfile().enqueue(new Callback<User>() {
            @Override
            public void onResponse(Call<User> call, Response<User> response) {
                if (response.isSuccessful() && response.body() != null) {
                    User user = response.body();
                    String fullName = user.getFullName() != null ? user.getFullName() : "Người dùng";
                    String email = user.getEmail() != null ? user.getEmail() : "";
                    getSessionManager().saveUserProfile(user.getId(), fullName, email);
                    displayProfile(fullName, email);
                }
            }
            @Override public void onFailure(Call<User> call, Throwable t) {}
        });
    }

    public static String getInitials(String fullName) {
        if (fullName == null || fullName.trim().isEmpty()) return "HL";
        String[] parts = fullName.trim().split("\\s+");
        if (parts.length >= 2) {
            return (parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1)).toUpperCase();
        }
        return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase();
    }
}

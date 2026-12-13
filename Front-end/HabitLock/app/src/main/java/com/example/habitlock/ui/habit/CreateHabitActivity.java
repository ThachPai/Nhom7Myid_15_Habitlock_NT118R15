package com.example.habitlock.ui.habit;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.SwitchCompat;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import com.example.habitlock.R;
import com.example.habitlock.data.api.RetrofitClient;
import com.example.habitlock.data.model.Habit;
import com.example.habitlock.data.model.HabitActionResponse;
import com.example.habitlock.data.model.HabitTemplate;
import com.example.habitlock.ui.base.BaseActivity;
import com.example.habitlock.utils.DateTimeManager;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class CreateHabitActivity extends BaseActivity {

    private static final String[] ICONS = {
            "💧", "📖", "🏃", "🧘", "💪", "🛏️", "🥗", "💊",
            "⏰", "🌙", "💻", "🌍", "📝", "💰", "🎯", "📵"
    };
    private static final String[] COLORS = {
            "#0D9488", "#2563EB", "#7C3AED", "#EF4444",
            "#F97316", "#16A34A", "#DB2777", "#0284C7"
    };

    private CardView cardPreview;
    private TextView tvPreviewIcon, tvPreviewName, tvPreviewMeta;
    private EditText etHabitName, etHabitDescription, etTargetValue, etUnit;
    private LinearLayout layoutIconPicker, layoutColorPicker;
    private Button btnDaily, btnWeekdays, btnWeekly, btnSaveHabit;
    private TextView tvHabitTypeValue, tvStartDateValue, tvEndDateValue, tvReminderTimeValue,
            tvDeadlineTimeValue, tvProofTypeValue;
    private SwitchCompat switchBlockApps;

    private boolean isEditMode = false;
    private String habitId = null;
    private Habit editingHabit = null;

    private String selectedIcon = "💧";
    private String selectedColor = "#0D9488";
    private String selectedFrequency = "daily";
    private String selectedType = "good";
    private String selectedStartDate = "";
    private String selectedEndDate = "";
    private String selectedReminderTime = "08:00";
    private String selectedDeadlineTime = "22:00";
    private String selectedProofType = "none";
    private String selectedProgressView = "default";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_habit);

        selectedStartDate = DateTimeManager.getIsoDate(DateTimeManager.getCurrentVietnamDate());

        cardPreview = findViewById(R.id.cardPreview);
        tvPreviewIcon = findViewById(R.id.tvPreviewIcon);
        tvPreviewName = findViewById(R.id.tvPreviewName);
        tvPreviewMeta = findViewById(R.id.tvPreviewMeta);
        etHabitName = findViewById(R.id.etHabitName);
        etHabitDescription = findViewById(R.id.etHabitDescription);
        etTargetValue = findViewById(R.id.etTargetValue);
        etUnit = findViewById(R.id.etUnit);
        layoutIconPicker = findViewById(R.id.layoutIconPicker);
        layoutColorPicker = findViewById(R.id.layoutColorPicker);
        btnDaily = findViewById(R.id.btnDaily);
        btnWeekdays = findViewById(R.id.btnWeekdays);
        btnWeekly = findViewById(R.id.btnWeekly);
        btnSaveHabit = findViewById(R.id.btnSaveHabit);
        tvHabitTypeValue = findViewById(R.id.tvHabitTypeValue);
        tvStartDateValue = findViewById(R.id.tvStartDateValue);
        tvEndDateValue = findViewById(R.id.tvEndDateValue);
        tvReminderTimeValue = findViewById(R.id.tvReminderTimeValue);
        tvDeadlineTimeValue = findViewById(R.id.tvDeadlineTimeValue);
        tvProofTypeValue = findViewById(R.id.tvProofTypeValue);
        switchBlockApps = findViewById(R.id.switchBlockApps);

        TextView btnBack = findViewById(R.id.btnBack);
        TextView tvHeaderTitle = findViewById(R.id.tvHeaderTitle);
        TextView tvHeaderSubtitle = findViewById(R.id.tvHeaderSubtitle);
        btnBack.setOnClickListener(v -> finish());

        // Pre-fill from Edit mode or Template
        isEditMode = getIntent().getBooleanExtra("is_edit_mode", false);
        habitId = getIntent().getStringExtra("habit_id");
        editingHabit = (Habit) getIntent().getSerializableExtra("habit_obj");
        HabitTemplate template = (HabitTemplate) getIntent().getSerializableExtra("habit_template");
        String presetCategory = getIntent().getStringExtra("preset_category");

        if (isEditMode && editingHabit != null) {
            tvHeaderTitle.setText("Chỉnh sửa thói quen");
            tvHeaderSubtitle.setText("Cập nhật lịch trình & kỷ luật");
            btnSaveHabit.setText("✓ Lưu thay đổi");

            etHabitName.setText(editingHabit.getName());
            etHabitDescription.setText(editingHabit.getDescription());
            etTargetValue.setText(Habit.formatNumber(editingHabit.getTargetValue()));
            etUnit.setText(editingHabit.getUnit());
            selectedIcon = editingHabit.getIcon();
            selectedColor = editingHabit.getColor();
            selectedFrequency = editingHabit.getFrequency();
            selectedType = editingHabit.getHabitType();
            if (!editingHabit.getStartDate().isEmpty()) selectedStartDate = editingHabit.getStartDate();
            selectedEndDate = editingHabit.getEndDate();
            if (!editingHabit.getReminderTime().isEmpty()) selectedReminderTime = editingHabit.getReminderTime();
            if (!editingHabit.getDeadlineTime().isEmpty()) selectedDeadlineTime = editingHabit.getDeadlineTime();
            selectedProofType = editingHabit.getProofType();
            selectedProgressView = editingHabit.getProgressView();
            switchBlockApps.setChecked(editingHabit.isBlockApps());
        } else if (template != null) {
            etHabitName.setText(template.name);
            etHabitDescription.setText(template.description);
            etTargetValue.setText(Habit.formatNumber(template.targetValue));
            etUnit.setText(template.unit);
            selectedIcon = template.icon;
            selectedColor = template.color;
            selectedType = template.category;
            selectedProofType = template.proofType;
        } else if (presetCategory != null) {
            selectedType = presetCategory;
        }

        buildIconPicker();
        buildColorPicker();
        updateFrequencyUI();
        updateLabelsUI();
        updatePreviewCard();

        TextWatcher liveWatcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { updatePreviewCard(); }
            @Override public void afterTextChanged(Editable s) {}
        };
        etHabitName.addTextChangedListener(liveWatcher);
        etTargetValue.addTextChangedListener(liveWatcher);
        etUnit.addTextChangedListener(liveWatcher);

        btnDaily.setOnClickListener(v -> { selectedFrequency = "daily"; updateFrequencyUI(); updatePreviewCard(); });
        btnWeekdays.setOnClickListener(v -> { selectedFrequency = "weekdays"; updateFrequencyUI(); updatePreviewCard(); });
        btnWeekly.setOnClickListener(v -> { selectedFrequency = "weekly"; updateFrequencyUI(); updatePreviewCard(); });

        findViewById(R.id.rowHabitType).setOnClickListener(v -> pickHabitType());
        findViewById(R.id.rowStartDate).setOnClickListener(v -> pickDate(true));
        findViewById(R.id.rowEndDate).setOnClickListener(v -> pickDate(false));
        findViewById(R.id.rowReminderTime).setOnClickListener(v -> pickTime(true));
        findViewById(R.id.rowDeadlineTime).setOnClickListener(v -> pickTime(false));
        findViewById(R.id.rowProofType).setOnClickListener(v -> pickProofType());

        btnSaveHabit.setOnClickListener(v -> saveHabit());
    }

    private void buildIconPicker() {
        layoutIconPicker.removeAllViews();
        float d = getResources().getDisplayMetrics().density;
        for (String icon : ICONS) {
            TextView tv = new TextView(this);
            int sz = (int) (46 * d);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(sz, sz);
            lp.setMargins(0, 0, (int) (8 * d), 0);
            tv.setLayoutParams(lp);
            tv.setText(icon);
            tv.setTextSize(21);
            tv.setGravity(Gravity.CENTER);
            tv.setBackgroundResource(icon.equals(selectedIcon) ? R.drawable.bg_pill : R.drawable.bg_pill_outline);
            tv.setOnClickListener(v -> {
                selectedIcon = icon;
                buildIconPicker();
                updatePreviewCard();
            });
            layoutIconPicker.addView(tv);
        }
    }

    private void buildColorPicker() {
        layoutColorPicker.removeAllViews();
        float d = getResources().getDisplayMetrics().density;
        for (String hex : COLORS) {
            View dot = new View(this);
            int sz = (int) (38 * d);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(sz, sz);
            lp.setMargins(0, 0, (int) (10 * d), 0);
            dot.setLayoutParams(lp);

            GradientDrawable gd = new GradientDrawable();
            gd.setShape(GradientDrawable.OVAL);
            gd.setColor(Color.parseColor(hex));
            if (hex.equalsIgnoreCase(selectedColor)) {
                gd.setStroke((int) (3 * d), ContextCompat.getColor(this, R.color.text_primary));
            }
            dot.setBackground(gd);
            dot.setOnClickListener(v -> {
                selectedColor = hex;
                buildColorPicker();
                updatePreviewCard();
            });
            layoutColorPicker.addView(dot);
        }
    }

    private void updateFrequencyUI() {
        int teal = ContextCompat.getColor(this, R.color.primary_teal);
        int gray = ContextCompat.getColor(this, R.color.text_secondary);

        btnDaily.setBackgroundResource("daily".equals(selectedFrequency) ? R.drawable.bg_pill : R.drawable.bg_pill_outline);
        btnDaily.setTextColor("daily".equals(selectedFrequency) ? teal : gray);

        btnWeekdays.setBackgroundResource("weekdays".equals(selectedFrequency) ? R.drawable.bg_pill : R.drawable.bg_pill_outline);
        btnWeekdays.setTextColor("weekdays".equals(selectedFrequency) ? teal : gray);

        btnWeekly.setBackgroundResource("weekly".equals(selectedFrequency) ? R.drawable.bg_pill : R.drawable.bg_pill_outline);
        btnWeekly.setTextColor("weekly".equals(selectedFrequency) ? teal : gray);
    }

    private void updateLabelsUI() {
        tvHabitTypeValue.setText(getTypeLabel(selectedType) + " ›");
        tvStartDateValue.setText(selectedStartDate + " ›");
        tvEndDateValue.setText(selectedEndDate.isEmpty() ? "Không đặt ›" : selectedEndDate + " ›");
        tvReminderTimeValue.setText(selectedReminderTime + " ›");
        tvDeadlineTimeValue.setText(selectedDeadlineTime + " ›");
        tvProofTypeValue.setText(getProofLabel(selectedProofType) + " ›");
    }

    private void updatePreviewCard() {
        try {
            cardPreview.setCardBackgroundColor(Color.parseColor(selectedColor));
        } catch (Exception ignored) {}
        tvPreviewIcon.setText(selectedIcon);
        String name = etHabitName.getText().toString().trim();
        tvPreviewName.setText(name.isEmpty() ? "Tên thói quen mới" : name);
        String tVal = etTargetValue.getText().toString().trim();
        if (tVal.isEmpty()) tVal = "1";
        String uVal = etUnit.getText().toString().trim();
        if (uVal.isEmpty()) uVal = "lần";
        String freqTxt = "weekly".equals(selectedFrequency) ? "Hàng tuần"
                : ("weekdays".equals(selectedFrequency) ? "T2–T6" : "Mỗi ngày");
        tvPreviewMeta.setText(freqTxt + " · " + tVal + " " + uVal + " · Hạn " + selectedDeadlineTime);
    }

    private void pickHabitType() {
        String[] labels = {"Tốt", "Sức khỏe", "Xấu (Cần bỏ)", "Việc cần làm"};
        String[] values = {"good", "health", "bad", "todo"};
        new AlertDialog.Builder(this)
                .setTitle("Chọn loại thói quen")
                .setItems(labels, (d, which) -> {
                    selectedType = values[which];
                    updateLabelsUI();
                }).show();
    }

    private void pickProofType() {
        String[] labels = {"Không bắt buộc (Tích thủ công)", "Quét mã QR", "Upload ảnh bằng chứng"};
        String[] values = {"none", "qr", "photo"};
        new AlertDialog.Builder(this)
                .setTitle("Hình thức xác minh bằng chứng")
                .setItems(labels, (d, which) -> {
                    selectedProofType = values[which];
                    updateLabelsUI();
                }).show();
    }

    private void pickDate(boolean isStart) {
        LocalDate now = DateTimeManager.getCurrentVietnamDate();
        DatePickerDialog dlg = new DatePickerDialog(this, (view, y, m, day) -> {
            String iso = String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, day);
            if (isStart) selectedStartDate = iso;
            else selectedEndDate = iso;
            updateLabelsUI();
        }, now.getYear(), now.getMonthValue() - 1, now.getDayOfMonth());
        if (!isStart) {
            dlg.setButton(DatePickerDialog.BUTTON_NEUTRAL, "Xóa ngày kết thúc", (d, w) -> {
                selectedEndDate = "";
                updateLabelsUI();
            });
        }
        dlg.show();
    }

    private void pickTime(boolean isReminder) {
        String cur = isReminder ? selectedReminderTime : selectedDeadlineTime;
        int hour = isReminder ? 8 : 22;
        int min = 0;
        if (cur.contains(":")) {
            try {
                String[] parts = cur.split(":");
                hour = Integer.parseInt(parts[0]);
                min = Integer.parseInt(parts[1]);
            } catch (Exception ignored) {}
        }
        new TimePickerDialog(this, (view, h, m) -> {
            String formatted = String.format(Locale.US, "%02d:%02d", h, m);
            if (isReminder) selectedReminderTime = formatted;
            else selectedDeadlineTime = formatted;
            updateLabelsUI();
            updatePreviewCard();
        }, hour, min, true).show();
    }

    private void saveHabit() {
        String name = etHabitName.getText().toString().trim();
        if (name.isEmpty()) {
            showToast("Vui lòng nhập tên thói quen");
            return;
        }
        if (name.length() > 100) {
            showToast("Tên thói quen tối đa 100 ký tự");
            return;
        }

        double targetVal = 1.0;
        try {
            targetVal = Double.parseDouble(etTargetValue.getText().toString().trim());
            if (targetVal <= 0) targetVal = 1.0;
        } catch (Exception ignored) {}

        String unit = etUnit.getText().toString().trim();
        if (unit.isEmpty()) unit = "lần";
        String description = etHabitDescription.getText().toString().trim();
        boolean blockApps = switchBlockApps.isChecked();

        // Map weekdays to daily if backend is v1 (safe fallback); v2 accepts all 3
        String backendFreq = "weekdays".equals(selectedFrequency) ? "daily" : selectedFrequency;

        Map<String, Object> payload = new HashMap<>();
        payload.put("name", name);
        payload.put("description", description);
        payload.put("frequency", backendFreq);
        payload.put("icon", selectedIcon);
        payload.put("color", selectedColor);
        payload.put("habitType", selectedType);
        payload.put("targetValue", targetVal);
        payload.put("unit", unit);
        payload.put("startDate", selectedStartDate);
        payload.put("endDate", selectedEndDate);
        payload.put("reminderTime", selectedReminderTime);
        payload.put("deadlineTime", selectedDeadlineTime);
        payload.put("blockApps", blockApps);
        payload.put("penaltyMinutes", 15);
        payload.put("proofType", selectedProofType);
        payload.put("progressView", selectedProgressView);

        btnSaveHabit.setEnabled(false);
        btnSaveHabit.setText("Đang lưu...");

        final double finalTarget = targetVal;
        final String finalUnit = unit;

        if (isEditMode && habitId != null && !habitId.isEmpty()) {
            RetrofitClient.getApiService().updateHabit(habitId, payload).enqueue(new Callback<HabitActionResponse>() {
                @Override
                public void onResponse(Call<HabitActionResponse> call, Response<HabitActionResponse> response) {
                    if (response.isSuccessful()) {
                        persistLocalMeta(Integer.parseInt(habitId), name, description, selectedFrequency, finalTarget, finalUnit, blockApps,
                                response.body() != null ? response.body().getHabit() : null);
                        showToast("Đã cập nhật thói quen!");
                        setResult(RESULT_OK);
                        finish();
                    } else {
                        btnSaveHabit.setEnabled(true);
                        btnSaveHabit.setText("✓ Lưu thay đổi");
                        showToast("Không thể cập nhật (" + response.code() + ")");
                    }
                }
                @Override
                public void onFailure(Call<HabitActionResponse> call, Throwable t) {
                    btnSaveHabit.setEnabled(true);
                    btnSaveHabit.setText("✓ Lưu thay đổi");
                    showToast("Lỗi mạng: " + t.getMessage());
                }
            });
        } else {
            RetrofitClient.getApiService().createHabit(payload).enqueue(new Callback<HabitActionResponse>() {
                @Override
                public void onResponse(Call<HabitActionResponse> call, Response<HabitActionResponse> response) {
                    if (response.isSuccessful()) {
                        HabitActionResponse body = response.body();
                        int newId = body != null ? body.getId() : 0;
                        if (newId > 0) {
                            persistLocalMeta(newId, name, description, selectedFrequency, finalTarget, finalUnit, blockApps,
                                    body.getHabit());
                        }
                        showToast("🎉 Đã tạo thói quen mới!");
                        setResult(RESULT_OK);
                        finish();
                    } else {
                        btnSaveHabit.setEnabled(true);
                        btnSaveHabit.setText("✓ Lưu thói quen");
                        showToast("Không thể tạo thói quen (" + response.code() + ")");
                    }
                }
                @Override
                public void onFailure(Call<HabitActionResponse> call, Throwable t) {
                    btnSaveHabit.setEnabled(true);
                    btnSaveHabit.setText("✓ Lưu thói quen");
                    showToast("Lỗi mạng: " + t.getMessage());
                }
            });
        }
    }

    private void persistLocalMeta(int id, String name, String desc, String freq,
                                  double targetVal, String unit, boolean blockApps, Habit serverHabit) {
        Habit meta = serverHabit != null ? serverHabit : new Habit();
        meta.setId(id);
        meta.setName(name);
        meta.setDescription(desc);
        meta.setFrequency(freq);
        meta.setIcon(selectedIcon);
        meta.setColor(selectedColor);
        meta.setHabitType(selectedType);
        meta.setTargetValue(targetVal);
        meta.setEffectiveTarget(targetVal);
        meta.setUnit(unit);
        meta.setStartDate(selectedStartDate);
        meta.setEndDate(selectedEndDate);
        meta.setReminderTime(selectedReminderTime);
        meta.setDeadlineTime(selectedDeadlineTime);
        meta.setBlockApps(blockApps);
        meta.setProofType(selectedProofType);
        meta.setProgressView(selectedProgressView);
        getHabitLocalStore().saveHabitMetadata(meta);
    }

    private String getTypeLabel(String type) {
        switch (type) {
            case "health": return "Sức khỏe";
            case "bad": return "Xấu (Cần bỏ)";
            case "todo": return "Việc cần làm";
            default: return "Tốt";
        }
    }

    private String getProofLabel(String p) {
        switch (p) {
            case "qr": return "Quét mã QR";
            case "photo":
            case "both": return "Upload ảnh bằng chứng";
            default: return "Không bắt buộc";
        }
    }
}

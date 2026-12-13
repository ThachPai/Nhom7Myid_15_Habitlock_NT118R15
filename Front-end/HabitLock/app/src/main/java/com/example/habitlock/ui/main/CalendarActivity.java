package com.example.habitlock.ui.main;

import android.os.Bundle;
import android.util.TypedValue;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.habitlock.R;
import com.example.habitlock.data.api.RetrofitClient;
import com.example.habitlock.data.model.Habit;
import com.example.habitlock.data.model.HabitsResponse;
import com.example.habitlock.ui.base.BaseActivity;
import com.example.habitlock.utils.BottomNavHelper;
import com.example.habitlock.utils.DateTimeManager;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class CalendarActivity extends BaseActivity {

    private YearMonth currentYearMonth;
    private LocalDate selectedDate;
    private TextView tvMonthYearTitle, tvSelectedDateTitle, tvSelectedDateCompletionBadge;
    private LinearLayout layoutSelectedDateDetails;
    private RecyclerView rvCalendarGrid;
    private List<CalendarDay> calendarDays;
    private CalendarAdapter calendarAdapter;
    private List<Habit> cachedHabits = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireAuthOrRedirect()) return;

        setContentView(R.layout.activity_calendar);
        BottomNavHelper.setupBottomNav(this);

        tvMonthYearTitle = findViewById(R.id.tvMonthYearTitle);
        tvSelectedDateTitle = findViewById(R.id.tvSelectedDateTitle);
        tvSelectedDateCompletionBadge = findViewById(R.id.tvSelectedDateCompletionBadge);
        layoutSelectedDateDetails = findViewById(R.id.layoutSelectedDateDetails);
        rvCalendarGrid = findViewById(R.id.rvCalendarGrid);
        TextView btnPrevMonth = findViewById(R.id.btnPrevMonth);
        TextView btnNextMonth = findViewById(R.id.btnNextMonth);

        currentYearMonth = DateTimeManager.getCurrentVietnamYearMonth();
        selectedDate = DateTimeManager.getCurrentVietnamDate();

        rvCalendarGrid.setLayoutManager(new GridLayoutManager(this, 7));
        calendarDays = new ArrayList<>();
        calendarAdapter = new CalendarAdapter(calendarDays, day -> {
            selectedDate = day.getDate();
            updateCalendarDays();
            renderSelectedDateDetails();
        });
        rvCalendarGrid.setAdapter(calendarAdapter);

        btnPrevMonth.setOnClickListener(v -> {
            currentYearMonth = currentYearMonth.minusMonths(1);
            updateCalendarDays();
        });

        btnNextMonth.setOnClickListener(v -> {
            currentYearMonth = currentYearMonth.plusMonths(1);
            updateCalendarDays();
        });

        cachedHabits = getHabitLocalStore().getCachedHabits();
        updateCalendarDays();
        renderSelectedDateDetails();
    }

    @Override
    protected void onResume() {
        super.onResume();
        fetchHabitsForCalendar();
    }

    private void fetchHabitsForCalendar() {
        RetrofitClient.getApiService().getHabits().enqueue(new Callback<HabitsResponse>() {
            @Override
            public void onResponse(Call<HabitsResponse> call, Response<HabitsResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<Habit> remote = response.body().getHabits();
                    cachedHabits = getHabitLocalStore().mergeList(remote != null ? remote : Collections.emptyList());
                    updateCalendarDays();
                    renderSelectedDateDetails();
                }
            }
            @Override public void onFailure(Call<HabitsResponse> call, Throwable t) {}
        });
    }

    private int calcPercentForDate(LocalDate date) {
        if (cachedHabits.isEmpty()) return 0;
        String iso = DateTimeManager.getIsoDate(date);
        int done = 0;
        for (Habit h : cachedHabits) {
            if (h.getCompletedDates().contains(iso) || getSessionManager().isHabitCompletedOnDate(String.valueOf(h.getId()), date)) {
                done++;
            }
        }
        return (done * 100) / cachedHabits.size();
    }

    private void updateCalendarDays() {
        Locale viLocale = new Locale("vi", "VN");
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMMM yyyy", viLocale);
        String title = currentYearMonth.format(formatter);
        tvMonthYearTitle.setText(title.substring(0, 1).toUpperCase(viLocale) + title.substring(1));

        calendarDays.clear();
        Set<String> vacations = getHabitLocalStore().getVacationDates();
        LocalDate today = DateTimeManager.getCurrentVietnamDate();

        LocalDate firstOfMonth = currentYearMonth.atDay(1);
        int paddingDays = firstOfMonth.getDayOfWeek().getValue() - 1;

        YearMonth prevMonth = currentYearMonth.minusMonths(1);
        int prevMonthDays = prevMonth.lengthOfMonth();
        for (int i = paddingDays - 1; i >= 0; i--) {
            LocalDate date = prevMonth.atDay(prevMonthDays - i);
            String iso = DateTimeManager.getIsoDate(date);
            calendarDays.add(new CalendarDay(date, false, date.equals(selectedDate), date.equals(today),
                    calcPercentForDate(date), vacations.contains(iso)));
        }

        int currentMonthDays = currentYearMonth.lengthOfMonth();
        for (int i = 1; i <= currentMonthDays; i++) {
            LocalDate date = currentYearMonth.atDay(i);
            String iso = DateTimeManager.getIsoDate(date);
            calendarDays.add(new CalendarDay(date, true, date.equals(selectedDate), date.equals(today),
                    calcPercentForDate(date), vacations.contains(iso)));
        }

        int totalCells = calendarDays.size() <= 35 ? 35 : 42;
        int remaining = totalCells - calendarDays.size();
        YearMonth nextMonth = currentYearMonth.plusMonths(1);
        for (int i = 1; i <= remaining; i++) {
            LocalDate date = nextMonth.atDay(i);
            String iso = DateTimeManager.getIsoDate(date);
            calendarDays.add(new CalendarDay(date, false, date.equals(selectedDate), date.equals(today),
                    calcPercentForDate(date), vacations.contains(iso)));
        }

        calendarAdapter.notifyDataSetChanged();
    }

    private void renderSelectedDateDetails() {
        tvSelectedDateTitle.setText(DateTimeManager.getFormattedDateForDisplay(selectedDate));
        layoutSelectedDateDetails.removeAllViews();

        String iso = DateTimeManager.getIsoDate(selectedDate);
        boolean isVacationDay = getHabitLocalStore().getVacationDates().contains(iso);

        if (cachedHabits.isEmpty()) {
            tvSelectedDateCompletionBadge.setText("0%");
            addLine("• Chưa có thói quen nào được tạo.", R.color.text_secondary);
        } else {
            int done = 0;
            for (Habit h : cachedHabits) {
                String idStr = String.valueOf(h.getId());
                boolean isDone = h.getCompletedDates().contains(iso) || getSessionManager().isHabitCompletedOnDate(idStr, selectedDate);
                boolean isRest = isVacationDay || h.getRestDates().contains(iso) || getSessionManager().isHabitRestDay(idStr, selectedDate);
                if (isDone) {
                    done++;
                    addLine("✅  " + h.getIcon() + " " + h.getName() + " — Đã hoàn thành", R.color.success_green);
                } else if (isRest) {
                    addLine("🏖️  " + h.getIcon() + " " + h.getName() + " — Ngày nghỉ có chủ đích", R.color.rest_blue);
                } else {
                    addLine("○  " + h.getIcon() + " " + h.getName() + " — Chưa hoàn thành", R.color.text_secondary);
                }
            }
            int pct = (done * 100) / cachedHabits.size();
            tvSelectedDateCompletionBadge.setText(isVacationDay ? "🏖️ Nghỉ" : (pct + "%"));
        }

        // Quick toggle for intentional rest / vacation day (Habit Recovery principle!)
        TextView btnToggleVacation = new TextView(this);
        btnToggleVacation.setText(isVacationDay ? "↩️ Bỏ đánh dấu ngày nghỉ có chủ đích" : "🏖️ Đánh dấu ngày này là Ngày nghỉ có chủ đích");
        btnToggleVacation.setTextColor(ContextCompat.getColor(this, R.color.primary_teal));
        btnToggleVacation.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        btnToggleVacation.setPadding(0, 20, 0, 6);
        btnToggleVacation.setOnClickListener(v -> {
            if (isVacationDay) {
                getHabitLocalStore().removeVacationDate(iso);
                showToast("Đã bỏ ngày nghỉ cho " + iso);
            } else {
                getHabitLocalStore().addVacationDate(iso);
                Map<String, Object> body = new HashMap<>();
                body.put("startDate", iso);
                body.put("endDate", iso);
                body.put("reason", "Ngày nghỉ có chủ đích");
                RetrofitClient.getApiService().addVacation(body).enqueue(new Callback<Map<String, Object>>() {
                    @Override public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {}
                    @Override public void onFailure(Call<Map<String, Object>> call, Throwable t) {}
                });
                showToast("🏖️ Đã thêm Ngày nghỉ có chủ đích (bảo vệ streak)");
            }
            updateCalendarDays();
            renderSelectedDateDetails();
        });
        layoutSelectedDateDetails.addView(btnToggleVacation);
    }

    private void addLine(String text, int colorRes) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(ContextCompat.getColor(this, colorRes));
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        tv.setPadding(0, 8, 0, 8);
        layoutSelectedDateDetails.addView(tv);
    }
}

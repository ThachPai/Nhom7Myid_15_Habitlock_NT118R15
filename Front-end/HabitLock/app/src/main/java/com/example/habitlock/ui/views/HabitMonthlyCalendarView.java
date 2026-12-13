package com.example.habitlock.ui.views;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.transition.TransitionManager;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.example.habitlock.utils.DateTimeManager;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Collapsible Interactive Monthly Calendar Grid inside each Habit Card:
 * - Displays clean title "Tháng M/YYYY" (no day count suffix).
 * - Collapsed by default to keep Home clean; tap or pull down to expand, tap or pull up to collapse.
 * - Supports swiping left/right or tapping ‹ / › to switch months.
 * - Supports single-tap / mouse-hover compact preview popup and double-tap full detail dialog.
 */
public class HabitMonthlyCalendarView extends LinearLayout {

    public interface OnDayInteractionListener {
        void onDayPreview(LocalDate date, View anchorView, boolean isCompleted, boolean isRestDay);
        void onDayDoubleTap(LocalDate date, boolean isCompleted, boolean isRestDay);
    }

    public interface OnExpandToggleListener {
        void onExpandChanged(boolean expanded);
    }

    private static final String[] WEEKDAYS = {"T2", "T3", "T4", "T5", "T6", "T7", "CN"};

    private YearMonth displayedMonth;
    private int accentColor = Color.parseColor("#0D9488");
    private Set<String> completedDates = new HashSet<>();
    private Set<String> restDates = new HashSet<>();
    private OnDayInteractionListener listener;
    private OnExpandToggleListener expandToggleListener;
    private boolean isExpanded = false;

    private LinearLayout calendarContentBox;
    private LinearLayout handleBar;
    private TextView tvMonthTitle;
    private LinearLayout gridContainer;

    private float swipeStartX = 0f;
    private float swipeStartY = 0f;

    public HabitMonthlyCalendarView(Context context) {
        super(context);
        setOrientation(VERTICAL);
        displayedMonth = DateTimeManager.getCurrentVietnamYearMonth();
        initShell(context);
    }

    @SuppressLint("ClickableViewAccessibility")
    private void initShell(Context context) {
        float d = getResources().getDisplayMetrics().density;

        GradientDrawable panelBg = new GradientDrawable();
        panelBg.setCornerRadius(12 * d);
        panelBg.setColor(Color.argb(38, 0, 0, 0));
        setBackground(panelBg);
        int pad = (int) (10 * d);
        setPadding(pad, (int) (6 * d), pad, (int) (6 * d));

        // Expandable Calendar Content Box
        calendarContentBox = new LinearLayout(context);
        calendarContentBox.setOrientation(VERTICAL);
        calendarContentBox.setVisibility(GONE);

        // Month Header Row: ‹  Tháng 12/2026  ›
        LinearLayout headerRow = new LinearLayout(context);
        headerRow.setOrientation(HORIZONTAL);
        headerRow.setGravity(Gravity.CENTER_VERTICAL);
        LayoutParams hLp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        hLp.bottomMargin = (int) (6 * d);
        headerRow.setLayoutParams(hLp);

        TextView btnPrev = makeNavArrow(context, "‹", d);
        btnPrev.setOnClickListener(v -> {
            displayedMonth = displayedMonth.minusMonths(1);
            rebuildGrid();
        });

        tvMonthTitle = new TextView(context);
        tvMonthTitle.setLayoutParams(new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));
        tvMonthTitle.setGravity(Gravity.CENTER);
        tvMonthTitle.setTextSize(12.5f);
        tvMonthTitle.setTypeface(null, Typeface.BOLD);
        tvMonthTitle.setTextColor(Color.WHITE);

        TextView btnNext = makeNavArrow(context, "›", d);
        btnNext.setOnClickListener(v -> {
            displayedMonth = displayedMonth.plusMonths(1);
            rebuildGrid();
        });

        headerRow.addView(btnPrev);
        headerRow.addView(tvMonthTitle);
        headerRow.addView(btnNext);
        calendarContentBox.addView(headerRow);

        // Weekday labels row
        LinearLayout dowRow = new LinearLayout(context);
        dowRow.setOrientation(HORIZONTAL);
        dowRow.setWeightSum(7);
        LayoutParams dowLp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        dowLp.bottomMargin = (int) (4 * d);
        dowRow.setLayoutParams(dowLp);
        for (String wd : WEEKDAYS) {
            TextView tv = new TextView(context);
            tv.setLayoutParams(new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));
            tv.setText(wd);
            tv.setTextSize(10);
            tv.setTypeface(null, Typeface.BOLD);
            tv.setGravity(Gravity.CENTER);
            tv.setTextColor(Color.argb(200, 255, 255, 255));
            dowRow.addView(tv);
        }
        calendarContentBox.addView(dowRow);

        // Grid rows container
        gridContainer = new LinearLayout(context);
        gridContainer.setOrientation(VERTICAL);
        calendarContentBox.addView(gridContainer);

        addView(calendarContentBox);

        // Minimalist Pull / Tap Grip Bar (no text)
        handleBar = new LinearLayout(context);
        handleBar.setOrientation(VERTICAL);
        handleBar.setGravity(Gravity.CENTER);
        handleBar.setPadding(0, (int) (7 * d), 0, (int) (7 * d));
        handleBar.setClickable(true);
        handleBar.setFocusable(true);

        View gripPill = new View(context);
        LayoutParams gripLp = new LayoutParams((int) (40 * d), (int) (4 * d));
        gripPill.setLayoutParams(gripLp);
        GradientDrawable gripBg = new GradientDrawable();
        gripBg.setCornerRadius(2 * d);
        gripBg.setColor(Color.argb(175, 255, 255, 255));
        gripPill.setBackground(gripBg);

        handleBar.addView(gripPill);
        addView(handleBar);

        // Support BOTH tap AND vertical drag (pull down to expand, pull up to collapse) on handle bar
        final float[] touchDownY = {0f};
        final boolean[] dragged = {false};
        handleBar.setOnTouchListener((v, ev) -> {
            float dragThreshold = 22 * d;
            switch (ev.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    touchDownY[0] = ev.getY();
                    dragged[0] = false;
                    getParent().requestDisallowInterceptTouchEvent(true);
                    return true;
                case MotionEvent.ACTION_MOVE:
                    float dy = ev.getY() - touchDownY[0];
                    if (Math.abs(dy) > dragThreshold && !dragged[0]) {
                        dragged[0] = true;
                        if (dy > 0 && !isExpanded) {
                            setExpanded(true, true);
                        } else if (dy < 0 && isExpanded) {
                            setExpanded(false, true);
                        }
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                    getParent().requestDisallowInterceptTouchEvent(false);
                    if (!dragged[0]) {
                        setExpanded(!isExpanded, true);
                    }
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    getParent().requestDisallowInterceptTouchEvent(false);
                    return false;
            }
            return false;
        });
    }

    public void setExpanded(boolean expanded, boolean animate) {
        if (this.isExpanded == expanded && calendarContentBox.getVisibility() == (expanded ? VISIBLE : GONE)) {
            return;
        }
        this.isExpanded = expanded;
        HabitDayPopupHelper.dismissActivePopup();
        if (animate && getParent() instanceof ViewGroup) {
            TransitionManager.beginDelayedTransition((ViewGroup) getParent());
        }
        calendarContentBox.setVisibility(expanded ? VISIBLE : GONE);
        if (expandToggleListener != null) {
            expandToggleListener.onExpandChanged(expanded);
        }
    }

    private TextView makeNavArrow(Context context, String text, float d) {
        TextView tv = new TextView(context);
        int sz = (int) (28 * d);
        tv.setLayoutParams(new LayoutParams(sz, sz));
        tv.setText(text);
        tv.setTextSize(18);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setGravity(Gravity.CENTER);
        tv.setTextColor(Color.WHITE);
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);
        bg.setColor(Color.argb(45, 255, 255, 255));
        tv.setBackground(bg);
        tv.setClickable(true);
        tv.setFocusable(true);
        return tv;
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent ev) {
        if (!isExpanded) return super.onInterceptTouchEvent(ev);
        float d = getResources().getDisplayMetrics().density;
        if (ev.getAction() == MotionEvent.ACTION_DOWN) {
            swipeStartX = ev.getX();
            swipeStartY = ev.getY();
        } else if (ev.getAction() == MotionEvent.ACTION_MOVE) {
            float dx = ev.getX() - swipeStartX;
            float dy = ev.getY() - swipeStartY;
            // Horizontal swipe to change month
            if (Math.abs(dx) > 48 * d && Math.abs(dx) > Math.abs(dy)) {
                getParent().requestDisallowInterceptTouchEvent(true);
                return true;
            }
            // Pull up gesture on calendar to collapse
            if (dy < -55 * d && Math.abs(dy) > Math.abs(dx) * 1.4f) {
                getParent().requestDisallowInterceptTouchEvent(true);
                return true;
            }
        }
        return super.onInterceptTouchEvent(ev);
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouchEvent(MotionEvent ev) {
        if (!isExpanded) return super.onTouchEvent(ev);
        float d = getResources().getDisplayMetrics().density;
        if (ev.getAction() == MotionEvent.ACTION_UP) {
            float dx = ev.getX() - swipeStartX;
            float dy = ev.getY() - swipeStartY;
            if (Math.abs(dx) > 48 * d && Math.abs(dx) > Math.abs(dy)) {
                if (dx > 0) {
                    displayedMonth = displayedMonth.minusMonths(1);
                } else {
                    displayedMonth = displayedMonth.plusMonths(1);
                }
                rebuildGrid();
                return true;
            } else if (dy < -55 * d && Math.abs(dy) > Math.abs(dx)) {
                setExpanded(false, true);
                return true;
            }
        }
        return true;
    }

    public void configure(int accentColor, List<String> completedList, List<String> restList,
                          LocalDate initialAnchorDate, boolean initiallyExpanded,
                          OnDayInteractionListener listener, OnExpandToggleListener toggleListener) {
        this.accentColor = accentColor;
        this.completedDates = completedList != null ? new HashSet<>(completedList) : new HashSet<>();
        this.restDates = restList != null ? new HashSet<>(restList) : new HashSet<>();
        this.listener = listener;
        this.expandToggleListener = toggleListener;
        if (initialAnchorDate != null) {
            this.displayedMonth = YearMonth.from(initialAnchorDate);
        }
        rebuildGrid();
        this.isExpanded = initiallyExpanded;
        calendarContentBox.setVisibility(initiallyExpanded ? VISIBLE : GONE);
    }

    private void rebuildGrid() {
        Context context = getContext();
        float d = getResources().getDisplayMetrics().density;
        tvMonthTitle.setText("Tháng " + displayedMonth.getMonthValue() + "/" + displayedMonth.getYear());
        gridContainer.removeAllViews();

        LocalDate today = DateTimeManager.getCurrentVietnamDate();
        LocalDate firstDay = displayedMonth.atDay(1);
        int leadingBlanks = firstDay.getDayOfWeek().getValue() - 1;
        int daysInMonth = displayedMonth.lengthOfMonth();
        int totalSlots = leadingBlanks + daysInMonth;
        int rows = (int) Math.ceil(totalSlots / 7.0);

        int dayNum = 1;
        for (int r = 0; r < rows; r++) {
            LinearLayout row = new LinearLayout(context);
            row.setOrientation(HORIZONTAL);
            row.setWeightSum(7);
            LayoutParams rLp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
            rLp.bottomMargin = (int) (4 * d);
            row.setLayoutParams(rLp);

            for (int c = 0; c < 7; c++) {
                int slot = r * 7 + c;
                if (slot < leadingBlanks || dayNum > daysInMonth) {
                    View spacer = new View(context);
                    spacer.setLayoutParams(new LayoutParams(0, (int) (28 * d), 1f));
                    row.addView(spacer);
                } else {
                    final LocalDate cellDate = displayedMonth.atDay(dayNum);
                    String iso = DateTimeManager.getIsoDate(cellDate);
                    final boolean isDone = completedDates.contains(iso);
                    final boolean isRest = restDates.contains(iso);
                    final boolean isToday = cellDate.equals(today);

                    TextView cell = createDayCell(context, dayNum, isDone, isRest, isToday, d);
                    attachDayInteractions(cell, cellDate, isDone, isRest);
                    row.addView(cell);
                    dayNum++;
                }
            }
            gridContainer.addView(row);
        }
    }

    private TextView createDayCell(Context context, int dayNum, boolean isDone, boolean isRest, boolean isToday, float d) {
        TextView tv = new TextView(context);
        LayoutParams lp = new LayoutParams(0, (int) (28 * d), 1f);
        int m = (int) (2 * d);
        lp.setMargins(m, 0, m, 0);
        tv.setLayoutParams(lp);
        tv.setText(String.valueOf(dayNum));
        tv.setTextSize(10.5f);
        tv.setGravity(Gravity.CENTER);
        tv.setTypeface(null, (isDone || isToday) ? Typeface.BOLD : Typeface.NORMAL);

        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(6 * d);
        if (isDone) {
            bg.setColor(Color.WHITE);
            tv.setTextColor(accentColor);
        } else if (isRest) {
            bg.setColor(Color.argb(120, 147, 197, 253));
            tv.setTextColor(Color.WHITE);
        } else {
            bg.setColor(Color.argb(48, 255, 255, 255));
            tv.setTextColor(Color.argb(225, 255, 255, 255));
        }

        if (isToday) {
            bg.setStroke((int) (2f * d), Color.parseColor("#FDE047"));
        }

        tv.setBackground(bg);
        tv.setClickable(true);
        tv.setFocusable(true);
        return tv;
    }

    @SuppressLint("ClickableViewAccessibility")
    private void attachDayInteractions(TextView cell, LocalDate date, boolean isDone, boolean isRest) {
        GestureDetector detector = new GestureDetector(getContext(), new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onDown(MotionEvent e) {
                return true;
            }

            @Override
            public boolean onSingleTapConfirmed(MotionEvent e) {
                if (listener != null) {
                    listener.onDayPreview(date, cell, isDone, isRest);
                }
                return true;
            }

            @Override
            public boolean onDoubleTap(MotionEvent e) {
                if (listener != null) {
                    listener.onDayDoubleTap(date, isDone, isRest);
                }
                return true;
            }
        });

        cell.setOnTouchListener((v, event) -> detector.onTouchEvent(event));

        cell.setOnHoverListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_HOVER_ENTER && listener != null) {
                listener.onDayPreview(date, cell, isDone, isRest);
                return true;
            }
            return false;
        });
    }
}

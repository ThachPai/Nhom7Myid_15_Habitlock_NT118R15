package com.example.habitlock.ui.views;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;
import com.example.habitlock.utils.DateTimeManager;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Custom Grit-style inline progress visualizer supporting:
 * - "grid": 28-day heatmap grid
 * - "bar": 7-day bar chart
 * - "line": 7-day smooth line & area chart
 * - "circle": 7-day circle checkmark pills (T2..CN)
 */
public class HabitProgressMiniView extends View {

    private String mode = "circle";
    private int accentColor = Color.parseColor("#0D9488");
    private Set<String> completedDates = new HashSet<>();
    private LocalDate anchorDate = DateTimeManager.getCurrentVietnamDate();

    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mutedPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public HabitProgressMiniView(Context context) {
        super(context);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setFakeBoldText(true);
    }

    public void configure(String mode, int accentColor, List<String> completedList, LocalDate anchorDate) {
        this.mode = mode != null ? mode : "circle";
        this.accentColor = accentColor;
        this.completedDates = completedList != null ? new HashSet<>(completedList) : new HashSet<>();
        this.anchorDate = anchorDate != null ? anchorDate : DateTimeManager.getCurrentVietnamDate();
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;

        float density = getResources().getDisplayMetrics().density;
        fillPaint.setStyle(Paint.Style.FILL);
        fillPaint.setColor(Color.WHITE);

        mutedPaint.setStyle(Paint.Style.FILL);
        mutedPaint.setColor(Color.argb(65, 255, 255, 255));

        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeWidth(2.2f * density);
        strokePaint.setColor(Color.WHITE);

        switch (mode) {
            case "grid":
                drawGrid(canvas, w, h, density);
                break;
            case "bar":
                drawBars(canvas, w, h, density);
                break;
            case "line":
                drawLine(canvas, w, h, density);
                break;
            case "circle":
            default:
                drawCircles(canvas, w, h, density);
                break;
        }
    }

    private void drawCircles(Canvas canvas, float w, float h, float density) {
        int count = 7;
        float slotW = w / count;
        float radius = Math.min(slotW * 0.34f, h * 0.28f);
        float labelY = h * 0.26f;
        float circleY = h * 0.68f;

        textPaint.setTextSize(10f * density);
        for (int i = 0; i < count; i++) {
            LocalDate d = anchorDate.minusDays(count - 1 - i);
            String iso = DateTimeManager.getIsoDate(d);
            boolean done = completedDates.contains(iso);
            float cx = slotW * i + slotW / 2f;

            textPaint.setColor(Color.argb(215, 255, 255, 255));
            canvas.drawText(DateTimeManager.getShortWeekdayVi(d.getDayOfWeek()), cx, labelY, textPaint);

            canvas.drawCircle(cx, circleY, radius, done ? fillPaint : mutedPaint);
            if (done) {
                textPaint.setColor(accentColor);
                textPaint.setTextSize(11f * density);
                canvas.drawText("✓", cx, circleY + 4f * density, textPaint);
                textPaint.setTextSize(10f * density);
            }
        }
    }

    private void drawBars(Canvas canvas, float w, float h, float density) {
        int count = 7;
        float slotW = w / count;
        float barW = slotW * 0.44f;
        float bottomY = h - 14f * density;
        float maxBarH = Math.max(10f * density, bottomY - 6f * density);
        textPaint.setTextSize(9.5f * density);
        textPaint.setColor(Color.argb(210, 255, 255, 255));

        for (int i = 0; i < count; i++) {
            LocalDate d = anchorDate.minusDays(count - 1 - i);
            boolean done = completedDates.contains(DateTimeManager.getIsoDate(d));
            float cx = slotW * i + slotW / 2f;
            float left = cx - barW / 2f;
            float right = cx + barW / 2f;
            float barH = done ? maxBarH : maxBarH * 0.24f;
            RectF rect = new RectF(left, bottomY - barH, right, bottomY);
            canvas.drawRoundRect(rect, 4f * density, 4f * density, done ? fillPaint : mutedPaint);
            canvas.drawText(String.valueOf(d.getDayOfMonth()), cx, h - 2f * density, textPaint);
        }
    }

    private void drawLine(Canvas canvas, float w, float h, float density) {
        int count = 7;
        float slotW = w / count;
        float topY = 8f * density;
        float bottomY = h - 14f * density;
        Path linePath = new Path();
        Path areaPath = new Path();
        textPaint.setTextSize(9.5f * density);
        textPaint.setColor(Color.argb(210, 255, 255, 255));

        for (int i = 0; i < count; i++) {
            LocalDate d = anchorDate.minusDays(count - 1 - i);
            boolean done = completedDates.contains(DateTimeManager.getIsoDate(d));
            float cx = slotW * i + slotW / 2f;
            float cy = done ? topY + 4f * density : bottomY - 6f * density;

            if (i == 0) {
                linePath.moveTo(cx, cy);
                areaPath.moveTo(cx, bottomY);
                areaPath.lineTo(cx, cy);
            } else {
                linePath.lineTo(cx, cy);
                areaPath.lineTo(cx, cy);
            }
            if (i == count - 1) {
                areaPath.lineTo(cx, bottomY);
                areaPath.close();
            }
            canvas.drawText(String.valueOf(d.getDayOfMonth()), cx, h - 2f * density, textPaint);
        }

        canvas.drawPath(areaPath, mutedPaint);
        canvas.drawPath(linePath, strokePaint);
        for (int i = 0; i < count; i++) {
            LocalDate d = anchorDate.minusDays(count - 1 - i);
            boolean done = completedDates.contains(DateTimeManager.getIsoDate(d));
            float cx = slotW * i + slotW / 2f;
            float cy = done ? topY + 4f * density : bottomY - 6f * density;
            canvas.drawCircle(cx, cy, 3.5f * density, fillPaint);
        }
    }

    private void drawGrid(Canvas canvas, float w, float h, float density) {
        int cols = 14;
        int rows = 3;
        float gap = 3f * density;
        float cellW = (w - gap * (cols - 1)) / cols;
        float cellH = (h - gap * (rows - 1)) / rows;
        float size = Math.min(cellW, cellH);
        float startX = (w - (size * cols + gap * (cols - 1))) / 2f;
        float startY = (h - (size * rows + gap * (rows - 1))) / 2f;

        int total = cols * rows;
        int idx = 0;
        for (int c = 0; c < cols; c++) {
            for (int r = 0; r < rows; r++) {
                int daysAgo = total - 1 - idx;
                LocalDate d = anchorDate.minusDays(daysAgo);
                boolean done = completedDates.contains(DateTimeManager.getIsoDate(d));
                float left = startX + c * (size + gap);
                float top = startY + r * (size + gap);
                RectF rect = new RectF(left, top, left + size, top + size);
                canvas.drawRoundRect(rect, 2.5f * density, 2.5f * density, done ? fillPaint : mutedPaint);
                idx++;
            }
        }
    }
}

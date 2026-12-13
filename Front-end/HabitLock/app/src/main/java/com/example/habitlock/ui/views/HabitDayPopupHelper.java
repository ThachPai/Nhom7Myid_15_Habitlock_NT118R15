package com.example.habitlock.ui.views;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.TextView;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import com.example.habitlock.R;
import com.example.habitlock.data.model.DailyProofRecord;
import com.example.habitlock.data.model.Habit;
import com.example.habitlock.utils.DateTimeManager;
import com.example.habitlock.utils.HabitLocalStore;
import java.io.File;
import java.time.LocalDate;
import java.util.Locale;

/**
 * Displays:
 * 1) A compact floating mini-box on single-tap / hover (short date e.g. "9/12/26" + status + thumbnail).
 * 2) A full daily evidence dialog on double-tap of a completed day cell (with full-size uploaded image).
 */
public class HabitDayPopupHelper {

    private static PopupWindow activePopup;

    public static void dismissActivePopup() {
        if (activePopup != null && activePopup.isShowing()) {
            try {
                activePopup.dismiss();
            } catch (Exception ignored) {}
        }
        activePopup = null;
    }

    public static String formatShortDate(LocalDate date) {
        int yy = date.getYear() % 100;
        return String.format(Locale.US, "%d/%d/%02d", date.getDayOfMonth(), date.getMonthValue(), yy);
    }

    public static void showCompactPreview(Context context, View anchor, Habit habit, LocalDate date,
                                          boolean isDone, boolean isRest, HabitLocalStore localStore) {
        dismissActivePopup();
        float d = context.getResources().getDisplayMetrics().density;
        String iso = DateTimeManager.getIsoDate(date);
        DailyProofRecord proof = localStore.getDailyProofRecord(String.valueOf(habit.getId()), iso);

        LinearLayout box = new LinearLayout(context);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (12 * d);
        box.setPadding(pad, (int) (10 * d), pad, (int) (10 * d));

        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(14 * d);
        bg.setColor(ContextCompat.getColor(context, R.color.card_background));
        bg.setStroke((int) (1.2f * d), ContextCompat.getColor(context, R.color.border_color));
        box.setBackground(bg);
        box.setElevation(10 * d);

        // Date header (e.g. "9/12/26 · Đã hoàn thành")
        TextView tvDate = new TextView(context);
        String statusBadge = isDone ? "✓ Đã làm" : (isRest ? "🏖️ Ngày nghỉ" : "○ Chưa làm");
        tvDate.setText(formatShortDate(date) + "  ·  " + statusBadge);
        tvDate.setTextSize(12.5f);
        tvDate.setTypeface(null, Typeface.BOLD);
        tvDate.setTextColor(ContextCompat.getColor(context,
                isDone ? R.color.success_green : (isRest ? R.color.rest_blue : R.color.text_primary)));
        box.addView(tvDate);

        // Method & time info
        if (isDone) {
            TextView tvInfo = new TextView(context);
            StringBuilder sb = new StringBuilder();
            if (proof != null) {
                sb.append(proof.getMethodLabelVi());
                if (proof.completedTime != null && !proof.completedTime.isEmpty()) {
                    sb.append(" · ").append(proof.completedTime);
                }
            } else {
                sb.append("Hoàn thành ").append(Habit.formatNumber(habit.getEffectiveTarget()))
                        .append(" ").append(habit.getUnit());
            }
            tvInfo.setText(sb.toString());
            tvInfo.setTextSize(11);
            tvInfo.setTextColor(ContextCompat.getColor(context, R.color.text_secondary));
            tvInfo.setPadding(0, (int) (3 * d), 0, 0);
            box.addView(tvInfo);

            // Small thumbnail preview if user uploaded a photo on that day
            Bitmap thumb = loadBitmap(proof != null ? proof.imagePath : null, 240);
            if (thumb != null) {
                ImageView iv = new ImageView(context);
                LinearLayout.LayoutParams ivLp = new LinearLayout.LayoutParams((int) (150 * d), (int) (96 * d));
                ivLp.topMargin = (int) (6 * d);
                iv.setLayoutParams(ivLp);
                iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                iv.setImageBitmap(thumb);
                box.addView(iv);
            }

            TextView tvHint = new TextView(context);
            tvHint.setText("Nhấn đúp ô để xem chi tiết");
            tvHint.setTextSize(10);
            tvHint.setTextColor(ContextCompat.getColor(context, R.color.primary_teal));
            tvHint.setPadding(0, (int) (5 * d), 0, 0);
            box.addView(tvHint);
        }

        PopupWindow popup = new PopupWindow(
                box,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                false
        );
        popup.setOutsideTouchable(true);
        popup.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        popup.setElevation(10 * d);

        box.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED);
        int popupH = box.getMeasuredHeight();
        int yOff = -(anchor.getHeight() + popupH + (int) (6 * d));
        try {
            popup.showAsDropDown(anchor, -(int) (30 * d), yOff, Gravity.START);
            activePopup = popup;
        } catch (Exception ignored) {}
    }

    public static void showFullDayDetailDialog(Context context, Habit habit, LocalDate date,
                                               boolean isDone, boolean isRest, HabitLocalStore localStore) {
        dismissActivePopup();
        if (!isDone) {
            return;
        }
        float d = context.getResources().getDisplayMetrics().density;
        String iso = DateTimeManager.getIsoDate(date);
        DailyProofRecord proof = localStore.getDailyProofRecord(String.valueOf(habit.getId()), iso);

        LinearLayout container = new LinearLayout(context);
        container.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (20 * d);
        container.setPadding(pad, (int) (14 * d), pad, (int) (10 * d));

        TextView tvSub = new TextView(context);
        tvSub.setText(DateTimeManager.getFormattedDateForDisplay(date) + " (" + formatShortDate(date) + ")");
        tvSub.setTextSize(13);
        tvSub.setTypeface(null, Typeface.BOLD);
        tvSub.setTextColor(ContextCompat.getColor(context, R.color.primary_teal));
        container.addView(tvSub);

        TextView tvMeta = new TextView(context);
        String methodTxt = proof != null ? proof.getMethodLabelVi() : "Tích thủ công";
        String timeTxt = (proof != null && proof.completedTime != null && !proof.completedTime.isEmpty())
                ? (" lúc " + proof.completedTime) : "";
        tvMeta.setText("Trạng thái: ✓ Đã hoàn thành" + timeTxt
                + "\nHình thức: " + methodTxt
                + "\nMục tiêu đạt: " + Habit.formatNumber(habit.getEffectiveTarget()) + " " + habit.getUnit());
        tvMeta.setTextSize(13.5f);
        tvMeta.setTextColor(ContextCompat.getColor(context, R.color.text_primary));
        tvMeta.setPadding(0, (int) (10 * d), 0, (int) (10 * d));
        container.addView(tvMeta);

        Bitmap fullImg = loadBitmap(proof != null ? proof.imagePath : null, 900);
        if (fullImg != null) {
            TextView tvPhotoLabel = new TextView(context);
            tvPhotoLabel.setText("Ảnh bằng chứng đã tải lên:");
            tvPhotoLabel.setTextSize(12);
            tvPhotoLabel.setTypeface(null, Typeface.BOLD);
            tvPhotoLabel.setTextColor(ContextCompat.getColor(context, R.color.text_secondary));
            tvPhotoLabel.setPadding(0, 0, 0, (int) (6 * d));
            container.addView(tvPhotoLabel);

            ImageView iv = new ImageView(context);
            LinearLayout.LayoutParams ivLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, (int) (240 * d));
            iv.setLayoutParams(ivLp);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setImageBitmap(fullImg);
            container.addView(iv);
        } else {
            TextView tvNoPhoto = new TextView(context);
            tvNoPhoto.setText("(Không có ảnh đính kèm cho ngày này)");
            tvNoPhoto.setTextSize(12);
            tvNoPhoto.setTextColor(ContextCompat.getColor(context, R.color.text_secondary));
            container.addView(tvNoPhoto);
        }

        new AlertDialog.Builder(context)
                .setTitle(habit.getIcon() + " " + habit.getName())
                .setView(container)
                .setPositiveButton("Đóng", null)
                .show();
    }

    private static Bitmap loadBitmap(String path, int reqMaxDim) {
        if (path == null || path.isEmpty()) return null;
        File f = new File(path);
        if (!f.exists()) return null;
        try {
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(path, opts);
            int sample = 1;
            while (opts.outWidth / sample > reqMaxDim || opts.outHeight / sample > reqMaxDim) {
                sample *= 2;
            }
            BitmapFactory.Options decodeOpts = new BitmapFactory.Options();
            decodeOpts.inSampleSize = sample;
            return BitmapFactory.decodeFile(path, decodeOpts);
        } catch (Exception e) {
            return null;
        }
    }
}

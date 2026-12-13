package com.example.habitlock.utils;

import android.app.Activity;
import android.content.Intent;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import com.example.habitlock.R;
import com.example.habitlock.ui.habit.HabitTemplatesActivity;
import com.example.habitlock.ui.main.AnalyticsActivity;
import com.example.habitlock.ui.main.CalendarActivity;
import com.example.habitlock.ui.main.HomeActivity;
import com.example.habitlock.ui.main.SettingsActivity;

public class BottomNavHelper {

    public static void setupBottomNav(Activity activity) {
        View navHome = activity.findViewById(R.id.navHome);
        View navAnalytics = activity.findViewById(R.id.navAnalytics);
        View navCalendar = activity.findViewById(R.id.navCalendar);
        View navSettings = activity.findViewById(R.id.navSettings);
        View fabAdd = activity.findViewById(R.id.fabAdd);

        int activeTeal = ContextCompat.getColor(activity, R.color.primary_teal);

        View bgHome = activity.findViewById(R.id.bgHome);
        View bgAnalytics = activity.findViewById(R.id.bgAnalytics);
        View bgCalendar = activity.findViewById(R.id.bgCalendar);
        View bgSettings = activity.findViewById(R.id.bgSettings);

        ImageView iconHome = activity.findViewById(R.id.iconHome);
        ImageView iconAnalytics = activity.findViewById(R.id.iconAnalytics);
        ImageView iconCalendar = activity.findViewById(R.id.iconCalendar);
        ImageView iconSettings = activity.findViewById(R.id.iconSettings);

        TextView textHome = activity.findViewById(R.id.textHome);
        TextView textAnalytics = activity.findViewById(R.id.textAnalytics);
        TextView textCalendar = activity.findViewById(R.id.textCalendar);
        TextView textSettings = activity.findViewById(R.id.textSettings);

        if (textHome != null) textHome.setText("Thói quen");
        if (textAnalytics != null) textAnalytics.setText("Thống kê");
        if (textCalendar != null) textCalendar.setText("Lịch");
        if (textSettings != null) textSettings.setText("Cài đặt");

        if (activity instanceof HomeActivity) {
            if (bgHome != null) bgHome.setBackgroundResource(R.drawable.bg_active_tab);
            if (iconHome != null) iconHome.setColorFilter(activeTeal);
            if (textHome != null) {
                textHome.setTextColor(activeTeal);
                textHome.setTypeface(null, android.graphics.Typeface.BOLD);
            }
        } else if (activity instanceof AnalyticsActivity) {
            if (bgAnalytics != null) bgAnalytics.setBackgroundResource(R.drawable.bg_active_tab);
            if (iconAnalytics != null) iconAnalytics.setColorFilter(activeTeal);
            if (textAnalytics != null) {
                textAnalytics.setTextColor(activeTeal);
                textAnalytics.setTypeface(null, android.graphics.Typeface.BOLD);
            }
        } else if (activity instanceof CalendarActivity) {
            if (bgCalendar != null) bgCalendar.setBackgroundResource(R.drawable.bg_active_tab);
            if (iconCalendar != null) iconCalendar.setColorFilter(activeTeal);
            if (textCalendar != null) {
                textCalendar.setTextColor(activeTeal);
                textCalendar.setTypeface(null, android.graphics.Typeface.BOLD);
            }
        } else if (activity instanceof SettingsActivity) {
            if (bgSettings != null) bgSettings.setBackgroundResource(R.drawable.bg_active_tab);
            if (iconSettings != null) iconSettings.setColorFilter(activeTeal);
            if (textSettings != null) {
                textSettings.setTextColor(activeTeal);
                textSettings.setTypeface(null, android.graphics.Typeface.BOLD);
            }
        }

        if (navHome != null) {
            navHome.setOnClickListener(v -> {
                if (!(activity instanceof HomeActivity)) {
                    activity.startActivity(new Intent(activity, HomeActivity.class));
                    activity.finish();
                }
            });
        }

        if (navAnalytics != null) {
            navAnalytics.setOnClickListener(v -> {
                if (!(activity instanceof AnalyticsActivity)) {
                    activity.startActivity(new Intent(activity, AnalyticsActivity.class));
                    activity.finish();
                }
            });
        }

        if (navCalendar != null) {
            navCalendar.setOnClickListener(v -> {
                if (!(activity instanceof CalendarActivity)) {
                    activity.startActivity(new Intent(activity, CalendarActivity.class));
                    activity.finish();
                }
            });
        }

        if (navSettings != null) {
            navSettings.setOnClickListener(v -> {
                if (!(activity instanceof SettingsActivity)) {
                    activity.startActivity(new Intent(activity, SettingsActivity.class));
                    activity.finish();
                }
            });
        }

        if (fabAdd != null) {
            fabAdd.setOnClickListener(v -> {
                activity.startActivity(new Intent(activity, HabitTemplatesActivity.class));
            });
        }
    }
}

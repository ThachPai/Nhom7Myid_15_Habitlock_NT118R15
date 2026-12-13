package com.example.habitlock.ui.main;

import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.example.habitlock.R;
import java.util.List;

public class CalendarAdapter extends RecyclerView.Adapter<CalendarAdapter.CalendarViewHolder> {

    private final List<CalendarDay> days;
    private final OnDateClickListener listener;

    public interface OnDateClickListener {
        void onDateClick(CalendarDay day);
    }

    public CalendarAdapter(List<CalendarDay> days, OnDateClickListener listener) {
        this.days = days;
        this.listener = listener;
    }

    @NonNull
    @Override
    public CalendarViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_calendar_day, parent, false);
        return new CalendarViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CalendarViewHolder holder, int position) {
        holder.bind(days.get(position), listener);
    }

    @Override
    public int getItemCount() {
        return days.size();
    }

    static class CalendarViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvDayNumber;
        private final View cellContainer;

        public CalendarViewHolder(@NonNull View itemView) {
            super(itemView);
            cellContainer = itemView.findViewById(R.id.cellContainer);
            tvDayNumber = itemView.findViewById(R.id.tvDayNumber);
        }

        public void bind(CalendarDay day, OnDateClickListener listener) {
            tvDayNumber.setText(String.valueOf(day.getDate().getDayOfMonth()));
            float density = tvDayNumber.getResources().getDisplayMetrics().density;

            if (day.isSelected()) {
                tvDayNumber.setBackgroundResource(R.drawable.bg_selected_day);
                tvDayNumber.setTextColor(Color.WHITE);
                tvDayNumber.setTypeface(null, Typeface.BOLD);
            } else if (day.isRestDay()) {
                GradientDrawable bg = new GradientDrawable();
                bg.setShape(GradientDrawable.OVAL);
                bg.setColor(Color.argb(45, 59, 130, 246));
                tvDayNumber.setBackground(bg);
                tvDayNumber.setTextColor(ContextCompat.getColor(tvDayNumber.getContext(), R.color.rest_blue));
                tvDayNumber.setTypeface(null, Typeface.BOLD);
            } else if (day.getCompletionPercent() >= 100) {
                GradientDrawable bg = new GradientDrawable();
                bg.setShape(GradientDrawable.OVAL);
                bg.setColor(Color.argb(65, 16, 185, 129));
                tvDayNumber.setBackground(bg);
                tvDayNumber.setTextColor(ContextCompat.getColor(tvDayNumber.getContext(), R.color.success_green));
                tvDayNumber.setTypeface(null, Typeface.BOLD);
            } else if (day.getCompletionPercent() > 0) {
                GradientDrawable bg = new GradientDrawable();
                bg.setShape(GradientDrawable.OVAL);
                bg.setColor(Color.argb(50, 249, 115, 22));
                tvDayNumber.setBackground(bg);
                tvDayNumber.setTextColor(ContextCompat.getColor(tvDayNumber.getContext(), R.color.streak_orange));
                tvDayNumber.setTypeface(null, Typeface.BOLD);
            } else if (day.isToday()) {
                GradientDrawable bg = new GradientDrawable();
                bg.setShape(GradientDrawable.OVAL);
                bg.setStroke((int) (1.5f * density), ContextCompat.getColor(tvDayNumber.getContext(), R.color.primary_teal));
                tvDayNumber.setBackground(bg);
                tvDayNumber.setTextColor(ContextCompat.getColor(tvDayNumber.getContext(), R.color.primary_teal));
                tvDayNumber.setTypeface(null, Typeface.BOLD);
            } else {
                tvDayNumber.setBackground(null);
                tvDayNumber.setTextColor(ContextCompat.getColor(tvDayNumber.getContext(),
                        day.isCurrentMonth() ? R.color.text_primary : R.color.text_hint));
                tvDayNumber.setTypeface(null, Typeface.NORMAL);
            }

            cellContainer.setOnClickListener(v -> {
                if (listener != null) listener.onDateClick(day);
            });
        }
    }
}

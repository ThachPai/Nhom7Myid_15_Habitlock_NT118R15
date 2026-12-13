package com.example.habitlock.ui.habit;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import com.example.habitlock.R;
import com.example.habitlock.data.model.Habit;
import com.example.habitlock.data.model.HabitTemplate;
import com.example.habitlock.data.model.HabitTemplateRepository;
import com.example.habitlock.ui.base.BaseActivity;
import com.example.habitlock.ui.blueprint.HabitBlueprintActivity;
import java.util.List;
import java.util.Locale;

public class HabitTemplatesActivity extends BaseActivity {

    private String selectedCategory = "good";
    private String query = "";
    private TextView tabGood, tabHealth, tabBad, tabTodo, tvCustomHabitLabel;
    private LinearLayout containerTemplates;
    private List<HabitTemplate> allTemplates;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_habit_templates);

        allTemplates = HabitTemplateRepository.getAllTemplates();

        TextView btnClose = findViewById(R.id.btnClose);
        tabGood = findViewById(R.id.tabGood);
        tabHealth = findViewById(R.id.tabHealth);
        tabBad = findViewById(R.id.tabBad);
        tabTodo = findViewById(R.id.tabTodo);
        tvCustomHabitLabel = findViewById(R.id.tvCustomHabitLabel);
        containerTemplates = findViewById(R.id.containerTemplates);
        CardView cardCreateCustom = findViewById(R.id.cardCreateCustom);
        CardView cardOpenBlueprint = findViewById(R.id.cardOpenBlueprint);
        EditText etSearchTemplates = findViewById(R.id.etSearchTemplates);

        btnClose.setOnClickListener(v -> finish());
        tabGood.setOnClickListener(v -> selectTab("good"));
        tabHealth.setOnClickListener(v -> selectTab("health"));
        tabBad.setOnClickListener(v -> selectTab("bad"));
        tabTodo.setOnClickListener(v -> selectTab("todo"));

        cardCreateCustom.setOnClickListener(v -> {
            Intent intent = new Intent(this, CreateHabitActivity.class);
            intent.putExtra("preset_category", selectedCategory);
            startActivity(intent);
            finish();
        });

        cardOpenBlueprint.setOnClickListener(v -> {
            startActivity(new Intent(this, HabitBlueprintActivity.class));
            finish();
        });

        etSearchTemplates.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                query = s != null ? s.toString().trim().toLowerCase(Locale.ROOT) : "";
                renderTemplates();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        selectTab("good");
    }

    private void selectTab(String category) {
        selectedCategory = category;
        styleTab(tabGood, "good".equals(category));
        styleTab(tabHealth, "health".equals(category));
        styleTab(tabBad, "bad".equals(category));
        styleTab(tabTodo, "todo".equals(category));

        if ("todo".equals(category)) {
            tvCustomHabitLabel.setText("Tạo việc cần làm tùy chỉnh");
        } else {
            tvCustomHabitLabel.setText("Tạo thói quen tùy chỉnh");
        }
        renderTemplates();
    }

    private void styleTab(TextView tab, boolean active) {
        if (active) {
            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(10 * getResources().getDisplayMetrics().density);
            bg.setColor(ContextCompat.getColor(this, R.color.primary_teal));
            tab.setBackground(bg);
            tab.setTextColor(Color.WHITE);
        } else {
            tab.setBackground(null);
            tab.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
        }
    }

    private void renderTemplates() {
        containerTemplates.removeAllViews();
        float d = getResources().getDisplayMetrics().density;
        String lastSection = "";

        for (HabitTemplate t : allTemplates) {
            if (!t.category.equals(selectedCategory)) continue;
            if (!query.isEmpty() && !t.name.toLowerCase(Locale.ROOT).contains(query)
                    && !t.description.toLowerCase(Locale.ROOT).contains(query)) {
                continue;
            }

            if (!t.section.equals(lastSection)) {
                lastSection = t.section;
                TextView tvSec = new TextView(this);
                tvSec.setText(lastSection);
                tvSec.setTextSize(13);
                tvSec.setTypeface(null, Typeface.BOLD);
                tvSec.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
                tvSec.setPadding(4, (int) (10 * d), 0, (int) (6 * d));
                containerTemplates.addView(tvSec);
            }

            CardView card = new CardView(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, 0, (int) (8 * d));
            card.setLayoutParams(lp);
            card.setRadius(14 * d);
            card.setCardElevation(1 * d);
            card.setCardBackgroundColor(ContextCompat.getColor(this, R.color.card_background));
            card.setClickable(true);
            card.setFocusable(true);

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            int pad = (int) (12 * d);
            row.setPadding(pad, pad, pad, pad);

            TextView tvIcon = new TextView(this);
            int iconSz = (int) (40 * d);
            tvIcon.setLayoutParams(new LinearLayout.LayoutParams(iconSz, iconSz));
            tvIcon.setText(t.icon);
            tvIcon.setTextSize(20);
            tvIcon.setGravity(Gravity.CENTER);
            GradientDrawable iconBg = new GradientDrawable();
            iconBg.setShape(GradientDrawable.OVAL);
            try {
                int c = Color.parseColor(t.color);
                iconBg.setColor(Color.argb(38, Color.red(c), Color.green(c), Color.blue(c)));
            } catch (Exception e) {
                iconBg.setColor(ContextCompat.getColor(this, R.color.surface_variant));
            }
            tvIcon.setBackground(iconBg);

            LinearLayout col = new LinearLayout(this);
            LinearLayout.LayoutParams colLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            colLp.setMargins((int) (12 * d), 0, (int) (8 * d), 0);
            col.setLayoutParams(colLp);
            col.setOrientation(LinearLayout.VERTICAL);

            TextView tvName = new TextView(this);
            tvName.setText(t.name);
            tvName.setTextSize(15);
            tvName.setTypeface(null, Typeface.BOLD);
            tvName.setTextColor(ContextCompat.getColor(this, R.color.text_primary));

            TextView tvDesc = new TextView(this);
            String goalTxt = "Mục tiêu: " + Habit.formatNumber(t.targetValue) + " " + t.unit;
            if (!"none".equals(t.proofType)) {
                goalTxt += " · " + ("qr".equals(t.proofType) ? "📱 QR" : "🖼️ Upload ảnh");
            }
            tvDesc.setText(goalTxt + " — " + t.description);
            tvDesc.setTextSize(12);
            tvDesc.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));

            col.addView(tvName);
            col.addView(tvDesc);

            TextView tvArrow = new TextView(this);
            tvArrow.setText("›");
            tvArrow.setTextSize(20);
            tvArrow.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));

            row.addView(tvIcon);
            row.addView(col);
            row.addView(tvArrow);
            card.addView(row);

            card.setOnClickListener(v -> {
                Intent intent = new Intent(HabitTemplatesActivity.this, CreateHabitActivity.class);
                intent.putExtra("habit_template", t);
                startActivity(intent);
                finish();
            });

            containerTemplates.addView(card);
        }
    }
}

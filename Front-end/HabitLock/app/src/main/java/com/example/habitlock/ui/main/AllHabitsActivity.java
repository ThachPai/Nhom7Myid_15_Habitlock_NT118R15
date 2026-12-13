package com.example.habitlock.ui.main;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import androidx.appcompat.app.AppCompatActivity;
import com.example.habitlock.R;
import com.example.habitlock.ui.habit.CreateHabitActivity;
import com.example.habitlock.utils.BottomNavHelper;

public class AllHabitsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_all_habits);

        BottomNavHelper.setupBottomNav(this);

        Button btnAddTop = findViewById(R.id.btnAddHabitTop);
        if (btnAddTop != null) {
            btnAddTop.setOnClickListener(v -> {
                startActivity(new Intent(AllHabitsActivity.this, CreateHabitActivity.class));
            });
        }
    }
}

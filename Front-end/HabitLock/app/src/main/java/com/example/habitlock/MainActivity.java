package com.example.habitlock;

import android.content.Intent;
import android.os.Bundle;
import com.example.habitlock.ui.auth.OnboardingActivity;
import com.example.habitlock.ui.base.BaseActivity;
import com.example.habitlock.ui.main.HomeActivity;

public class MainActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        String token = getSessionManager().getToken();
        if (token != null && !token.trim().isEmpty()) {
            startActivity(new Intent(this, HomeActivity.class));
        } else {
            startActivity(new Intent(this, OnboardingActivity.class));
        }
        finish();
    }
}

package com.example.habitlock.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import com.example.habitlock.R;
import com.example.habitlock.ui.base.BaseActivity;
import com.example.habitlock.ui.main.HomeActivity;

public class OnboardingActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_onboarding);

        TextView tvSkip = findViewById(R.id.tvSkip);
        Button btnGetStarted = findViewById(R.id.btnGetStarted);
        TextView tvSignInLink = findViewById(R.id.tvSignInLink);

        tvSkip.setOnClickListener(v -> {
            String token = getSessionManager().getToken();
            Intent intent = (token != null && !token.trim().isEmpty())
                    ? new Intent(this, HomeActivity.class)
                    : new Intent(this, SignInActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });

        btnGetStarted.setOnClickListener(v -> {
            String token = getSessionManager().getToken();
            Intent intent = (token != null && !token.trim().isEmpty())
                    ? new Intent(this, HomeActivity.class)
                    : new Intent(this, CreateAccountActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });

        tvSignInLink.setOnClickListener(v ->
                startActivity(new Intent(this, SignInActivity.class)));
    }
}

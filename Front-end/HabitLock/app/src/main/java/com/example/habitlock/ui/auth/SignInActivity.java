package com.example.habitlock.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import com.example.habitlock.R;
import com.example.habitlock.data.api.RetrofitClient;
import com.example.habitlock.data.model.AuthResponse;
import com.example.habitlock.data.model.LoginRequest;
import com.example.habitlock.data.model.User;
import com.example.habitlock.ui.base.BaseActivity;
import com.example.habitlock.ui.main.HomeActivity;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class SignInActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sign_in);

        EditText etEmail = findViewById(R.id.etEmail);
        EditText etPassword = findViewById(R.id.etPassword);
        Button btnSignIn = findViewById(R.id.btnSignIn);
        TextView tvForgotPassword = findViewById(R.id.tvForgotPassword);
        TextView tvSignUpLink = findViewById(R.id.tvSignUpLink);

        btnSignIn.setOnClickListener(v -> {
            String email = etEmail.getText().toString().trim();
            String password = etPassword.getText().toString();

            if (email.isEmpty() || password.isEmpty()) {
                showToast("Vui lòng nhập email và mật khẩu");
                return;
            }

            btnSignIn.setEnabled(false);
            btnSignIn.setText("Đang đăng nhập...");

            LoginRequest request = new LoginRequest(email, password);
            RetrofitClient.getApiService().login(request).enqueue(new Callback<AuthResponse>() {
                @Override
                public void onResponse(Call<AuthResponse> call, Response<AuthResponse> response) {
                    btnSignIn.setEnabled(true);
                    btnSignIn.setText("Sign in");

                    if (response.isSuccessful() && response.body() != null) {
                        AuthResponse authResponse = response.body();
                        String token = authResponse.getToken();
                        User user = authResponse.getUser();

                        if (token != null && !token.isEmpty()) {
                            getSessionManager().clearAuthSession();
                            getSessionManager().saveToken(token);
                            int userId = user != null ? user.getId() : -1;
                            String fullName = user != null && user.getFullName() != null ? user.getFullName() : "User";
                            String serverEmail = user != null && user.getEmail() != null ? user.getEmail() : email;
                            getSessionManager().saveUserProfile(userId, fullName, serverEmail);
                        }

                        showToast("Đăng nhập thành công!");
                        startActivity(new Intent(SignInActivity.this, HomeActivity.class));
                        finishAffinity();
                    } else {
                        String errorMsg = "Đăng nhập thất bại";
                        try {
                            if (response.errorBody() != null) errorMsg = response.errorBody().string();
                        } catch (Exception ignored) {}
                        showLongToast(errorMsg);
                    }
                }

                @Override
                public void onFailure(Call<AuthResponse> call, Throwable t) {
                    btnSignIn.setEnabled(true);
                    btnSignIn.setText("Sign in");
                    showLongToast("Lỗi mạng: " + t.getMessage());
                }
            });
        });

        tvForgotPassword.setOnClickListener(v -> {
            Intent intent = new Intent(SignInActivity.this, ForgotPasswordActivity.class);
            intent.putExtra("email", etEmail.getText().toString().trim());
            startActivity(intent);
        });

        tvSignUpLink.setOnClickListener(v -> {
            startActivity(new Intent(SignInActivity.this, CreateAccountActivity.class));
            finish();
        });
    }
}

package com.example.habitlock.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import com.example.habitlock.R;
import com.example.habitlock.data.api.RetrofitClient;
import com.example.habitlock.data.model.AuthResponse;
import com.example.habitlock.data.model.RegisterRequest;
import com.example.habitlock.data.model.User;
import com.example.habitlock.ui.base.BaseActivity;
import com.example.habitlock.ui.main.HomeActivity;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class CreateAccountActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_account);

        EditText etFullName = findViewById(R.id.etFullName);
        EditText etEmail = findViewById(R.id.etEmail);
        EditText etPassword = findViewById(R.id.etPassword);
        EditText etConfirmPassword = findViewById(R.id.etConfirmPassword);
        Button btnCreateAccount = findViewById(R.id.btnCreateAccount);
        TextView tvSignInLink = findViewById(R.id.tvSignInLink);

        btnCreateAccount.setOnClickListener(v -> {
            String name = etFullName.getText().toString().trim();
            String email = etEmail.getText().toString().trim();
            String password = etPassword.getText().toString();
            String confirm = etConfirmPassword.getText().toString();

            if (name.isEmpty() || email.isEmpty() || password.isEmpty() || confirm.isEmpty()) {
                showToast("Vui lòng nhập đầy đủ thông tin");
                return;
            }
            if (!password.equals(confirm)) {
                showToast("Mật khẩu xác nhận không khớp");
                return;
            }

            btnCreateAccount.setEnabled(false);
            btnCreateAccount.setText("Đang tạo tài khoản...");

            RegisterRequest request = new RegisterRequest(name, email, password);
            RetrofitClient.getApiService().register(request).enqueue(new Callback<AuthResponse>() {
                @Override
                public void onResponse(Call<AuthResponse> call, Response<AuthResponse> response) {
                    btnCreateAccount.setEnabled(true);
                    btnCreateAccount.setText("Create account");

                    if (response.isSuccessful() && response.body() != null) {
                        AuthResponse authResponse = response.body();
                        String token = authResponse.getToken();
                        User user = authResponse.getUser();

                        if (token != null && !token.isEmpty()) {
                            getSessionManager().clearAuthSession();
                            getSessionManager().saveToken(token);
                            int userId = user != null ? user.getId() : -1;
                            String fullName = user != null && user.getFullName() != null ? user.getFullName() : name;
                            String serverEmail = user != null && user.getEmail() != null ? user.getEmail() : email;
                            getSessionManager().saveUserProfile(userId, fullName, serverEmail);
                            showToast("Tạo tài khoản thành công!");
                            startActivity(new Intent(CreateAccountActivity.this, HomeActivity.class));
                            finishAffinity();
                        } else {
                            showToast("Đăng ký thành công! Vui lòng đăng nhập.");
                            startActivity(new Intent(CreateAccountActivity.this, SignInActivity.class));
                            finish();
                        }
                    } else {
                        String errorMsg = "Đăng ký thất bại";
                        try {
                            if (response.errorBody() != null) errorMsg = response.errorBody().string();
                        } catch (Exception ignored) {}
                        showLongToast(errorMsg);
                    }
                }

                @Override
                public void onFailure(Call<AuthResponse> call, Throwable t) {
                    btnCreateAccount.setEnabled(true);
                    btnCreateAccount.setText("Create account");
                    showLongToast("Lỗi mạng: " + t.getMessage());
                }
            });
        });

        tvSignInLink.setOnClickListener(v -> {
            startActivity(new Intent(CreateAccountActivity.this, SignInActivity.class));
            finish();
        });
    }
}

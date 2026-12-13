package com.example.habitlock.ui.auth;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.example.habitlock.R;
import com.example.habitlock.data.api.RetrofitClient;
import com.example.habitlock.data.model.ForgotPasswordResponse;
import com.example.habitlock.ui.base.BaseActivity;
import java.util.HashMap;
import java.util.Map;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ForgotPasswordActivity extends BaseActivity {

    private EditText etResetEmail, etOtpCode, etNewPassword;
    private Button btnSendOtp, btnConfirmReset;
    private TextView tvOtpStatus;
    private LinearLayout layoutResetStep2;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_forgot_password);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        etResetEmail = findViewById(R.id.etResetEmail);
        etOtpCode = findViewById(R.id.etOtpCode);
        etNewPassword = findViewById(R.id.etNewPassword);
        btnSendOtp = findViewById(R.id.btnSendOtp);
        btnConfirmReset = findViewById(R.id.btnConfirmReset);
        tvOtpStatus = findViewById(R.id.tvOtpStatus);
        layoutResetStep2 = findViewById(R.id.layoutResetStep2);

        String prefillEmail = getIntent().getStringExtra("email");
        if (prefillEmail != null && !prefillEmail.isEmpty()) {
            etResetEmail.setText(prefillEmail);
        }

        btnSendOtp.setOnClickListener(v -> sendOtp());
        btnConfirmReset.setOnClickListener(v -> confirmReset());
    }

    private void sendOtp() {
        String email = etResetEmail.getText().toString().trim();
        if (email.isEmpty() || !email.contains("@")) {
            showToast("Vui lòng nhập địa chỉ Gmail hợp lệ");
            return;
        }

        btnSendOtp.setEnabled(false);
        btnSendOtp.setText("Đang gửi OTP...");

        Map<String, Object> body = new HashMap<>();
        body.put("email", email);

        RetrofitClient.getApiService().forgotPassword(body).enqueue(new Callback<ForgotPasswordResponse>() {
            @Override
            public void onResponse(Call<ForgotPasswordResponse> call, Response<ForgotPasswordResponse> response) {
                btnSendOtp.setEnabled(true);
                btnSendOtp.setText("📧 Gửi lại mã OTP");

                if (response.isSuccessful() && response.body() != null) {
                    ForgotPasswordResponse res = response.body();
                    tvOtpStatus.setVisibility(View.VISIBLE);
                    layoutResetStep2.setVisibility(View.VISIBLE);

                    if (res.getDevOtp() != null && !res.getDevOtp().isEmpty()) {
                        tvOtpStatus.setText("ℹ️ " + res.getMessage() + "\nMã OTP thử nghiệm: " + res.getDevOtp());
                        etOtpCode.setText(res.getDevOtp());
                    } else {
                        tvOtpStatus.setText("✅ " + res.getMessage() + " Vui lòng kiểm tra hộp thư Gmail (kể cả thư rác).");
                    }
                } else {
                    String err = parseErrorMessage(response.code(), response.errorBody());
                    tvOtpStatus.setVisibility(View.VISIBLE);
                    tvOtpStatus.setText("⚠️ " + err);
                    showLongToast(err);
                }
            }

            @Override
            public void onFailure(Call<ForgotPasswordResponse> call, Throwable t) {
                btnSendOtp.setEnabled(true);
                btnSendOtp.setText("📧 Gửi mã OTP về Gmail");
                showLongToast("Lỗi mạng: " + t.getMessage());
            }
        });
    }

    private void confirmReset() {
        String email = etResetEmail.getText().toString().trim();
        String otp = etOtpCode.getText().toString().trim();
        String newPass = etNewPassword.getText().toString();

        if (otp.length() != 6) {
            showToast("Vui lòng nhập đủ 6 chữ số OTP");
            return;
        }
        if (newPass.length() < 6) {
            showToast("Mật khẩu mới tối thiểu 6 ký tự");
            return;
        }

        btnConfirmReset.setEnabled(false);
        btnConfirmReset.setText("Đang cập nhật...");

        Map<String, Object> body = new HashMap<>();
        body.put("email", email);
        body.put("otp", otp);
        body.put("newPassword", newPass);

        RetrofitClient.getApiService().resetPassword(body).enqueue(new Callback<Map<String, Object>>() {
            @Override
            public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                btnConfirmReset.setEnabled(true);
                btnConfirmReset.setText("✓ Xác nhận đổi mật khẩu");

                if (response.isSuccessful()) {
                    showLongToast("🎉 Đặt lại mật khẩu thành công! Vui lòng đăng nhập bằng mật khẩu mới.");
                    finish();
                } else {
                    String err = parseErrorMessage(response.code(), response.errorBody());
                    showLongToast(err);
                }
            }

            @Override
            public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                btnConfirmReset.setEnabled(true);
                btnConfirmReset.setText("✓ Xác nhận đổi mật khẩu");
                showLongToast("Lỗi mạng: " + t.getMessage());
            }
        });
    }

    private String parseErrorMessage(int code, okhttp3.ResponseBody errorBody) {
        String raw = "";
        try {
            if (errorBody != null) raw = errorBody.string();
        } catch (Exception ignored) {}

        if (raw.contains("<!DOCTYPE html>") || raw.contains("Cannot POST")) {
            return "Server VPS chưa cập nhật Backend v2.0 (chưa có API /api/auth/forgot-password). Vui lòng upload thư mục HabitLock-Backend mới lên VPS và khởi động lại service.";
        }
        try {
            org.json.JSONObject obj = new org.json.JSONObject(raw);
            if (obj.has("message")) {
                return obj.getString("message");
            }
        } catch (Exception ignored) {}
        return raw.isEmpty() ? ("Lỗi máy chủ (HTTP " + code + ")") : raw;
    }
}

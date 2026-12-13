package com.example.habitlock.ui.profile;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import com.example.habitlock.R;
import com.example.habitlock.data.api.RetrofitClient;
import com.example.habitlock.data.model.User;
import com.example.habitlock.ui.base.BaseActivity;
import com.example.habitlock.ui.main.SettingsActivity;
import java.util.Map;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class EditProfileActivity extends BaseActivity {

    private EditText etFullName, etEmail;
    private TextView tvEditAvatarInitials, tvEditProfileName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_profile);

        TextView btnBack = findViewById(R.id.btnBack);
        Button btnSave = findViewById(R.id.btnSave);
        etFullName = findViewById(R.id.etFullName);
        etEmail = findViewById(R.id.etEmail);
        tvEditAvatarInitials = findViewById(R.id.tvEditAvatarInitials);
        tvEditProfileName = findViewById(R.id.tvEditProfileName);

        if (btnBack != null) btnBack.setOnClickListener(v -> finish());

        loadProfileData();

        if (btnSave != null) {
            btnSave.setOnClickListener(v -> {
                String newName = etFullName.getText().toString().trim();
                if (newName.isEmpty()) {
                    showToast("Họ tên không được để trống");
                    return;
                }

                btnSave.setEnabled(false);
                btnSave.setText("Đang lưu...");

                User updateReq = new User();
                updateReq.setFullName(newName);

                RetrofitClient.getApiService().updateProfile(updateReq).enqueue(new Callback<Map<String, Object>>() {
                    @Override
                    public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                        btnSave.setEnabled(true);
                        btnSave.setText("✓ Save changes");
                        if (response.isSuccessful()) {
                            getSessionManager().saveUserProfile(
                                    getSessionManager().getUserId(), newName, getSessionManager().getEmail());
                            showToast("Cập nhật hồ sơ thành công!");
                            finish();
                        } else {
                            showToast("Không thể cập nhật hồ sơ");
                        }
                    }

                    @Override
                    public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                        btnSave.setEnabled(true);
                        btnSave.setText("✓ Save changes");
                        showToast("Lỗi mạng: " + t.getMessage());
                    }
                });
            });
        }
    }

    private void loadProfileData() {
        RetrofitClient.getApiService().getProfile().enqueue(new Callback<User>() {
            @Override
            public void onResponse(Call<User> call, Response<User> response) {
                if (response.isSuccessful() && response.body() != null) {
                    User user = response.body();
                    String fullName = user.getFullName() != null ? user.getFullName() : "";
                    String email = user.getEmail() != null ? user.getEmail() : "";

                    if (etFullName != null) etFullName.setText(fullName);
                    if (etEmail != null) etEmail.setText(email);
                    if (tvEditProfileName != null) tvEditProfileName.setText(fullName);
                    if (tvEditAvatarInitials != null) tvEditAvatarInitials.setText(SettingsActivity.getInitials(fullName));
                }
            }
            @Override public void onFailure(Call<User> call, Throwable t) {}
        });
    }
}

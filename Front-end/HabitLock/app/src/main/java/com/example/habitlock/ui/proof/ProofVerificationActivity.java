package com.example.habitlock.ui.proof;

import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.util.Base64;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import com.example.habitlock.R;
import com.example.habitlock.data.api.RetrofitClient;
import com.example.habitlock.data.model.Habit;
import com.example.habitlock.data.model.HabitActionResponse;
import com.example.habitlock.data.model.ProofVerifyResponse;
import com.example.habitlock.ui.base.BaseActivity;
import com.example.habitlock.utils.DateTimeManager;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.journeyapps.barcodescanner.ScanContract;
import com.journeyapps.barcodescanner.ScanOptions;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ProofVerificationActivity extends BaseActivity {

    private Habit habit;
    private Bitmap selectedBitmap;

    private CardView cardPhotoProof, cardQrProof;
    private ImageView ivPhotoPreview, ivQrCode;
    private TextView tvProofHabitTitle, tvProofSubtitle, tvUploadStatus, tvQrSecretCode;
    private Button btnTakePhotoProof, btnPickGalleryProof, btnSubmitPhotoUpload, btnScanQr;

    private final ActivityResultLauncher<Void> takePhotoLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicturePreview(), bitmap -> {
                if (bitmap != null) {
                    onPhotoSelected(bitmap);
                } else {
                    showToast("Chưa chụp được ảnh");
                }
            });

    private final ActivityResultLauncher<String> pickGalleryLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    Bitmap bmp = decodeScaledBitmap(uri, 1080);
                    if (bmp != null) {
                        onPhotoSelected(bmp);
                    } else {
                        showToast("Không đọc được file ảnh đã chọn");
                    }
                }
            });

    private final ActivityResultLauncher<String> cameraPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    takePhotoLauncher.launch(null);
                } else {
                    showToast("Cần quyền Camera để chụp ảnh bằng chứng");
                }
            });

    private final ActivityResultLauncher<ScanOptions> qrScannerLauncher =
            registerForActivityResult(new ScanContract(), result -> {
                if (result.getContents() != null) {
                    verifyQrContent(result.getContents());
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_proof_verification);

        habit = (Habit) getIntent().getSerializableExtra("habit_obj");
        if (habit == null) {
            String id = getIntent().getStringExtra("habit_id");
            habit = getHabitLocalStore().loadHabitMetadata(id);
        }
        if (habit == null) {
            showToast("Không tìm thấy thông tin thói quen");
            finish();
            return;
        }

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        cardPhotoProof = findViewById(R.id.cardPhotoProof);
        cardQrProof = findViewById(R.id.cardQrProof);
        tvProofHabitTitle = findViewById(R.id.tvProofHabitTitle);
        tvProofSubtitle = findViewById(R.id.tvProofSubtitle);
        ivPhotoPreview = findViewById(R.id.ivPhotoPreview);
        ivQrCode = findViewById(R.id.ivQrCode);
        tvUploadStatus = findViewById(R.id.tvUploadStatus);
        tvQrSecretCode = findViewById(R.id.tvQrSecretCode);
        btnTakePhotoProof = findViewById(R.id.btnTakePhotoProof);
        btnPickGalleryProof = findViewById(R.id.btnPickGalleryProof);
        btnSubmitPhotoUpload = findViewById(R.id.btnSubmitPhotoUpload);
        btnScanQr = findViewById(R.id.btnScanQr);

        tvProofHabitTitle.setText(habit.getIcon() + " " + habit.getName());

        // Show ONLY the proof method configured on this habit
        boolean isQrMode = "qr".equals(habit.getProofType());
        if (isQrMode) {
            tvProofSubtitle.setText("Xác minh bằng mã QR");
            cardPhotoProof.setVisibility(View.GONE);
            cardQrProof.setVisibility(View.VISIBLE);

            String qrSecret = habit.getQrSecret();
            tvQrSecretCode.setText("Mã định danh: " + qrSecret);
            Bitmap qrBmp = generateQrBitmap(qrSecret, 480);
            if (qrBmp != null) ivQrCode.setImageBitmap(qrBmp);

            btnScanQr.setOnClickListener(v -> {
                ScanOptions options = new ScanOptions();
                options.setPrompt("Đưa mã QR của \"" + habit.getName() + "\" vào khung hình");
                options.setBeepEnabled(true);
                options.setOrientationLocked(false);
                qrScannerLauncher.launch(options);
            });
        } else {
            tvProofSubtitle.setText("Tải ảnh bằng chứng");
            cardPhotoProof.setVisibility(View.VISIBLE);
            cardQrProof.setVisibility(View.GONE);

            btnTakePhotoProof.setOnClickListener(v -> {
                if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                    takePhotoLauncher.launch(null);
                } else {
                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
                }
            });

            btnPickGalleryProof.setOnClickListener(v -> pickGalleryLauncher.launch("image/*"));
            btnSubmitPhotoUpload.setOnClickListener(v -> submitPhotoUpload());
        }
    }

    private void onPhotoSelected(Bitmap bitmap) {
        selectedBitmap = bitmap;
        ivPhotoPreview.setImageBitmap(bitmap);
        ivPhotoPreview.setVisibility(View.VISIBLE);
        btnSubmitPhotoUpload.setVisibility(View.VISIBLE);
        tvUploadStatus.setVisibility(View.GONE);
    }

    private void submitPhotoUpload() {
        if (selectedBitmap == null) {
            showToast("Vui lòng chụp hoặc chọn ảnh trước");
            return;
        }

        btnSubmitPhotoUpload.setEnabled(false);
        btnSubmitPhotoUpload.setText("Đang lưu ảnh bằng chứng...");

        LocalDate today = DateTimeManager.getCurrentVietnamDate();
        String todayIso = DateTimeManager.getIsoDate(today);
        String idStr = String.valueOf(habit.getId());

        // Save local image immediately so Monthly Calendar popup & double-tap detail show it right away
        String savedPath = getHabitLocalStore().saveProofBitmap(idStr, todayIso, selectedBitmap);

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        selectedBitmap.compress(Bitmap.CompressFormat.JPEG, 72, baos);
        String base64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP);

        Map<String, Object> body = new HashMap<>();
        body.put("habitId", habit.getId());
        body.put("method", "photo");
        body.put("mimeType", "image/jpeg");
        body.put("imageBase64", base64);

        RetrofitClient.getApiService().verifyProof(body).enqueue(new Callback<ProofVerifyResponse>() {
            @Override
            public void onResponse(Call<ProofVerifyResponse> call, Response<ProofVerifyResponse> response) {
                completeLocallyAndUnlock("photo", "Đã tải ảnh bằng chứng", savedPath);
                if (!response.isSuccessful()) {
                    syncLegacyComplete("photo");
                }
                tvUploadStatus.setVisibility(View.VISIBLE);
                tvUploadStatus.setText("✅ Tải ảnh thành công! Thói quen \"" + habit.getName() + "\" đã hoàn thành hôm nay.");
                showToast("🎉 Đã tải ảnh & hoàn thành thói quen!");
                finish();
            }

            @Override
            public void onFailure(Call<ProofVerifyResponse> call, Throwable t) {
                completeLocallyAndUnlock("photo", "Đã tải ảnh bằng chứng (lưu cục bộ)", savedPath);
                showToast("🎉 Đã lưu ảnh & hoàn thành thói quen!");
                finish();
            }
        });
    }

    private void verifyQrContent(String scanned) {
        Map<String, Object> body = new HashMap<>();
        body.put("habitId", habit.getId());
        body.put("method", "qr");
        body.put("qrContent", scanned);

        RetrofitClient.getApiService().verifyProof(body).enqueue(new Callback<ProofVerifyResponse>() {
            @Override
            public void onResponse(Call<ProofVerifyResponse> call, Response<ProofVerifyResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ProofVerifyResponse res = response.body();
                    if (res.isVerified()) {
                        completeLocallyAndUnlock("qr", "Đã quét mã QR hợp lệ", "");
                        showToast("✅ Quét mã QR thành công!");
                        finish();
                    } else {
                        showLongToast("❌ " + res.getExplanation());
                    }
                } else {
                    if (scanned != null && (scanned.trim().equals(habit.getQrSecret()) || scanned.trim().equals("HABITLOCK:" + habit.getId()))) {
                        syncLegacyComplete("qr");
                        completeLocallyAndUnlock("qr", "Đã quét mã QR hợp lệ", "");
                        showToast("✅ Quét mã QR khớp chính xác!");
                        finish();
                    } else {
                        showLongToast("❌ Mã QR không khớp với thói quen này.");
                    }
                }
            }

            @Override
            public void onFailure(Call<ProofVerifyResponse> call, Throwable t) {
                if (scanned != null && scanned.trim().equals(habit.getQrSecret())) {
                    completeLocallyAndUnlock("qr", "Đã quét mã QR hợp lệ", "");
                    showToast("✅ Quét mã QR thành công!");
                    finish();
                } else {
                    showToast("❌ Mã QR không hợp lệ");
                }
            }
        });
    }

    private void syncLegacyComplete(String proofMethod) {
        Map<String, Object> body = new HashMap<>();
        body.put("date", DateTimeManager.getIsoDate(DateTimeManager.getCurrentVietnamDate()));
        body.put("progressValue", habit.getEffectiveTarget());
        body.put("status", "completed");
        body.put("proofMethod", proofMethod);
        RetrofitClient.getApiService().completeHabit(String.valueOf(habit.getId()), body).enqueue(new Callback<HabitActionResponse>() {
            @Override public void onResponse(Call<HabitActionResponse> call, Response<HabitActionResponse> response) {}
            @Override public void onFailure(Call<HabitActionResponse> call, Throwable t) {}
        });
    }

    private void completeLocallyAndUnlock(String method, String note, String imagePath) {
        LocalDate today = DateTimeManager.getCurrentVietnamDate();
        String todayIso = DateTimeManager.getIsoDate(today);
        String idStr = String.valueOf(habit.getId());

        getSessionManager().setHabitCompletedOnDate(idStr, today, true, habit.getEffectiveTarget());
        getHabitLocalStore().saveDailyProofRecord(idStr, todayIso, method, note, imagePath);

        habit.setCompleted(true);
        habit.setTodayProgress(habit.getEffectiveTarget());
        List<String> dates = new ArrayList<>(habit.getCompletedDates());
        if (!dates.contains(todayIso)) dates.add(todayIso);
        habit.setCompletedDates(dates);
        habit.setCurrentStreak(habit.getCurrentStreak() + 1);
        habit.setTotalCompletions(habit.getTotalCompletions() + 1);
        getHabitLocalStore().saveHabitMetadata(habit);

        if (idStr.equals(getSessionManager().getPenaltyHabitId())) {
            getSessionManager().clearPenaltyLock();
            showLongToast("🔓 Đã mở khóa kỷ luật sau khi hoàn thành!");
        }
        setResult(RESULT_OK);
    }

    private Bitmap decodeScaledBitmap(Uri uri, int maxDim) {
        try {
            InputStream is1 = getContentResolver().openInputStream(uri);
            if (is1 == null) return null;
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeStream(is1, null, bounds);
            is1.close();

            int sample = 1;
            while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
                sample *= 2;
            }
            InputStream is2 = getContentResolver().openInputStream(uri);
            if (is2 == null) return null;
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sample;
            Bitmap bmp = BitmapFactory.decodeStream(is2, null, opts);
            is2.close();
            return bmp;
        } catch (Exception e) {
            return null;
        }
    }

    private Bitmap generateQrBitmap(String content, int size) {
        try {
            QRCodeWriter writer = new QRCodeWriter();
            BitMatrix matrix = writer.encode(content, BarcodeFormat.QR_CODE, size, size);
            Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.RGB_565);
            for (int x = 0; x < size; x++) {
                for (int y = 0; y < size; y++) {
                    bmp.setPixel(x, y, matrix.get(x, y) ? Color.BLACK : Color.WHITE);
                }
            }
            return bmp;
        } catch (Exception e) {
            return null;
        }
    }
}

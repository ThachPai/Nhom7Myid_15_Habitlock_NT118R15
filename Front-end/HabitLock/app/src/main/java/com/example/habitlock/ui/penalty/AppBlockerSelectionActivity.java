package com.example.habitlock.ui.penalty;

import android.app.AppOpsManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Process;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.content.ContextCompat;
import com.example.habitlock.R;
import com.example.habitlock.ui.base.BaseActivity;
import java.util.Set;

public class AppBlockerSelectionActivity extends BaseActivity {

    private static final String[][] COMMON_APPS = {
            {"🎵 TikTok", "com.zhiliaoapp.musically"},
            {"🎵 TikTok (Asia)", "com.ss.android.ugc.trill"},
            {"📘 Facebook", "com.facebook.katana"},
            {"📸 Instagram", "com.instagram.android"},
            {"▶️ YouTube", "com.google.android.youtube"},
            {"💬 Messenger", "com.facebook.orca"},
            {"🛒 Shopee", "com.shopee.vn"},
            {"🎮 Liên Quân Mobile", "com.garena.game.kgvn"},
            {"🎮 Free Fire", "com.dts.freefireth"},
            {"🌐 Chrome Browser", "com.android.chrome"}
    };

    private TextView tvPermOverlayStatus, tvPermUsageStatus;
    private LinearLayout containerBlockedApps;
    private Set<String> blockedPackages;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_app_blocker_selection);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        tvPermOverlayStatus = findViewById(R.id.tvPermOverlayStatus);
        tvPermUsageStatus = findViewById(R.id.tvPermUsageStatus);
        containerBlockedApps = findViewById(R.id.containerBlockedApps);

        findViewById(R.id.rowPermOverlay).setOnClickListener(v -> {
            Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName()));
            startActivity(intent);
        });

        findViewById(R.id.rowPermUsage).setOnClickListener(v -> {
            startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS));
        });

        blockedPackages = getSessionManager().getBlockedPackages();
        renderAppSwitches();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshPermissionStatus();
    }

    private void refreshPermissionStatus() {
        boolean hasOverlay = Settings.canDrawOverlays(this);
        tvPermOverlayStatus.setText(hasOverlay ? "✓ Đã cấp" : "Chưa cấp ›");
        tvPermOverlayStatus.setTextColor(ContextCompat.getColor(this,
                hasOverlay ? R.color.success_green : R.color.danger_red));

        boolean hasUsage = hasUsageStatsPermission();
        tvPermUsageStatus.setText(hasUsage ? "✓ Đã cấp" : "Chưa cấp ›");
        tvPermUsageStatus.setTextColor(ContextCompat.getColor(this,
                hasUsage ? R.color.success_green : R.color.danger_red));
    }

    private boolean hasUsageStatsPermission() {
        try {
            AppOpsManager appOps = (AppOpsManager) getSystemService(Context.APP_OPS_SERVICE);
            if (appOps == null) return false;
            int mode = appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(), getPackageName());
            return mode == AppOpsManager.MODE_ALLOWED;
        } catch (Exception e) {
            return false;
        }
    }

    private void renderAppSwitches() {
        containerBlockedApps.removeAllViews();
        float d = getResources().getDisplayMetrics().density;

        for (int i = 0; i < COMMON_APPS.length; i++) {
            final String label = COMMON_APPS[i][0];
            final String pkg = COMMON_APPS[i][1];

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, (int) (10 * d), 0, (int) (10 * d));

            LinearLayout textCol = new LinearLayout(this);
            textCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            textCol.setOrientation(LinearLayout.VERTICAL);

            TextView tvName = new TextView(this);
            tvName.setText(label);
            tvName.setTextSize(14);
            tvName.setTextColor(ContextCompat.getColor(this, R.color.text_primary));

            TextView tvPkg = new TextView(this);
            tvPkg.setText(pkg);
            tvPkg.setTextSize(11);
            tvPkg.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));

            textCol.addView(tvName);
            textCol.addView(tvPkg);

            SwitchCompat sw = new SwitchCompat(this);
            sw.setChecked(blockedPackages.contains(pkg));
            sw.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (isChecked) blockedPackages.add(pkg);
                else blockedPackages.remove(pkg);
                getSessionManager().saveBlockedPackages(blockedPackages);
            });

            row.addView(textCol);
            row.addView(sw);
            containerBlockedApps.addView(row);
        }
    }
}

package com.example.habitlock.ui.base;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.widget.Toast;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.content.ContextCompat;
import com.example.habitlock.data.api.RetrofitClient;
import com.example.habitlock.service.HabitMonitorService;
import com.example.habitlock.ui.auth.SignInActivity;
import com.example.habitlock.utils.HabitLocalStore;
import com.example.habitlock.utils.SessionManager;

/**
 * Abstract base Activity shared across the HabitLock app.
 * Handles theme application (Light / Dark / System Auto), Retrofit initialization,
 * Session & LocalStore access, auth guard, and background HabitMonitorService startup.
 */
public abstract class BaseActivity extends AppCompatActivity {

    private SessionManager sessionManager;
    private HabitLocalStore habitLocalStore;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        applySavedThemeMode();
        super.onCreate(savedInstanceState);
        RetrofitClient.init(this);
    }

    protected void applySavedThemeMode() {
        String mode = getSessionManager().getAppearanceMode();
        if ("dark".equals(mode)) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
        } else if ("light".equals(mode)) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        }
    }

    protected SessionManager getSessionManager() {
        if (sessionManager == null) {
            sessionManager = new SessionManager(this);
        }
        return sessionManager;
    }

    protected HabitLocalStore getHabitLocalStore() {
        if (habitLocalStore == null) {
            habitLocalStore = new HabitLocalStore(this);
        }
        return habitLocalStore;
    }

    protected boolean requireAuthOrRedirect() {
        String token = getSessionManager().getToken();
        if (token == null || token.trim().isEmpty()) {
            Intent intent = new Intent(this, SignInActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
            return false;
        }
        return true;
    }

    protected void ensureMonitorServiceRunning() {
        if (!getSessionManager().isMonitorServiceEnabled()) return;
        String token = getSessionManager().getToken();
        if (token == null || token.trim().isEmpty()) return;
        try {
            Intent serviceIntent = new Intent(this, HabitMonitorService.class);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                ContextCompat.startForegroundService(this, serviceIntent);
            } else {
                startService(serviceIntent);
            }
        } catch (Exception ignored) {
            // Avoid crash if background service start restrictions trigger on Android 14+
        }
    }

    protected void showToast(String message) {
        if (message != null && !message.isEmpty()) {
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
        }
    }

    protected void showLongToast(String message) {
        if (message != null && !message.isEmpty()) {
            Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        }
    }
}

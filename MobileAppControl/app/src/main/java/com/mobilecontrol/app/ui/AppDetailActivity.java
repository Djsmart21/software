package com.mobilecontrol.app.ui;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.snackbar.Snackbar;
import com.mobilecontrol.app.R;
import com.mobilecontrol.app.databinding.ActivityAppDetailBinding;
import com.mobilecontrol.app.manager.AppControlManager;
import com.mobilecontrol.app.model.AppInfo;
import com.mobilecontrol.app.service.AppControlAccessibilityService;

/**
 * Shows detailed information about a selected app and provides
 * individual control buttons (launch, stop, scroll, navigation, etc.).
 */
public class AppDetailActivity extends AppCompatActivity {

    public static final String EXTRA_PACKAGE_NAME = "package_name";

    private ActivityAppDetailBinding binding;
    private AppControlManager controlManager;
    private String packageName;
    private AppInfo appInfo;

    private final BroadcastReceiver foregroundReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String pkg = intent.getStringExtra("package");
            if (packageName.equals(pkg)) {
                binding.tvStatus.setText("Status: Active (Foreground)");
                binding.tvStatus.setTextColor(getColor(R.color.status_active));
            } else {
                binding.tvStatus.setText("Status: Background / Stopped");
                binding.tvStatus.setTextColor(getColor(R.color.status_inactive));
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAppDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        packageName = getIntent().getStringExtra(EXTRA_PACKAGE_NAME);
        if (packageName == null) {
            finish();
            return;
        }

        controlManager = AppControlManager.getInstance(this);
        appInfo = controlManager.getAppInfo(packageName);

        if (appInfo == null) {
            Toast.makeText(this, "App not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        populateInfo();
        setupButtons();
    }

    @Override
    protected void onResume() {
        super.onResume();
        IntentFilter filter = new IntentFilter("com.mobilecontrol.app.APP_CHANGED");
        filter.addAction("com.mobilecontrol.app.FOREGROUND_APP");
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(foregroundReceiver, filter, RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(foregroundReceiver, filter);
        }
        refreshStatus();
    }

    @Override
    protected void onPause() {
        super.onPause();
        try {
            unregisterReceiver(foregroundReceiver);
        } catch (Exception ignored) {}
    }

    // ─── UI setup ────────────────────────────────────────────────────────────

    private void populateInfo() {
        binding.toolbar.setTitle(appInfo.getAppName());
        binding.ivAppIcon.setImageDrawable(appInfo.getIcon());
        binding.tvAppName.setText(appInfo.getAppName());
        binding.tvPackageName.setText(packageName);
        binding.tvSystemApp.setText(appInfo.isSystemApp() ? "System App" : "User App");
        refreshStatus();
    }

    private void refreshStatus() {
        boolean inFg = controlManager.isAppInForeground(packageName);
        boolean installed = controlManager.isAppInstalled(packageName);
        if (!installed) {
            binding.tvStatus.setText("Status: Not Installed");
        } else if (inFg) {
            binding.tvStatus.setText("Status: Active (Foreground)");
            binding.tvStatus.setTextColor(getColor(R.color.status_active));
        } else {
            binding.tvStatus.setText("Status: Background / Stopped");
            binding.tvStatus.setTextColor(getColor(R.color.status_inactive));
        }
    }

    private void setupButtons() {
        // Basic app control
        binding.btnLaunch.setOnClickListener(v -> {
            if (controlManager.launchApp(packageName)) {
                Snackbar.make(binding.getRoot(), "Launching " + appInfo.getAppName(),
                        Snackbar.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Cannot launch app", Toast.LENGTH_SHORT).show();
            }
        });

        binding.btnStop.setOnClickListener(v -> {
            controlManager.stopApp(packageName);
            Snackbar.make(binding.getRoot(), appInfo.getAppName() + " stopped",
                    Snackbar.LENGTH_SHORT).show();
            refreshStatus();
        });

        binding.btnAppSettings.setOnClickListener(v ->
                controlManager.openAppSettings(packageName));

        // Accessibility-dependent controls
        binding.btnBack.setOnClickListener(v -> sendAction(AppControlAccessibilityService.ACTION_BACK));
        binding.btnHome.setOnClickListener(v -> sendAction(AppControlAccessibilityService.ACTION_HOME));
        binding.btnRecents.setOnClickListener(v -> sendAction(AppControlAccessibilityService.ACTION_RECENTS));
        binding.btnScrollUp.setOnClickListener(v -> sendAction(AppControlAccessibilityService.ACTION_SCROLL_UP));
        binding.btnScrollDown.setOnClickListener(v -> sendAction(AppControlAccessibilityService.ACTION_SCROLL_DOWN));
        binding.btnSwipeUp.setOnClickListener(v -> sendAction(AppControlAccessibilityService.ACTION_SWIPE_UP));
        binding.btnSwipeDown.setOnClickListener(v -> sendAction(AppControlAccessibilityService.ACTION_SWIPE_DOWN));
        binding.btnSwipeLeft.setOnClickListener(v -> sendAction(AppControlAccessibilityService.ACTION_SWIPE_LEFT));
        binding.btnSwipeRight.setOnClickListener(v -> sendAction(AppControlAccessibilityService.ACTION_SWIPE_RIGHT));
        binding.btnNotifications.setOnClickListener(v -> sendAction(AppControlAccessibilityService.ACTION_NOTIFICATIONS));
        binding.btnLockScreen.setOnClickListener(v -> sendAction(AppControlAccessibilityService.ACTION_LOCK_SCREEN));
    }

    private void sendAction(String action) {
        if (!AppControlAccessibilityService.isRunning()) {
            Snackbar.make(binding.getRoot(),
                    "Enable Accessibility Service first",
                    Snackbar.LENGTH_LONG)
                    .setAction("Enable", v -> {
                        Intent intent = new Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS);
                        startActivity(intent);
                    }).show();
            return;
        }
        AppControlAccessibilityService.sendAction(this, action);
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }
}

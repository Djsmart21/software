package com.mobilecontrol.app.ui;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.mobilecontrol.app.databinding.ActivitySettingsBinding;
import com.mobilecontrol.app.service.AppMonitorService;
import com.mobilecontrol.app.service.FloatingOverlayService;

public class SettingsActivity extends AppCompatActivity {

    private ActivitySettingsBinding binding;
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySettingsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        prefs = getSharedPreferences("app_control_prefs", MODE_PRIVATE);
        loadPreferences();
        setupListeners();
    }

    private void loadPreferences() {
        binding.switchAutoStart.setChecked(prefs.getBoolean("auto_start_on_boot", false));
        binding.switchShowSystem.setChecked(prefs.getBoolean("show_system_apps", false));
        binding.switchMonitor.setChecked(prefs.getBoolean("monitor_enabled", false));
    }

    private void setupListeners() {
        binding.switchAutoStart.setOnCheckedChangeListener((v, checked) ->
                prefs.edit().putBoolean("auto_start_on_boot", checked).apply());

        binding.switchShowSystem.setOnCheckedChangeListener((v, checked) ->
                prefs.edit().putBoolean("show_system_apps", checked).apply());

        binding.switchMonitor.setOnCheckedChangeListener((v, checked) -> {
            prefs.edit().putBoolean("monitor_enabled", checked).apply();
            Intent intent = new Intent(this, AppMonitorService.class);
            if (checked) {
                startForegroundService(intent);
                Toast.makeText(this, "App Monitor started", Toast.LENGTH_SHORT).show();
            } else {
                stopService(intent);
                Toast.makeText(this, "App Monitor stopped", Toast.LENGTH_SHORT).show();
            }
        });

        binding.btnAccessibility.setOnClickListener(v ->
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));

        binding.btnOverlayPermission.setOnClickListener(v -> {
            if (!Settings.canDrawOverlays(this)) {
                Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION);
                startActivity(intent);
            } else {
                Toast.makeText(this, "Overlay permission already granted", Toast.LENGTH_SHORT).show();
            }
        });

        binding.btnUsageStats.setOnClickListener(v ->
                startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)));

        binding.btnStopOverlay.setOnClickListener(v -> {
            stopService(new Intent(this, FloatingOverlayService.class));
            Toast.makeText(this, "Floating panel stopped", Toast.LENGTH_SHORT).show();
        });
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }
}

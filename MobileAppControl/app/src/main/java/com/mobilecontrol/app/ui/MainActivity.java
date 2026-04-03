package com.mobilecontrol.app.ui;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.tabs.TabLayout;
import com.mobilecontrol.app.R;
import com.mobilecontrol.app.adapter.AppListAdapter;
import com.mobilecontrol.app.databinding.ActivityMainBinding;
import com.mobilecontrol.app.manager.AppControlManager;
import com.mobilecontrol.app.model.AppInfo;
import com.mobilecontrol.app.service.AppControlAccessibilityService;
import com.mobilecontrol.app.service.AppMonitorService;
import com.mobilecontrol.app.service.FloatingOverlayService;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private AppControlManager controlManager;
    private AppListAdapter adapter;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private List<AppInfo> allApps = new ArrayList<>();
    private boolean showingRunning = false;

    private final BroadcastReceiver serviceStateReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            updateServiceStatus();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        setSupportActionBar(binding.toolbar);

        controlManager = AppControlManager.getInstance(this);
        setupRecyclerView();
        setupTabs();
        setupSearch();
        setupFab();
        updateServiceStatus();
        loadApps();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateServiceStatus();
        IntentFilter filter = new IntentFilter("com.mobilecontrol.app.SERVICE_STATE");
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(serviceStateReceiver, filter, RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(serviceStateReceiver, filter);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        try {
            unregisterReceiver(serviceStateReceiver);
        } catch (Exception ignored) {}
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }

    // ─── Setup ───────────────────────────────────────────────────────────────

    private void setupRecyclerView() {
        adapter = new AppListAdapter(this, new ArrayList<>(), this::onAppClicked,
                this::onAppLongClicked);
        binding.rvApps.setLayoutManager(new LinearLayoutManager(this));
        binding.rvApps.setAdapter(adapter);
        binding.rvApps.setHasFixedSize(true);
    }

    private void setupTabs() {
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText("All Apps"));
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText("Running"));

        binding.tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                showingRunning = tab.getPosition() == 1;
                loadApps();
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });
    }

    private void setupSearch() {
        binding.etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
            @Override public void onTextChanged(CharSequence s, int st, int b, int c) {
                filterApps(s.toString());
            }
            @Override public void afterTextChanged(Editable s) {}
        });
    }

    private void setupFab() {
        binding.fabOverlay.setOnClickListener(v -> toggleFloatingOverlay());
    }

    // ─── App loading ─────────────────────────────────────────────────────────

    private void loadApps() {
        binding.progressBar.setVisibility(View.VISIBLE);
        binding.rvApps.setVisibility(View.GONE);

        executor.execute(() -> {
            List<AppInfo> apps = showingRunning
                    ? controlManager.getRunningApps()
                    : controlManager.getInstalledApps(false);

            runOnUiThread(() -> {
                allApps = apps;
                adapter.updateApps(apps);
                binding.progressBar.setVisibility(View.GONE);
                binding.rvApps.setVisibility(View.VISIBLE);
                updateEmptyState(apps.isEmpty());
                updateAppCount(apps.size());
            });
        });
    }

    private void filterApps(String query) {
        if (query.isEmpty()) {
            adapter.updateApps(allApps);
            updateAppCount(allApps.size());
            return;
        }
        List<AppInfo> filtered = new ArrayList<>();
        String lower = query.toLowerCase();
        for (AppInfo app : allApps) {
            if (app.getAppName().toLowerCase().contains(lower)
                    || app.getPackageName().toLowerCase().contains(lower)) {
                filtered.add(app);
            }
        }
        adapter.updateApps(filtered);
        updateAppCount(filtered.size());
    }

    private void updateEmptyState(boolean empty) {
        binding.tvEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        binding.rvApps.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    private void updateAppCount(int count) {
        binding.tvAppCount.setText(count + " apps");
    }

    // ─── Click handlers ──────────────────────────────────────────────────────

    private void onAppClicked(AppInfo app) {
        Intent intent = new Intent(this, AppDetailActivity.class);
        intent.putExtra(AppDetailActivity.EXTRA_PACKAGE_NAME, app.getPackageName());
        startActivity(intent);
    }

    private void onAppLongClicked(AppInfo app) {
        new AlertDialog.Builder(this, R.style.Theme_MobileAppControl_Dialog)
                .setTitle(app.getAppName())
                .setItems(new String[]{
                        "Launch App",
                        "Force Stop",
                        "App Settings",
                        "App Details"
                }, (dialog, which) -> {
                    switch (which) {
                        case 0:
                            boolean launched = controlManager.launchApp(app.getPackageName());
                            if (!launched) Toast.makeText(this, "Could not launch app",
                                    Toast.LENGTH_SHORT).show();
                            break;
                        case 1:
                            controlManager.stopApp(app.getPackageName());
                            Snackbar.make(binding.getRoot(),
                                    app.getAppName() + " stopped", Snackbar.LENGTH_SHORT).show();
                            loadApps();
                            break;
                        case 2:
                            controlManager.openAppSettings(app.getPackageName());
                            break;
                        case 3:
                            onAppClicked(app);
                            break;
                    }
                })
                .show();
    }

    // ─── Service status ───────────────────────────────────────────────────────

    private void updateServiceStatus() {
        boolean accessibilityEnabled = AppControlAccessibilityService.isRunning();
        binding.cardAccessibility.setCardBackgroundColor(
                getColor(accessibilityEnabled
                        ? R.color.status_active
                        : R.color.status_inactive));
        binding.tvAccessibilityStatus.setText(accessibilityEnabled
                ? "Accessibility Service: Active"
                : "Accessibility Service: Inactive — Tap to enable");
        binding.cardAccessibility.setOnClickListener(v -> {
            if (!accessibilityEnabled) openAccessibilitySettings();
        });
    }

    private void openAccessibilitySettings() {
        new AlertDialog.Builder(this, R.style.Theme_MobileAppControl_Dialog)
                .setTitle("Enable Accessibility Service")
                .setMessage("To control other apps, you need to enable the "
                        + "'App Control' accessibility service.\n\n"
                        + "Go to Settings → Accessibility → App Control → Enable.")
                .setPositiveButton("Open Settings", (d, w) -> {
                    Intent intent = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS);
                    startActivity(intent);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ─── Floating overlay ────────────────────────────────────────────────────

    private void toggleFloatingOverlay() {
        if (!Settings.canDrawOverlays(this)) {
            requestOverlayPermission();
            return;
        }
        Intent overlayIntent = new Intent(this, FloatingOverlayService.class);
        startForegroundService(overlayIntent);
        Toast.makeText(this, "Floating panel started", Toast.LENGTH_SHORT).show();
    }

    private void requestOverlayPermission() {
        new AlertDialog.Builder(this, R.style.Theme_MobileAppControl_Dialog)
                .setTitle("Overlay Permission Required")
                .setMessage("The floating control panel needs 'Display over other apps' permission.")
                .setPositiveButton("Grant Permission", (d, w) -> {
                    Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:" + getPackageName()));
                    startActivity(intent);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ─── Options menu ────────────────────────────────────────────────────────

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_settings) {
            startActivity(new Intent(this, SettingsActivity.class));
            return true;
        } else if (id == R.id.action_refresh) {
            loadApps();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}

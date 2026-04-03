package com.mobilecontrol.app.service;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.content.Intent;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import com.mobilecontrol.app.R;
import com.mobilecontrol.app.ui.MainActivity;

import java.util.List;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * Background service that polls app usage stats and broadcasts
 * the currently active foreground app for overlay targeting.
 */
public class AppMonitorService extends Service {

    private static final String CHANNEL_ID = "app_monitor_channel";
    private static final int NOTIFICATION_ID = 1001;
    private static final long POLL_INTERVAL_MS = 1000;

    private Handler handler;
    private String lastForegroundPackage = "";
    private UsageStatsManager usageStatsManager;

    private final Runnable monitorTask = new Runnable() {
        @Override
        public void run() {
            checkForegroundApp();
            handler.postDelayed(this, POLL_INTERVAL_MS);
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        handler = new Handler(Looper.getMainLooper());
        usageStatsManager = (UsageStatsManager) getSystemService(USAGE_STATS_SERVICE);
        createNotificationChannel();
        startForeground(NOTIFICATION_ID, buildNotification());
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        handler.post(monitorTask);
        return START_STICKY;
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(monitorTask);
    }

    private void checkForegroundApp() {
        String pkg = getForegroundPackage();
        if (pkg != null && !pkg.equals(lastForegroundPackage)
                && !pkg.equals(getPackageName())) {
            lastForegroundPackage = pkg;
            Intent intent = new Intent("com.mobilecontrol.app.FOREGROUND_APP");
            intent.putExtra("package", pkg);
            sendBroadcast(intent);
        }
    }

    private String getForegroundPackage() {
        if (usageStatsManager == null) return null;
        long now = System.currentTimeMillis();
        Map<String, UsageStats> statsMap =
                usageStatsManager.queryAndAggregateUsageStats(now - 10000, now);
        if (statsMap == null || statsMap.isEmpty()) return null;

        SortedMap<Long, UsageStats> sorted = new TreeMap<>();
        for (UsageStats stats : statsMap.values()) {
            sorted.put(stats.getLastTimeUsed(), stats);
        }
        if (!sorted.isEmpty()) {
            return sorted.get(sorted.lastKey()).getPackageName();
        }
        return null;
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID, "App Monitor", NotificationManager.IMPORTANCE_MIN);
            channel.setDescription("Monitors foreground app activity");
            NotificationManager nm = getSystemService(NotificationManager.class);
            nm.createNotificationChannel(channel);
        }
    }

    private Notification buildNotification() {
        Intent notifIntent = new Intent(this, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(this, 0, notifIntent,
                PendingIntent.FLAG_IMMUTABLE);

        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("App Monitor Running")
                .setContentText("Monitoring app activity")
                .setSmallIcon(R.drawable.ic_control)
                .setContentIntent(pi)
                .setPriority(NotificationCompat.PRIORITY_MIN)
                .setOngoing(true)
                .build();
    }
}

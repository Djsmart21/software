package com.mobilecontrol.app.manager;

import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.provider.Settings;

import com.mobilecontrol.app.model.AppInfo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class AppControlManager {

    private static AppControlManager instance;
    private final Context context;
    private final PackageManager packageManager;
    private final ActivityManager activityManager;

    private AppControlManager(Context context) {
        this.context = context.getApplicationContext();
        this.packageManager = this.context.getPackageManager();
        this.activityManager = (ActivityManager) this.context.getSystemService(Context.ACTIVITY_SERVICE);
    }

    public static synchronized AppControlManager getInstance(Context context) {
        if (instance == null) {
            instance = new AppControlManager(context);
        }
        return instance;
    }

    /** Returns all launchable (non-system) apps sorted alphabetically. */
    public List<AppInfo> getInstalledApps(boolean includeSystem) {
        List<AppInfo> apps = new ArrayList<>();
        Intent mainIntent = new Intent(Intent.ACTION_MAIN, null);
        mainIntent.addCategory(Intent.CATEGORY_LAUNCHER);

        List<ResolveInfo> resolveInfos = packageManager.queryIntentActivities(mainIntent, 0);
        List<ActivityManager.RunningAppProcessInfo> runningProcesses =
                activityManager.getRunningAppProcesses();

        for (ResolveInfo resolveInfo : resolveInfos) {
            try {
                ApplicationInfo appInfo = resolveInfo.activityInfo.applicationInfo;
                boolean isSystem = (appInfo.flags & ApplicationInfo.FLAG_SYSTEM) != 0;

                if (!includeSystem && isSystem) continue;

                // Skip our own app
                if (appInfo.packageName.equals(context.getPackageName())) continue;

                String appName = packageManager.getApplicationLabel(appInfo).toString();
                Drawable icon = packageManager.getApplicationIcon(appInfo);
                boolean isRunning = isAppRunning(appInfo.packageName, runningProcesses);

                apps.add(new AppInfo(appName, appInfo.packageName, icon, isRunning, isSystem));
            } catch (Exception e) {
                // Skip apps that can't be queried
            }
        }

        Collections.sort(apps, (a, b) -> a.getAppName().compareToIgnoreCase(b.getAppName()));
        return apps;
    }

    /** Returns currently running user apps. */
    public List<AppInfo> getRunningApps() {
        List<AppInfo> runningApps = new ArrayList<>();
        List<ActivityManager.RunningAppProcessInfo> processes = activityManager.getRunningAppProcesses();
        if (processes == null) return runningApps;

        for (ActivityManager.RunningAppProcessInfo process : processes) {
            if (process.importance <= ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND_SERVICE) {
                try {
                    ApplicationInfo appInfo = packageManager.getApplicationInfo(process.processName, 0);
                    boolean isSystem = (appInfo.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
                    if (isSystem) continue;
                    if (appInfo.packageName.equals(context.getPackageName())) continue;

                    String appName = packageManager.getApplicationLabel(appInfo).toString();
                    Drawable icon = packageManager.getApplicationIcon(appInfo);
                    runningApps.add(new AppInfo(appName, appInfo.packageName, icon, true, false));
                } catch (PackageManager.NameNotFoundException e) {
                    // skip
                }
            }
        }
        return runningApps;
    }

    /** Launch an app by package name. */
    public boolean launchApp(String packageName) {
        try {
            Intent launchIntent = packageManager.getLaunchIntentForPackage(packageName);
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
                context.startActivity(launchIntent);
                return true;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return false;
    }

    /** Force stop an app (requires KILL_BACKGROUND_PROCESSES permission). */
    public boolean stopApp(String packageName) {
        try {
            activityManager.killBackgroundProcesses(packageName);
            return true;
        } catch (Exception e) {
            e.printStackTrace();
        }
        return false;
    }

    /** Open the app's system settings page. */
    public void openAppSettings(String packageName) {
        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
        intent.setData(Uri.parse("package:" + packageName));
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(intent);
    }

    /** Check if app is currently in foreground (visible to user). */
    public boolean isAppInForeground(String packageName) {
        List<ActivityManager.RunningAppProcessInfo> processes = activityManager.getRunningAppProcesses();
        if (processes == null) return false;
        for (ActivityManager.RunningAppProcessInfo process : processes) {
            if (process.importance == ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND
                    && process.processName.equals(packageName)) {
                return true;
            }
        }
        return false;
    }

    public boolean isAppInstalled(String packageName) {
        try {
            packageManager.getPackageInfo(packageName, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    public AppInfo getAppInfo(String packageName) {
        try {
            ApplicationInfo appInfo = packageManager.getApplicationInfo(packageName, 0);
            boolean isSystem = (appInfo.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
            String appName = packageManager.getApplicationLabel(appInfo).toString();
            Drawable icon = packageManager.getApplicationIcon(appInfo);
            boolean running = isAppRunning(packageName, activityManager.getRunningAppProcesses());
            return new AppInfo(appName, packageName, icon, running, isSystem);
        } catch (PackageManager.NameNotFoundException e) {
            return null;
        }
    }

    private boolean isAppRunning(String packageName,
                                  List<ActivityManager.RunningAppProcessInfo> processes) {
        if (processes == null) return false;
        for (ActivityManager.RunningAppProcessInfo process : processes) {
            if (process.processName.equals(packageName)
                    && process.importance <= ActivityManager.RunningAppProcessInfo.IMPORTANCE_SERVICE) {
                return true;
            }
        }
        return false;
    }

    /** Bring the home screen to front. */
    public void goHome() {
        Intent homeIntent = new Intent(Intent.ACTION_MAIN);
        homeIntent.addCategory(Intent.CATEGORY_HOME);
        homeIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(homeIntent);
    }
}

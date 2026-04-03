package com.mobilecontrol.app.model;

import android.graphics.drawable.Drawable;

public class AppInfo {
    private String appName;
    private String packageName;
    private Drawable icon;
    private boolean isRunning;
    private boolean isSystemApp;
    private long lastUsed;
    private boolean isPinned;

    public AppInfo(String appName, String packageName, Drawable icon,
                   boolean isRunning, boolean isSystemApp) {
        this.appName = appName;
        this.packageName = packageName;
        this.icon = icon;
        this.isRunning = isRunning;
        this.isSystemApp = isSystemApp;
        this.lastUsed = 0;
        this.isPinned = false;
    }

    public String getAppName() { return appName; }
    public void setAppName(String appName) { this.appName = appName; }

    public String getPackageName() { return packageName; }
    public void setPackageName(String packageName) { this.packageName = packageName; }

    public Drawable getIcon() { return icon; }
    public void setIcon(Drawable icon) { this.icon = icon; }

    public boolean isRunning() { return isRunning; }
    public void setRunning(boolean running) { isRunning = running; }

    public boolean isSystemApp() { return isSystemApp; }
    public void setSystemApp(boolean systemApp) { isSystemApp = systemApp; }

    public long getLastUsed() { return lastUsed; }
    public void setLastUsed(long lastUsed) { this.lastUsed = lastUsed; }

    public boolean isPinned() { return isPinned; }
    public void setPinned(boolean pinned) { isPinned = pinned; }
}

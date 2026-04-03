package com.mobilecontrol.app.service;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            SharedPreferences prefs = context.getSharedPreferences("app_control_prefs",
                    Context.MODE_PRIVATE);
            boolean autoStart = prefs.getBoolean("auto_start_on_boot", false);
            if (autoStart) {
                Intent monitorIntent = new Intent(context, AppMonitorService.class);
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(monitorIntent);
                } else {
                    context.startService(monitorIntent);
                }
            }
        }
    }
}

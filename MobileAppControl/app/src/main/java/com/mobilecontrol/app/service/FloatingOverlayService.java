package com.mobilecontrol.app.service;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.IBinder;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import com.mobilecontrol.app.R;
import com.mobilecontrol.app.ui.MainActivity;

/**
 * Floating translucent control panel that hovers over any running app.
 * Users can drag it around the screen and use the quick-action buttons
 * to control the underlying app via AppControlAccessibilityService.
 */
public class FloatingOverlayService extends Service {

    private static final String CHANNEL_ID = "floating_overlay_channel";
    private static final int NOTIFICATION_ID = 1002;

    private WindowManager windowManager;
    private View floatingView;
    private View expandedPanel;
    private WindowManager.LayoutParams params;

    private boolean isExpanded = false;
    private String currentTargetPackage = "";

    private final BroadcastReceiver appChangedReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String pkg = intent.getStringExtra("package");
            if (pkg != null && !pkg.equals(context.getPackageName())) {
                currentTargetPackage = pkg;
                updateTargetLabel();
            }
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        createFloatingView();
        createNotificationChannel();
        startForeground(NOTIFICATION_ID, buildNotification());

        IntentFilter filter = new IntentFilter("com.mobilecontrol.app.APP_CHANGED");
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(appChangedReceiver, filter, RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(appChangedReceiver, filter);
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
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
        try {
            unregisterReceiver(appChangedReceiver);
        } catch (Exception ignored) {}
        if (floatingView != null) {
            windowManager.removeView(floatingView);
        }
    }

    // ─── View setup ──────────────────────────────────────────────────────────

    private void createFloatingView() {
        int overlayType = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;

        params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                overlayType,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);

        params.gravity = Gravity.TOP | Gravity.START;
        params.x = 20;
        params.y = 200;

        floatingView = LayoutInflater.from(this).inflate(R.layout.floating_overlay, null);
        setupButtons();
        setupDrag();

        windowManager.addView(floatingView, params);
    }

    private void setupButtons() {
        // Toggle expand/collapse
        View fabToggle = floatingView.findViewById(R.id.fab_toggle);
        expandedPanel = floatingView.findViewById(R.id.expanded_panel);

        fabToggle.setOnClickListener(v -> togglePanel());

        // Control buttons
        floatingView.findViewById(R.id.btn_back)
                .setOnClickListener(v -> performAction(AppControlAccessibilityService.ACTION_BACK));
        floatingView.findViewById(R.id.btn_home)
                .setOnClickListener(v -> performAction(AppControlAccessibilityService.ACTION_HOME));
        floatingView.findViewById(R.id.btn_recents)
                .setOnClickListener(v -> performAction(AppControlAccessibilityService.ACTION_RECENTS));
        floatingView.findViewById(R.id.btn_scroll_up)
                .setOnClickListener(v -> performAction(AppControlAccessibilityService.ACTION_SCROLL_UP));
        floatingView.findViewById(R.id.btn_scroll_down)
                .setOnClickListener(v -> performAction(AppControlAccessibilityService.ACTION_SCROLL_DOWN));
        floatingView.findViewById(R.id.btn_swipe_up)
                .setOnClickListener(v -> performAction(AppControlAccessibilityService.ACTION_SWIPE_UP));
        floatingView.findViewById(R.id.btn_swipe_down)
                .setOnClickListener(v -> performAction(AppControlAccessibilityService.ACTION_SWIPE_DOWN));
        floatingView.findViewById(R.id.btn_notifications)
                .setOnClickListener(v -> performAction(AppControlAccessibilityService.ACTION_NOTIFICATIONS));

        // Open main app
        floatingView.findViewById(R.id.btn_open_app)
                .setOnClickListener(v -> {
                    Intent i = new Intent(this, MainActivity.class);
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
                    startActivity(i);
                });

        // Close overlay
        floatingView.findViewById(R.id.btn_close)
                .setOnClickListener(v -> stopSelf());
    }

    private void setupDrag() {
        View dragHandle = floatingView.findViewById(R.id.drag_handle);
        final int[] initialX = {0};
        final int[] initialY = {0};
        final float[] initialTouchX = {0};
        final float[] initialTouchY = {0};

        dragHandle.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    initialX[0] = params.x;
                    initialY[0] = params.y;
                    initialTouchX[0] = event.getRawX();
                    initialTouchY[0] = event.getRawY();
                    return true;
                case MotionEvent.ACTION_MOVE:
                    params.x = initialX[0] + (int) (event.getRawX() - initialTouchX[0]);
                    params.y = initialY[0] + (int) (event.getRawY() - initialTouchY[0]);
                    windowManager.updateViewLayout(floatingView, params);
                    return true;
            }
            return false;
        });
    }

    private void togglePanel() {
        isExpanded = !isExpanded;
        expandedPanel.setVisibility(isExpanded ? View.VISIBLE : View.GONE);
        ImageButton fab = floatingView.findViewById(R.id.fab_toggle);
        fab.setImageResource(isExpanded
                ? android.R.drawable.ic_menu_close_clear_cancel
                : R.drawable.ic_control);
    }

    private void updateTargetLabel() {
        TextView label = floatingView.findViewById(R.id.tv_target_app);
        if (label != null && !currentTargetPackage.isEmpty()) {
            // Show just the app label if possible
            try {
                String name = getPackageManager()
                        .getApplicationLabel(
                                getPackageManager().getApplicationInfo(currentTargetPackage, 0))
                        .toString();
                label.setText(name);
            } catch (Exception e) {
                label.setText(currentTargetPackage);
            }
        }
    }

    // ─── Action dispatch ─────────────────────────────────────────────────────

    private void performAction(String action) {
        if (!AppControlAccessibilityService.isRunning()) {
            Toast.makeText(this, "Enable Accessibility Service first", Toast.LENGTH_SHORT).show();
            return;
        }
        AppControlAccessibilityService.sendAction(this, action);
    }

    // ─── Notification ────────────────────────────────────────────────────────

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID, "Floating Overlay", NotificationManager.IMPORTANCE_LOW);
            channel.setDescription("Mobile App Control floating panel");
            NotificationManager nm = getSystemService(NotificationManager.class);
            nm.createNotificationChannel(channel);
        }
    }

    private Notification buildNotification() {
        Intent notifIntent = new Intent(this, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(this, 0, notifIntent,
                PendingIntent.FLAG_IMMUTABLE);

        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("App Control Active")
                .setContentText("Floating panel is running. Tap to open.")
                .setSmallIcon(R.drawable.ic_control)
                .setContentIntent(pi)
                .setOngoing(true)
                .build();
    }
}

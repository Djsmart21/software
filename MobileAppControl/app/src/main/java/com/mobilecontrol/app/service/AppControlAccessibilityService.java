package com.mobilecontrol.app.service;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Path;
import android.graphics.Rect;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Core accessibility service that can observe and interact with other running apps.
 *
 * Capabilities:
 *  - Detect which app is in foreground
 *  - Click on UI elements in other apps by text or resource ID
 *  - Scroll views in other apps
 *  - Simulate global actions (Back, Home, Recents)
 *  - Perform touch gestures (tap, swipe)
 */
public class AppControlAccessibilityService extends AccessibilityService {

    public static final String ACTION_PERFORM = "com.mobilecontrol.app.ACTION_PERFORM";
    public static final String EXTRA_ACTION = "action";
    public static final String EXTRA_TARGET_TEXT = "target_text";
    public static final String EXTRA_TARGET_ID = "target_id";
    public static final String EXTRA_X = "x";
    public static final String EXTRA_Y = "y";

    // Action constants
    public static final String ACTION_CLICK_BY_TEXT = "click_by_text";
    public static final String ACTION_CLICK_BY_ID = "click_by_id";
    public static final String ACTION_SCROLL_DOWN = "scroll_down";
    public static final String ACTION_SCROLL_UP = "scroll_up";
    public static final String ACTION_BACK = "back";
    public static final String ACTION_HOME = "home";
    public static final String ACTION_RECENTS = "recents";
    public static final String ACTION_TAP = "tap";
    public static final String ACTION_SWIPE_UP = "swipe_up";
    public static final String ACTION_SWIPE_DOWN = "swipe_down";
    public static final String ACTION_SWIPE_LEFT = "swipe_left";
    public static final String ACTION_SWIPE_RIGHT = "swipe_right";
    public static final String ACTION_LOCK_SCREEN = "lock_screen";
    public static final String ACTION_NOTIFICATIONS = "notifications";

    private static AppControlAccessibilityService instance;
    private String currentPackage = "";
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private final BroadcastReceiver controlReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (ACTION_PERFORM.equals(intent.getAction())) {
                handleControlAction(intent);
            }
        }
    };

    @Override
    public void onServiceConnected() {
        super.onServiceConnected();
        instance = this;
        IntentFilter filter = new IntentFilter(ACTION_PERFORM);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(controlReceiver, filter, RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(controlReceiver, filter);
        }
        broadcastServiceState(true);
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null) return;
        if (event.getEventType() == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            if (event.getPackageName() != null) {
                String pkg = event.getPackageName().toString();
                if (!pkg.equals(currentPackage)) {
                    currentPackage = pkg;
                    broadcastAppChanged(currentPackage);
                }
            }
        }
    }

    @Override
    public void onInterrupt() {
        // Service interrupted
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        instance = null;
        try {
            unregisterReceiver(controlReceiver);
        } catch (Exception ignored) {}
        broadcastServiceState(false);
    }

    // ─── Public static helpers ────────────────────────────────────────────────

    public static boolean isRunning() {
        return instance != null;
    }

    public static String getForegroundPackage() {
        return instance != null ? instance.currentPackage : "";
    }

    /** Send a control intent to the running service. */
    public static void sendAction(Context context, String action) {
        Intent intent = new Intent(ACTION_PERFORM);
        intent.putExtra(EXTRA_ACTION, action);
        context.sendBroadcast(intent);
    }

    public static void sendClickByText(Context context, String text) {
        Intent intent = new Intent(ACTION_PERFORM);
        intent.putExtra(EXTRA_ACTION, ACTION_CLICK_BY_TEXT);
        intent.putExtra(EXTRA_TARGET_TEXT, text);
        context.sendBroadcast(intent);
    }

    public static void sendClickById(Context context, String resourceId) {
        Intent intent = new Intent(ACTION_PERFORM);
        intent.putExtra(EXTRA_ACTION, ACTION_CLICK_BY_ID);
        intent.putExtra(EXTRA_TARGET_ID, resourceId);
        context.sendBroadcast(intent);
    }

    public static void sendTap(Context context, float x, float y) {
        Intent intent = new Intent(ACTION_PERFORM);
        intent.putExtra(EXTRA_ACTION, ACTION_TAP);
        intent.putExtra(EXTRA_X, x);
        intent.putExtra(EXTRA_Y, y);
        context.sendBroadcast(intent);
    }

    // ─── Action handling ─────────────────────────────────────────────────────

    private void handleControlAction(Intent intent) {
        String action = intent.getStringExtra(EXTRA_ACTION);
        if (action == null) return;

        switch (action) {
            case ACTION_BACK:
                performGlobalAction(GLOBAL_ACTION_BACK);
                break;
            case ACTION_HOME:
                performGlobalAction(GLOBAL_ACTION_HOME);
                break;
            case ACTION_RECENTS:
                performGlobalAction(GLOBAL_ACTION_RECENTS);
                break;
            case ACTION_LOCK_SCREEN:
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN);
                }
                break;
            case ACTION_NOTIFICATIONS:
                performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS);
                break;
            case ACTION_SCROLL_DOWN:
                scrollActiveWindow(false);
                break;
            case ACTION_SCROLL_UP:
                scrollActiveWindow(true);
                break;
            case ACTION_CLICK_BY_TEXT:
                String text = intent.getStringExtra(EXTRA_TARGET_TEXT);
                if (text != null) clickNodeByText(text);
                break;
            case ACTION_CLICK_BY_ID:
                String resId = intent.getStringExtra(EXTRA_TARGET_ID);
                if (resId != null) clickNodeById(resId);
                break;
            case ACTION_TAP:
                float x = intent.getFloatExtra(EXTRA_X, 0);
                float y = intent.getFloatExtra(EXTRA_Y, 0);
                performTap(x, y);
                break;
            case ACTION_SWIPE_UP:
                performSwipe(SwipeDirection.UP);
                break;
            case ACTION_SWIPE_DOWN:
                performSwipe(SwipeDirection.DOWN);
                break;
            case ACTION_SWIPE_LEFT:
                performSwipe(SwipeDirection.LEFT);
                break;
            case ACTION_SWIPE_RIGHT:
                performSwipe(SwipeDirection.RIGHT);
                break;
        }
    }

    // ─── Node interaction ────────────────────────────────────────────────────

    private boolean clickNodeByText(String targetText) {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return false;

        List<AccessibilityNodeInfo> nodes = root.findAccessibilityNodeInfosByText(targetText);
        for (AccessibilityNodeInfo node : nodes) {
            if (node.isClickable()) {
                node.performAction(AccessibilityNodeInfo.ACTION_CLICK);
                return true;
            }
            // Try parent if node itself isn't clickable
            AccessibilityNodeInfo parent = node.getParent();
            while (parent != null) {
                if (parent.isClickable()) {
                    parent.performAction(AccessibilityNodeInfo.ACTION_CLICK);
                    return true;
                }
                parent = parent.getParent();
            }
        }
        return false;
    }

    private boolean clickNodeById(String viewId) {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return false;

        List<AccessibilityNodeInfo> nodes =
                root.findAccessibilityNodeInfosByViewId(viewId);
        for (AccessibilityNodeInfo node : nodes) {
            if (node.isEnabled()) {
                node.performAction(AccessibilityNodeInfo.ACTION_CLICK);
                return true;
            }
        }
        return false;
    }

    private void scrollActiveWindow(boolean scrollUp) {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return;

        // BFS to find first scrollable node
        Deque<AccessibilityNodeInfo> queue = new ArrayDeque<>();
        queue.add(root);
        while (!queue.isEmpty()) {
            AccessibilityNodeInfo node = queue.poll();
            if (node.isScrollable()) {
                int action = scrollUp
                        ? AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD
                        : AccessibilityNodeInfo.ACTION_SCROLL_FORWARD;
                node.performAction(action);
                return;
            }
            for (int i = 0; i < node.getChildCount(); i++) {
                AccessibilityNodeInfo child = node.getChild(i);
                if (child != null) queue.add(child);
            }
        }
    }

    // ─── Gesture-based interaction ───────────────────────────────────────────

    private void performTap(float x, float y) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return;

        Path path = new Path();
        path.moveTo(x, y);

        GestureDescription.Builder builder = new GestureDescription.Builder();
        builder.addStroke(new GestureDescription.StrokeDescription(path, 0, 100));
        dispatchGesture(builder.build(), null, null);
    }

    private enum SwipeDirection { UP, DOWN, LEFT, RIGHT }

    private void performSwipe(SwipeDirection direction) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return;

        android.util.DisplayMetrics dm = getResources().getDisplayMetrics();
        int W = dm.widthPixels;
        int H = dm.heightPixels;
        float cx = W / 2f;
        float cy = H / 2f;

        float startX, startY, endX, endY;
        switch (direction) {
            case UP:
                startX = cx; startY = cy + 300; endX = cx; endY = cy - 300;
                break;
            case DOWN:
                startX = cx; startY = cy - 300; endX = cx; endY = cy + 300;
                break;
            case LEFT:
                startX = cx + 300; startY = cy; endX = cx - 300; endY = cy;
                break;
            default: // RIGHT
                startX = cx - 300; startY = cy; endX = cx + 300; endY = cy;
                break;
        }

        Path path = new Path();
        path.moveTo(startX, startY);
        path.lineTo(endX, endY);

        GestureDescription.Builder builder = new GestureDescription.Builder();
        builder.addStroke(new GestureDescription.StrokeDescription(path, 0, 500));
        dispatchGesture(builder.build(), null, null);
    }

    // ─── Broadcasts ──────────────────────────────────────────────────────────

    private void broadcastAppChanged(String packageName) {
        Intent intent = new Intent("com.mobilecontrol.app.APP_CHANGED");
        intent.putExtra("package", packageName);
        sendBroadcast(intent);
    }

    private void broadcastServiceState(boolean active) {
        Intent intent = new Intent("com.mobilecontrol.app.SERVICE_STATE");
        intent.putExtra("active", active);
        sendBroadcast(intent);
    }

    /** Dump all visible text nodes for debugging / automation scripting. */
    public List<String> getVisibleTexts() {
        List<String> texts = new ArrayList<>();
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return texts;
        collectTexts(root, texts);
        return texts;
    }

    private void collectTexts(AccessibilityNodeInfo node, List<String> result) {
        if (node == null) return;
        if (node.getText() != null && node.getText().length() > 0) {
            result.add(node.getText().toString());
        }
        for (int i = 0; i < node.getChildCount(); i++) {
            collectTexts(node.getChild(i), result);
        }
    }

    /** Returns bounds of the first node matching the given text. */
    public Rect getNodeBounds(String text) {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return null;
        List<AccessibilityNodeInfo> nodes = root.findAccessibilityNodeInfosByText(text);
        if (nodes.isEmpty()) return null;
        Rect bounds = new Rect();
        nodes.get(0).getBoundsInScreen(bounds);
        return bounds;
    }
}

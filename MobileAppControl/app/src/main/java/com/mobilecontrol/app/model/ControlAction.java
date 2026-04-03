package com.mobilecontrol.app.model;

public class ControlAction {
    public enum ActionType {
        LAUNCH,
        STOP,
        BRING_TO_FRONT,
        SEND_TO_BACK,
        CLICK,
        SCROLL_DOWN,
        SCROLL_UP,
        BACK,
        HOME,
        RECENTS,
        SIMULATE_BUTTON,
        TAKE_SCREENSHOT
    }

    private ActionType type;
    private String targetPackage;
    private float x;
    private float y;
    private long timestamp;
    private String extra;

    public ControlAction(ActionType type, String targetPackage) {
        this.type = type;
        this.targetPackage = targetPackage;
        this.timestamp = System.currentTimeMillis();
    }

    public ControlAction(ActionType type, String targetPackage, float x, float y) {
        this(type, targetPackage);
        this.x = x;
        this.y = y;
    }

    public ActionType getType() { return type; }
    public String getTargetPackage() { return targetPackage; }
    public float getX() { return x; }
    public float getY() { return y; }
    public long getTimestamp() { return timestamp; }
    public String getExtra() { return extra; }
    public void setExtra(String extra) { this.extra = extra; }
}

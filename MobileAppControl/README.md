# Mobile App Control

An Android app that lets you **control, monitor, and interact with any other installed app** on your device.

## Features

### App Management
- Browse all installed user apps with icons, package names, and running status
- Search and filter apps in real-time
- **Launch** any app with one tap
- **Force Stop** background apps
- Open system settings for any app

### Accessibility-Based Remote Control
Powers the ability to interact with any app's UI without touching it:
- **Back / Home / Recents** — system navigation
- **Scroll Up / Down** — scroll the active view
- **Swipe gestures** — up, down, left, right
- **Tap by coordinates** — precise screen touch simulation
- **Click by text** — find and click any button/label in the target app
- **Click by resource ID** — programmatic UI element targeting
- **Open notification panel**
- **Lock screen**

### Floating Control Panel
A draggable translucent overlay that stays visible **on top of any running app**:
- Drag anywhere on screen
- Expand/collapse with one tap
- All control actions available without leaving the target app
- Shows the name of the currently active app
- Foreground service with persistent notification

### App Monitor Service
- Polls `UsageStatsManager` to track the currently active foreground app
- Broadcasts events for the overlay to react to app switches

## Architecture

```
app/
├── service/
│   ├── AppControlAccessibilityService   # Core: interacts with other apps via A11y API
│   ├── FloatingOverlayService           # Floating draggable panel (WindowManager overlay)
│   ├── AppMonitorService                # Polls foreground app via UsageStatsManager
│   └── BootReceiver                     # Optional auto-start on device boot
├── manager/
│   └── AppControlManager               # App launch/stop/query logic (PackageManager + ActivityManager)
├── ui/
│   ├── MainActivity                    # App list with tabs (All Apps / Running)
│   ├── AppDetailActivity               # Per-app detail + control panel
│   └── SettingsActivity                # Permissions + behavior toggles
├── adapter/
│   └── AppListAdapter                  # RecyclerView adapter with DiffUtil
└── model/
    ├── AppInfo                         # App data model
    └── ControlAction                   # Control action data model
```

## Required Permissions

| Permission | Purpose |
|---|---|
| `SYSTEM_ALERT_WINDOW` | Floating overlay panel |
| `BIND_ACCESSIBILITY_SERVICE` | Interact with other apps' UI |
| `PACKAGE_USAGE_STATS` | Track foreground app (Usage Stats) |
| `KILL_BACKGROUND_PROCESSES` | Force stop apps |
| `FOREGROUND_SERVICE` | Keep services alive |
| `QUERY_ALL_PACKAGES` | List all installed apps |
| `RECEIVE_BOOT_COMPLETED` | Auto-start on boot (optional) |

## Setup Steps (after installing the APK)

1. **Enable Accessibility Service** — Settings → Accessibility → App Control Service → Enable
2. **Grant Overlay Permission** — Settings → Apps → Mobile App Control → Display over other apps
3. **Grant Usage Stats** — Settings → Privacy/Apps → Usage access → Mobile App Control
4. *(Optional)* Enable "App Monitor" in the app's Settings screen for foreground tracking

## Build

```bash
./gradlew assembleDebug
```

APK will be at `app/build/outputs/apk/debug/app-debug.apk`

## Minimum Requirements

- Android 8.0 (API 26) or higher
- Target SDK: 34 (Android 14)

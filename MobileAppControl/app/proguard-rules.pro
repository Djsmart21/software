# Add project specific ProGuard rules here.
-keep class com.mobilecontrol.app.** { *; }
-keep class com.mobilecontrol.app.service.** { *; }
-keepclassmembers class * extends android.accessibilityservice.AccessibilityService {
    public *;
}

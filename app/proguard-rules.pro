# Keep AccessibilityService and Activities referenced by AndroidManifest
-keep class com.focuslauncher.app.MainActivity { *; }
-keep class com.focuslauncher.app.service.FocusGuardAccessibilityService { *; }
-keep class com.focuslauncher.app.service.BiometricBridgeActivity { *; }

# Keep AndroidX ProfileInstaller startup classes
-keep class androidx.profileinstaller.** { *; }

# Strip debug logs in release builds for lower overhead on Helio G85
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

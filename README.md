# Focus Launcher (v2.1.0 — Material 3 Expressive)

A fast, offline, Material 3 Expressive productivity launcher built for budget Android phones (tuned for **POCO C55**: MediaTek Helio G85, 6 GB RAM, 360dp–412dp width, 60 Hz LCD, MIUI / HyperOS).

## What's New in v2.1.0
- **App Lock Flicker Loop Fixed**: `FocusGuardAccessibilityService` now strictly ignores its own overlay windows, IMEs/keyboards, SystemUI, toasts, and dialogs; enforces a single overlay at a time; attaches full `LifecycleOwner`, `SavedStateRegistryOwner`, and `ViewModelStoreOwner` to the overlay `ComposeView`; keeps unlocked apps unlocked until you truly leave them or turn off the screen; routes Back/Home on the lock screen to Home; and coordinates biometric unlock via a transparent `BiometricBridgeActivity` without restarting the lock loop.
- **Live Daily Limit Enforcement**: Daily limits now schedule a one-shot delayed callback (`Handler.postDelayed`, no polling) for the remaining time when a limited app is already open.
- **Permissions Checklist Screen**: Unified Granted/Missing checklist for Accessibility (with Android 13+/MIUI "Allow restricted settings" steps), Usage Access, Default Launcher, Ignore Battery Optimisation, Notifications, and Xiaomi Autostart. Features prompt clearly when a required permission or password is missing.
- **66 Original Line-Art Vector Icons**: Original single-style vector glyphs inside deterministic `MaterialShapes` badges across Home, App Drawer, Stats, and Lock/Pause/Block overlays (no third-party app icons loaded; `"Themed icons"` toggle removed).
- **Mockup-Matched Layout**: Tight Home stack (clock, Focus card, Top 3) with a single flexible gap above smart default favourites (Phone, Messages, Camera, Notes), and `"Show hidden apps in drawer"` moved from the App Drawer header into Settings.

## Updating Over v2.0.0 / v1
`versionCode` is incremented to `3` (`versionName = "2.1.0"`) with the same `applicationId` (`com.focuslauncher.app`), signing keystore configuration, and DataStore keys, so the new APK installs directly over previous versions without losing saved settings, tasks, notes, or App Lock password.

## Building on GitHub Actions
1. Replace the files in your repository with the contents of `focus-launcher.zip` (do **not** overwrite your existing `keystore/` folder).
2. Delete the old file `app/src/main/java/com/focuslauncher/app/ui/screens/OnboardingScreen.kt` from your repository (replaced by `PermissionsScreen.kt`).
3. Push to `main` or run **Build Signed Release APK** from the **Actions** tab.
4. Download `focus-launcher-release-apk` from the completed workflow run and install `app-release.apk` on your POCO C55.

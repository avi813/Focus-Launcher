# Focus Launcher (v2.0.0 — Material 3 Expressive)

A fast, offline, Material 3 Expressive productivity launcher built for budget Android phones (tuned for **POCO C55**: MediaTek Helio G85, 6 GB RAM, 360dp–412dp width, 60 Hz LCD, MIUI / HyperOS).

## What's New in v2.0.0
- **True Material 3 Expressive UI**: `MaterialExpressiveTheme` with `MotionScheme.expressive()`, saturated colour hierarchy, varied asymmetric corners, segmented lists (`3dp` gap, `26dp` outer / `7dp` inner corners), and deterministic `MaterialShapes` (`Cookie9Sided`, `Clover4Leaf`, `Circle`, `Sunny`) badges.
- **4 Redesigned Core Surfaces**:
  1. **Home**: Stacked 128sp Black clock with sliding minute digits, scalloped `Cookie9Sided` date badge, saturated Focus card with morphing play/stop button and wavy progress, segmented Top 3 tasks, up to 6 shaped favourites, and swipe-up hint (bottom toolbar removed).
  2. **App Drawer**: Kept composed and driven by `AnchoredDraggableState` in `graphicsLayer` for locked 60 fps; letter-grouped segmented lists with status chips and a bottom search bar (keyboard never opens automatically).
  3. **Long-Press Window**: Long press empty home space for a spring-up floating card with 2x2 asymmetric tiles (Focus, Tasks, Stats, Apps), Settings pill, and Colour button.
  4. **Colour Selector**: Live preview card, 6 presets (Violet, Coral, Lime, Ocean, Rose, Mint), rainbow hue slider for any colour, Dark / Black / Light connected toggle group, and optional Android 12+ wallpaper colours switch.
- **Themed Icons**: On by default — Android 13+ monochrome icons tint to your accent; apps without monochrome keep their full-color icon.
- **Zero-Jank Architecture**: Replaced idle clock polling with `ACTION_TIME_TICK`, eliminated drawer cold-mount and auto-keyboard jank, and cached all `MaterialShapes` and icons off the main thread.

## Updating Over v1
`versionCode` is incremented to `2` (`versionName = "2.0.0"`) with the same `applicationId` (`com.focuslauncher.app`) and signing keystore configuration, so the new APK installs directly over v1 without losing any saved settings, tasks, notes, or App Lock password.

## Building on GitHub Actions
1. Upload/replace the files in your repository (do **not** overwrite your existing `keystore/` folder).
2. Push to `main` or run **Build Signed Release APK** from the **Actions** tab.
3. Download `focus-launcher-release-apk` from the completed workflow run and install `app-release.apk` on your POCO C55.

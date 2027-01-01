# Focus Launcher

A fast, offline, productivity-first Android launcher with **Material 3 Expressive** design, built for budget devices like the **POCO C55** (MediaTek Helio G85, MIUI / HyperOS).

## Features
- **Clean Home Screen**: Large clock & date, Focus Mode hero card with wavy progress, Today's Top 3 tasks, up to 6 favourite apps, and a Material 3 Expressive floating toolbar.
- **Search-First App Drawer**: Keyboard opens automatically; press **Enter** to launch the top result. Long-press any app to pin to favourites, hide, lock, mark as distracting, set a daily time limit, open App Info, or uninstall.
- **Productivity Suite**: Focus Mode (25/5, 50/10, or custom timer), Scheduled Blocking (e.g., Study Hours), daily per-app time limits via Usage Access, 5-second *"Do you really need this?"* mindful pause, offline Tasks & Quick Notes, and Today + 7-day Screen Time summary.
- **System-Wide App Lock**: Event-driven `AccessibilityService` with `TYPE_ACCESSIBILITY_OVERLAY` (blocks apps opened from recents, notifications, or anywhere). Salted PBKDF2 password hashing, one-time recovery code, increasing wrong-attempt delay, optional biometric unlock, screen-off re-lock, optional System Settings & Launcher Settings lock, and strict dialer/emergency/call whitelist.
- **MIUI / HyperOS Ready**: Guided first-run setup for Android 13+ *"Allow restricted settings"*, MIUI Autostart, Battery Saver (*"No restrictions"*), automatic warning if MIUI disables the Accessibility Service, and full support for both gesture and 3-button navigation.
- **Performance**: Off-main-thread downscaled icon caching, stable-key `LazyColumn`, Lite Mode (auto-enabled on low-RAM devices), R8 + resource shrinking, ART Baseline Profile, and zero internet permission.

---

## Step-by-Step Guide (No Coding Needed)

### Step 1: Upload to a Private GitHub Repository
1. Go to [github.com](https://github.com) and sign in.
2. Click the **+** button (top right) → **New repository**.
3. Name it `focus-launcher`, choose **Private** (important! Your signing key will live inside this repo), and click **Create repository**.
4. Unzip `focus-launcher.zip` on your computer or phone.
5. Upload all files and folders (making sure `settings.gradle.kts`, `app/`, `gradle/`, and `.github/` are at the top level of the repository) and commit to the `main` branch.

> **Tip:** If uploading via the GitHub web interface, drag and drop the contents *inside* the unzipped `focus-launcher` folder (including the hidden `.github` folder—enable "Show hidden files" in your file manager if you don't see `.github`).

### Step 2: Generate Your Release Keystore (Run Once)
Every future APK update must be signed with the same key so Android installs updates cleanly without wiping your settings.
1. Open your repository on GitHub and click the **Actions** tab.
2. In the left sidebar, click **Generate Release Keystore (Run Once)**.
3. Click **Run workflow** → **Run workflow** (leave `force_regenerate` unchecked).
4. Wait ~30 seconds until it turns green. It automatically creates `keystore/release.jks` and `keystore/keystore.properties` and commits them to your private repository.

> **Never run this again** unless you intentionally want a brand-new signing key (which would require uninstalling the old APK first).

### Step 3: Build and Download the Signed Release APK
1. In the **Actions** tab, click **Build Signed Release APK**.
2. Click **Run workflow** → **Run workflow** (it also runs automatically every time you push to `main`).
3. Wait ~2–4 minutes for the build to turn green.
4. Click the completed workflow run, scroll down to **Artifacts**, and click **FocusLauncher-release-apk** to download a ZIP containing `app-release.apk`.
5. Transfer `app-release.apk` to your POCO C55 and tap it to install.

### Step 4: Set as Default Launcher & Grant Permissions (POCO C55 / MIUI / HyperOS)
Open **Focus Launcher** after installing. The built-in First-Run Setup screen walks you through every step in order:

1. **Create your App Lock password** and write down the **one-time recovery code** shown on screen.
2. **Allow Restricted Settings (Android 13+ sideloaded APK requirement)**:
   - Tap **Open App Info** in Focus Launcher.
   - Tap the **three dots (⋮)** in the top-right corner.
   - Tap **Allow restricted settings** and confirm with your phone PIN/fingerprint.
3. **Enable App Guard Accessibility Service**:
   - Tap **Open Accessibility Settings** → **Downloaded apps** → **Focus Launcher App Guard** → turn **ON**.
   - *(Focus Launcher only reads the foreground app's package name—never screen content.)*
4. **Grant Usage Access**:
   - Tap **Open Usage Access** → select **Focus Launcher** → turn **Permit usage access ON**.
5. **Enable MIUI / HyperOS Autostart**:
   - Tap **Open Autostart Settings** → turn **ON** for Focus Launcher.
6. **Set Battery Saver to "No restrictions"**:
   - Tap **Open Battery Settings** → choose **No restrictions** (prevents MIUI/HyperOS from killing App Lock).
7. **Set as Default Home App**:
   - Tap **Choose Default Home** → select **Focus Launcher**.
   - *(Note: MIUI/HyperOS may automatically switch from full-screen gestures to 3-button navigation when using a third-party launcher. Focus Launcher's layout automatically adjusts its bottom padding for both.)*

---

## Tech Stack
- **Android Gradle Plugin**: 9.5.0 (built-in Kotlin enabled, no `kotlin-android` plugin)
- **Gradle**: 9.6.0 (provisioned by `gradle/actions/setup-gradle@v6`, no `gradle-wrapper.jar` needed)
- **Kotlin**: 2.5.0 + Compose Compiler plugin
- **Jetpack Compose BOM**: `2026.12.00` (Material 3 `1.5.0` stable with Material 3 Expressive)
- **Storage**: Jetpack DataStore Preferences `1.3.0` (100% offline, zero Room/Hilt/network dependencies)
- **Biometrics**: AndroidX Biometric `1.4.0`
- **Startup Optimization**: ART Baseline Profile + `profileinstaller:1.4.1` + R8 full mode + resource shrinking

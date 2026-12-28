# BrainArena – Setup & Build Instructions

## Prerequisites
- **Java Development Kit (JDK)**: JDK 11 or higher (project `sourceCompatibility` and `targetCompatibility` are set to `JavaVersion.VERSION_11`).
- **Android SDK**: `compileSdk 36` (`minorApiLevel = 1`), `minSdk 26`, `targetSdk 36`.
- **Network / API Keys**: None required. BrainArena is **100% offline** with no `INTERNET` permission, no Firebase configuration, and no external API keys.

---

## Building from Command Line

Run Gradle directly from the project root directory:

1. **Run Unit & Robolectric Tests**:
   ```bash
   gradle :app:testDebugUnitTest
   ```
   Test XML reports are generated under `app/build/test-results/testDebugUnitTest/` and HTML reports under `app/build/reports/tests/testDebugUnitTest/index.html`.

2. **Build the Debug APK**:
   ```bash
   gradle assembleDebug
   ```
   The compiled debug APK is output to:
   ```
   app/build/outputs/apk/debug/app-debug.apk
   ```

---

## Opening in Android Studio
1. Open the repository root folder in Android Studio.
2. Wait for Gradle Sync to resolve local AndroidX, Material 3, Room, and WorkManager dependencies.
3. Select the `app` run configuration and launch on an Android 8.0+ (`API 26+`) emulator or physical device.

---

## First-Run Walkthrough
1. **Splash & Onboarding**: Brief welcome intro explaining offline privacy and cognitive modules.
2. **Account or Guest Entry**: Create a local password-protected profile (salted PBKDF2) or tap **Continue as Guest** to play immediately; guests can upgrade later from Profile/Settings without losing progress.
3. **Train & Assess**: Launch any of the 5 games from **Home** or **Games**, complete your **Daily Training** routine, or take a full 5-domain **Brain Assessment** from the **Training** tab.
4. **Backup & Restore**: Open **Settings → Local Data Backup** to export or restore your local training data as a JSON file via the Android system document picker.

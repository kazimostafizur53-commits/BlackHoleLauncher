# Black Hole Launcher — Corrected Source Project

**Package:** `com.blackhole.launcher`  
**Display name:** Black Hole Launcher  
**Minimum Android:** 8.0 (API 26)  
**Build SDK:** Android 35  
**Build toolchain:** JDK 17 + Gradle 8.9

## Build APK with GitHub Actions

1. Push the source project to the `main` branch.
2. Open **Actions → Black Hole Launcher Android Build**.
3. Open the completed workflow run.
4. Download the artifact named `Black-Hole-Launcher-debug-apk`.
5. Extract the artifact and install `app-debug.apk` on the phone.
6. Press the phone's Home button and select **Black Hole Launcher**.

## Build locally

Requirements: JDK 17, Android SDK 35, Gradle 8.9.

From the project root:

```bash
chmod +x scripts/build.sh
./scripts/build.sh
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`

## Implemented

- Android HOME launcher entry point.
- Dark home screen, date and 12-hour clock display.
- Tap clock/date to open Android Date & Time settings.
- Custom Canvas-based black-hole-inspired animation.
- Animation on/off setting saved in SharedPreferences.
- Compass heading using the phone's rotation-vector sensor.
- System brightness slider after granting Android's Modify system settings access.
- Installed-app drawer with launch actions and vertical scrolling.
- Three-page in-app control panel.
- Settings shortcuts for battery, wallpaper, notifications access and Android settings.

## Platform limitations / not yet implemented

This is a regular third-party launcher, not a privileged system app. It cannot replace Android's secure lock screen or global notification shade, nor manage biometric unlock. Android restricts direct toggling of Wi-Fi, mobile network, airplane mode and some other controls; this panel opens related system settings.

Torch direct-toggle, weather service, custom icon-pack rendering, home-screen shortcut editing/reordering, notification display and lock-screen UI are not implemented yet. The app drawer uses installed apps' original icons.

This is a corrected functional starter release, not yet a pixel-perfect copy of the reference screenshots.

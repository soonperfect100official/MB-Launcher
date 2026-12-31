# Bilal Launcher 15.1

An Android Studio project for a lightweight, AMOLED-friendly Android HOME launcher prototype. The current implementation focuses on the core launcher flow: becoming a selectable HOME app, showing installed launchable apps, searching the app drawer, opening apps, and saving a few launcher preferences.

## Project status

This repository started as an empty README-only repository. This delivery is a working starter project, not the full premium feature set in the original product brief. It does **not** yet implement hosted Android widgets, a weather service, depth segmentation, wallpaper downloads, icon-pack replacement, app freezing, or the extensive customization engines. Those features need separate implementation, provider integrations, device testing, and (in some cases) privileged access.

## Build

Requirements: Android Studio with JDK 17, Android SDK Platform 35, Android Gradle Plugin 8.7.3, and Gradle 8.9.

1. Open this directory in Android Studio and allow Gradle sync to complete.
2. Select **Build > Build Bundle(s) / APK(s) > Build APK(s)**, or run `gradle assembleDebug` with a compatible Gradle 8.9 installation.
3. The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.
4. Install with `adb install -r app/build/outputs/apk/debug/app-debug.apk`, then choose **Bilal Launcher** in Android's Home app settings.

The Gradle wrapper scripts/JAR and Android SDK are not included. The current execution environment had no Android SDK, Gradle installation, emulator, or resolvable Google Maven host, so no APK was compiled or device-tested here. Do not treat an APK as delivered until an actual build produces that file.

## Release signing

Create and protect your own signing key, configure signing through local Gradle properties or environment variables, and build `assembleRelease`. Never commit keystore files or passwords. The release variant is intentionally unsigned unless you configure signing.

## Included features

- Android HOME intent filter; the launcher can be selected as the default Home app.
- Installed launcher activity list and app launching.
- Searchable, alphabetically sorted app drawer.
- Responsive home layout, clock/date, AMOLED-oriented styling, swipe-up drawer gesture.
- Persistent app-grid column, icon-label, and dock-visibility preferences.
- About information for Bilal Launcher 15.1.

## Research notes and attribution

No third-party launcher source code or artwork is copied into this project. Research references for follow-up (the references below were not exhaustively audited during this implementation):

- [Android app shortcuts and launcher overview](https://developer.android.com/develop/ui/views/launch)
- [Android package visibility](https://developer.android.com/training/package-visibility)
- [Jetpack Compose setup](https://developer.android.com/develop/ui/compose/setup)
- [App widgets overview](https://developer.android.com/develop/ui/views/appwidgets/overview)
- [WallpaperManager reference](https://developer.android.com/reference/android/app/WallpaperManager)
- [AOSP Launcher3](https://android.googlesource.com/platform/packages/apps/Launcher3/)
- [Lawnchair source repository](https://github.com/LawnchairLauncher/lawnchair)
- [Neo Launcher source repository](https://github.com/NeoApplications/Neo-Launcher)

External page retrieval was blocked by unavailable DNS in this environment, so upstream source files and licenses were not inspected. No external project dependency or artwork is integrated. Re-check each upstream license and notices before incorporating its code or assets. Android 15 does not grant an ordinary third-party launcher privileged lock-screen control or app suspension capability; those require system/owner-level privileges.

## Known limitations and QA

- No debug or release APK is included because this environment could not resolve/download the Android build toolchain.
- No emulator or physical Android device was available; installation, HOME selection, rotation, reboot, memory, battery, and runtime behavior still require device verification.
- Search uses Android's package visibility-filtered launcher activities.
- Preferences use app-private `SharedPreferences`; the app list is queried again when the activity resumes.
- The project has not yet been validated by a successful Android Gradle build.

Checks actually performed: parsed all Android XML resources successfully; verified HOME intent/version/target SDK/About strings in source; checked the source ZIP archive integrity. `gradle assembleDebug` was attempted and could not start because `gradle` is not installed. These checks do not substitute for compiling or running the application.

# LUMINUS DSU Loader

**Developer:** Sane Hyuke

LUMINUS DSU Loader is a clean Android app for preparing a GSI image for a Dynamic System Update (DSU). This project is implemented independently and does not copy source code from other DSU loader apps.

## What it does

- Lets you pick a local GSI image (`.img`, `.raw`, or `.img.gz` / `.raw.gz`).
- Validates the selected image and detects DSU ZIP packages.
- Prepares a raw image as a gzip file in app-owned external storage for shell/ADB access.
- Configures DSU `system` and `userdata` sizes (with minimum/recommended size based on the image).
- Generates the ADB DSU install command (AOSP) to copy and run from a computer.
- Optional direct Root mode: requests Root permission and runs the DSU start command on-device.

## Material Design 3

The UI uses Material 3 components and **Dynamic Color** (`Theme.Material3.DynamicColors.DayNight`), so on supported Android versions (Android 12+) the app follows the system wallpaper/Material You color palette. The UI also uses Material color roles.

## Technical basis

- Android Open Source Project documentation for Dynamic System Updates: https://source.android.com/docs/core/ota/dynamic-system-updates
- AOSP Settings DSU Loader behavior and `DynamicSystemInstallationService` are used as platform references.

The platform `DynamicSystemClient` is a hidden/System API and its install entry points require `INSTALL_DYNAMIC_SYSTEM`, so an ordinary third-party APK cannot rely on that API directly. The AOSP flow uses a system frontend or an ADB shell command. This app keeps ADB and Root as execution modes rather than assuming the permission is available.

## Independent implementation plan

1. Inspect local GSI images and DSU ZIP packages, validating partition names before extraction.
2. Prepare images in app-owned external storage so shell execution modes can read them.
3. Run a generated DSU command through ADB or Root and show status.
4. Add optional Magisk system mode / ZIP package handling after the basic modes work.
5. Add session controls, diagnostics, and recovery actions against AOSP DSU behavior.

## Build

Requires JDK 17 or newer and Android SDK Platform 37 / Build Tools 37.0.0.

```sh
./gradlew assembleDebug
```

## Releases

In GitHub Actions, run **Build and publish release** and enter a version such as `1.0.0`. The workflow builds a debug APK, creates the matching `v1.0.0` tag, and publishes a GitHub Release with generated notes. The APK is debug-signed, not a production-signed store build.

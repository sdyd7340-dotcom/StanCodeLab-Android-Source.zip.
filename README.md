# StanCodeLab 2.0 — Android prototype

StanCodeLab is a standalone Android app with a local Lua editor, console, device diagnostics, and a display-refresh preference for **its own app window only**.

## Features in this source

- Device/SoC identification, including Snapdragon 8s Gen 4 (SM8735).
- Local Lua editor, save/load of editor text, and console output.
- Reduced Lua environment: file, OS, Java-bridge, debug, and package-loading libraries are removed. This is **not a hardened sandbox** and it does not impose execution quotas. Run only scripts you trust.
- Display modes reported by Android, RAM and battery status, Battery Saver, and thermal status.
- Preferred refresh-rate request for the StanCodeLab window only. Android/OEM policy may override it.

## Important limitations

This app does **not** inject into Roblox, execute scripts inside Roblox, bypass anti-cheat, modify other apps, change CPU/GPU clocks, or guarantee FPS in third-party games. Its refresh-rate preference applies only to its own window.

## Build on GitHub Actions

The repository includes `.github/workflows/build-apk.yml`. It builds a debug APK on pushes to `main` and can also be started manually.

1. Open the repository's **Actions** tab.
2. Select **Build Stan Code Lab APK**.
3. Press **Run workflow**.
4. Open the completed run and download the `Stan-Code-Lab-debug-apk` artifact.

The workflow uses JDK 17, Android SDK 35, Android Gradle Plugin 8.7.3, and Gradle 8.9. This project does not include a Gradle Wrapper, so the workflow installs the pinned Gradle distribution and invokes `gradle` directly.

## Build locally

Use JDK 17, Android SDK Platform 35, and Gradle 8.9, then run:

```bash
gradle --no-daemon :app:assembleDebug
```

The output is `app/build/outputs/apk/debug/app-debug.apk`.

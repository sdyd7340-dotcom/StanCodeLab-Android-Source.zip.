# Research notes — 2 December 2026

## Evidence from the provided Delta APK

The APK is a ZIP-compatible Android package. Its asset archive `assets/gloop/dlt.zip` contained 74 entries, including `NewUI.png`, `OldUI.png`, and image assets for Home, Console, Settings, Cloud, Execute, Clear, File, Save, Clipboard, notification types, and status icons. The `NewUI.png` reference depicts a top navigation bar with home, terminal, gamepad, cloud and settings destinations; network/FPS pills; an editor area; and Execute/Clear/Paste/Execute Clipboard controls.

This resource archive does not provide a complete, authoritative inventory of runtime settings. No claim is made that the performance controls in this prototype are copied from or confirmed as Delta features.

## Android public APIs used

- `Build.SOC_MODEL` and `Build.SOC_MANUFACTURER` are available from API 31 (Android 12). On older versions the app falls back to hardware/board strings and a best-effort `/proc/cpuinfo` read.
- `Display.getSupportedModes()` returns modes that Android reports as supported for that display. The app shows those values, but system/OEM policy can still choose a different active mode.
- `WindowManager.LayoutParams.preferredRefreshRate` is a preference for the app's own window. Android's documentation describes it as a requested/preferred rate, not a guarantee.
- Thermal status is available from API 29. The app polls the public thermal status and reduces its own display-rate request under Moderate/Severe conditions.
- The Android Dynamic Performance Framework (ADPF) is designed for apps/games to respond to CPU and thermal behavior. A generic companion app cannot use it to change another app's rendering pipeline or clocks.

## Chipset reference used for this device profile

The official vivo iQOO Z10 Turbo Pro specification page identifies its CPU as 4th Generation Snapdragon 8s and lists an eight-core design. Qualcomm's official Snapdragon 8s Gen 4 product brief identifies part number SM8735 and lists display support up to WQHD+ at 144 Hz. This is why the detector recognizes SM8735 as Snapdragon 8s Gen 4 and its initial recommendation is Performance.

## Source links

- Android Build API: https://developer.android.com/reference/android/os/Build
- Android Display API: https://developer.android.com/reference/android/view/Display
- Window preferred refresh rate: https://developer.android.com/reference/android/view/WindowManager.LayoutParams#preferredRefreshRate
- PowerManager thermal API: https://developer.android.com/reference/android/os/PowerManager
- Android ADPF overview: https://developer.android.com/games/optimize/adpf
- Android thermal guidance: https://developer.android.com/games/optimize/adpf/thermal
- vivo iQOO Z10 Turbo Pro specifications: https://www.vivo.com.cn/vivo/param/iqooz10turbopro
- Qualcomm Snapdragon 8s Gen 4: https://www.qualcomm.com/smartphones/products/8-series/snapdragon-8s-gen-4-mobile-platform
- Qualcomm Snapdragon 8s Gen 4 product brief (SM8735): https://www.qualcomm.com/content/dam/qcomm-martech/dm-assets/documents/Product-Brief-Snapdragon-8s-Gen-4.pdf

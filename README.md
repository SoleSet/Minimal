# MINIMAL — Minimalist Android Personalization Ecosystem

**MINIMAL** is an original, open-source, AMOLED-optimized Android home launcher and personalization ecosystem crafted for the **Nothing Phone (2a)** and modern Android devices. Built with Kotlin, Jetpack Compose, Material 3, Room, and Jetpack DataStore — with **zero root**, **zero telemetry**, and **no `INTERNET` permission**.

## Core Highlights
- **Genuine Android HOME Launcher**: Full `CATEGORY_HOME` + `RoleManager.ROLE_HOME` integration, `LauncherApps` discovery (including work profiles), `LruCache` icon caching, Android app shortcuts, custom renaming, favorites, and hidden apps.
- **Niagara-Inspired Calm Navigation**: Pure Black AMOLED home screen, right-edge Alphabet Wave Rail with haptic ticks, keyboard-first ranked instant search, and configurable non-conflicting gestures.
- **Charging Studio**: Four minimalist animated experiences (Circular Ring, Vertical Column, Typography-Only, Monochrome Matrix) with real `BatteryManager` telemetry (percentage, power source, temperature, voltage, estimated wattage, health) and optional sound/vibration cues.
- **Lock-Screen & AOD Companion**: Full-screen burn-in-safe AMOLED AOD preview, curated & Photo-Picker wallpapers, and native `WallpaperManager` application — preserving Android biometrics and Nothing OS security.
- **AppWidgetHost Widget Engine**: Host, bind, configure, resize, reorder, and persist standard Android home widgets alongside an optional built-in Minimal Clock & Battery widget.
- **Privacy-First Opt-In Notification Hub**: Strictly opt-in `NotificationListenerService` with categorized active notifications, minimal dot/count badges, content masking, and optional on-device Room history.
- **14-Section Settings Dashboard**: Appearance, Home Screen, Applications, Icons, Typography, Gestures, Widgets, Notifications, Charging Studio, Lock-Screen Companion, Performance, Privacy, Backup & Restore (SAF JSON), and About MINIMAL.

## Installation
1. Build debug APK: `gradle :app:assembleDebug`
2. Build release AAB: `gradle :app:bundleRelease`
3. Install on your Nothing Phone (2a) or Android device (Android 7.0 / API 24+, optimized for Android 14/15/16).
4. Open **Minimal** and tap **Set Minimal as Home** (or go to *Settings → Apps → Default apps → Home app*).

## Documentation
- [Architecture Overview](docs/ARCHITECTURE.md)
- [Privacy & Permissions Audit](docs/PRIVACY_AND_PERMISSIONS.md)
- [Nothing Phone (2a) Compatibility Matrix](docs/COMPATIBILITY_MATRIX.md)

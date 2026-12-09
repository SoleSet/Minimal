# Feature Compatibility Matrix (Nothing Phone (2a) & Android)

| Feature | Implementation | Root / ADB Required? | Platform Notes |
|---|---|---|---|
| Default HOME Launcher | `CATEGORY_HOME` + `RoleManager.ROLE_HOME` | No | Full native support on Nothing OS (Android 14/15/16) |
| Work Profile & App Shortcuts | `LauncherApps` + `UserManager` | No | Shortcuts require MINIMAL to be active default Home app |
| Third-Party Icon Packs | `appfilter.xml` resource loader | No | Compatible with standard ADW / Nova icon packs |
| Android Widgets (`AppWidgetHost`) | Bind, configure, resize, persist | No | Supports installed system & third-party widgets |
| Built-In Clock & Battery Widget | `MinimalClockBatteryWidgetProvider` | No | Works inside MINIMAL and external launchers |
| Charging Studio | In-app UI + `BatteryManager` + optional notification | No | Android restricts background activity launch & system lock-screen charging replacement without system privileges |
| Lock-Screen & AOD Companion | `WallpaperManager` (`FLAG_LOCK`) + Full-screen AOD preview | No | Preserves Nothing OS secure lock screen, fingerprint sensor, biometrics, and hardware AOD firmware |
| Notification Badges & Hub | Opt-in `NotificationListenerService` | No | Preserves native Nothing OS notification shade & quick settings |
| Custom Wallpapers & Backups | Android Photo Picker & SAF | No | Google Play Policy compliant (zero broad storage permissions) |

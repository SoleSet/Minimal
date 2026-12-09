# MINIMAL Architecture

MINIMAL follows a clean, modular MVVM architecture designed for cold-start speed, zero background polling, and strict separation between Android platform APIs and Jetpack Compose UI.

## Package Structure
```text
app/src/main/java/com/example/
├── MinimalApplication.kt          # Lightweight manual DI container
├── MainActivity.kt                # Edge-to-edge HOME activity + AppWidgetHost lifecycle
├── core/
│   ├── design/                    # MINIMAL DESIGN theme, 5 color schemes, custom bundled fonts
│   ├── database/                  # Room database (AppMetadata, SearchHistory, PlacedWidget, NotificationLog)
│   └── preferences/               # Jetpack DataStore repository + JSON Backup Codec
├── platform/
│   ├── packages/                  # LauncherApps/PackageManager repo, LruCache icons, Icon Packs, RoleManager
│   ├── battery/                   # Event-driven BatteryManager/BroadcastReceiver telemetry flow
│   ├── notifications/             # Opt-in NotificationListenerService + in-memory state store
│   └── widgets/                   # AppWidgetHost manager + built-in MinimalClockBatteryWidgetProvider
└── features/
    ├── launcher/                  # LauncherViewModel unifying state flows
    ├── gestures/                  # System-safe GestureResolver & edge-exclusion classifier
    ├── home/                      # HomeScreen, WallpaperLayer, ClockHeader, AlphabetWaveRail
    ├── appdrawer/                 # Vertical A–Z / Recent / Installed drawer
    ├── search/                    # Ranked keyboard-first instant search
    ├── charging/                  # Charging Studio (4 Canvas/Type engines + live telemetry)
    ├── lockscreen/                # Lock-Screen & AOD Companion + WallpaperManager apply
    ├── notifications/             # Privacy-first Notification Hub
    ├── widgets/                   # Widget Engine browser & layout editor
    └── settings/                  # 14-section Personalization Dashboard
```

## Performance & Battery Principles
- **No Polling**: Battery state updates exclusively via `ACTION_BATTERY_CHANGED` / `ACTION_POWER_CONNECTED` / `ACTION_POWER_DISCONNECTED` while observed.
- **Bounded Icon Cache**: `LruCache<String, ImageBitmap>(180)` prevents repeated `PackageManager` icon decoding and bitmap churn.
- **Event-Driven App Indexing**: Uses `LauncherApps.Callback` to react to installs/removals without polling.
- **AMOLED Pixel Off**: Default `#000000` canvas turns off OLED subpixels on Nothing Phone (2a) displays.
- **Battery-Conscious Mode**: Disables non-essential animations and crossfades on demand.

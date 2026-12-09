# Privacy & Permissions Documentation

MINIMAL is engineered as a **100% local, privacy-first Android launcher**.

## Privacy Guarantees
1. **No `INTERNET` Permission**: MINIMAL does not declare `android.permission.INTERNET` in `AndroidManifest.xml`. It is architecturally incapable of transmitting your app list, search history, or notifications to any remote server.
2. **Zero Analytics / Zero Ads**: No third-party tracking, crash-reporting, or advertising SDKs are bundled.
3. **Local-Only Persistence**: Preferences are stored locally in Jetpack DataStore; favorites, custom names, widget placements, and optional logs are stored locally in SQLite via Room.
4. **Zero-Permission Media & Backups**: Custom wallpapers use Android's **Photo Picker** (`PickVisualMedia`) and JSON backups use the **Storage Access Framework** (`CreateDocument` / `OpenDocument`) — requiring zero broad storage permissions.

## Declared Permissions Audit
| Permission | Type | Why It Is Needed | Required by Default? |
|---|---|---|---|
| `QUERY_ALL_PACKAGES` | Install-time | Required by Android 11+ for a genuine HOME launcher to index and launch installed applications. | Yes (Launcher core) |
| `VIBRATE` | Install-time | Tactile tick feedback on the Alphabet Wave Rail and optional Charging Studio connection pulse. | Yes (Normal) |
| `SET_WALLPAPER` | Install-time | Applies selected wallpapers in Wallpaper & Lock-Screen Companion via `WallpaperManager`. | Yes (Normal) |
| `REQUEST_DELETE_PACKAGES` | Install-time | Opens Android's native confirmation dialog when choosing Uninstall from an app's long-press menu. | Yes (Normal) |
| `POST_NOTIFICATIONS` | Runtime (API 33+) | Requested **only** if the user explicitly enables the optional Charging Studio notification. | No (Opt-in) |
| `BIND_NOTIFICATION_LISTENER_SERVICE` | Special System Access | Authorized **only** if the user explicitly grants Notification Access in Android Settings for minimal badges/hub. | No (Opt-in) |

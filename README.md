# MonochromeSettings

Standalone Kotlin Android app (Android 10+ / API 29+) with a minimalist matte-black Settings-style home screen and a secondary WebView activity.

## Overview
- **`SettingsActivity` (Launcher):** Matte-black Settings list (`#0c0c0c` background, `#141414` row surfaces, `#242424` dividers, `#eaeaea` text) with placeholder rows and an overflow menu (`⋮` → **More** → **Developer options**) that opens an `AlertDialog` before launching `WebClientActivity`.
- **`WebClientActivity`:** Full-screen `WebView` with `FLAG_SECURE`, JavaScript, DOM storage, persistent cookies via `CookieManager`, mobile Chrome User-Agent, scheme/host filtering (`discord.com` allowed; `market://`, `intent://`, `discord://`, and other external schemes blocked), focus-loss exit via `finish()` + `overridePendingTransition(0, 0)` (guarded for file pickers), and history-aware back navigation.

## Build
```bash
./gradlew assembleDebug
```
The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Configuration
To point the WebView at a local asset bundle instead of Discord web, update `START_URL` in `app/src/main/java/com/monochrome/settings/WebClientActivity.kt` (for example, `"file:///android_asset/index.html"`).

## Dependencies
- `androidx.appcompat:appcompat:1.7.0`
- `com.google.android.material:material:1.12.0`

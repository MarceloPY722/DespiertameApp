# Despiertame!! — AGENTS.md

Android app (Kotlin + Jetpack Compose + Material 3) that triggers an alarm when arriving at a chosen map destination. No paid APIs, no Google Maps SDK, no Google Cloud billing account.

## Quick start

```bash
./gradlew assembleDebug                                    # build debug APK
adb install app/build/outputs/apk/debug/app-debug.apk       # install on device
```

## Tech

| Layer | Library | Notes |
|---|---|---|
| Map | osmdroid 6.1.18 | OpenStreetMap — no API key |
| Geocoding | Nominatim (OkHttp) | Free — set `User-Agent` header |
| Geofencing | Google Play Services Location 21.3.0 | Free, no billing |
| Local storage | DataStore Preferences | |
| Background | Foreground Service + AlarmManager | |
| Min / target / compile SDK | 26 / 35 / 35 | |
| Kotlin | 2.0.21 | Compose compiler plugin |
| Gradle | 8.9 (wrapper) | AGP 8.7.0, JDK 17 |

## Commands

- Build APK: `./gradlew assembleDebug`
- No test, lint, typecheck, or pre-commit scripts exist yet.

## Structure

- App module `:app` (`com.despiertame.app`)
- Nav: `splash` → `onboarding` (if no fine location permission) → `home` (map + search) ↔ `alarm`
- Entry: `MainActivity.kt` — sets up NavHost + DataStore + permission launchers
- Permissions guided step-by-step in `OnboardingScreen` (inline in `MainActivity.kt`)
- Theme: `DespiertameTheme(darkTheme)` in `Theme.kt` — supports light/dark/system. Theme mode stored in `SettingsDataStore`.
- Favorites (up to 10): `FavoritesDataStore` (JSON array in DataStore), UI in `FavoritesSheet` (bottom sheet on `HomeScreen`)
- User profile: global nickname + avatar photo stored in `SettingsDataStore`. Edited via `ProfileDialog`. Markers use `AvatarDrawable` (circular photo or default circle+pin icon).
- Search: Nominatim query includes `&accept-language=es` for Spanish results.

## Gotchas

- **Project directory must NOT contain `!`** — Kotlin compiler treats `!` as a JAR path separator. This repo uses `DespiertameApp-test`, which is safe. If cloning elsewhere, avoid `!` in the path.
- **No API keys needed** for maps, geocoding, or geofencing.
- Nominatim requires a `User-Agent` header (set in `NominatimApi.kt`).
- Alarm sound: defaults to system ringtone via `RingtoneManager`. To use a custom sound, place the file at `res/raw/alarm_sound.wav` and swap the `R.raw.alarm_sound` line in `AlarmForegroundService.kt`.
- Font: `res/font/realistic_nature.ttf` ("Realistic Nature"). If missing, the app falls back gracefully.
- `local.properties` points to `/opt/android-sdk` — adjust for other environments.
- No tests exist anywhere in the project.

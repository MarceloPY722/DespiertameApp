<div align="center">
  <img src="app/src/main/res/drawable/ic_launcher_foreground.png" width="96" height="96" alt="Despiertame!! logo"/>
  <h1>Despiertame!! ⏰📍</h1>
  <p><strong>Native Android alarm that triggers when you arrive at a chosen map destination.</strong></p>
  <p>Zero paid APIs · Zero API keys · Zero Google Cloud billing</p>
</div>

---

## Overview

Despiertame!! is an Android app built with **Kotlin** and **Jetpack Compose (Material 3)**.  
Pick a destination on the map, set a geofence radius, and the app will wake you up with an alarm when you arrive — even with the screen off.

**Built entirely with free services:** OpenStreetMap for maps and geocoding, Google Play Services Location for geofencing. No Google Maps SDK, no API keys, no credit card required.

## Features

- **Interactive map** with osmdroid (OpenStreetMap) — tap to select a destination
- **Address search** powered by Nominatim with Spanish-language results
- **Geofence alarm** — triggers when you enter the radius of your destination
- **Foreground service** — works in background and after reboot
- **Favorites** — save up to 10 favorite destinations
- **User profile** — set a nickname and avatar photo displayed on the map
- **Dark / Light / System theme** with fullscreen mode
- **Step-by-step permission onboarding** — location, notifications, battery optimization
- **Custom alarm sound** support (defaults to system ringtone)

## Tech stack

| Layer | Library | Notes |
|---|---|---|
| Language | **Kotlin** 2.0.21 | Compose compiler plugin |
| UI | **Jetpack Compose** + **Material 3** | BOM 2024.12.01 |
| Maps | **osmdroid** 6.1.18 | OpenStreetMap, no API key |
| Geocoding | **Nominatim** (OkHttp 4.12) | Free, requires `User-Agent` |
| Geofencing | **Google Play Services Location** 21.3.0 | Free, no billing |
| Navigation | **Navigation Compose** 2.8.5 | |
| Persistence | **DataStore Preferences** 1.1.1 | |
| Background | **Foreground Service** + **AlarmManager** | |
| Min SDK | **26** (Android 8.0) | |
| Target SDK | **35** | |
| Build | **Gradle** 8.9 + **AGP** 8.7.0 + **JDK 17** | |

## Quick start

```bash
# Clone the repo (avoid '!' in the path — see below)
git clone https://github.com/YOUR_USER/DespiertameApp.git
cd DespiertameApp

# Build the debug APK
./gradlew assembleDebug

# Install on connected device
adb install app/build/outputs/apk/debug/app-debug.apk
```

> **Important:** The project directory must **not** contain the `!` character anywhere in its path, as the Kotlin compiler interprets `!` as a JAR path separator.

## Project structure

```
app/src/main/java/com/despiertame/app/
├── MainActivity.kt                 # Entry point, NavHost, onboarding, theme
├── ui/
│   ├── splash/SplashScreen.kt      # Animated splash with logo
│   ├── home/HomeScreen.kt          # Map, search, favorites, profile controls
│   ├── home/FavoritesSheet.kt      # Bottom sheet for saved destinations
│   ├── home/ProfileDialog.kt       # Nickname and avatar picker dialog
│   ├── alarm/AlarmScreen.kt        # Full-screen alarm triggered on arrival
│   └── theme/                      # Color.kt, Type.kt, Theme.kt
├── geofence/
│   ├── GeofenceHelper.kt           # Geofence create/remove operations
│   └── GeofenceBroadcastReceiver.kt # Listens for geofence transitions
├── service/
│   ├── AlarmForegroundService.kt    # Foreground service + alarm media player
│   └── BootReceiver.kt             # Restores alarm after device reboot
├── data/
│   ├── DestinationDataStore.kt     # Current alarm destination persistence
│   ├── FavoritesDataStore.kt       # Up to 10 favorite destinations
│   ├── SettingsDataStore.kt        # Theme mode, nickname, avatar path
│   └── NominatimApi.kt             # OpenStreetMap geocoding client
└── util/
    ├── PermissionHelper.kt         # Runtime permission checks
    ├── AvatarDrawable.kt           # Circular photo or default pin bitmap
    └── AvatarLocationOverlay.kt    # Custom osmdroid overlay for user location
```

## Customization

**Change the alarm sound** — place a `.wav` / `.mp3` / `.ogg` file at `res/raw/alarm_sound.wav` and uncomment the relevant line in `AlarmForegroundService.kt`. By default it uses the system ringtone.

**Change the font** — place a `.ttf` font at `res/font/realistic_nature.ttf` and swap the font family in `Type.kt`. The app falls back to Roboto if the file is missing.

## Permissions

The app guides the user through each permission with in-app explanations:

1. **Fine location** — to show the map and select a destination
2. **Background location** — geofencing while the app is in background
3. **Notifications** (Android 13+) — alarm alerts and persistent service notification
4. **Battery optimization exemption** — reliable background operation

## License

Personal use. Distributed as a reference open-source project.
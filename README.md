# LYD Cockpit Mobile

A native Android Studio project using Kotlin and Jetpack Compose. It wraps an existing Cockpit WebUI in an Android WebView and adds a compact mobile toolbar.

## Open in Android Studio

1. Clone or download this repository.
2. Open the repository root in Android Studio.
3. Use JDK 17 and install Android SDK 35 if prompted.
4. Allow Gradle sync, then run the `app` configuration on an Android device or emulator.

## Features

- Cockpit server address configuration
- Username and password fields
- Embedded Cockpit WebUI
- Back, forward, refresh, and disconnect controls
- Dedicated keyboard button
- Portrait and landscape responsive layout
- HTTP authentication callback for servers that request HTTP auth

## Security and behavior notes

- The current repository implementation stores the entered address and credentials in app-private SharedPreferences. **The credentials are not encrypted in this repository version.** Do not use it on a shared or untrusted device until encrypted storage is implemented.
- Cockpit's ordinary web login form is not automatically filled or submitted.
- Prefer HTTPS with a trusted certificate. HTTP is enabled for local-network setups but does not encrypt traffic.
- The WebView blocks navigation to a different origin.
- This app displays Cockpit's existing WebUI; it does not reimplement Cockpit APIs or server features.

## Project structure

- `app/src/main/java/com/lyd/cockpitmobile/MainActivity.kt` — Compose UI and embedded WebView
- `app/src/main/AndroidManifest.xml` — Internet permission and launcher activity
- `app/build.gradle.kts` — Android and Compose dependencies

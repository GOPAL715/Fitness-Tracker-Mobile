# FitTrack Mobile

Standalone Android mobile application for FitTrack.

This project contains the Capacitor Android shell, native Health Connect bridge,
push integration, biometric lock, and widget. The web application and backend
remain in the parent repository.

## Build

1. From the parent project, build and sync the web assets:

   ```powershell
   npm run build
   npx cap sync android
   ```

2. Open this directory in Android Studio, or run:

   ```powershell
   .\gradlew.bat assembleDebug
   ```

3. Install the APK on an Android device with Health Connect available. Grant
   Health Connect permissions in the app, then use Profile → Health integrations
   → Sync now.

## Relationship to the parent project

This is an independent nested Git repository copied from `native/android` so it
can be versioned and opened as a mobile-only project. Changes to the mobile app
should be committed here; shared web/backend changes stay in the parent repo.


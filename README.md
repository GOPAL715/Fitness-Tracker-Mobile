# Fitness-Tracker-Mobile

Mobile clients for FitTrack, maintained independently from the web application
and backend.

## What is included

- `app/` — Capacitor Android application shell.
- `app/src/main/java/app/fittrack/mobile/` — Android Health Connect bridge
  (`FitTrackHealthPlugin.kt`, `HealthConnectReader.kt`), the automatic sync
  (`BackgroundSyncWorker.kt` + `BackgroundSyncEngine.kt`, WorkManager ~hourly)
  and the native session broker (`BackgroundSyncStore.kt`) it shares with the
  web layer so refresh-token rotation has a single owner.
- `native/health-connect-android/` — standalone Android Health Connect
  companion, including delta sync, 30-day backfill, permissions, and
  WorkManager background sync.
- `native/healthkit-ios/` — iOS HealthKit companion and upload contract.
- `native/ios-widget/` — iOS widget source for today's activity summary.
- `native/watchos/` — watchOS steps glance app.
- `native/wear-os/` — Wear OS steps display app.
- `README.md` — this setup and architecture guide.

The web frontend and Spring backend remain in the parent FitTrack repository.
This repository communicates with the backend through the documented health
ingest API: `POST /api/v1/health/devices/{id}/records`.

## Health-data flow

1. Android Health Connect or Apple Health provides source records.
2. The mobile bridge reads steps, active calories, weight, and body fat.
3. The mobile client uploads records with the user's timezone and device id.
4. The backend validates, deduplicates by source record id, and recomputes
   daily aggregates.
5. The app displays the refreshed totals after a successful sync.

The in-shell Android app aggregates steps and active calories on-device per
local day with Health Connect's own `aggregate()` API (one stable record per
day, `fittrack-hc-steps-<date>` / `fittrack-hc-active-calories-<date>`, so the
totals match the Health Connect app and replaying a sync updates today's total
in place); weight and body fat stay raw instant records with their Health
Connect ids. The standalone Android companion uses a Health Connect changes
token for incremental sync and merges the trailing 30-day window; replaying a
record is safe for every client because the server upserts by `record_id`.

Sync in the Android shell is automatic: once you have signed in and tapped
**Sync phone health data** once (which registers the device and grants the
Health Connect permissions), the app re-syncs when it opens, whenever it
returns to the foreground, every few minutes while it stays open, and about
once an hour in the background via WorkManager (`BackgroundSyncWorker`) even
when the app is closed. While the Today tab is open and visible, the step tile
also polls Health Connect's today total every 5 seconds (`readTodayTotals`, one
local aggregate read, no upload) so the count climbs live as you walk. The
manual button still works and reports errors explicitly; Profile shows when
automatic sync is on and when it last ran. The native worker skips silently
while signed out, when Health Connect permission is missing, or when the token
pair can no longer be refreshed.

The clients inspect the server's `records_rejected` response. A rejected batch
fails the sync and does not advance the Health Connect token or HealthKit anchor,
so validation or timezone errors can be corrected and retried instead of silently
losing records.

## Android build

The Android Gradle project lives at this repository's root (`app/` module); the
reviewed web bundle is vendored at `app/src/main/assets/public`. Gradle builds
directly from there — `cap sync` is not used (its `webDir` would point at the
same directory it copies into).

1. Install the Capacitor plugin dependencies (`capacitor.settings.gradle`
   includes them from `node_modules`):

   ```powershell
   npm ci
   ```

2. Open this directory in Android Studio, or run:

   ```powershell
   .\gradlew.bat :app:assembleDebug
   ```

3. Install the APK on an Android device with Health Connect available. Grant
   all requested Health Connect read permissions, sign in, then use
   Profile → Health integrations → Sync phone health data once. Automatic
   sync (foreground + hourly background) is armed from that point on; Profile
   shows "Automatic sync is on — last synced …".

To refresh the bundled web app from the parent FitTrack repository, build it
there (`npm run build`) and copy its `dist/` contents over
`app/src/main/assets/public/`.

To build a signed release, generate a Play upload key once (or copy the parent
repo's `native/signing/` folder to `signing/` here):

```powershell
.\scripts\generate-upload-keystore.ps1
.\gradlew.bat :app:assembleRelease
```

`signing/` is gitignored; never commit the keystore or `key.properties`.

For the standalone companion:

```powershell
cd native/health-connect-android
.\gradlew.bat testDebugUnitTest assembleDebug
```

Both Android unit-test suites (companion sync batching + app module) run in CI
on every push via `.github/workflows/`.

Open the generated project in Android Studio when the Gradle wrapper cannot
download its distribution in a restricted environment.

## iOS and wearable clients

`native/healthkit-ios` is an Xcode/Swift companion and requires macOS, Xcode,
HealthKit entitlements, and a physical iPhone for a real HealthKit test.
`native/ios-widget` and `native/watchos` are extension sources that must be
added to an Xcode workspace. `native/wear-os` is built with Android Studio on a
Wear OS device or emulator.

These targets share the same server ingest contract and should never send raw
health data to analytics or third-party services.

## Backend configuration

The mobile app needs a running FitTrack backend and an authenticated user. The
backend requires a valid IANA timezone before it accepts health records. The
mobile payload includes the device timezone, and the server stores the latest
successful sync state per device.

The Android companion stores credentials in Keystore-backed encrypted preferences.
The iOS companion must use Keychain storage when its Xcode project is created.

Do not commit passwords, refresh tokens, `google-services.json`, signing keys,
Health Connect exports, or real health data. Use the example configuration in
the parent repository when setting up local development.

## Repository relationship

This is an independent Git repository copied from the mobile portions of the
parent project. Mobile-only changes should be committed here. Shared API
contract changes must be coordinated with the parent web/backend repository.


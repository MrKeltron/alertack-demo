# AlertAck - reliable alert delivery demo (Android)

A small, honest **work sample** for a mobile alert system: high-priority alert notifications with **acknowledgement actions**, an on-device **acknowledgement log**, and a **retry/backoff** simulation for failed deliveries.

Built as a self-contained Android (Java) app - no third-party dependencies, no backend required.

## Screenshots

| Alert notification | Fires while app is backgrounded | Acknowledgement log |
|---|---|---|
| ![Alert notification](docs/01-alert-notification.png) | ![Background alert](docs/02-background-alert.png) | ![Ack log](docs/03-ack-log.png) |

## What it does

- **Alert delivery** - posts a high-importance notification on the `alertack_alerts` channel, with a **full-screen intent** and `CATEGORY_ALARM` priority so it can show above the lock screen when the screen is off / locked.
- **User interaction** - notification action buttons **"Got it"** and **"Need help"**; tapping an action logs the acknowledgement with a timestamp on the device and dismisses the notification.
- **Acknowledgement log** - every event (scheduled, delivered, acked, retry) is appended to an on-device log shown in the app (`SharedPreferences`), surviving app restarts.
- **Scheduling** - "Send alert in 10 seconds (press Home to background)" shows delivery after the app has been backgrounded.
- **Retry / backoff simulation** - a queued alert fails attempt 1/3 (timeout), retries after 2 s, fails 2/3 (HTTP 503), retries, then succeeds on 3/3 and delivers the notification.

## What is real vs. simulated

**Real:** Android notification channel (high importance), full-screen intent permission check, notification actions via `PendingIntent` broadcasts, acknowledgement logging and persistence, app lifecycle handling, delivery after backgrounding, retry sequence and timing.

**Simulated / out of scope for this demo:** the retry failures are simulated in-process (no real network send); there is no server or FCM push; no alert source/admin console; no persistence across reboot; no multi-device sync; single alert type. These are the natural next milestones (see below).

## Build & run

Requirements: JDK 17+ and the Android SDK (`compileSdk 36`).

```powershell
# from this folder
.\gradlew.bat assembleDebug
adb install -r app\build\outputs\apk\debug\app-debug.apk
adb shell am start -n com.mrkeltron.alertack/.MainActivity
```

The first launch asks for notification permission (Android 13+). On Android 14+ the app logs whether the "full-screen intent" permission is granted; if not granted, alerts fall back to heads-up notifications.

## Architecture

| File | Role |
|---|---|
| `MainActivity.java` | UI (programmatic, no XML), channel setup, permission request, scheduling, retry simulation, alert delivery (`Notification.Builder`), acknowledgement log rendering |
| `AlertActionReceiver.java` | Broadcast receiver for the **Got it** / **Need help** notification actions; appends the ack to the log and cancels the notification |
| `AndroidManifest.xml` | `POST_NOTIFICATIONS`, `USE_FULL_SCREEN_INTENT`, `VIBRATE`, `WAKE_LOCK` permissions; launcher activity; receiver |
| `app/build.gradle.kts` | `minSdk 28`, `targetSdk 36`, Java 17, no external dependencies |

Data flow: `MainActivity` → `NotificationManager.notify` → notification action → `PendingIntent` broadcast → `AlertActionReceiver` → ack appended to `SharedPreferences` → shown in the log on resume.

## Next milestones (production)

1. **Real delivery** - FCM push (or a backend/API) + local notification fallback; device registration/token handling; authenticated HTTPS.
2. **Reliable scheduling** - `AlarmManager` / WorkManager for exact-time alerts; foreground service for time-critical windows; Doze & battery-optimization handling; re-delivery after reboot.
3. **Alert sources & targeting** - admin console/API, user/region targeting, schedules, escalation rules, acknowledgement tracking for operators.
4. **Hardening** - offline queue with persistent retry/backoff, deduplication, stale-alert handling, crash reporting, telemetry.
5. **Release** - Play closed testing (12 testers / 14 days), store listing, privacy policy.

## Notes

- This is a demo/work sample, not a shipped product; it was built on 2026-12-22 to show the delivery + acknowledgement + retry loop end to end on a real device (Moto G 2025, Android 16).
- No analytics, no network calls, no data collection.

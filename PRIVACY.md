# Privacy Policy

**Last Updated:** 2026-11-26  
**Project:** TVORA (`CodeByArnob/TVORA`)

TVORA is built on a strict **privacy-first, offline-first, local-only** architecture.

## What Data TVORA Does NOT Collect

- **No Accounts:** TVORA requires no registration, login, email, or cloud profile.
- **No Analytics or Telemetry:** TVORA includes zero analytics SDKs, crash-reporting trackers, or advertising libraries.
- **No Automatic Cloud Transmission:** TVORA never transmits your TV model, installed applications, IP address, logs, or restore points to any remote server.

## What Data TVORA Stores Locally on Your Phone

All application state remains solely in your Android phone's private app storage:
- **Saved TV Profiles:** Device name, manufacturer, model, Android version, last known local IP/ports, connection method, and connection timestamps (stored in Room).
- **Restore Points & Operation History:** Snapshots of package enable/disable states and previous default launcher components so you can undo changes.
- **TV Pairing Trust:** Local pairing credentials protected in your phone's secure storage and used exclusively to authenticate with TVs you approve.
- **Diagnostic Logs:** Local operation and error logs stored on-device. When you manually choose to export or share a report, sensitive fields (IPs, serial numbers, pairing codes, keys) are automatically redacted by default.
- **App Settings:** Theme, language, haptic preference, and safety preferences (stored in Jetpack DataStore).

## Permissions Explained

- `INTERNET` / `ACCESS_NETWORK_STATE` / `ACCESS_WIFI_STATE`: Required to communicate with your TV over local Wi-Fi and detect network switches. Never used for background telemetry.
- `CHANGE_WIFI_MULTICAST_STATE`: Optional/used during local mDNS (`NsdManager`) discovery of TVs on your LAN.
- `NEARBY_WIFI_DEVICES` (Android 13+, `neverForLocation`): Required by Android on API 33+ for local Wi-Fi service discovery without requesting physical location.

## Your Control & Data Deletion

You can inspect, export, or permanently wipe all locally stored TVORA data - including saved TVs, restore points, operation logs, preferences, and ADB keys - at any time via **Settings -> Delete All Local Data**, or by uninstalling TVORA.

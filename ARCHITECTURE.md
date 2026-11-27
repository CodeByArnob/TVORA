# TVORA Architecture

TVORA follows a modular 9-module Clean Architecture separating pure-Kotlin protocol and domain engines from Android platform services, the mobile companion UI, and the standalone Android TV launcher.

## Module Dependency Graph

```
                  ┌──────────┐               ┌───────────────┐
                  │   :app   │               │  :tvlauncher  │  (TV Home, 43 Themes, Optimizer Hub,
                  │ (Mobile) │               │  (TV Home APK)│   DreamService, Outfit Font Assets)
                  └────┬─────┘               └───────┬───────┘
       ┌─────────┬─────┼──────┬──────────────┬───────┴─────────┐
       ▼         ▼     ▼      ▼              ▼                 ▼
:core:analyzer  :core:adb  :core:discovery  :core:security  :core:database  :core:compatibility
       │         │            │              │                │                │
       └─────────┴────────────┴──────────────┴────────────────┴────────────────┘
                                      ▼
                                 :core:model   (Pure Kotlin/JVM domain types & contracts)
```

*(Note: `:app` packages the signed `:tvlauncher` release APK once inside `assets/tvora-home.apk` via the `bundleTvoraHomeAsset` task and reads upstream theme previews lazily from it via `ZipFile` so wallpaper assets are never duplicated.)*

## Layer Responsibilities

### 1. `:core:model` (Pure Kotlin/JVM)
- Zero Android dependencies.
- Defines immutable domain types: `TvDevice`, `SavedDeviceProfile`, `CompatibilityReport`, `TvPackageInfo`, `AnalyzerFinding`, `PackageRiskLevel`, `CleanupPlan`, `CleanupPlanItem`, `OperationRecord`, `RestorePoint`, `LauncherCandidate`, `DiagnosticEntry`, `AdbError`, and launcher schema types (`TvLauncherConfig` v3, `TvNightTheme`, `UpstreamThemeEntry`, `UpstreamThemeCategory`).
- Defines abstraction interfaces (`AdbSession`, `AdbTransportFactory`, `TvDiscoverySource`, `PackageRepository`, `CompatibilityMatcher`, `RecoveryRepository`).

### 2. `:core:adb` (Pure Kotlin/JVM)
- Implements the ADB binary framing layer (`CNXN`, `AUTH`, `OPEN`, `OKAY`, `WRTE`, `CLSE`) with multiplexed stream IDs and `maxdata` chunking.
- **Legacy TCP Transport (`5555` / custom ports):** Supports AOSP RSA-2048 token signing (`AUTH_SIGNATURE`) and public-key enrollment (`AUTH_RSAPUBLICKEY`) triggering the standard TV authorization prompt.
- **Modern Wireless Debugging (Android 11+ / API 30+):**
  - **Pairing (`_adb-tls-pairing._tcp`):** Mutual TLS 1.3 via BouncyCastle (`bctls-jdk18on`), exports 64 bytes via `exportKeyingMaterial("adb-label", null, 64)`, binds with the 6-digit pairing code into BoringSSL-compatible Ed25519 SPAKE2 (`Spake2Engine`), derives a 16-byte AES-128-GCM key via HKDF-SHA256 (`"adb pairing_auth aes-128-gcm key"`), and exchanges `8192`-byte `PeerInfo` frames containing the AOSP RSA public key.
  - **Connection (`_adb-tls-connect._tcp`):** Mutual TLS 1.3 authenticated with the paired RSA X.509 certificate, carrying multiplexed ADB streams.
- **Subsystems:** `shell` execution, streaming APK push (`exec:cmd package install -S` / `pm install` fallback for user 0), and structured command output parsing.

### 3. `:core:discovery` (Android)
- Wraps `android.net.nsd.NsdManager` to discover `_adb._tcp.`, `_adb-tls-connect._tcp.`, `_adb-tls-pairing._tcp.`, `_androidtvremote2._tcp.`, and `_googlecast._tcp.` simultaneously.
- Uses `ConnectivityManager.NetworkCallback` to track active Wi-Fi/Ethernet status, detect network transitions, surface VPN interference warnings, and avoid stale IP caching.

### 4. `:core:security` (Android)
- **`AndroidKeystoreKeyStore`:** Generates and protects local TV pairing credentials inside `AndroidKeyStore` (`AES-256-GCM`).
- **`CommandAllowlistValidator`:** Rejects shell metacharacters, enforces strict Android package syntax, validates commands against an explicit allowlist, applies upstream `CORE_RE` brick-risk protections, builds safe `APPLY_CONFIG` launcher broadcasts, and enforces `SystemCriticalPackageGuard`.
- **`RedactionEngine`:** Automatically scrubs IPv4/IPv6 addresses, MAC addresses, serial strings, pairing codes, and public keys from exported logs and reports.

### 5. `:core:compatibility` (Pure Kotlin/JVM)
- Contains **532** TV compatibility entries (**14** curated reference profiles + **518** CleanYourTV community-reported profiles in `cleanyourtv_catalog.json`).
- Exposes `CompatibilityEngine.evaluate(deviceFingerprint)` returning capabilities, launcher replacement eligibility, known risks, and user-facing explanations.

### 6. `:core:analyzer` (Pure Kotlin/JVM)
- **`SmartTvAnalyzerEngine` & `PackageClassifier`:** Combines live TV/device package inventory, service/receiver metadata, accessible storage + SHA-256 duplicate scans, and `CompatibilityReport` to classify every package into `SAFE_TO_REVIEW`, `LOW_RISK`, `CAUTION`, `SYSTEM_CRITICAL`, or `UNKNOWN`.
- **`SafeCleanupPlanner` & `SafeDebloatExecutor`:** Builds auditable plans, creates restore snapshots before mutations, runs sequential allowlisted commands, verifies resulting `--user 0` package states, halts on critical failures, and supports cancellation.

### 7. `:core:database` (Android)
- **Room (`TvoraDatabase`):** Persists saved devices, operation history, restore points, restore items, and diagnostic logs locally with cascading delete (`Delete All Local Data`).
- **Preferences DataStore:** Stores theme mode, language tag, favorite launcher themes, haptic toggle, onboarding state, timeouts, and redaction policy.

### 8. `:app` (Android Mobile Companion)
- Liquid Glass Material 3 Jetpack Compose UI with adaptive navigation, 10-stage animated scan flow, pre-flight ADB safety guards (`SetupWraith` Wi-Fi ownership, active `HOME`/Recovery, TV input/HDMI handler checks), 43-theme Launcher Studio, and 532-TV Compatibility Explorer.

### 9. `:tvlauncher` (TVORA Home — Android TV Launcher & Optimizer)
- Pure Jetpack Compose for Android TV (1080p / Leanback `MAIN` + `LAUNCHER`) with D-Pad focus navigation, `RoleManager.ROLE_HOME` / `ACTION_HOME_SETTINGS` integration, `LauncherConfigReceiver`, `TvClockDreamService`, `SkyPaletteEngine`, `WallpaperMoodEngine`, `ActiveFestivalSkin`, `App Library`, and built-in on-TV 10-stage Optimizer Hub (`TVORA_OPTIMIZER`).

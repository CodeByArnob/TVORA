# TVORA - Technical Assessment & Product Blueprint

**Product:** TVORA - *Take Control of Your TV.*  
**Repository:** `CodeByArnob/TVORA`  
**Minimum Phone SDK:** Android 10 (API 29)  
**Target SDK:** Android 16 (API 36)  
**Architecture:** Multi-module Clean Architecture (Kotlin, Jetpack Compose, Material 3, Hilt, Room, DataStore, Protected Local Storage, Pure-Kotlin ADB + TLS/SPAKE2)

---

## 1. Reference Ecosystem Study (`cleanyourtv-app` v0.4.8)

To understand real-world user workflows, hardware quirks, and engineering pitfalls in phone-to-TV ADB management, we analyzed the publicly documented capabilities, release history (including `v0.4.7` and `v0.4.8`), RFC design notes, privacy/security policies, and community compatibility issues of `udhaykumarbala/cleanyourtv-app` and `Gathin23/cleanyourtv`.

### Observed Strengths in Reference Ecosystem
1. **No-PC Mobile Workflow:** Guided Wi-Fi ADB setup directly from an Android phone removes laptop/CLI friction.
2. **Non-Destructive Package Disabling:** Prefers `pm disable-user --user 0` rather than root deletion, preserving reversibility.
3. **Pre-Operation Restore Points:** Captures prior package state and exports human-readable restore scripts before mutating device state.
4. **Conservative Unlisted TV Handling:** Separates verified model profiles from brand fallbacks and unknown TVs instead of blindly running aggressive debloat scripts.
5. **Launcher Rollback Awareness:** Recognizes that replacing the stock TV launcher can break Wi-Fi (SetupWizard dependencies), Casting (Chromecast/TV Streamer), or remote hardware shortcuts (Settings key on Google TV).

### Feature Gap & Failure Mode Analysis

| Area | Reference Limitation / Issue | TVORA Improvement |
|---|---|---|
| **Wireless Pairing** | Assumes port `5555` TCP debugging; TVs requiring Android 11+ Wireless Debugging pairing codes must pair from a computer first. | Native pure-Kotlin **TLS 1.3 + BoringSSL-compatible Ed25519 SPAKE2** pairing (`_adb-tls-pairing._tcp`) and mutual-TLS connection (`_adb-tls-connect._tcp`) alongside legacy TCP (`_adb._tcp` / port `5555`). |
| **Network Discovery** | Single-track discovery with past concurrency conflicts when searching from multiple screens. | Shared singleton `TvDiscoveryCoordinator` combining Android `NsdManager` (`_adb._tcp`, `_adb-tls-connect._tcp`, `_adb-tls-pairing._tcp`, `_androidtvremote2._tcp`, `_googlecast._tcp`), `ConnectivityManager.NetworkCallback`, deduplication, and explicit target verification. |
| **Error Diagnostics** | Historically conflated `ECONNREFUSED` with phone VPN/DNS blockers (`#2084`, `#2430`, `#2529`) and lacked granular user-0 install diagnostics (`#2743`). | Typed `AdbError` hierarchy distinguishing `ConnectionRefused`, `Unauthorized`, `PairingCodeInvalid`, `TlsHandshakeError`, `InsufficientStorage`, `CommandRejected`, `DeviceOffline`, and `NetworkChanged`. |
| **Application Management** | Focused mainly on curated debloat groups; lacked a full live App Manager with search, sorting, app sizes, version inspection, launch, batch toggle, and user-app uninstall. | Dedicated **Application Manager** reading live package lists, versions, paths, APK/data sizes (when readable), enabled state, running services, and individual/batch actions. |
| **Analyzer Transparency** | Needed stricter separation of evidence-backed reasoning vs speculative claims, plus storage-heavy and duplicate app detection. | Rule-based **Smart TV Analyzer** with 5-tier risk classification (`SAFE_TO_REVIEW`, `LOW_RISK`, `CAUTION`, `SYSTEM_CRITICAL`, `UNKNOWN`), explicit evidence tags, and strict prohibition against unverified RAM/battery/speed promises. |
| **Multi-Device Management** | Basic saved TV switching without structured side-by-side profile comparison or per-device lifecycle control. | **Multi-TV Hub** with saved device profiles, custom aliases, connection history, capability badges, side-by-side profile comparison, and per-device forget. |
| **Diagnostic Redaction** | Manual caution required when filing hardware issues. | Built-in **Redaction Engine** stripping IPv4/IPv6 addresses, serial numbers, pairing codes, MACs, and RSA key blobs by default before copy/share/export. |
| **Launcher Safety** | Required workarounds for user-0 installs (`#2743`), low-space stream aborts (`#2851`), and competing `HOME` choosers (`#3301`). | Pre-flight `/data` free-space verification, explicit `--user 0` check, `HOME` activity enumeration, conservative model gating, `boot_id`-backed post-restart survival verification, and one-tap stock rollback. |

---

## 2. Product Requirements

1. **Zero-Backend, Privacy-First Local Tool:** No mandatory account, ads, analytics, telemetry, or automatic network calls. All device state, restore snapshots, and RSA credentials stay local.
2. **Authentic Real-Device Operations:** Every dashboard metric, package list, analyzer finding, debloat command, and restore check reads live TV data over ADB; unavailable metrics explicitly render as unavailable rather than synthetic placeholders.
3. **Explicit User Consent & Allowlisted Execution:** Zero destructive operations run without an explicit Cleanup Plan review and confirmation; every shell action is validated against a strict package-name and command allowlist.
4. **Reversibility & Recovery First:** Automatically create a local Restore Point prior to any batch cleanup or launcher mutation, support 1-app, 1-session, and full recovery, verify restored states against the TV, and export/import recovery bundles.
5. **Conservative Compatibility:** Verified model profiles, community-reported profiles (explicitly labeled as community-sourced), brand fallbacks, and an ultra-conservative Unknown profile that blocks launcher swaps and protects system components.

---

## 3. Architecture Proposal

TVORA uses a clean 8-module Gradle architecture isolating domain logic and protocol engines from Android framework APIs and Compose UI:

- `:core:model` - Pure Kotlin/JVM domain models, sealed error types, risk/compatibility enums, cleanup plan & restore schemas.
- `:core:adb` - Pure Kotlin/JVM ADB protocol client (`CNXN`, `AUTH`, `OPEN`, `OKAY`, `WRTE`, `CLSE`), Shell v1/v2, Sync push/install, AOSP RSA-2048 X.509 certificate generator, and Android 11+ Wireless Debugging (TLS 1.3 `exportKeyingMaterial("adb-label", null, 64)` + BoringSSL-compatible Ed25519 SPAKE2 + HKDF-SHA256 + AES-128-GCM `PeerInfo` exchange).
- `:core:discovery` - Android `NsdManager` multi-service discovery, `ConnectivityManager` LAN change monitoring, VPN warning detection, and deduplication.
- `:core:security` - Local pairing credential protection, strict ADB command allowlist validator, critical system package guard, and diagnostic PII/secret redactor.
- `:core:compatibility` - Extensible TV compatibility intelligence catalog (`Verified`, `Community`, `ConservativeFallback`, `Unsupported`) covering major Android TV, Google TV, and Fire OS devices.
- `:core:analyzer` - Rule-based Smart TV Analyzer (5-tier risk classification, duplicate detection, storage-heavy sorting, active service heuristics) and Safe Cleanup Plan generator.
- `:core:database` - Room persistence (`SavedDeviceEntity`, `RestorePointEntity`, `RestorePointItemEntity`, `OperationHistoryEntity`, `DiagnosticLogEntity`) and Preferences DataStore.
- `:app` - Jetpack Compose Material 3 UI, custom `TvoraTheme` (Dark-first + independently designed Light theme), Hilt DI wiring, Navigation Compose, ViewModels, Onboarding, Dashboard, Discovery/Pairing, Analyzer/Plan/Execution, App Manager, Recovery Center, Launcher Studio, Diagnostics, and Settings.

---

## 4. Security Threat Model

| Threat / Attack Vector | Risk | Mitigation in TVORA |
|---|---|---|
| **Unauthorized TV Control / Auth Bypass** | Critical | TVORA strictly requires user approval on the TV (RSA fingerprint prompt or 6-digit Wireless Debugging pairing code). Never uses root exploits or auth bypasses. |
| **Shell Command Injection via Package Names or Inputs** | High | `CommandAllowlistValidator` enforces strict Android package identifier regex, rejects all shell metacharacters (`; \| & $ \` > < \n \r`), and restricts mutations to parameterized allowlisted `pm` / `cmd` / `am` verbs. |
| **Bricking TV Inputs, Wi-Fi, Settings, or Boot** | Critical | Hard-coded `SystemCriticalPackageGuard` blocks disabling `android`, `com.android.systemui`, `com.android.settings`, `com.android.providers.settings`, input/HDMI services, `NetworkStack`, `KeyChain`, etc. Google TV SetupWizard Wi-Fi hold warnings and conservative unknown-device rules prevent accidental soft-locks. |
| **Private Key / Credential Exfiltration** | High | Local pairing credentials are encrypted at rest in private device storage, never logged, and excluded from cloud backups (`android:allowBackup="false"`). |
| **Malicious Remote Payloads / Unverified Scripts** | High | TVORA never downloads or executes community shell scripts or unverified remote APKs. Custom launcher installation accepts only user-selected local `.apk` files with SHA-256 inspection before streaming. |
| **Sensitive Info Leakage in Shared Diagnostics** | Medium | `RedactionEngine` strips IP addresses, MAC addresses, serial numbers, pairing codes, and public keys before copying/sharing diagnostic reports. |

---

## 5. Compatibility Strategy

- **Four-Tier Support Status:**
  - `FULLY_SUPPORTED` - Verified on real hardware across cleanup and launcher management (or documented safe scope).
  - `PARTIALLY_SUPPORTED` - Safe cleanup and app management supported; launcher replacement restricted or carries documented caveats (e.g., Chromecast Cast dependency, Google TV SetupWizard Wi-Fi hold).
  - `EXPERIMENTAL` - Brand-matched or community-reported profile requiring careful plan review; launcher swap disabled by default unless verified.
  - `UNSUPPORTED` - Platform blocks standard management or launcher override (e.g., Fire OS launcher restrictions, Android < 8 legacy TVs, non-Android OS).
- **Origin Distinction:** Every profile explicitly records `ProfileVerificationSource` (`VERIFIED`, `COMMUNITY_REPORTED`, `BRAND_FALLBACK`, `UNKNOWN_CONSERVATIVE`), last verified date, tested capabilities, known issues, and contributor reference.

---

## 6. UI Design System

- **Dark-First Charcoal Surface Hierarchy:** Primary canvas `#0B0E11`, Surface `#12171D`, Elevated Card `#181F27`, Border `#26313D`.
- **Signature Accents:** Primary Emerald (`#10D68E` dark / `#057A55` light), Secondary Cyan (`#26D0CE` dark / `#0E7490` light), Amber Caution (`#F5A524`), Coral Critical (`#F45866`).
- **Independent Light Palette:** Mineral Cool Slate canvas (`#F2F5F8`) with crisp `#FFFFFF` cards and `#CBD5E1` outlines - high contrast without harsh glare or inverted dark colors.
- **Original Geometry & Motion:** Custom vector app icon (precision TV frame + emerald signal aperture, zero text), smooth `AnimatedContent` state transitions, radar pulse discovery indicator, and subtle haptic confirmation on critical actions.

---

## 7. Implementation Roadmap (Milestones 1-10)

1. **M1 - Foundation & Branding:** Multi-module Gradle setup, TVORA custom icon, Material 3 dark/light design system, Hilt wiring.
2. **M2 - Onboarding & Network Discovery:** Interactive setup guide, NSD multi-service discovery, network change callback, deduplication.
3. **M3 - Wireless ADB & Pairing:** Pure-Kotlin TCP RSA ADB client + Android 11+ TLS 1.3 Ed25519 SPAKE2 pairing & mTLS connection.
4. **M4 - Live TV Dashboard:** Real device telemetry (`getprop`, `df`, package counts, capability matrix, safety summary, reconnect/disconnect).
5. **M5 - Application Inventory:** Full installed/system/user app inspector, search, filter, sort, size/version parsing, batch selection.
6. **M6 - Safe Package Operations:** Allowlisted sequential execution engine with per-step verification, critical failure halt, and cancellation.
7. **M7 - Smart TV Analyzer & Cleanup Plan:** 5-tier risk classification, duplicate/bloat/storage-heavy analysis, transparent pre-execution plan.
8. **M8 - Recovery Center:** Pre-mutation snapshots, single/session/full restore, live verification, JSON/shell export and import.
9. **M9 - Compatibility Intelligence & Launcher Studio:** Profile matching, conservative fallbacks, side-by-side TV comparison, compatibility-gated launcher management + `boot_id` restart check.
10. **M10 - Diagnostics, Docs & Release Automation:** Redacted diagnostics, Settings & Delete All Data, unit/protocol/UI tests, GitHub repository docs, and CI/CD workflows.

---

## 8. Testing Strategy

- **Unit Tests (JVM):**
  - ADB packet serialization/checksums, AOSP RSA key framing, SPAKE2 Ed25519 shared-key agreement (`Alice <-> Bob`), HKDF-SHA256 + AES-128-GCM encryption/decryption.
  - Mocked `Socket`/`ServerSocket` ADB handshake, `AUTH`, `OPEN`/`WRTE`/`CLSE`, Shell v1/v2 stream tests.
  - `CommandAllowlistValidator` injection prevention & critical package protection.
  - `RedactionEngine` IPv4/IPv6/serial/key redaction.
  - `CompatibilityMatcher` model/brand/fallback/unsupported resolution.
  - `SmartTvAnalyzerEngine` risk categorization, duplicate detection, and false-claim guards.
  - `SafeDebloatEngine` sequential verification, partial-failure handling, critical-stop, and restore verification.
  - ViewModel state & error-handling tests.
- **Instrumented / Emulator Verification:**
  - Room DAO persistence & DataStore preference tests.
  - Compose UI navigation & theme contrast/interaction tests.
  - Live `adbd` connection test on Android Emulator (`Pixel_7`) where applicable (clearly distinguished from physical Android TV testing).

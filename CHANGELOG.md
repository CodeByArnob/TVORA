# Changelog

All notable changes to **TVORA** follow [Semantic Versioning](https://semver.org/).

## [0.2.0] - 2026-11-27

### Added
- **9th Module (`:tvlauncher` — TVORA Home):** Dedicated Android TV / Google TV launcher & on-TV Optimizer Hub APK (`versionCode 200`), automatically built and bundled inside `:app` as `assets/tvora-home.apk` for wireless deployment.
- **43 Launcher Themes (10 TVORA Obsidian + 33 CleanYourTV Themes):** Integrated all 33 community themes (`aerial`, `ambient-glass`, `aurora`, `blocky`, `christmas`, `cinematic`, `default`, `diwali`, `dock-glass`, `dussehra`, `family`, `glass`, `glass-gallery`, `halloween`, `istanbul`, `istanbul_v2`, `midnight-glass`, `minimal`, `nature-calm`, `new-year`, `onyx`, `orba`, `red-rain`, `retro`, `ridgelines`, `ruska`, `scenes`, `six-columns`, `stockholm`, `storm`, `sweden`, `twilight`, `weeb`) alongside 10 original OLED presets, with search, category filters, favorites, `CREDITS.md` attribution modal, and lazy `ZipFile` preview decoding.
- **Dynamic Upstream Launcher Engines:** Added `SkyPaletteEngine` (24-hour celestial gradient cycle), `WallpaperMoodEngine` (morning/evening/night grouping), `ActiveFestivalSkin` (seasonal skins with date expiration), `TvClockDreamService` (`BIND_DREAM_SERVICE`), `Outfit` typography (`SIL OFL 1.1`), official `RoleManager.ROLE_HOME` / `ACTION_HOME_SETTINGS` switcher, and `APPLY_CONFIG` broadcast preset resolution.
- **532-Profile TV Compatibility Matrix:** Expanded `:core:compatibility` with all **518** community-reported CleanYourTV TV configurations alongside **14** verified reference profiles, clearly tagging `Verified Reference Profile` vs. `Community-Reported Profile`.
- **Animated 10-Stage System Scan & On-TV Optimizer Hub:** Real multi-stage inspection UI on both phone and TV (`System Scan`, `Apps & Review`, `Storage & Files`, `Cleanup Queue`, `Protection & Recovery`) with transparent platform scope notes and accessible SHA-256 duplicate storage scanning.
- **Runtime Pre-Flight ADB Safety Guards:** Enforced upstream-aligned core brick-risk regex protections (`CORE_RE`) and live `TvSessionCoordinator` checks for `SetupWraith` Wi-Fi ownership (`dumpsys wifi`), active `HOME`/Recovery screens, `TV_INPUT_HARDWARE` / `TvInputService`, and HDMI input handlers.
- **Visual Liquid Glass UI Overhaul:** Refined emerald/obsidian Liquid Glass card surfaces, live clock/date preview sync in Launcher Studio, and responsive TV 1080p overlay ergonomics.

## [0.1.0] - 2026-11-26

### Added
- Initial 8-module native Android Kotlin / Jetpack Compose / Material 3 architecture (`:app`, `:core:model`, `:core:adb`, `:core:discovery`, `:core:security`, `:core:compatibility`, `:core:analyzer`, `:core:database`).
- Pure-Kotlin ADB protocol engine supporting legacy TCP RSA challenge-response (`AUTH`) and Android 11+ Wireless Debugging (`TLS 1.3` + BoringSSL-compatible `Ed25519 SPAKE2` + `HKDF-SHA256` + `AES-128-GCM` `PeerInfo` exchange).
- Multi-service `NsdManager` TV discovery with deduplication, `ConnectivityManager` LAN change monitoring, and active VPN interference warnings.
- Real-time Dashboard, Installed Application Manager, Rule-based Smart TV Analyzer (`SAFE TO REVIEW`, `LOW RISK`, `CAUTION`, `SYSTEM CRITICAL`, `UNKNOWN`), sequential cleanup executor, Restore Point & Recovery Center, Diagnostics Center with automatic PII/IP/key redaction, and localized UI (`en`, `bn`, `es`, `de`, `hi`).

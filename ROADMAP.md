# TVORA Roadmap

## Completed in v0.2.0
- [x] M1: 9-module Clean Architecture (`:app`, `:tvlauncher`, `:core:*`), original TVORA branding, and Obsidian Liquid Glass Material 3 UI
- [x] M2: Guided onboarding and multi-service NSD/mDNS discovery (`_adb._tcp`, `_adb-tls-*`, `_googlecast._tcp`) with network & VPN monitoring
- [x] M3: Pure-Kotlin TCP RSA ADB transport + Android 11+ Wireless Debugging (`TLS 1.3` + `Ed25519 SPAKE2` + `AES-128-GCM`) with `AndroidKeyStore` protection
- [x] M4: Real-time 10-stage System Scan & Debloat Protection Engine on both Mobile Companion and TV Optimizer Hub
- [x] M5: Full Installed Application Manager with search, sorting, filtering, sizes, launch & reversible `--user 0` batch operations
- [x] M6: Runtime ADB Safety Guards (`SetupWraith` Wi-Fi check, `HOME`/Recovery guard, HDMI/TV tuner protection, `CORE_RE` brick-risk rules)
- [x] M7: Restore Point & Recovery Center (single, session, full restore, live verification, JSON + ADB script export/import)
- [x] M8: **532-Profile** TV Compatibility Intelligence Engine (`14` reference + `518` CleanYourTV community configs)
- [x] M9: **TVORA Home (`:tvlauncher`)** with **43 themes** (`10` TVORA Obsidian + `33` imported CleanYourTV themes), dynamic sky/mood/festival engines, `Outfit` typography, App Library, and `DreamService` ambient clock
- [x] M10: Redacted Diagnostics Center, multi-language support, unit/protocol test suites, Android Lint, and CI/CD release automation

## Planned Future Enhancements
- [ ] USB OTG / Host-mode ADB transport adapter implementing `AdbTransport` for direct phone-to-TV-box USB connections
- [ ] Signed community TV compatibility pack updates (opt-in manual refresh with cryptographic signature verification)
- [ ] Expanded TV remote control & D-Pad quick-navigation sheet for wireless setup assistance
- [ ] Physical device verification matrix expansion across additional regional OEM Google TV firmware revisions

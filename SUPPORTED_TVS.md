# Supported TVs & Compatibility Matrix

TVORA classifies Smart TVs conservatively into four statuses and explicitly separates **Verified Reference Profiles** from **Community-Reported Profiles** and brand fallbacks.

| Status | Meaning |
|---|---|
| **Fully Supported** | App inspection, safe `--user 0` disabling, recovery snapshots, and compatible launcher switching behave predictably. |
| **Partially Supported** | Safe package disabling and App Manager work; launcher switching is restricted or requires manual caveats (`SetupWraith`, tuner/Cast preservation). |
| **Experimental** | Brand fallback or unverified firmware build. Unknown system apps are never auto-selected; launcher switching stays conservatively locked. |
| **Unsupported** | Platform blocks standard ADB management or default home replacement (e.g., Fire OS home lock, Android 7 or older). |

## Registry Overview (`532` Total Profiles)

TVORA bundles **532 compatibility entries** inside `:core:compatibility`:
- **14 Curated Reference Profiles** covering Sony BRAVIA, TCL, Xiaomi Mi TV/Box, NVIDIA SHIELD TV, Chromecast with Google TV / Google TV Streamer, Homatics/Strong/MECOOL, Hisense, Philips, onn. 4K, OnePlus TV, Vestel/Toshiba/JVC/Sharp, and Amazon Fire TV.
- **518 Community-Reported Profiles** (`cleanyourtv_catalog.json`) imported from [Gathin23/cleanyourtv](https://github.com/Gathin23/cleanyourtv) (`examples/`), searchable and filterable in-app under **Settings -> Diagnostics & Compatibility**. Every imported profile is strictly labeled **Community-Reported Profile** so users can inspect model caveats and safe-review package lists transparently.

## Curated Reference Profiles

| Brand / Family | OS Flavor | Status | Source | Launcher Eligible | Key Notes |
|---|---|---|---|---|---|
| Sony BRAVIA (Android TV 8-10) | Android TV | Fully Supported | Verified | Yes | Preserve `com.sony.dtv.tvplayer`, `osd`, and `braviasync`. |
| Sony BRAVIA (Google TV 11-14) | Google TV | Partially Supported | Community-Reported | No (Conservative) | Stock Google TV SetupWraith & remote Settings key caveats. |
| TCL (Android TV 9-11) | Android TV | Fully Supported | Verified | Yes | Keep `com.tcl.tv` and `com.tcl.settings` enabled. |
| TCL (Google TV 11-14) | Google TV | Partially Supported | Community-Reported | No (Conservative) | Keep SetupWraith active for Wi-Fi stability. |
| Xiaomi Mi TV / Mi Box / MiProj | Android TV | Fully Supported | Verified | Yes | Keep SetupWizard active on Android 14 models; review `mitv.advertise`. |
| NVIDIA SHIELD TV / Pro | Android TV | Fully Supported | Verified | Yes | Keep `com.nvidia.blakepairing` enabled for accessories. |
| Chromecast with Google TV / Streamer | Google TV | Partially Supported | Verified | No | Changing/disabling stock home risks Google Cast (`mediashell`) discovery. |
| Homatics / Strong LEAP / MECOOL | Android TV / GTV | Fully Supported | Community-Reported | Yes | Verify sufficient `/data` free space on 8 GB boxes. |
| Hisense Android / Google TV | Google TV | Partially Supported | Community-Reported | No | VIDAA non-Android sets do not support ADB. |
| Philips Android / Google TV | Android TV | Partially Supported | Community-Reported | No | Preserve `org.droidtv.*` Ambilight and tuner packages. |
| onn. 4K / 4K Pro Google TV | Google TV | Partially Supported | Community-Reported | No | Prune unused user apps; keep SetupWraith active. |
| OnePlus TV (U1 / Y1 / Q1) | Android TV | Fully Supported | Community-Reported | Yes | Keep OnePlus display/input services enabled. |
| Vestel / Toshiba / JVC / Sharp | Android TV | Partially Supported | Community-Reported | Yes (with caveats) | Preserve MediaTek/Realtek tuner input services. |
| Amazon Fire TV | Fire OS | Unsupported (Launcher) | Verified | No | Fire OS blocks third-party home override; use read-only & user-app tools only. |

> **Important:** Passing JVM unit tests or running on an Android TV emulator (`sdk_google_atv64_x86_64`) does **not** constitute physical OEM TV hardware sign-off. Profiles tagged **Community-Reported** or **Experimental** require user confirmation and preserve stock critical components automatically.

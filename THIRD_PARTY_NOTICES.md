# Third-Party Notices & Acknowledgments

TVORA (`CodeByArnob/TVORA`) is open-source software licensed under the [MIT License](LICENSE).

## 1. Open-Source Libraries & Dependencies

1. **AndroidX / Jetpack Libraries** (Compose, Material 3, Lifecycle, Navigation, Room, DataStore, Hilt Integration, Splashscreen)  
   Copyright (c) The Android Open Source Project — Licensed under the Apache License 2.0.
2. **Kotlin Standard Library, Coroutines, and Kotlinx Serialization**  
   Copyright (c) JetBrains s.r.o. and contributors — Licensed under the Apache License 2.0.
3. **Dagger / Hilt**  
   Copyright (c) Google LLC — Licensed under the Apache License 2.0.
4. **Square Okio**  
   Copyright (c) Square, Inc. — Licensed under the Apache License 2.0.
5. **Bouncy Castle (`bcprov-jdk18on`, `bcpkix-jdk18on`, `bctls-jdk18on`)**  
   Copyright (c) The Legion of the Bouncy Castle Inc. — Licensed under the MIT Bouncy Castle License.
6. **JUnit 4, Google Truth, MockK** (Test Dependencies)  
   Licensed under EPL-1.0 / Apache License 2.0.

## 2. Protocol Specifications

- **AOSP ADB & BoringSSL SPAKE2 Specifications** (Apache License 2.0 / BoringSSL BSD-style license): Consulted for Android 11+ Wireless Debugging (`_adb-tls-pairing._tcp`) interoperability, TLS 1.3 `adb-label` exporter keying material binding, Ed25519 SPAKE2 constants, and AOSP RSA public-key framing.

## 3. CleanYourTV Upstream Integration (`Gathin23/cleanyourtv`)

TVORA integrates, adapts, and acknowledges components and community research from:

- **CleanYourTV** ([https://github.com/Gathin23/cleanyourtv](https://github.com/Gathin23/cleanyourtv))  
  Copyright (c) 2026 Gathin — Licensed under the **MIT License** (`tvlauncher/src/main/assets/licenses/CLEANYOURTV-MIT-LICENSE.txt`).
- **Integrated / Adapted Upstream Code & Data:**
  - Time-of-day sky gradient engine (`SkyPaletteEngine.kt`, adapted from `Sky.java`), sunrise/sunset mood filtering (`WallpaperMoodEngine.kt`, adapted from `WallpaperMood.java`), and seasonal skin activation rules (`FestivalSkinEngine.kt`, adapted from `Festival.java`).
  - Core safety guard patterns adapted from `tools/disable.sh` (`CORE_RE` media/middleware protections, Google TV SetupWraith Wi-Fi ownership guard, `TV_INPUT_HARDWARE` and active Settings/HDMI handler checks, and post-mutation `--user 0` live state read-back).
  - Compatibility metadata imported from 518 community-reported device directories under `examples/*` into `core/compatibility/src/main/resources/cleanyourtv_catalog.json`. Every upstream profile retains its `COMMUNITY_REPORTED` provenance and contributor path attribution.
  - All 33 upstream theme definitions under `themes/*` imported into `tvlauncher/src/main/assets/themes/` and indexed in `cleanyourtv_themes.json` (plus TVORA's 10 original OLED themes including default Obsidian Cinema).

## 4. Typeface & Icon Assets

- **Outfit Font** (`tvlauncher/src/main/res/font/outfit.ttf`)  
  Copyright (c) 2021 The Outfit Project Authors ([https://github.com/Outfitio/Outfit-Fonts](https://github.com/Outfitio/Outfit-Fonts)) — Licensed under the **SIL Open Font License, Version 1.1** (`tvlauncher/src/main/assets/licenses/FONT-LICENSE-OFL.txt`).
- **Microsoft Fluent Emoji 3D (Halloween Icons)** (`halloween_pumpkin_lit.webp`, `halloween_pumpkin_dark.webp`, `halloween_bat.webp`, `halloween_ghost.webp`)  
  Copyright (c) Microsoft Corporation ([https://github.com/microsoft/fluentui-emoji](https://github.com/microsoft/fluentui-emoji)) — Licensed under the **MIT License** (`tvlauncher/src/main/assets/licenses/ICONS-LICENSE-FLUENT-EMOJI.txt`).

## 5. Theme Wallpapers & Per-Asset Licenses

Wallpaper assets inside `tvlauncher/src/main/assets/themes/<slug>/` keep their individual upstream licenses as documented inside each theme's `CREDITS.md` file (NOT re-licensed under TVORA's code MIT license when an asset carries a separate license):

- **MIT License (procedural / default code assets):** `aurora`, `blocky`, `default`, `dock-glass`, `dussehra`, `glass`, `minimal`, `onyx` (by `@socmarin`), `orba` (`btalal/orba` visual inspiration), `ruska`, `scenes`, `six-columns`.
- **NASA Public Domain:** `aerial` (10 International Space Station Earth photographs courtesy NASA Earth Science & Remote Sensing Unit via Wikimedia Commons; NASA does not endorse this project).
- **CC0 1.0 Universal / Unsplash License:** `ambient-glass` (8 Wikimedia Commons / Unsplash CC0 landscapes), `cinematic` (`wallpaper.jpg` by Lukáš Rücker `@RuckieOfficial`), `family` (line illustrations CC0), `glass-gallery` (3 procedural backdrops by `ADOCR`), `istanbul` (procedural CC0), `istanbul_v2` (CC0), `midnight-glass` (5 backdrops by `ruchira-edirisinghe`, CC0), `red-rain` (by `rotkppchn`, CC0), `retro` (3 backdrops by `REGT-URRED`, CC0), `ridgelines` (8 procedural mountain scenes, CC0), `stockholm` (8 procedural Riddarfjärden scenes, CC0), `twilight` (3 anime scenery illustrations by `Khushmansingh`, CC0), `weeb` (5 neon anime artworks by `Shivamingale3`, CC0).
- **Creative Commons Attribution / ShareAlike Wikimedia Commons Photographs (`CC BY 2.0`, `CC BY 3.0`, `CC BY 4.0`, `CC BY-SA 2.0`, `CC BY-SA 3.0`, `CC BY-SA 4.0`):**
  - `christmas`: `01-sleigh-night.jpg` (CC0 1.0); `02..07` by Issagm (CC BY 3.0), Alhill42 (CC BY-SA 4.0), Jonathan Exon (CC BY-SA 3.0), Andre Carrotflower (CC BY-SA 4.0), Roman Eisele (CC BY-SA 4.0), JIP (CC BY-SA 4.0) — unmodified from upstream CleanYourTV `themes/christmas/` with full per-file `CREDITS.md` and caption attribution preserved.
  - `diwali`: Photographs by Slyronit (CC BY-SA 4.0), siddarth varanasi (CC BY 2.0), The open draft (CC BY-SA 4.0), Arya Joshi (CC BY-SA 4.0), Chris Phutully (CC BY 2.0), Sriram Jagannathan (CC BY 2.0), Arne Hückelheim (CC BY-SA 3.0), Moneysha26 (CC BY-SA 4.0).
  - `halloween`: `001.jpg` (CC0 1.0), `002.jpg` (Alabama Extension, CC0 1.0), `003.jpg` (USDA Forest Service, US Govt Public Domain), `004/006/007/008` by Adrian Tync, Halleyuncometafotografo, Andrey Romanenko, W.carter (CC BY-SA 4.0), `005.jpg` by Douglaspperkins (CC BY 4.0).
  - `nature-calm`: 12 photographs by Basile Morin, Eric Kilby, BerryJ, Michal Klajban, Colin, Johann Jaritz, Amadvr, Dietmar Rabich, Trougnouf, Vyacheslav Argenberg, Oleksandr Malyon / Radomianin under CC BY 4.0 / CC BY-SA 3.0 / CC BY-SA 4.0.
  - `new-year`: Photographs by Chris Phutully (CC BY 2.0), CEphoto Uwe Aranas (CC BY-SA 3.0), Bengin Ahmad (CC BY 2.0), Achille Ballerini (CC BY-SA 4.0).
  - `storm`: Photographs by Rollingskyphoto (CC BY 4.0) and Mathias Krumbholz (CC BY-SA 3.0).
  - `sweden`: Photographs by Pavel.shyshkouski (CC BY-SA 4.0), Julian Herzog (CC BY 4.0), Arild Vågen (CC BY-SA 2.0).
  Full per-image titles, photographer names, Wikimedia Commons URLs, and license URLs remain intact in `tvlauncher/src/main/assets/themes/<theme>/CREDITS.md` and are surfaced directly in TVORA Theme Studio.
- **TVORA Original Scenic Assets (`res/drawable-nodpi/wp_*.jpg`):** NASA Public Domain orbital photography and CC0 1.0 procedural backdrops.

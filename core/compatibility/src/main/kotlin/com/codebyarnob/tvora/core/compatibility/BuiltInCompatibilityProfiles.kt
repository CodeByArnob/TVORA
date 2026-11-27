package com.codebyarnob.tvora.core.compatibility

import com.codebyarnob.tvora.core.model.CompatibilityStatus
import com.codebyarnob.tvora.core.model.ProfileVerificationSource
import com.codebyarnob.tvora.core.model.TvCompatibilityProfile
import com.codebyarnob.tvora.core.model.TvOsFlavor

/**
 * Curated initial compatibility catalog with transparent provenance, conservative fallbacks,
 * and explicit hardware/firmware caveats derived from public Android TV ecosystem findings.
 */
object BuiltInCompatibilityProfiles {

    val ALL: List<TvCompatibilityProfile> = listOf(
        TvCompatibilityProfile(
            id = "google-chromecast-gtv",
            brand = "Google",
            displayTitle = "Chromecast with Google TV / Google TV Streamer",
            modelPatterns = listOf("Chromecast", "Google TV Streamer", "sabrina", "boreal", "kirkwood"),
            minSdk = 29,
            maxSdk = 36,
            osFlavor = TvOsFlavor.GOOGLE_TV,
            status = CompatibilityStatus.PARTIALLY_SUPPORTED,
            source = ProfileVerificationSource.VERIFIED,
            testedFeatures = listOf("Package Inspection", "Reversible App Disabling", "Storage Telemetry", "Restore Points"),
            launcherReplacementEligible = false,
            launcherCaveats = listOf(
                "Disabling the stock Google TV home/setup components on Chromecast devices can disrupt Google Cast discovery.",
                "TVORA keeps the stock home screen intact and limits optimization to safe optional packages."
            ),
            safeCleanupPackages = listOf(
                "com.google.android.videos",
                "com.google.android.music"
            ),
            protectedBrandPackages = listOf(
                "com.google.android.apps.mediashell",
                "com.google.android.apps.tv.launcherx",
                "com.google.android.tungsten.setupwraith"
            ),
            knownIssues = listOf("OTA updates may re-enable disabled Google partner promotions."),
            riskNotes = "Keep Chromecast built-in (mediashell) and Google TV SetupWraith enabled.",
            lastVerifiedDate = "2026-11-01",
            contributorRef = "TVORA Reference Hardware Matrix"
        ),
        TvCompatibilityProfile(
            id = "sony-bravia-atv",
            brand = "Sony",
            displayTitle = "Sony BRAVIA Android TV",
            modelPatterns = listOf("BRAVIA", "AF8", "AF9", "X900", "X950", "X80", "X85"),
            minSdk = 26,
            maxSdk = 30,
            osFlavor = TvOsFlavor.ANDROID_TV,
            status = CompatibilityStatus.FULLY_SUPPORTED,
            source = ProfileVerificationSource.VERIFIED,
            testedFeatures = listOf("Network ADB", "Smart Analyzer", "Safe Debloat", "Restore Point", "Launcher Switch & Rollback"),
            launcherReplacementEligible = true,
            launcherCaveats = listOf("Verify Sony Input/HDMI Bravia Sync packages remain enabled."),
            safeCleanupPackages = listOf(
                "com.sony.dtv.promotions",
                "com.sony.dtv.recommendationservice",
                "com.google.android.tvrecommendations",
                "com.sony.dtv.sonyselect"
            ),
            protectedBrandPackages = listOf(
                "com.sony.dtv.tvplayer",
                "com.sony.dtv.osd",
                "com.sony.dtv.braviasync",
                "com.sony.dtv.settings"
            ),
            knownIssues = listOf("Keep com.sony.dtv.tvplayer and osd enabled to preserve Live TV and Quick Settings."),
            riskNotes = "Never disable Sony OSD, Picture/Sound settings, or HDMI input handlers.",
            lastVerifiedDate = "2026-11-01",
            contributorRef = "TVORA Reference Hardware Matrix"
        ),
        TvCompatibilityProfile(
            id = "sony-bravia-gtv",
            brand = "Sony",
            displayTitle = "Sony BRAVIA Google TV",
            modelPatterns = listOf("BRAVIA", "XR-", "K-", "X90J", "X90K", "X90L", "A80"),
            minSdk = 30,
            maxSdk = 36,
            osFlavor = TvOsFlavor.GOOGLE_TV,
            status = CompatibilityStatus.PARTIALLY_SUPPORTED,
            source = ProfileVerificationSource.COMMUNITY_REPORTED,
            testedFeatures = listOf("Wireless ADB", "App Inventory", "Safe Package Disable", "Restore Point"),
            launcherReplacementEligible = false,
            launcherCaveats = listOf(
                "On Google TV models, replacing or disabling stock launcher components can stop the remote's dedicated Settings button from opening Sony's TV settings panel.",
                "Google TV SetupWizard also participates in Wi-Fi state management on Android 11-14."
            ),
            safeCleanupPackages = listOf(
                "com.sony.dtv.promotions",
                "com.sony.dtv.sonyselect",
                "com.google.android.videos"
            ),
            protectedBrandPackages = listOf(
                "com.google.android.apps.tv.launcherx",
                "com.google.android.tungsten.setupwraith",
                "com.sony.dtv.settings",
                "com.sony.dtv.tvplayer"
            ),
            knownIssues = listOf("Android 11/12 Google TV builds require --user 0 checks for package state verification."),
            riskNotes = "Cleanup-only mode recommended unless using an explicit user-confirmed custom launcher without disabling stock SetupWraith.",
            lastVerifiedDate = "2026-11-03",
            contributorRef = "Community Android TV Compatibility Reports"
        ),
        TvCompatibilityProfile(
            id = "xiaomi-mitv-atv",
            brand = "Xiaomi",
            displayTitle = "Xiaomi Mi TV / Mi Box / Redmi TV (Android TV)",
            modelPatterns = listOf("MiTV", "MiBox", "MIBOX", "Mi Box", "MiProj", "Redmi"),
            minSdk = 28,
            maxSdk = 34,
            osFlavor = TvOsFlavor.ANDROID_TV,
            status = CompatibilityStatus.FULLY_SUPPORTED,
            source = ProfileVerificationSource.VERIFIED,
            testedFeatures = listOf("Network ADB", "PatchWall / Ad Service Review", "Launcher Management", "Restore Points"),
            launcherReplacementEligible = true,
            launcherCaveats = listOf("Keep Xiaomi HDMI/Input & Bluetooth remote updater packages enabled."),
            safeCleanupPackages = listOf(
                "com.mitv.tvhome",
                "com.xiaomi.mitv.advertise",
                "com.xiaomi.mitv.updateservice",
                "com.xiaomi.mibox.gamecenter",
                "com.miui.tv.analytics",
                "com.xiaomi.mitv.shop",
                "com.google.android.tvrecommendations"
            ),
            protectedBrandPackages = listOf(
                "com.xiaomi.mitv.settings",
                "com.xiaomi.mitv.tvplayer",
                "com.xiaomi.mitv.inputmethod"
            ),
            knownIssues = listOf("MiTV-MOEU1 / MZTU1 Android 14 sets require leaving setup wizard enabled."),
            riskNotes = "Leave Xiaomi settings and TV input source services untouched.",
            lastVerifiedDate = "2026-11-03",
            contributorRef = "Verified Community TV Matrix"
        ),
        TvCompatibilityProfile(
            id = "tcl-android-tv",
            brand = "TCL",
            displayTitle = "TCL Android TV",
            modelPatterns = listOf("TCL", "BeyondTV", "PerceeTV", "C715", "C815", "P715"),
            minSdk = 28,
            maxSdk = 30,
            osFlavor = TvOsFlavor.ANDROID_TV,
            status = CompatibilityStatus.FULLY_SUPPORTED,
            source = ProfileVerificationSource.VERIFIED,
            testedFeatures = listOf("Network ADB", "TCL Promo Cleanup", "Launcher Switch", "Restore Verification"),
            launcherReplacementEligible = true,
            launcherCaveats = listOf("Do not disable TCL system input source (com.tcl.tv) or settings overlay."),
            safeCleanupPackages = listOf(
                "com.tcl.partnercustomizer.resource",
                "com.tcl.bi",
                "com.tcl.appmarket2",
                "com.tcl.xian.StartandroidService",
                "com.google.android.tvrecommendations"
            ),
            protectedBrandPackages = listOf(
                "com.tcl.tv",
                "com.tcl.settings",
                "com.tcl.tvweishi"
            ),
            knownIssues = listOf("TCL China domestic ROMs restrict third-party launcher switching."),
            riskNotes = "Avoid disabling TCL hardware picture/audio calibration services.",
            lastVerifiedDate = "2026-11-01",
            contributorRef = "TVORA Reference Hardware Matrix"
        ),
        TvCompatibilityProfile(
            id = "tcl-google-tv",
            brand = "TCL",
            displayTitle = "TCL Google TV",
            modelPatterns = listOf("C635", "C735", "C835", "C845", "QM8", "Q6", "Q7", "G10", "G03"),
            minSdk = 30,
            maxSdk = 36,
            osFlavor = TvOsFlavor.GOOGLE_TV,
            status = CompatibilityStatus.PARTIALLY_SUPPORTED,
            source = ProfileVerificationSource.COMMUNITY_REPORTED,
            testedFeatures = listOf("Wireless ADB", "App Manager", "Safe Promo Cleanup", "Restore Point"),
            launcherReplacementEligible = false,
            launcherCaveats = listOf("Keep Google TV SetupWraith active to preserve Wi-Fi provisioning and OTA safety."),
            safeCleanupPackages = listOf(
                "com.tcl.bi",
                "com.tcl.appmarket2",
                "com.tcl.partnercustomizer.resource",
                "com.google.android.videos"
            ),
            protectedBrandPackages = listOf(
                "com.tcl.tv",
                "com.tcl.settings",
                "com.google.android.apps.tv.launcherx",
                "com.google.android.tungsten.setupwraith"
            ),
            knownIssues = listOf("Some TCL Google TV sets drop ADB TCP 5555 after deep sleep unless Stay Awake / Network Debugging remains enabled."),
            riskNotes = "Safe cleanup verified; keep core TCL TV input services enabled.",
            lastVerifiedDate = "2026-11-03",
            contributorRef = "Community Android TV Compatibility Reports"
        ),
        TvCompatibilityProfile(
            id = "nvidia-shield",
            brand = "NVIDIA",
            displayTitle = "NVIDIA SHIELD Android TV",
            modelPatterns = listOf("SHIELD", "darcy", "mdarcy", "foster"),
            minSdk = 28,
            maxSdk = 34,
            osFlavor = TvOsFlavor.ANDROID_TV,
            status = CompatibilityStatus.FULLY_SUPPORTED,
            source = ProfileVerificationSource.VERIFIED,
            testedFeatures = listOf("Network ADB", "Full App Manager", "Safe Debloat", "Custom Launcher Management", "Restore Points"),
            launcherReplacementEligible = true,
            launcherCaveats = listOf("SHIELD Android TV supports clean launcher switching without breaking Wi-Fi or Shield Accessories."),
            safeCleanupPackages = listOf(
                "com.google.android.tvrecommendations",
                "com.nvidia.tegrazone3",
                "com.nvidia.ota"
            ),
            protectedBrandPackages = listOf(
                "com.nvidia.shieldtech.hooks",
                "com.nvidia.nvgamecast",
                "com.nvidia.blakepairing"
            ),
            knownIssues = listOf("Keep com.nvidia.blakepairing enabled for Shield remote/controller pairing."),
            riskNotes = "Do not disable nvidia.ota if you want Shield Experience updates.",
            lastVerifiedDate = "2026-11-01",
            contributorRef = "TVORA Reference Hardware Matrix"
        ),
        TvCompatibilityProfile(
            id = "hisense-gtv",
            brand = "Hisense",
            displayTitle = "Hisense Android / Google TV",
            modelPatterns = listOf("Hisense", "U6", "U7", "U8", "A6", "A7"),
            minSdk = 28,
            maxSdk = 36,
            osFlavor = TvOsFlavor.GOOGLE_TV,
            status = CompatibilityStatus.PARTIALLY_SUPPORTED,
            source = ProfileVerificationSource.COMMUNITY_REPORTED,
            testedFeatures = listOf("Network & Wireless ADB", "Package Inspection", "Safe Disable", "Restore Point"),
            launcherReplacementEligible = false,
            launcherCaveats = listOf("Remote Settings shortcut may rely on stock Google TV launcher intent handling."),
            safeCleanupPackages = listOf(
                "com.hisense.tv.advertising",
                "com.hisense.service.ad",
                "com.google.android.videos"
            ),
            protectedBrandPackages = listOf(
                "com.hisense.tv.settings",
                "com.hisense.tv.input",
                "com.google.android.tungsten.setupwraith"
            ),
            knownIssues = listOf("Hisense VIDAA non-Android TVs do not support ADB at all."),
            riskNotes = "Applies only to Hisense models running Android TV or Google TV.",
            lastVerifiedDate = "2026-11-03",
            contributorRef = "Community Android TV Compatibility Reports"
        ),
        TvCompatibilityProfile(
            id = "homatics-strong-mecool",
            brand = "Homatics",
            displayTitle = "Homatics / Strong LEAP / MECOOL Certified Box",
            modelPatterns = listOf("LEAP-S1", "Homatics", "KM2", "KM6", "SEI"),
            minSdk = 29,
            maxSdk = 36,
            osFlavor = TvOsFlavor.ANDROID_TV,
            status = CompatibilityStatus.FULLY_SUPPORTED,
            source = ProfileVerificationSource.COMMUNITY_REPORTED,
            testedFeatures = listOf("Network & Wireless ADB", "Safe Debloat", "Launcher Switch & Restart Verification"),
            launcherReplacementEligible = true,
            launcherCaveats = listOf("Leave Google SetupWizard active on Android 14 Google TV boxes."),
            safeCleanupPackages = listOf(
                "com.google.android.tvrecommendations",
                "com.google.android.videos"
            ),
            protectedBrandPackages = listOf(
                "com.google.android.tungsten.setupwraith",
                "com.droidlogic.tv.settings"
            ),
            knownIssues = listOf("Check free space before installing launchers on 8 GB eMMC streaming boxes."),
            riskNotes = "Preserve SetupWraith and Amlogic/DroidLogic hardware settings.",
            lastVerifiedDate = "2026-11-03",
            contributorRef = "Community Android TV Compatibility Reports"
        ),
        TvCompatibilityProfile(
            id = "philips-atv",
            brand = "Philips",
            displayTitle = "Philips Android / Google TV",
            modelPatterns = listOf("TPM", "OLED", "PUS", "Philips"),
            minSdk = 28,
            maxSdk = 36,
            osFlavor = TvOsFlavor.ANDROID_TV,
            status = CompatibilityStatus.PARTIALLY_SUPPORTED,
            source = ProfileVerificationSource.COMMUNITY_REPORTED,
            testedFeatures = listOf("App Inventory", "Safe Package Disable", "Restore Point"),
            launcherReplacementEligible = false,
            launcherCaveats = listOf("Keep Philips Ambilight (org.droidtv.ambilight) and TV input packages untouched."),
            safeCleanupPackages = listOf(
                "org.droidtv.nettv.market",
                "com.google.android.tvrecommendations"
            ),
            protectedBrandPackages = listOf(
                "org.droidtv.settings",
                "org.droidtv.playtv",
                "org.droidtv.ambilight",
                "org.droidtv.tvinput"
            ),
            knownIssues = listOf("Philips org.droidtv.* packages control physical hardware keys and Ambilight."),
            riskNotes = "Never disable org.droidtv.playtv, settings, or ambilight.",
            lastVerifiedDate = "2026-11-01",
            contributorRef = "Community Android TV Compatibility Reports"
        ),
        TvCompatibilityProfile(
            id = "onn-google-tv",
            brand = "onn.",
            displayTitle = "onn. 4K / 4K Pro Google TV",
            modelPatterns = listOf("onn", "dopinder", "wade", "YOC"),
            minSdk = 29,
            maxSdk = 36,
            osFlavor = TvOsFlavor.GOOGLE_TV,
            status = CompatibilityStatus.PARTIALLY_SUPPORTED,
            source = ProfileVerificationSource.COMMUNITY_REPORTED,
            testedFeatures = listOf("Wireless Debugging Pairing", "App Manager", "Safe Debloat", "Restore Points"),
            launcherReplacementEligible = false,
            launcherCaveats = listOf("Android 12/14 Google TV uses SetupWraith for network state; do not disable system setup services."),
            safeCleanupPackages = listOf(
                "com.google.android.videos",
                "com.walmart.vudu.app"
            ),
            protectedBrandPackages = listOf(
                "com.google.android.apps.tv.launcherx",
                "com.google.android.tungsten.setupwraith"
            ),
            knownIssues = listOf("8 GB models benefit from auditing unused user streaming apps."),
            riskNotes = "Use safe user-app pruning and optional partner app review.",
            lastVerifiedDate = "2026-11-01",
            contributorRef = "Community Android TV Compatibility Reports"
        ),
        TvCompatibilityProfile(
            id = "oneplus-tv",
            brand = "OnePlus",
            displayTitle = "OnePlus TV (U1 / Y1 / Q1)",
            modelPatterns = listOf("OnePlus", "ONEPLUS", "U1S", "Y1S"),
            minSdk = 28,
            maxSdk = 33,
            osFlavor = TvOsFlavor.ANDROID_TV,
            status = CompatibilityStatus.FULLY_SUPPORTED,
            source = ProfileVerificationSource.COMMUNITY_REPORTED,
            testedFeatures = listOf("Network ADB", "OxygenPlay / Bloat Review", "Launcher Management", "Restore Points"),
            launcherReplacementEligible = true,
            launcherCaveats = listOf("Keep OnePlus Connect and remote audio services enabled if used."),
            safeCleanupPackages = listOf(
                "com.oneplus.tv.oxygenplay",
                "com.google.android.tvrecommendations"
            ),
            protectedBrandPackages = listOf(
                "com.oneplus.tv.settings",
                "com.oneplus.tv.input"
            ),
            knownIssues = listOf("OTA updates may restore OxygenPlay."),
            riskNotes = "Preserve OnePlus input and display calibration services.",
            lastVerifiedDate = "2026-11-01",
            contributorRef = "Community Android TV Compatibility Reports"
        ),
        TvCompatibilityProfile(
            id = "vestel-oem-atv",
            brand = "Toshiba",
            displayTitle = "Vestel / Toshiba / JVC / Sharp Android TV",
            modelPatterns = listOf("hamamatsucho", "Vestel", "Toshiba", "JVC", "AQUOS"),
            minSdk = 28,
            maxSdk = 34,
            osFlavor = TvOsFlavor.ANDROID_TV,
            status = CompatibilityStatus.PARTIALLY_SUPPORTED,
            source = ProfileVerificationSource.COMMUNITY_REPORTED,
            testedFeatures = listOf("Network ADB", "App Inspection", "Reversible Disable", "Restore Point"),
            launcherReplacementEligible = true,
            launcherCaveats = listOf("Keep OEM setup wizard enabled on Toshiba Android 11 builds."),
            safeCleanupPackages = listOf(
                "com.google.android.tvrecommendations"
            ),
            protectedBrandPackages = listOf(
                "com.mediatek.tvinput",
                "com.realtek.tv"
            ),
            knownIssues = listOf("Vestel/MediaTek/Realtek tuner input packages must never be disabled."),
            riskNotes = "Verify input switching after any non-user package disable.",
            lastVerifiedDate = "2026-11-03",
            contributorRef = "Community Android TV Compatibility Reports"
        ),
        TvCompatibilityProfile(
            id = "amazon-fire-tv",
            brand = "Amazon",
            displayTitle = "Amazon Fire TV (Fire OS)",
            modelPatterns = listOf("AFT", "Amazon", "Fire"),
            minSdk = 25,
            maxSdk = 34,
            osFlavor = TvOsFlavor.FIRE_OS,
            status = CompatibilityStatus.UNSUPPORTED,
            source = ProfileVerificationSource.VERIFIED,
            testedFeatures = listOf("ADB Read-Only Inspection", "User-Installed App Uninstall"),
            launcherReplacementEligible = false,
            launcherCaveats = listOf(
                "Fire OS actively locks out third-party default home launchers at the OS framework level.",
                "Disabling core Amazon launcher packages on Fire OS can trigger boot loops or lock out Settings."
            ),
            safeCleanupPackages = emptyList(),
            protectedBrandPackages = listOf(
                "com.amazon.tv.launcher",
                "com.amazon.tv.settings.v2",
                "com.amazon.device.software.ota",
                "com.amazon.imp"
            ),
            knownIssues = listOf("Amazon blocks standard Android TV cmd package set-home-activity launcher changes."),
            riskNotes = "TVORA blocks automated system debloating and launcher changes on Fire OS for safety. You can still inspect and uninstall your own sideloaded apps.",
            lastVerifiedDate = "2026-11-01",
            contributorRef = "TVORA Reference Hardware Matrix"
        )
    )

    val COMMUNITY_PROFILES: List<TvCompatibilityProfile> by lazy {
        loadCommunityProfiles()
    }

    val COMPLETE_CATALOG: List<TvCompatibilityProfile> by lazy {
        val seen = HashSet<String>(ALL.size + COMMUNITY_PROFILES.size)
        val merged = ArrayList<TvCompatibilityProfile>(ALL.size + COMMUNITY_PROFILES.size)
        for (p in ALL) if (seen.add(p.id)) merged.add(p)
        for (p in COMMUNITY_PROFILES) if (seen.add(p.id)) merged.add(p)
        merged
    }

    @kotlinx.serialization.Serializable
    private data class RawCommunityEntry(
        val id: String,
        val brand: String,
        val displayTitle: String,
        val modelPatterns: List<String> = emptyList(),
        val productPatterns: List<String> = emptyList(),
        val minSdk: Int = 26,
        val maxSdk: Int = 36,
        val osFlavor: String = "ANDROID_TV",
        val osVersionLabel: String = "Android TV",
        val status: String = "PARTIALLY_SUPPORTED",
        val launcherReplacementEligible: Boolean = false,
        val safeCleanupPackages: List<String> = emptyList(),
        val riskNotes: String = "",
        val contributorRef: String = ""
    )

    private fun loadCommunityProfiles(): List<TvCompatibilityProfile> {
        val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
        val rawText = BuiltInCompatibilityProfiles::class.java.classLoader
            ?.getResourceAsStream("cleanyourtv_catalog.json")
            ?.bufferedReader()
            ?.use { it.readText() }
            ?: return emptyList()

        val rawList = runCatching {
            json.decodeFromString<List<RawCommunityEntry>>(rawText)
        }.getOrElse { return emptyList() }

        return rawList.map { entry ->
            val flavor = when (entry.osFlavor) {
                "FIRE_OS" -> TvOsFlavor.FIRE_OS
                "GOOGLE_TV" -> TvOsFlavor.GOOGLE_TV
                else -> TvOsFlavor.ANDROID_TV
            }
            val status = when (entry.status) {
                "UNSUPPORTED" -> CompatibilityStatus.UNSUPPORTED
                "FULLY_SUPPORTED" -> CompatibilityStatus.FULLY_SUPPORTED
                else -> CompatibilityStatus.PARTIALLY_SUPPORTED
            }
            val caveats = if (flavor == TvOsFlavor.FIRE_OS) {
                listOf("Fire OS locks out custom Home replacement; package debloating applies to safe telemetry/preloads only.")
            } else if (!entry.launcherReplacementEligible) {
                listOf("Keep SetupWraith / stock Home intact unless setup Wi-Fi was forgotten and rejoined cleanly.")
            } else {
                emptyList()
            }
            TvCompatibilityProfile(
                id = entry.id,
                brand = entry.brand,
                displayTitle = entry.displayTitle,
                modelPatterns = entry.modelPatterns,
                productPatterns = entry.productPatterns,
                minSdk = entry.minSdk,
                maxSdk = entry.maxSdk,
                osFlavor = flavor,
                status = status,
                source = ProfileVerificationSource.COMMUNITY_REPORTED,
                testedFeatures = listOf("Package Inspection", "Reversible Disable (${entry.safeCleanupPackages.size} pkgs)"),
                launcherReplacementEligible = entry.launcherReplacementEligible,
                launcherCaveats = caveats,
                safeCleanupPackages = entry.safeCleanupPackages,
                protectedBrandPackages = emptyList(),
                knownIssues = listOf(entry.osVersionLabel),
                riskNotes = entry.riskNotes,
                lastVerifiedDate = "CleanYourTV Community",
                contributorRef = entry.contributorRef
            )
        }
    }
}

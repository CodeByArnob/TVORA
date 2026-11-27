package com.codebyarnob.tvora.core.analyzer

import com.codebyarnob.tvora.core.model.PackageCategory
import com.codebyarnob.tvora.core.model.PackageRiskLevel

data class KnownPackageRule(
    val packagePattern: String,
    val exactMatch: Boolean = true,
    val friendlyName: String,
    val riskLevel: PackageRiskLevel,
    val categories: Set<PackageCategory>,
    val reason: String,
    val evidence: String,
    val expectedImpact: String,
    val sideEffects: String
)

/**
 * Curated, evidence-backed package knowledge base for Android TV & Google TV.
 * Never makes unverified RAM, battery, or CPU speed promises.
 */
object TvPackageKnowledgeBase {

    val RULES: List<KnownPackageRule> = listOf(
        // ---- SYSTEM CRITICAL ----
        KnownPackageRule(
            packagePattern = "android",
            friendlyName = "Android System Framework",
            riskLevel = PackageRiskLevel.SYSTEM_CRITICAL,
            categories = setOf(PackageCategory.SYSTEM_CORE),
            reason = "Core Android operating system framework.",
            evidence = "AOSP system server package.",
            expectedImpact = "Protected - cannot be disabled.",
            sideEffects = "Disabling would render the TV unbootable."
        ),
        KnownPackageRule(
            packagePattern = "com.android.systemui",
            friendlyName = "System UI",
            riskLevel = PackageRiskLevel.SYSTEM_CRITICAL,
            categories = setOf(PackageCategory.SYSTEM_CORE),
            reason = "Renders volume overlays, dialogs, USB/ADB prompts, and system bars.",
            evidence = "Core Android TV UI process.",
            expectedImpact = "Protected - cannot be disabled.",
            sideEffects = "Would remove ADB confirmation dialogs and volume HUD."
        ),
        KnownPackageRule(
            packagePattern = "com.android.tv.settings",
            friendlyName = "Android TV Settings",
            riskLevel = PackageRiskLevel.SYSTEM_CRITICAL,
            categories = setOf(PackageCategory.SYSTEM_CORE),
            reason = "Primary TV settings application (Wi-Fi, Display, Developer Options).",
            evidence = "Required to re-enable debugging or manage TV network.",
            expectedImpact = "Protected - cannot be disabled.",
            sideEffects = "Would lock you out of TV Settings and Developer Options."
        ),
        KnownPackageRule(
            packagePattern = "com.android.settings",
            friendlyName = "System Settings",
            riskLevel = PackageRiskLevel.SYSTEM_CRITICAL,
            categories = setOf(PackageCategory.SYSTEM_CORE),
            reason = "Core Android settings provider.",
            evidence = "Core Android package.",
            expectedImpact = "Protected - cannot be disabled.",
            sideEffects = "Would break settings menus."
        ),
        KnownPackageRule(
            packagePattern = "com.google.android.gms",
            friendlyName = "Google Play Services",
            riskLevel = PackageRiskLevel.SYSTEM_CRITICAL,
            categories = setOf(PackageCategory.SYSTEM_CORE),
            reason = "Shared authentication, Play Store licensing, and system APIs.",
            evidence = "Core GMS dependency for Android TV / Google TV apps.",
            expectedImpact = "Protected - cannot be disabled.",
            sideEffects = "Breaks Play Store, YouTube sign-in, and Cast authentication."
        ),
        KnownPackageRule(
            packagePattern = "com.android.vending",
            friendlyName = "Google Play Store",
            riskLevel = PackageRiskLevel.SYSTEM_CRITICAL,
            categories = setOf(PackageCategory.SYSTEM_CORE),
            reason = "Manages app installations and security updates.",
            evidence = "Essential TV app store.",
            expectedImpact = "Protected - kept enabled.",
            sideEffects = "Prevents installing or updating TV applications."
        ),
        KnownPackageRule(
            packagePattern = "com.google.android.apps.mediashell",
            friendlyName = "Chromecast Built-in",
            riskLevel = PackageRiskLevel.SYSTEM_CRITICAL,
            categories = setOf(PackageCategory.MEDIA_CAST_VOICE),
            reason = "Provides Cast receiver functionality on Android TV & Google TV.",
            evidence = "Google Cast receiver service.",
            expectedImpact = "Protected by default.",
            sideEffects = "Disabling breaks casting from phones and laptops to the TV."
        ),
        KnownPackageRule(
            packagePattern = "com.google.android.tungsten.setupwraith",
            friendlyName = "Google TV Setup Manager",
            riskLevel = PackageRiskLevel.SYSTEM_CRITICAL,
            categories = setOf(PackageCategory.SYSTEM_CORE),
            reason = "Participates in Google TV Wi-Fi & first-run provisioning on Android 11-14.",
            evidence = "Verified Google TV firmware dependency.",
            expectedImpact = "Protected to prevent Wi-Fi connectivity loss.",
            sideEffects = "Disabling can disconnect or lock Wi-Fi management on Google TV builds."
        ),

        // ---- CAUTION ----
        KnownPackageRule(
            packagePattern = "com.google.android.tvrecommendations",
            friendlyName = "Android TV Home Recommendations",
            riskLevel = PackageRiskLevel.CAUTION,
            categories = setOf(PackageCategory.VENDOR_ADS, PackageCategory.MEDIA_CAST_VOICE),
            reason = "Populates sponsored & recommended content channels on Android TV Home.",
            evidence = "Android TV launcher channel provider.",
            expectedImpact = "Removes Play Next / recommendation channels from stock Android TV Home.",
            sideEffects = "Stock Android TV Home becomes sparse or may show empty rows unless paired with a custom launcher."
        ),
        KnownPackageRule(
            packagePattern = "com.google.android.apps.tv.launcherx",
            friendlyName = "Google TV Home",
            riskLevel = PackageRiskLevel.CAUTION,
            categories = setOf(PackageCategory.SYSTEM_CORE),
            reason = "Stock Google TV home screen and Watchlist interface.",
            evidence = "Primary HOME activity on Google TV devices.",
            expectedImpact = "Only change if a verified alternative launcher is already set and tested.",
            sideEffects = "Disabling without a verified fallback launcher can break the Home/Settings remote buttons."
        ),
        KnownPackageRule(
            packagePattern = "com.google.android.tvlauncher",
            friendlyName = "Android TV Home",
            riskLevel = PackageRiskLevel.CAUTION,
            categories = setOf(PackageCategory.SYSTEM_CORE),
            reason = "Stock Android TV home launcher.",
            evidence = "Primary HOME activity on Android TV 8-11 devices.",
            expectedImpact = "Only modify during an explicitly confirmed Launcher Studio transition.",
            sideEffects = "Disabling without an active replacement launcher triggers a chooser or blank home error."
        ),
        KnownPackageRule(
            packagePattern = "com.google.android.katniss",
            friendlyName = "Google Assistant for TV",
            riskLevel = PackageRiskLevel.CAUTION,
            categories = setOf(PackageCategory.MEDIA_CAST_VOICE),
            reason = "Provides voice search and remote microphone assistant features.",
            evidence = "Google TV / Android TV voice search package.",
            expectedImpact = "Stops voice search integration if you prefer not to use microphone assistant.",
            sideEffects = "Remote microphone / Assistant button will stop responding."
        ),
        KnownPackageRule(
            packagePattern = "com.google.android.videos",
            friendlyName = "Google TV / Play Movies & TV",
            riskLevel = PackageRiskLevel.LOW_RISK,
            categories = setOf(PackageCategory.PARTNER_BLOAT),
            reason = "Preinstalled video storefront app.",
            evidence = "Optional Google media storefront.",
            expectedImpact = "Hides the Play Movies storefront icon and stops its background sync.",
            sideEffects = "Purchased Google library movies move to YouTube or require re-enabling."
        ),
        KnownPackageRule(
            packagePattern = "com.google.android.music",
            friendlyName = "Google Play Music (Legacy)",
            riskLevel = PackageRiskLevel.SAFE_TO_REVIEW,
            categories = setOf(PackageCategory.PARTNER_BLOAT),
            reason = "Discontinued legacy media app still present on older TV firmware.",
            evidence = "Legacy preinstalled Google Play Music package.",
            expectedImpact = "Removes obsolete app icon and prevents unused background service startup.",
            sideEffects = "None on modern devices (service is retired)."
        ),

        // ---- SAFE TO REVIEW / VENDOR BLOAT & ADS ----
        KnownPackageRule(
            packagePattern = "com.xiaomi.mitv.advertise",
            friendlyName = "Xiaomi TV Ad Service",
            riskLevel = PackageRiskLevel.SAFE_TO_REVIEW,
            categories = setOf(PackageCategory.VENDOR_ADS),
            reason = "Serves manufacturer promotional banners and ad assets on Xiaomi TVs.",
            evidence = "OEM advertising daemon (mitv.advertise).",
            expectedImpact = "Disables Xiaomi promotional ad fetching; reversible via Restore Point.",
            sideEffects = "OEM banner slots may stop refreshing."
        ),
        KnownPackageRule(
            packagePattern = "com.miui.tv.analytics",
            friendlyName = "Xiaomi TV Analytics",
            riskLevel = PackageRiskLevel.SAFE_TO_REVIEW,
            categories = setOf(PackageCategory.TELEMETRY_TRACKING),
            reason = "Vendor usage analytics collector.",
            evidence = "Xiaomi MIUI TV telemetry package.",
            expectedImpact = "Stops vendor usage analytics uploads from this package.",
            sideEffects = "Xiaomi diagnostic telemetry reports won't transmit."
        ),
        KnownPackageRule(
            packagePattern = "com.mitv.tvhome",
            friendlyName = "Xiaomi PatchWall Home",
            riskLevel = PackageRiskLevel.LOW_RISK,
            categories = setOf(PackageCategory.VENDOR_ADS, PackageCategory.PARTNER_BLOAT),
            reason = "Xiaomi PatchWall promotional content portal.",
            evidence = "Optional Xiaomi content aggregation launcher.",
            expectedImpact = "Disables PatchWall portal when using standard Android TV / custom home.",
            sideEffects = "PatchWall tab and Xiaomi content cards become unavailable."
        ),
        KnownPackageRule(
            packagePattern = "com.tcl.bi",
            friendlyName = "TCL Business Intelligence / Telemetry",
            riskLevel = PackageRiskLevel.SAFE_TO_REVIEW,
            categories = setOf(PackageCategory.TELEMETRY_TRACKING),
            reason = "Vendor usage metrics and recommendation telemetry component.",
            evidence = "TCL telemetry service (com.tcl.bi).",
            expectedImpact = "Disables vendor analytics service scheduling.",
            sideEffects = "None known for core TV playback or HDMI inputs."
        ),
        KnownPackageRule(
            packagePattern = "com.tcl.partnercustomizer.resource",
            friendlyName = "TCL Partner Promotions",
            riskLevel = PackageRiskLevel.SAFE_TO_REVIEW,
            categories = setOf(PackageCategory.VENDOR_ADS, PackageCategory.PARTNER_BLOAT),
            reason = "Supplies preconfigured partner shortcuts and promo tiles.",
            evidence = "TCL partner customizer resource package.",
            expectedImpact = "Removes partner promotional configuration overlay.",
            sideEffects = "Partner shortcut links on stock launcher may disappear."
        ),
        KnownPackageRule(
            packagePattern = "com.sony.dtv.promotions",
            friendlyName = "Sony Promotions",
            riskLevel = PackageRiskLevel.SAFE_TO_REVIEW,
            categories = setOf(PackageCategory.VENDOR_ADS),
            reason = "Displays Sony promotional cards and featured content tiles.",
            evidence = "Sony OEM promotion package.",
            expectedImpact = "Stops promotional card updates on Sony TVs.",
            sideEffects = "Sony featured promotions row stops appearing."
        ),
        KnownPackageRule(
            packagePattern = "com.sony.dtv.sonyselect",
            friendlyName = "Sony Select",
            riskLevel = PackageRiskLevel.SAFE_TO_REVIEW,
            categories = setOf(PackageCategory.PARTNER_BLOAT),
            reason = "Curated third-party partner app showcase.",
            evidence = "Optional Sony app showcase.",
            expectedImpact = "Removes redundant app recommendation tile; Play Store stays active.",
            sideEffects = "Sony Select shelf is hidden."
        ),
        KnownPackageRule(
            packagePattern = "com.hisense.tv.advertising",
            friendlyName = "Hisense TV Advertising",
            riskLevel = PackageRiskLevel.SAFE_TO_REVIEW,
            categories = setOf(PackageCategory.VENDOR_ADS),
            reason = "Vendor ad delivery service on Hisense Android/Google TV sets.",
            evidence = "Hisense advertising component.",
            expectedImpact = "Stops OEM promotional ad service execution.",
            sideEffects = "None known for core TV inputs."
        ),
        KnownPackageRule(
            packagePattern = "com.oneplus.tv.oxygenplay",
            friendlyName = "OnePlus OxygenPlay",
            riskLevel = PackageRiskLevel.LOW_RISK,
            categories = setOf(PackageCategory.PARTNER_BLOAT, PackageCategory.VENDOR_ADS),
            reason = "Manufacturer content aggregator launcher/hub.",
            evidence = "Optional OnePlus content hub.",
            expectedImpact = "Disables OxygenPlay content hub when you use Play Store apps directly.",
            sideEffects = "OxygenPlay content feed is disabled."
        ),
        KnownPackageRule(
            packagePattern = "com.nvidia.tegrazone3",
            friendlyName = "NVIDIA Games Hub",
            riskLevel = PackageRiskLevel.LOW_RISK,
            categories = setOf(PackageCategory.PARTNER_BLOAT),
            reason = "Preinstalled NVIDIA GeForce NOW / Shield Games storefront.",
            evidence = "Optional gaming hub package.",
            expectedImpact = "Useful to disable only if you do not use GeForce NOW or SHIELD Games.",
            sideEffects = "GeForce NOW shortcut is disabled until re-enabled."
        ),

        // ---- HEURISTIC PREFIX RULES FOR SYSTEM PROTECTION ----
        KnownPackageRule(
            packagePattern = "com.android.providers.",
            exactMatch = false,
            friendlyName = "Android System Content Provider",
            riskLevel = PackageRiskLevel.SYSTEM_CRITICAL,
            categories = setOf(PackageCategory.SYSTEM_CORE),
            reason = "Core Android storage/settings/TV database provider.",
            evidence = "Package namespace com.android.providers.*.",
            expectedImpact = "Protected - cannot be disabled.",
            sideEffects = "Disabling breaks Settings, Live Channels, or media indexing."
        ),
        KnownPackageRule(
            packagePattern = "com.android.bluetooth",
            exactMatch = false,
            friendlyName = "Bluetooth Remote Stack",
            riskLevel = PackageRiskLevel.SYSTEM_CRITICAL,
            categories = setOf(PackageCategory.SYSTEM_CORE),
            reason = "Controls Bluetooth TV remotes, gamepads, and audio accessories.",
            evidence = "Core Bluetooth stack.",
            expectedImpact = "Protected - cannot be disabled.",
            sideEffects = "Disabling would disconnect your Bluetooth TV remote."
        ),
        KnownPackageRule(
            packagePattern = "com.mediatek.tvinput",
            exactMatch = false,
            friendlyName = "MediaTek HDMI / Tuner Input Service",
            riskLevel = PackageRiskLevel.SYSTEM_CRITICAL,
            categories = setOf(PackageCategory.SYSTEM_CORE),
            reason = "Controls physical HDMI ports and TV tuner inputs.",
            evidence = "Hardware TV Input Framework service.",
            expectedImpact = "Protected - cannot be disabled.",
            sideEffects = "Disabling breaks HDMI source switching."
        ),
        KnownPackageRule(
            packagePattern = "com.realtek.tv",
            exactMatch = false,
            friendlyName = "Realtek TV Input / Hardware Service",
            riskLevel = PackageRiskLevel.SYSTEM_CRITICAL,
            categories = setOf(PackageCategory.SYSTEM_CORE),
            reason = "Controls Realtek SoC TV tuner and display hardware.",
            evidence = "SoC hardware TV service.",
            expectedImpact = "Protected - cannot be disabled.",
            sideEffects = "Disabling breaks TV inputs or picture controls."
        )
    )

    fun matchRule(packageName: String): KnownPackageRule? {
        return RULES.firstOrNull { rule ->
            if (rule.exactMatch) {
                packageName.equals(rule.packagePattern, ignoreCase = false)
            } else {
                packageName.startsWith(rule.packagePattern, ignoreCase = false)
            }
        }
    }

    fun inferFriendlyLabel(packageName: String): String {
        matchRule(packageName)?.let { return it.friendlyName }
        val lastSegment = packageName.substringAfterLast('.')
            .replace('_', ' ')
            .replace('-', ' ')
        return lastSegment.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
            .ifBlank { packageName }
    }
}

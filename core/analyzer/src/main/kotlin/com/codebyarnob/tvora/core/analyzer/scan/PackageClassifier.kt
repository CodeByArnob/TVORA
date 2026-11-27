package com.codebyarnob.tvora.core.analyzer.scan

import com.codebyarnob.tvora.core.analyzer.TvPackageKnowledgeBase
import com.codebyarnob.tvora.core.model.PackageRiskLevel
import com.codebyarnob.tvora.core.model.PackageSafetyTier

/**
 * Platform-neutral package inspection input populated from Android PackageManager or ADB telemetry.
 */
data class PackageInspectionInput(
    val packageName: String,
    val appLabel: String,
    val versionName: String = "—",
    val versionCode: Long = 0L,
    val isSystemApp: Boolean = false,
    val isUpdatedSystemApp: Boolean = false,
    val isPersistent: Boolean = false,
    val isEnabled: Boolean = true,
    val hasLaunchIntent: Boolean = false,
    val hasLeanbackIntent: Boolean = false,
    val installerPackage: String? = null,
    val sourceDir: String = "",
    val dataDir: String = "",
    val firstInstallTimeMs: Long = 0L,
    val lastUpdateTimeMs: Long = 0L,
    val estimatedApkBytes: Long = 0L,
    val declaredServices: List<String> = emptyList(),
    val declaredReceivers: List<String> = emptyList(),
    val requestedPermissions: List<String> = emptyList(),
    val isProcessReportedRunning: Boolean = false,
    val isProtectedByUser: Boolean = false,
    val extraProtectedPackages: Set<String> = emptySet(),
    val safeCleanupHints: Set<String> = emptySet()
)

/**
 * Multi-evidence package classifier using layered protection:
 * 1. User explicit protected overrides
 * 2. Essential platform, TV input/HDMI, Bluetooth/Wi-Fi, Store, GMS, and persistent system flags
 * 3. Device compatibility & curated knowledge-base evidence
 * 4. Multi-signal metadata (installer, launcher intent, updated-system flag, services/permissions)
 * 5. Unknown packages remain UNKNOWN and protected from automatic destructive actions.
 */
object PackageClassifier {

    private val ALWAYS_CRITICAL_EXACT = setOf(
        "android",
        "android.ext.services",
        "android.ext.shared",
        "com.android.systemui",
        "com.android.settings",
        "com.android.tv.settings",
        "com.android.phone",
        "com.android.server.telecom",
        "com.android.bluetooth",
        "com.android.wifi",
        "com.android.networkstack",
        "com.google.android.networkstack",
        "com.android.packageinstaller",
        "com.google.android.packageinstaller",
        "com.android.permissioncontroller",
        "com.google.android.permissioncontroller",
        "com.android.sdksandbox",
        "com.google.android.sdksandbox",
        "com.android.location.fused",
        "com.android.modulemetadata",
        "com.google.android.modulemetadata",
        "com.android.keychain",
        "com.android.inputdevices",
        "com.android.shell",
        "com.android.externalstorage",
        "com.android.documentsui",
        "com.google.android.gms",
        "com.google.android.gsf",
        "com.android.vending",
        "com.cltv.mal",
        "com.mediatek.tis",
        "com.mediatek.tv.service",
        "com.mediatek.tv.agent"
    )

    private val ALWAYS_CRITICAL_PREFIXES = listOf(
        "com.android.internal.",
        "com.android.server.",
        "com.android.wifi.",
        "com.android.connectivity.",
        "com.android.bluetooth",
        "com.android.tv.settings",
        "com.google.android.overlay.modules",
        "com.mediatek.tvinput",
        "com.realtek.tv",
        "com.amlogic.tv",
        "com.google.android.ota",
        "com.android.dynsystem"
    )

    private val SAFE_OPTIONAL_PROVIDERS = setOf(
        "com.android.providers.calendar",
        "com.android.providers.contacts",
        "com.android.providers.userdictionary",
        "com.android.providers.blockednumber"
    )

    private val TV_CRITICAL_PERMISSIONS = setOf(
        "android.permission.TV_INPUT_HARDWARE",
        "android.permission.ACCESS_TV_DESCRAMBLER",
        "android.permission.MANAGE_USERS",
        "android.permission.WRITE_SECURE_SETTINGS",
        "android.permission.MODIFY_PARENTAL_CONTROLS"
    )

    private val TELEMETRY_INDICATORS = listOf(
        ".analytics", "telemetry", ".advertising", ".advertise", ".adservice", ".bi"
    )

    private val PROMO_BLOAT_PREFIXES = listOf(
        "com.xiaomi.mitv.advertise",
        "com.miui.tv.analytics",
        "com.tcl.bi",
        "com.tcl.partnercustomizer",
        "com.sony.dtv.promotions",
        "com.sony.dtv.sonyselect",
        "com.hisense.tv.advertising",
        "com.google.android.music"
    )

    data class ClassificationResult(
        val tier: PackageSafetyTier,
        val reasons: List<String>,
        val potentialConsequences: String,
        val dependencies: List<String>,
        val isReversible: Boolean,
        val canDisable: Boolean,
        val canUninstall: Boolean
    )

    fun classify(input: PackageInspectionInput): ClassificationResult {
        val pkg = input.packageName
        val reasons = mutableListOf<String>()
        val dependencies = mutableListOf<String>()
        val knownRule = TvPackageKnowledgeBase.matchRule(pkg)

        // Layer 1: Explicit user protection override
        if (input.isProtectedByUser) {
            reasons += "Explicitly protected by user override."
            if (input.isSystemApp) reasons += "Preinstalled / system package flag present."
            return ClassificationResult(
                tier = PackageSafetyTier.RECOMMENDED_TO_KEEP,
                reasons = reasons,
                potentialConsequences = "Protected by your keep list — excluded from cleanup batches.",
                dependencies = knownRule?.categories?.map { it.label }.orEmpty(),
                isReversible = true,
                canDisable = false,
                canUninstall = false
            )
        }

        // Layer 2: Curated SYSTEM_CRITICAL rule or exact/prefix platform matches
        val isCoreProvider = pkg.startsWith("com.android.providers.") && pkg !in SAFE_OPTIONAL_PROVIDERS
        if (knownRule?.riskLevel == PackageRiskLevel.SYSTEM_CRITICAL ||
            pkg in ALWAYS_CRITICAL_EXACT ||
            pkg in input.extraProtectedPackages ||
            isCoreProvider ||
            ALWAYS_CRITICAL_PREFIXES.any { pkg.startsWith(it) }
        ) {
            reasons += knownRule?.reason ?: "Core Android TV operating system, input, connectivity, or Play dependency."
            if (input.isSystemApp) reasons += "System partition flag (FLAG_SYSTEM) verified."
            if (input.isPersistent) reasons += "Persistent system process flag (FLAG_PERSISTENT) verified."
            return ClassificationResult(
                tier = PackageSafetyTier.SYSTEM_CRITICAL,
                reasons = reasons,
                potentialConsequences = knownRule?.sideEffects ?: "Modifying or disabling may break TV settings, Wi-Fi, remote pairing, or booting.",
                dependencies = listOf("Android TV Platform"),
                isReversible = false,
                canDisable = false,
                canUninstall = false
            )
        }

        // Layer 2b: Hardware TV input or persistent system process metadata
        val hasTvHardwarePerm = input.requestedPermissions.any { it in TV_CRITICAL_PERMISSIONS }
        val hasTvInputService = input.declaredServices.any {
            it.contains("TvInput", ignoreCase = true) || it.contains("Hdmi", ignoreCase = true)
        }
        if (input.isSystemApp && (input.isPersistent || hasTvHardwarePerm || hasTvInputService)) {
            if (input.isPersistent) reasons += "Declared FLAG_PERSISTENT in system image."
            if (hasTvHardwarePerm) reasons += "Holds privileged TV input/security permission."
            if (hasTvInputService) reasons += "Declares TV input or HDMI service component."
            return ClassificationResult(
                tier = PackageSafetyTier.SYSTEM_CRITICAL,
                reasons = reasons,
                potentialConsequences = "Disabling could interrupt HDMI inputs, TV tuner playback, or system stability.",
                dependencies = listOf("TV Input / Hardware Framework"),
                isReversible = false,
                canDisable = false,
                canUninstall = false
            )
        }

        // Layer 3: Known compatibility safe cleanup or curated rule (multi-evidence)
        if (knownRule != null) {
            val mappedTier = when (knownRule.riskLevel) {
                PackageRiskLevel.SAFE_TO_REVIEW -> PackageSafetyTier.SAFE_TO_REVIEW
                PackageRiskLevel.LOW_RISK -> PackageSafetyTier.SAFE_TO_REVIEW
                PackageRiskLevel.CAUTION -> PackageSafetyTier.CAUTION
                PackageRiskLevel.SYSTEM_CRITICAL -> PackageSafetyTier.SYSTEM_CRITICAL
                PackageRiskLevel.UNKNOWN -> PackageSafetyTier.UNKNOWN
            }
            reasons += "${knownRule.reason} (${knownRule.evidence})"
            if (input.isSystemApp) reasons += "Installed as preinstalled/system package."
            if (input.declaredServices.isNotEmpty()) {
                reasons += "Declares ${input.declaredServices.size} service component(s) in manifest."
            }
            return ClassificationResult(
                tier = mappedTier,
                reasons = reasons,
                potentialConsequences = knownRule.sideEffects,
                dependencies = knownRule.categories.map { it.label },
                isReversible = true,
                canDisable = input.isSystemApp && mappedTier != PackageSafetyTier.SYSTEM_CRITICAL,
                canUninstall = !input.isSystemApp
            )
        }

        if (pkg in input.safeCleanupHints && input.isSystemApp) {
            reasons += "Matched manufacturer compatibility profile for optional preinstalled package."
            reasons += "System package flag verified; reversible via user-0 disable over ADB."
            return ClassificationResult(
                tier = PackageSafetyTier.SAFE_TO_REVIEW,
                reasons = reasons,
                potentialConsequences = "Optional vendor feature may become unavailable until re-enabled.",
                dependencies = listOf("OEM Optional Component"),
                isReversible = true,
                canDisable = true,
                canUninstall = false
            )
        }

        // Layer 4: User-installed apps (FLAG_SYSTEM == false)
        if (!input.isSystemApp) {
            val fromPlayStore = input.installerPackage == "com.android.vending"
            val hasBootReceiver = input.declaredReceivers.any { it.contains("Boot", ignoreCase = true) }
            reasons += if (fromPlayStore) {
                "User-installed app (installed via Google Play Store)."
            } else {
                "User-installed or sideloaded app (installer: ${input.installerPackage ?: "Direct / Unknown"})."
            }
            if (input.hasLeanbackIntent) reasons += "Includes Android TV Leanback launcher tile."
            if (hasBootReceiver) reasons += "Declares a boot-completed receiver in its manifest."
            return ClassificationResult(
                tier = if (input.hasLeanbackIntent) PackageSafetyTier.RECOMMENDED_TO_KEEP else PackageSafetyTier.SAFE_TO_REVIEW,
                reasons = reasons,
                potentialConsequences = "Uninstalling removes this app and its local app data permanently (reinstall from Play Store if needed).",
                dependencies = emptyList(),
                isReversible = false,
                canDisable = false,
                canUninstall = true
            )
        }

        // Layer 5: Multi-evidence preinstalled bloat/telemetry check (requires BOTH system flag & manifest/promo evidence)
        val matchesPromoPrefix = PROMO_BLOAT_PREFIXES.any { pkg.startsWith(it) }
        val matchesTelemToken = TELEMETRY_INDICATORS.any { pkg.contains(it, ignoreCase = true) }
        if (matchesPromoPrefix && !input.hasLaunchIntent) {
            reasons += "Preinstalled non-launcher vendor promotional package ($pkg)."
            reasons += "Lacks user launcher activity; installed on system partition."
            return ClassificationResult(
                tier = PackageSafetyTier.SAFE_TO_REVIEW,
                reasons = reasons,
                potentialConsequences = "Vendor promotional banners or feeds may stop updating until re-enabled.",
                dependencies = listOf("Vendor Promotional Integration"),
                isReversible = true,
                canDisable = true,
                canUninstall = false
            )
        }

        if (matchesTelemToken && !input.hasLaunchIntent && input.declaredServices.isNotEmpty()) {
            reasons += "System package without launcher icon declaring ${input.declaredServices.size} background service(s) and telemetry identifier."
            reasons += "Review manufacturer release notes before disabling; some OEM diagnostic services link to warranty/support."
            return ClassificationResult(
                tier = PackageSafetyTier.CAUTION,
                reasons = reasons,
                potentialConsequences = "May disable OEM diagnostics, analytics reporting, or vendor cloud sync.",
                dependencies = listOf("Manufacturer Telemetry / Diagnostics"),
                isReversible = true,
                canDisable = true,
                canUninstall = false
            )
        }

        // Layer 6: Updated system apps or active Leanback TV apps -> Recommended to Keep
        if (input.isUpdatedSystemApp || input.hasLeanbackIntent) {
            if (input.isUpdatedSystemApp) reasons += "Preinstalled app updated by user/Play Store (FLAG_UPDATED_SYSTEM_APP)."
            if (input.hasLeanbackIntent) reasons += "Registered TV Leanback launcher application."
            return ClassificationResult(
                tier = PackageSafetyTier.RECOMMENDED_TO_KEEP,
                reasons = reasons,
                potentialConsequences = "Disabling hides or stops a TV app that appears actively used or updated.",
                dependencies = listOf("TV User Experience"),
                isReversible = true,
                canDisable = true,
                canUninstall = false
            )
        }

        // Layer 7: Unknown system package -> NEVER auto-modify
        reasons += "Preinstalled system package without enough verified evidence to categorize safely."
        reasons += "Protected from automatic or bulk destructive actions."
        return ClassificationResult(
            tier = PackageSafetyTier.UNKNOWN,
            reasons = reasons,
            potentialConsequences = "Unknown impact — manual inspection recommended before disabling.",
            dependencies = emptyList(),
            isReversible = true,
            canDisable = false,
            canUninstall = false
        )
    }
}

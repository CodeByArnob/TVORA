package com.codebyarnob.tvora.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class PackageRiskLevel(
    val label: String,
    val description: String,
    val allowAutoPreselect: Boolean
) {
    SAFE_TO_REVIEW(
        label = "SAFE TO REVIEW",
        description = "Optional partner, promo, or ad-rail package identified for this TV profile. Reversible via disable.",
        allowAutoPreselect = true
    ),
    LOW_RISK(
        label = "LOW RISK",
        description = "Known non-core vendor helper or telemetry package. Disabling is reversible but inspect dependencies.",
        allowAutoPreselect = false
    ),
    CAUTION(
        label = "CAUTION",
        description = "May affect casting, voice search, stock recommendations, or remote shortcuts. Review before changing.",
        allowAutoPreselect = false
    ),
    SYSTEM_CRITICAL(
        label = "SYSTEM CRITICAL",
        description = "Essential Android TV framework, input switcher, Wi-Fi, Settings, or Store dependency. Protected.",
        allowAutoPreselect = false
    ),
    UNKNOWN(
        label = "UNKNOWN",
        description = "Unclassified package on this device. TVORA never auto-disables unknown apps.",
        allowAutoPreselect = false
    )
}

@Serializable
enum class PackageCategory(val label: String) {
    VENDOR_ADS("Promotional / Ad Rail"),
    TELEMETRY_TRACKING("Telemetry / Diagnostics"),
    PARTNER_BLOAT("Preinstalled Partner App"),
    DUPLICATE_UTILITY("Duplicate Utility"),
    USER_INSTALLED("User-Installed App"),
    STORAGE_HEAVY("Storage-Heavy App"),
    SYSTEM_CORE("Core System / Hardware"),
    MEDIA_CAST_VOICE("Cast / Voice / Input"),
    UNCLASSIFIED("Unclassified")
}

@Serializable
data class TvPackageInfo(
    val packageName: String,
    val appLabel: String,
    val versionName: String?,
    val versionCode: Long?,
    val isSystemApp: Boolean,
    val isEnabled: Boolean,
    val isInstalledForMainUser: Boolean = true,
    val installPath: String?,
    val apkSizeBytes: Long?,
    val dataSizeBytes: Long? = null,
    val hasRunningService: Boolean = false,
    val isLauncherCandidate: Boolean = false,
    val isCurrentDefaultLauncher: Boolean = false
) {
    val totalKnownSizeBytes: Long?
        get() = when {
            apkSizeBytes != null && dataSizeBytes != null -> apkSizeBytes + dataSizeBytes
            apkSizeBytes != null -> apkSizeBytes
            else -> null
        }
}

@Serializable
data class AnalyzerFinding(
    val packageInfo: TvPackageInfo,
    val riskLevel: PackageRiskLevel,
    val categories: Set<PackageCategory>,
    val reason: String,
    val evidence: String,
    val expectedImpact: String,
    val potentialSideEffects: String,
    val recommendedOperation: OperationType?,
    val selectedForPlan: Boolean,
    val restoreAvailable: Boolean = true
)

@Serializable
data class DuplicatePackageGroup(
    val groupTitle: String,
    val packageNames: List<String>,
    val note: String
)

@Serializable
data class TvAnalysisReport(
    val deviceId: String,
    val deviceTitle: String,
    val scannedAtMillis: Long,
    val totalPackages: Int,
    val userPackages: Int,
    val systemPackages: Int,
    val disabledPackages: Int,
    val storageInfo: TvStorageInfo?,
    val findings: List<AnalyzerFinding>,
    val duplicateGroups: List<DuplicatePackageGroup>,
    val storageHeavyPackages: List<TvPackageInfo>,
    val compatibilityAssessment: CompatibilityAssessment
) {
    val riskCounts: Map<PackageRiskLevel, Int>
        get() = PackageRiskLevel.entries.associateWith { level ->
            findings.count { it.riskLevel == level }
        }
}

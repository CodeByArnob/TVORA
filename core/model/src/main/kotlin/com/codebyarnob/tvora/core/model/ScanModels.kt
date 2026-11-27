package com.codebyarnob.tvora.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class ScanStage(val label: String, val weight: Float) {
    INIT("Initializing device analysis", 0.03f),
    DEVICE_INFO("Detecting device information", 0.05f),
    INSTALLED_APPS("Analyzing installed applications", 0.30f),
    SYSTEM_PACKAGES("Inspecting system packages", 0.18f),
    SERVICE_METADATA("Reviewing service & component metadata", 0.12f),
    STORAGE("Analyzing accessible storage", 0.12f),
    CLEANUP_OPPORTUNITIES("Identifying cleanup opportunities", 0.07f),
    SAFETY_EVAL("Evaluating package safety & dependencies", 0.06f),
    RECOMMENDATIONS("Preparing recommendations", 0.05f),
    FINALIZING("Finalizing scan results", 0.02f)
}

@Serializable
enum class ScanStageStatus {
    PENDING,
    RUNNING,
    COMPLETED,
    SKIPPED,
    UNSUPPORTED
}

@Serializable
data class ScanStageState(
    val stage: ScanStage,
    val status: ScanStageStatus = ScanStageStatus.PENDING,
    val detail: String = ""
)

@Serializable
data class ScanProgress(
    val stage: ScanStage,
    val stageStates: List<ScanStageState> = ScanStage.entries.map { ScanStageState(it) },
    val packagesScanned: Int = 0,
    val totalPackages: Int = 0,
    val filesScanned: Int = 0,
    val percentComplete: Float = 0f,
    val isIndeterminate: Boolean = false,
    val isPaused: Boolean = false,
    val elapsedMs: Long = 0L,
    val currentPackageName: String = "",
    val currentOperation: String = stage.label
)

@Serializable
enum class PackageSafetyTier(val label: String, val shortLabel: String, val priority: Int) {
    SAFE_TO_REVIEW("Safe to Review", "REVIEW", 1),
    RECOMMENDED_TO_KEEP("Recommended to Keep", "KEEP", 2),
    CAUTION("Caution", "CAUTION", 3),
    SYSTEM_CRITICAL("System Critical", "CRITICAL", 4),
    UNKNOWN("Unknown", "UNKNOWN", 5)
}

@Serializable
data class PackageScanResult(
    val packageName: String,
    val appLabel: String,
    val versionName: String,
    val versionCode: Long,
    val isSystemApp: Boolean,
    val isUpdatedSystemApp: Boolean,
    val isPersistent: Boolean = false,
    val installerPackage: String?,
    val firstInstallTimeMs: Long,
    val lastUpdateTimeMs: Long,
    val dataDir: String,
    val sourceDir: String,
    val tier: PackageSafetyTier,
    val tierReasons: List<String>,
    val potentialConsequences: String,
    val dependencies: List<String> = emptyList(),
    val isReversible: Boolean,
    val canDisable: Boolean,
    val canUninstall: Boolean,
    val estimatedApkBytes: Long = 0L,
    val estimatedDataBytes: Long = 0L,
    val sizeMeasured: Boolean = false,
    val declaredServicesCount: Int = 0,
    val declaredReceiversCount: Int = 0,
    val bootReceiversCount: Int = 0,
    val declaredServices: List<String> = emptyList(),
    val declaredReceivers: List<String> = emptyList(),
    val permissionsRequested: List<String> = emptyList(),
    val isEnabled: Boolean = true,
    val hasLaunchIntent: Boolean = false,
    val hasLeanbackIntent: Boolean = false,
    val isProtectedByUser: Boolean = false,
    val isProcessReportedRunning: Boolean = false,
    val backgroundNote: String = "Declared components show capability, not active CPU or battery draw."
)

@Serializable
data class LargeFileEntry(
    val path: String,
    val sizeBytes: Long,
    val name: String,
    val category: String = "Accessible File"
)

@Serializable
data class DuplicateFileGroup(
    val sha256Prefix: String,
    val sizeEachBytes: Long,
    val files: List<LargeFileEntry>
)

@Serializable
data class StorageScanResult(
    val internalTotalBytes: Long,
    val internalUsedBytes: Long,
    val internalFreeBytes: Long,
    val externalTotalBytes: Long,
    val externalFreeBytes: Long,
    val appCacheSizeBytes: Long,
    val largeFiles: List<LargeFileEntry>,
    val emptyDirectoryPaths: List<String> = emptyList(),
    val tempFiles: List<LargeFileEntry> = emptyList(),
    val duplicateFileGroups: List<DuplicateFileGroup> = emptyList(),
    val totalRemovableFilesBytes: Long = 0L,
    val isExternalAvailable: Boolean,
    val perAppCacheAccessible: Boolean = false,
    val measurementNote: String = "Third-party app cache totals require elevated/system storage stats permissions."
)

@Serializable
enum class RecommendationType {
    DISABLE_BLOATWARE,
    UNINSTALL_USER_APP,
    CLEAR_APP_CACHE,
    REMOVE_LARGE_FILE,
    REMOVE_TEMP_FILE,
    DISABLE_ANALYTICS_APP,
    REVIEW_PREINSTALLED
}

@Serializable
data class CleanupRecommendation(
    val id: String,
    val type: RecommendationType,
    val title: String,
    val description: String,
    val estimatedBytes: Long,
    val bytesMeasured: Boolean = false,
    val isReversible: Boolean,
    val riskLevel: PackageSafetyTier,
    val executionMethod: String = "",
    val requiredPermissionNote: String = "",
    val potentialRisk: String = "",
    val affectedPackage: String? = null,
    val affectedFilePath: String? = null
)

@Serializable
data class FullScanResult(
    val deviceModel: String,
    val androidVersion: String,
    val isTvDevice: Boolean = false,
    val scanDurationMs: Long,
    val packages: List<PackageScanResult>,
    val storage: StorageScanResult,
    val recommendations: List<CleanupRecommendation>,
    val unsupportedStages: Map<ScanStage, String> = emptyMap(),
    val unsupportedCapabilities: List<String> = emptyList(),
    val protectedPackages: Set<String> = emptySet(),
    val scanTimestampMs: Long = System.currentTimeMillis()
) {
    val safeToReview: List<PackageScanResult> get() = packages.filter { it.tier == PackageSafetyTier.SAFE_TO_REVIEW }
    val recommendedToKeep: List<PackageScanResult> get() = packages.filter { it.tier == PackageSafetyTier.RECOMMENDED_TO_KEEP }
    val cautionPackages: List<PackageScanResult> get() = packages.filter { it.tier == PackageSafetyTier.CAUTION }
    val systemCritical: List<PackageScanResult> get() = packages.filter { it.tier == PackageSafetyTier.SYSTEM_CRITICAL }
    val unknownPackages: List<PackageScanResult> get() = packages.filter { it.tier == PackageSafetyTier.UNKNOWN }
    val disabledPackages: List<PackageScanResult> get() = packages.filter { !it.isEnabled }
    val userInstalledPackages: List<PackageScanResult> get() = packages.filter { !it.isSystemApp }
    val preinstalledPackages: List<PackageScanResult> get() = packages.filter { it.isSystemApp }
}

@Serializable
enum class CleanupActionKind(val label: String) {
    UNINSTALL_USER_APP("Uninstall App"),
    DISABLE_VIA_ADB("Disable via Authorized ADB"),
    OPEN_APP_INFO("Open System App Info"),
    CLEAR_OWN_CACHE("Clear TVORA Cache"),
    DELETE_ACCESSIBLE_FILE("Delete Selected File"),
    REMOVE_EMPTY_DIR("Remove Empty Folder")
}

@Serializable
enum class CleanupItemStatus(val label: String) {
    PENDING("Pending"),
    PROCESSING("Processing"),
    COMPLETED("Completed"),
    REQUIRES_CONFIRMATION("Awaiting System Confirmation"),
    FAILED("Failed"),
    SKIPPED("Skipped (Protected)")
}

@Serializable
data class LocalCleanupQueueItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val actionKind: CleanupActionKind,
    val packageName: String? = null,
    val filePath: String? = null,
    val estimatedBytes: Long = 0L,
    val isReversible: Boolean = true,
    val riskWarning: String = "",
    val tier: PackageSafetyTier = PackageSafetyTier.SAFE_TO_REVIEW,
    val status: CleanupItemStatus = CleanupItemStatus.PENDING,
    val detail: String = ""
)

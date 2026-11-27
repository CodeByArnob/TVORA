package com.codebyarnob.tvora.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class OperationType(val label: String, val isMutating: Boolean) {
    DISABLE_FOR_USER("Disable for User 0", true),
    ENABLE_PACKAGE("Enable Package", true),
    UNINSTALL_USER_APP("Uninstall User App", true),
    SET_HOME_ACTIVITY("Set Default Home Launcher", true),
    CLEAR_HOME_PREFERENCE("Clear Preferred Home", true),
    CONFIGURE_TVORA_LAUNCHER("Configure TVORA Home", true),
    LAUNCH_APP("Launch on TV", false),
    OPEN_TV_SETTINGS("Open TV Settings", false)
}

@Serializable
data class CleanupPlanItem(
    val packageName: String,
    val appLabel: String,
    val operationType: OperationType,
    val riskLevel: PackageRiskLevel,
    val reason: String,
    val expectedImpact: String,
    val sideEffects: String,
    val restoreInstructions: String,
    val commandPreview: String,
    val isIncluded: Boolean = true
)

@Serializable
data class CleanupPlan(
    val id: String,
    val deviceId: String,
    val deviceModel: String,
    val createdAtMillis: Long,
    val items: List<CleanupPlanItem>,
    val compatibilityNotes: List<String>,
    val launcherWarning: String? = null,
    val requiresExplicitConfirmation: Boolean = true
)

@Serializable
enum class ExecutionStepStatus(val label: String) {
    PENDING("Pending"),
    RUNNING("Executing"),
    SUCCEEDED("Executed"),
    VERIFIED("Verified"),
    FAILED("Failed"),
    SKIPPED("Skipped"),
    CANCELLED("Cancelled")
}

@Serializable
data class ExecutionItemResult(
    val packageName: String,
    val appLabel: String,
    val operationType: OperationType,
    val commandExecuted: String,
    val status: ExecutionStepStatus,
    val detail: String,
    val verifiedOnDevice: Boolean
)

@Serializable
data class ExecutionProgress(
    val planId: String,
    val restorePointId: String?,
    val currentIndex: Int,
    val totalCount: Int,
    val currentPackage: String?,
    val isFinished: Boolean,
    val isCancelled: Boolean,
    val abortedDueToCriticalError: Boolean,
    val abortReason: String? = null,
    val results: List<ExecutionItemResult>
)

@Serializable
data class RestorePointItem(
    val packageName: String,
    val appLabel: String,
    val wasEnabled: Boolean,
    val wasInstalledForUser0: Boolean,
    val operationApplied: OperationType
)

@Serializable
data class RestorePoint(
    val id: String,
    val deviceId: String,
    val deviceName: String,
    val deviceModel: String,
    val androidVersion: String,
    val createdAtMillis: Long,
    val summary: String,
    val previousDefaultLauncher: String?,
    val items: List<RestorePointItem>
)

@Serializable
data class OperationHistoryEntry(
    val id: String,
    val sessionId: String,
    val deviceId: String,
    val timestampMillis: Long,
    val packageName: String,
    val appLabel: String,
    val operationType: OperationType,
    val commandExecuted: String,
    val previousState: String,
    val newState: String,
    val succeeded: Boolean,
    val verified: Boolean,
    val errorCode: String? = null,
    val errorMessage: String? = null
)

@Serializable
data class RecoveryBundleExport(
    val formatVersion: Int = 1,
    val exportedAtMillis: Long,
    val deviceId: String,
    val deviceModel: String,
    val androidVersion: String,
    val disclaimer: String,
    val restorePoints: List<RestorePoint>,
    val shellRollbackScript: String
)

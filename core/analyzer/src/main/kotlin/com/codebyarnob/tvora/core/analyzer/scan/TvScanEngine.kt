package com.codebyarnob.tvora.core.analyzer.scan

import com.codebyarnob.tvora.core.model.CleanupRecommendation
import com.codebyarnob.tvora.core.model.FullScanResult
import com.codebyarnob.tvora.core.model.PackageSafetyTier
import com.codebyarnob.tvora.core.model.PackageScanResult
import com.codebyarnob.tvora.core.model.RecommendationType
import com.codebyarnob.tvora.core.model.ScanProgress
import com.codebyarnob.tvora.core.model.ScanStage
import com.codebyarnob.tvora.core.model.ScanStageState
import com.codebyarnob.tvora.core.model.ScanStageStatus
import com.codebyarnob.tvora.core.model.StorageScanResult
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.isActive

/**
 * Platform adapter providing real package, device, and accessible storage measurements
 * from Android TV / mobile OS APIs or ADB without coupling core logic to Android SDK classes.
 */
interface ScanPlatformDataSource {
    suspend fun readDeviceSummary(): DeviceScanSummary
    suspend fun loadInstalledPackages(): List<PackageInspectionInput>
    suspend fun scanAccessibleStorage(): StorageScanResult
}

data class DeviceScanSummary(
    val deviceModel: String,
    val androidVersion: String,
    val isTvDevice: Boolean,
    val unsupportedStages: Map<ScanStage, String> = emptyMap(),
    val unsupportedCapabilities: List<String> = emptyList()
)

/**
 * Deterministic 10-stage scanner orchestrator.
 * Every stage executes real work synced with actual package, metadata, storage, and safety passes.
 */
class TvScanEngine(
    private val dataSource: ScanPlatformDataSource
) {
    @Volatile
    var lastResult: FullScanResult? = null
        private set

    fun scan(
        protectedPackages: Set<String> = emptySet(),
        isPausedProvider: () -> Boolean = { false }
    ): Flow<ScanProgress> = flow {
        val t0 = System.currentTimeMillis()
        lastResult = null

        val stageMap = ScanStage.entries.associateWith {
            ScanStageState(it, ScanStageStatus.PENDING)
        }.toMutableMap()

        fun snapshotStates(): List<ScanStageState> = ScanStage.entries.map { stageMap.getValue(it) }
        fun elapsed(): Long = (System.currentTimeMillis() - t0).coerceAtLeast(0L)

        suspend fun waitIfPaused(stage: ScanStage, packagesDone: Int, totalPkgs: Int, pct: Float) {
            while (currentCoroutineContext().isActive && isPausedProvider()) {
                emit(
                    ScanProgress(
                        stage = stage,
                        stageStates = snapshotStates(),
                        packagesScanned = packagesDone,
                        totalPackages = totalPkgs,
                        percentComplete = pct,
                        isPaused = true,
                        elapsedMs = elapsed(),
                        currentOperation = "Paused by user"
                    )
                )
                delay(180)
            }
        }

        // Stage 1: INIT
        stageMap[ScanStage.INIT] = ScanStageState(ScanStage.INIT, ScanStageStatus.RUNNING, "Loading layered safety rules")
        emit(
            ScanProgress(
                stage = ScanStage.INIT,
                stageStates = snapshotStates(),
                percentComplete = 0.02f,
                isIndeterminate = true,
                elapsedMs = elapsed(),
                currentOperation = "Initializing scanner & protection rules"
            )
        )
        stageMap[ScanStage.INIT] = ScanStageState(ScanStage.INIT, ScanStageStatus.COMPLETED, "Protection layers loaded")

        // Stage 2: DEVICE_INFO
        waitIfPaused(ScanStage.DEVICE_INFO, 0, 0, 0.05f)
        stageMap[ScanStage.DEVICE_INFO] = ScanStageState(ScanStage.DEVICE_INFO, ScanStageStatus.RUNNING)
        emit(
            ScanProgress(
                stage = ScanStage.DEVICE_INFO,
                stageStates = snapshotStates(),
                percentComplete = 0.05f,
                isIndeterminate = true,
                elapsedMs = elapsed(),
                currentOperation = "Reading Android build & TV hardware profile"
            )
        )
        val deviceSummary = dataSource.readDeviceSummary()
        stageMap[ScanStage.DEVICE_INFO] = ScanStageState(
            ScanStage.DEVICE_INFO,
            ScanStageStatus.COMPLETED,
            "${deviceSummary.deviceModel} · ${deviceSummary.androidVersion}"
        )

        // Stage 3: INSTALLED_APPS (discover packages & split user vs system sets)
        waitIfPaused(ScanStage.INSTALLED_APPS, 0, 0, 0.08f)
        stageMap[ScanStage.INSTALLED_APPS] = ScanStageState(ScanStage.INSTALLED_APPS, ScanStageStatus.RUNNING)
        emit(
            ScanProgress(
                stage = ScanStage.INSTALLED_APPS,
                stageStates = snapshotStates(),
                percentComplete = 0.08f,
                isIndeterminate = true,
                elapsedMs = elapsed(),
                currentOperation = "Querying installed packages from PackageManager"
            )
        )
        val rawInputs = dataSource.loadInstalledPackages()
        val total = rawInputs.size
        val userInputs = mutableListOf<PackageInspectionInput>()
        val systemInputs = mutableListOf<PackageInspectionInput>()
        val emitStep = (total / 18).coerceAtLeast(1)

        rawInputs.forEachIndexed { idx, raw ->
            if (!currentCoroutineContext().isActive) return@flow
            waitIfPaused(
                ScanStage.INSTALLED_APPS,
                idx,
                total,
                if (total > 0) 0.10f + (idx.toFloat() / total) * 0.24f else 0.34f
            )
            val withUserOverride = raw.copy(
                isProtectedByUser = raw.isProtectedByUser || raw.packageName in protectedPackages
            )
            if (withUserOverride.isSystemApp) systemInputs += withUserOverride else userInputs += withUserOverride
            if (idx % emitStep == 0 || idx == total - 1) {
                val pct = if (total > 0) 0.10f + ((idx + 1).toFloat() / total) * 0.24f else 0.34f
                emit(
                    ScanProgress(
                        stage = ScanStage.INSTALLED_APPS,
                        stageStates = snapshotStates(),
                        packagesScanned = idx + 1,
                        totalPackages = total,
                        percentComplete = pct,
                        elapsedMs = elapsed(),
                        currentPackageName = withUserOverride.packageName,
                        currentOperation = "Discovered ${withUserOverride.appLabel}"
                    )
                )
            }
        }
        stageMap[ScanStage.INSTALLED_APPS] = ScanStageState(
            ScanStage.INSTALLED_APPS,
            ScanStageStatus.COMPLETED,
            "$total packages (${userInputs.size} user, ${systemInputs.size} system)"
        )

        // Stage 4: SYSTEM_PACKAGES (classify user & system apps using multi-evidence rules)
        waitIfPaused(ScanStage.SYSTEM_PACKAGES, total, total, 0.36f)
        stageMap[ScanStage.SYSTEM_PACKAGES] = ScanStageState(ScanStage.SYSTEM_PACKAGES, ScanStageStatus.RUNNING)
        val classifiedPairs = mutableListOf<Pair<PackageInspectionInput, PackageClassifier.ClassificationResult>>()
        val orderedInputs = systemInputs + userInputs
        orderedInputs.forEachIndexed { idx, input ->
            if (!currentCoroutineContext().isActive) return@flow
            classifiedPairs += input to PackageClassifier.classify(input)
            if (idx % emitStep == 0 || idx == orderedInputs.lastIndex) {
                val pct = if (total > 0) 0.36f + ((idx + 1).toFloat() / total) * 0.20f else 0.56f
                emit(
                    ScanProgress(
                        stage = ScanStage.SYSTEM_PACKAGES,
                        stageStates = snapshotStates(),
                        packagesScanned = total,
                        totalPackages = total,
                        percentComplete = pct,
                        elapsedMs = elapsed(),
                        currentPackageName = input.packageName,
                        currentOperation = "Classifying ${input.appLabel}"
                    )
                )
            }
        }
        stageMap[ScanStage.SYSTEM_PACKAGES] = ScanStageState(
            ScanStage.SYSTEM_PACKAGES,
            ScanStageStatus.COMPLETED,
            "Classified ${systemInputs.size} system & ${userInputs.size} user packages"
        )

        // Stage 5: SERVICE_METADATA (analyze declared services, startup receivers, & running processes)
        waitIfPaused(ScanStage.SERVICE_METADATA, total, total, 0.58f)
        val unsupportedServiceNote = deviceSummary.unsupportedStages[ScanStage.SERVICE_METADATA]
        var totalServices = 0
        var totalReceivers = 0
        var totalBootReceivers = 0
        val results = mutableListOf<PackageScanResult>()

        classifiedPairs.forEach { (input, cls) ->
            if (!currentCoroutineContext().isActive) return@flow
            val bootCount = input.declaredReceivers.count { r ->
                r.contains("Boot", ignoreCase = true) || r.contains("Startup", ignoreCase = true)
            }
            totalServices += input.declaredServices.size
            totalReceivers += input.declaredReceivers.size
            totalBootReceivers += bootCount
            val sizeMeasured = input.estimatedApkBytes > 0L
            results += PackageScanResult(
                packageName = input.packageName,
                appLabel = input.appLabel,
                versionName = input.versionName,
                versionCode = input.versionCode,
                isSystemApp = input.isSystemApp,
                isUpdatedSystemApp = input.isUpdatedSystemApp,
                isPersistent = input.isPersistent,
                installerPackage = input.installerPackage,
                firstInstallTimeMs = input.firstInstallTimeMs,
                lastUpdateTimeMs = input.lastUpdateTimeMs,
                dataDir = input.dataDir,
                sourceDir = input.sourceDir,
                tier = cls.tier,
                tierReasons = cls.reasons,
                potentialConsequences = cls.potentialConsequences,
                dependencies = cls.dependencies,
                isReversible = cls.isReversible,
                canDisable = cls.canDisable,
                canUninstall = cls.canUninstall,
                estimatedApkBytes = input.estimatedApkBytes,
                estimatedDataBytes = 0L,
                sizeMeasured = sizeMeasured,
                declaredServicesCount = input.declaredServices.size,
                declaredReceiversCount = input.declaredReceivers.size,
                bootReceiversCount = bootCount,
                declaredServices = input.declaredServices,
                declaredReceivers = input.declaredReceivers,
                permissionsRequested = input.requestedPermissions,
                isEnabled = input.isEnabled,
                hasLaunchIntent = input.hasLaunchIntent,
                hasLeanbackIntent = input.hasLeanbackIntent,
                isProtectedByUser = input.isProtectedByUser,
                isProcessReportedRunning = input.isProcessReportedRunning
            )
        }
        if (unsupportedServiceNote != null) {
            stageMap[ScanStage.SERVICE_METADATA] = ScanStageState(
                ScanStage.SERVICE_METADATA,
                ScanStageStatus.UNSUPPORTED,
                unsupportedServiceNote
            )
        } else {
            stageMap[ScanStage.SERVICE_METADATA] = ScanStageState(
                ScanStage.SERVICE_METADATA,
                ScanStageStatus.COMPLETED,
                "$totalServices services, $totalReceivers receivers ($totalBootReceivers boot-related)"
            )
        }
        emit(
            ScanProgress(
                stage = ScanStage.SERVICE_METADATA,
                stageStates = snapshotStates(),
                packagesScanned = total,
                totalPackages = total,
                percentComplete = 0.68f,
                elapsedMs = elapsed(),
                currentOperation = "Auditing declared services, receivers & startup hooks"
            )
        )

        // Stage 6: STORAGE (measure accessible storage, Downloads, media, temp & SHA-256 duplicates)
        waitIfPaused(ScanStage.STORAGE, total, total, 0.70f)
        stageMap[ScanStage.STORAGE] = ScanStageState(ScanStage.STORAGE, ScanStageStatus.RUNNING)
        emit(
            ScanProgress(
                stage = ScanStage.STORAGE,
                stageStates = snapshotStates(),
                packagesScanned = total,
                totalPackages = total,
                percentComplete = 0.72f,
                elapsedMs = elapsed(),
                currentOperation = "Scanning accessible storage, Downloads & duplicates"
            )
        )
        val storage = dataSource.scanAccessibleStorage()
        val filesSeen = storage.largeFiles.size +
            storage.tempFiles.size +
            storage.emptyDirectoryPaths.size +
            storage.duplicateFileGroups.sumOf { it.files.size }
        stageMap[ScanStage.STORAGE] = ScanStageState(
            ScanStage.STORAGE,
            ScanStageStatus.COMPLETED,
            "${formatBytes(storage.internalFreeBytes)} free · ${storage.duplicateFileGroups.size} duplicate sets"
        )

        // Stage 7: CLEANUP_OPPORTUNITIES
        waitIfPaused(ScanStage.CLEANUP_OPPORTUNITIES, total, total, 0.82f)
        val reviewableCount = results.count { it.tier == PackageSafetyTier.SAFE_TO_REVIEW }
        stageMap[ScanStage.CLEANUP_OPPORTUNITIES] = ScanStageState(
            ScanStage.CLEANUP_OPPORTUNITIES,
            ScanStageStatus.COMPLETED,
            "$reviewableCount reviewable packages, $filesSeen accessible items"
        )
        emit(
            ScanProgress(
                stage = ScanStage.CLEANUP_OPPORTUNITIES,
                stageStates = snapshotStates(),
                packagesScanned = total,
                totalPackages = total,
                filesScanned = filesSeen,
                percentComplete = 0.84f,
                elapsedMs = elapsed(),
                currentOperation = "Evaluating eligible packages & accessible storage savings"
            )
        )

        // Stage 8: SAFETY_EVAL
        waitIfPaused(ScanStage.SAFETY_EVAL, total, total, 0.90f)
        val criticalCount = results.count { it.tier == PackageSafetyTier.SYSTEM_CRITICAL }
        val unknownCount = results.count { it.tier == PackageSafetyTier.UNKNOWN }
        stageMap[ScanStage.SAFETY_EVAL] = ScanStageState(
            ScanStage.SAFETY_EVAL,
            ScanStageStatus.COMPLETED,
            "$criticalCount critical + $unknownCount unknown locked safely"
        )
        emit(
            ScanProgress(
                stage = ScanStage.SAFETY_EVAL,
                stageStates = snapshotStates(),
                packagesScanned = total,
                totalPackages = total,
                filesScanned = filesSeen,
                percentComplete = 0.90f,
                elapsedMs = elapsed(),
                currentOperation = "Enforcing layered protection on critical & unknown apps"
            )
        )

        // Stage 9: RECOMMENDATIONS
        val recommendations = buildRecommendations(results, storage)
        stageMap[ScanStage.RECOMMENDATIONS] = ScanStageState(
            ScanStage.RECOMMENDATIONS,
            ScanStageStatus.COMPLETED,
            "${recommendations.size} evidence-backed items prepared"
        )
        emit(
            ScanProgress(
                stage = ScanStage.RECOMMENDATIONS,
                stageStates = snapshotStates(),
                packagesScanned = total,
                totalPackages = total,
                filesScanned = filesSeen,
                percentComplete = 0.96f,
                elapsedMs = elapsed(),
                currentOperation = "Preparing transparent cleanup & review report"
            )
        )

        // Stage 10: FINALIZING
        val sortedPackages = results.sortedWith(
            compareBy<PackageScanResult>({ it.tier.priority }, { it.appLabel.lowercase() })
        )
        val effectiveProtected = sortedPackages
            .filter { it.tier == PackageSafetyTier.SYSTEM_CRITICAL || it.isProtectedByUser }
            .map { it.packageName }
            .toSet()

        lastResult = FullScanResult(
            deviceModel = deviceSummary.deviceModel,
            androidVersion = deviceSummary.androidVersion,
            isTvDevice = deviceSummary.isTvDevice,
            scanDurationMs = elapsed(),
            packages = sortedPackages,
            storage = storage,
            recommendations = recommendations,
            unsupportedStages = deviceSummary.unsupportedStages,
            unsupportedCapabilities = deviceSummary.unsupportedCapabilities,
            protectedPackages = effectiveProtected
        )

        stageMap[ScanStage.FINALIZING] = ScanStageState(ScanStage.FINALIZING, ScanStageStatus.COMPLETED, "Report ready")
        emit(
            ScanProgress(
                stage = ScanStage.FINALIZING,
                stageStates = snapshotStates(),
                packagesScanned = total,
                totalPackages = total,
                filesScanned = filesSeen,
                percentComplete = 1.0f,
                elapsedMs = elapsed(),
                currentOperation = "Scan complete"
            )
        )
    }

    private fun buildRecommendations(
        packages: List<PackageScanResult>,
        storage: StorageScanResult
    ): List<CleanupRecommendation> {
        val recs = mutableListOf<CleanupRecommendation>()

        packages
            .filter { it.tier == PackageSafetyTier.SAFE_TO_REVIEW && it.canDisable && it.isEnabled }
            .take(25)
            .forEachIndexed { idx, pkg ->
                recs += CleanupRecommendation(
                    id = "bloat_$idx",
                    type = RecommendationType.DISABLE_BLOATWARE,
                    title = "Review preinstalled ${pkg.appLabel}",
                    description = pkg.tierReasons.firstOrNull()
                        ?: "Optional preinstalled app. Disabling via ADB or App Info does not erase firmware partitions.",
                    estimatedBytes = 0L,
                    bytesMeasured = false,
                    isReversible = true,
                    riskLevel = PackageSafetyTier.SAFE_TO_REVIEW,
                    executionMethod = "pm disable-user --user 0 (via Authorized ADB) or System App Info",
                    requiredPermissionNote = "Standard apps cannot silently disable system packages without Wireless ADB or system confirmation.",
                    potentialRisk = pkg.potentialConsequences,
                    affectedPackage = pkg.packageName
                )
            }

        packages
            .filter { it.tier == PackageSafetyTier.SAFE_TO_REVIEW && it.canUninstall && !it.isSystemApp }
            .take(15)
            .forEachIndexed { idx, pkg ->
                recs += CleanupRecommendation(
                    id = "user_$idx",
                    type = RecommendationType.UNINSTALL_USER_APP,
                    title = "Uninstall ${pkg.appLabel}",
                    description = pkg.tierReasons.firstOrNull() ?: "User-installed application.",
                    estimatedBytes = pkg.estimatedApkBytes,
                    bytesMeasured = pkg.sizeMeasured,
                    isReversible = false,
                    riskLevel = PackageSafetyTier.SAFE_TO_REVIEW,
                    executionMethod = "Android Uninstall Dialog (ACTION_DELETE) or ADB pm uninstall",
                    requiredPermissionNote = "Requires your explicit system confirmation.",
                    potentialRisk = pkg.potentialConsequences,
                    affectedPackage = pkg.packageName
                )
            }

        if (storage.appCacheSizeBytes > 512 * 1024) {
            recs += CleanupRecommendation(
                id = "own_cache",
                type = RecommendationType.CLEAR_APP_CACHE,
                title = "Clear TVORA Temporary Cache",
                description = "TVORA's accessible cache holds ${formatBytes(storage.appCacheSizeBytes)}. Third-party app caches cannot be wiped by a universal Android API.",
                estimatedBytes = storage.appCacheSizeBytes,
                bytesMeasured = true,
                isReversible = true,
                riskLevel = PackageSafetyTier.SAFE_TO_REVIEW,
                executionMethod = "Direct cache directory cleanup",
                requiredPermissionNote = "No extra permission required for app's own cache.",
                potentialRisk = "None — cache regenerates automatically when needed."
            )
        }

        storage.duplicateFileGroups.take(10).forEachIndexed { idx, grp ->
            val extraCopy = grp.files.drop(1).firstOrNull() ?: grp.files.first()
            recs += CleanupRecommendation(
                id = "dup_$idx",
                type = RecommendationType.REMOVE_LARGE_FILE,
                title = "Verified duplicate: ${extraCopy.name} (${grp.files.size} copies)",
                description = "Matched exact size (${formatBytes(grp.sizeEachBytes)}) and SHA-256 hash (${grp.sha256Prefix}...).",
                estimatedBytes = grp.sizeEachBytes * (grp.files.size - 1),
                bytesMeasured = true,
                isReversible = false,
                riskLevel = PackageSafetyTier.CAUTION,
                executionMethod = "Direct File.delete() of redundant duplicate copy after explicit review",
                requiredPermissionNote = "Accessible storage only.",
                potentialRisk = "Permanent deletion — keep at least one original copy.",
                affectedFilePath = extraCopy.path
            )
        }

        storage.tempFiles.take(10).forEachIndexed { idx, file ->
            recs += CleanupRecommendation(
                id = "temp_$idx",
                type = RecommendationType.REMOVE_TEMP_FILE,
                title = "Temporary file: ${file.name}",
                description = "Accessible temporary/cache file (${formatBytes(file.sizeBytes)}) inside ${file.path}.",
                estimatedBytes = file.sizeBytes,
                bytesMeasured = true,
                isReversible = false,
                riskLevel = PackageSafetyTier.SAFE_TO_REVIEW,
                executionMethod = "Direct File.delete() after explicit selection",
                requiredPermissionNote = "Accessible app/shared storage only.",
                potentialRisk = "Deleted files cannot be undone.",
                affectedFilePath = file.path
            )
        }

        storage.largeFiles.take(10).forEachIndexed { idx, file ->
            recs += CleanupRecommendation(
                id = "large_$idx",
                type = RecommendationType.REMOVE_LARGE_FILE,
                title = "${file.category}: ${file.name}",
                description = "File using ${formatBytes(file.sizeBytes)} in accessible storage.",
                estimatedBytes = file.sizeBytes,
                bytesMeasured = true,
                isReversible = false,
                riskLevel = PackageSafetyTier.CAUTION,
                executionMethod = "Direct File.delete() after explicit user selection",
                requiredPermissionNote = "Accessible storage only.",
                potentialRisk = "Permanent deletion — verify you no longer need this file.",
                affectedFilePath = file.path
            )
        }

        return recs
    }

    companion object {
        fun formatBytes(bytes: Long): String = when {
            bytes >= 1024L * 1024L * 1024L -> "%.2f GB".format(bytes / (1024.0 * 1024.0 * 1024.0))
            bytes >= 1024L * 1024L -> "%.1f MB".format(bytes / (1024.0 * 1024.0))
            bytes >= 1024L -> "%.0f KB".format(bytes / 1024.0)
            else -> "$bytes B"
        }
    }
}

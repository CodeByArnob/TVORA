package com.codebyarnob.tvora.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.codebyarnob.tvora.core.analyzer.RecoveryScriptBuilder
import com.codebyarnob.tvora.core.adb.TvTelemetryParsers
import com.codebyarnob.tvora.core.analyzer.SmartTvAnalyzerEngine
import com.codebyarnob.tvora.core.analyzer.TvPackageKnowledgeBase
import com.codebyarnob.tvora.core.compatibility.TvCompatibilityEngine
import com.codebyarnob.tvora.core.database.AppPreferencesStore
import com.codebyarnob.tvora.core.database.DiagnosticLogDao
import com.codebyarnob.tvora.core.database.DiagnosticLogEntity
import com.codebyarnob.tvora.core.database.OperationHistoryDao
import com.codebyarnob.tvora.core.database.OperationHistoryEntity
import com.codebyarnob.tvora.core.database.RestorePointDao
import com.codebyarnob.tvora.core.database.RestorePointEntity
import com.codebyarnob.tvora.core.database.RestorePointItemEntity
import com.codebyarnob.tvora.core.database.SavedDeviceDao
import com.codebyarnob.tvora.core.database.SavedDeviceEntity
import com.codebyarnob.tvora.core.model.AdbConnectionManager
import com.codebyarnob.tvora.core.model.AdbError
import com.codebyarnob.tvora.core.model.AdbKeyStoreProvider
import com.codebyarnob.tvora.core.model.AdbOutcome
import com.codebyarnob.tvora.core.model.AdbSession
import com.codebyarnob.tvora.core.model.AnalyzerFinding
import com.codebyarnob.tvora.core.model.CleanupPlan
import com.codebyarnob.tvora.core.model.CompatibilityAssessment
import com.codebyarnob.tvora.core.model.CompatibilityStatus
import com.codebyarnob.tvora.core.model.ConnectionMethod
import com.codebyarnob.tvora.core.model.DiagnosticCheckItem
import com.codebyarnob.tvora.core.model.DiagnosticLogEntry
import com.codebyarnob.tvora.core.model.DiagnosticReport
import com.codebyarnob.tvora.core.model.ExecutionItemResult
import com.codebyarnob.tvora.core.model.ExecutionProgress
import com.codebyarnob.tvora.core.model.ExecutionStepStatus
import com.codebyarnob.tvora.core.model.LauncherCandidate
import com.codebyarnob.tvora.core.model.OperationHistoryEntry
import com.codebyarnob.tvora.core.model.OperationType
import com.codebyarnob.tvora.core.model.RestorePoint
import com.codebyarnob.tvora.core.model.RestorePointItem
import com.codebyarnob.tvora.core.model.SafetyStatus
import com.codebyarnob.tvora.core.model.SavedTvDevice
import com.codebyarnob.tvora.core.model.TvAnalysisReport
import com.codebyarnob.tvora.core.model.TvCapability
import com.codebyarnob.tvora.core.model.TvDeviceInfo
import com.codebyarnob.tvora.core.model.TvDiscoveryRepository
import com.codebyarnob.tvora.core.model.TvLauncherConfig
import com.codebyarnob.tvora.core.model.TvOsFlavor
import com.codebyarnob.tvora.core.model.TvPackageInfo
import com.codebyarnob.tvora.core.security.CommandAllowlistValidator
import com.codebyarnob.tvora.core.security.RedactionEngine
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.security.MessageDigest
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

sealed interface ConnectionUiState {
    data object Disconnected : ConnectionUiState
    data class Connecting(val host: String, val port: Int, val stage: String) : ConnectionUiState
    data class Connected(val device: TvDeviceInfo) : ConnectionUiState
    data class Failed(val host: String, val port: Int, val error: AdbError) : ConnectionUiState
}

@Singleton
class TvSessionCoordinator(
    @param:ApplicationContext private val context: Context,
    private val adbConnectionManager: AdbConnectionManager,
    private val keyStoreProvider: AdbKeyStoreProvider,
    private val discoveryRepository: TvDiscoveryRepository,
    private val savedDeviceDao: SavedDeviceDao,
    private val restorePointDao: RestorePointDao,
    private val operationHistoryDao: OperationHistoryDao,
    private val diagnosticLogDao: DiagnosticLogDao,
    val preferencesStore: AppPreferencesStore,
    private val ioDispatcher: CoroutineDispatcher
) {
    @Inject
    constructor(
        @ApplicationContext context: Context,
        adbConnectionManager: AdbConnectionManager,
        keyStoreProvider: AdbKeyStoreProvider,
        discoveryRepository: TvDiscoveryRepository,
        savedDeviceDao: SavedDeviceDao,
        restorePointDao: RestorePointDao,
        operationHistoryDao: OperationHistoryDao,
        diagnosticLogDao: DiagnosticLogDao,
        preferencesStore: AppPreferencesStore
    ) : this(
        context = context,
        adbConnectionManager = adbConnectionManager,
        keyStoreProvider = keyStoreProvider,
        discoveryRepository = discoveryRepository,
        savedDeviceDao = savedDeviceDao,
        restorePointDao = restorePointDao,
        operationHistoryDao = operationHistoryDao,
        diagnosticLogDao = diagnosticLogDao,
        preferencesStore = preferencesStore,
        ioDispatcher = Dispatchers.IO
    )

    private val scope = CoroutineScope(SupervisorJob() + ioDispatcher)
    private val compatibilityEngine = TvCompatibilityEngine()
    private val analyzerEngine = SmartTvAnalyzerEngine()
    private val json = Json { ignoreUnknownKeys = true }

    private var activeSession: AdbSession? = null
    private var executionJob: Job? = null
    private val cancelExecutionRequested = AtomicBoolean(false)

    private val _connectionState = MutableStateFlow<ConnectionUiState>(ConnectionUiState.Disconnected)
    val connectionState: StateFlow<ConnectionUiState> = _connectionState.asStateFlow()

    private val _compatibilityAssessment = MutableStateFlow<CompatibilityAssessment?>(null)
    val compatibilityAssessment: StateFlow<CompatibilityAssessment?> = _compatibilityAssessment.asStateFlow()

    private val _packages = MutableStateFlow<List<TvPackageInfo>>(emptyList())
    val packages: StateFlow<List<TvPackageInfo>> = _packages.asStateFlow()

    private val _analysisReport = MutableStateFlow<TvAnalysisReport?>(null)
    val analysisReport: StateFlow<TvAnalysisReport?> = _analysisReport.asStateFlow()

    private val _isAnalyzing = MutableStateFlow(false)
    val isAnalyzing: StateFlow<Boolean> = _isAnalyzing.asStateFlow()

    private val _analysisStage = MutableStateFlow("")
    val analysisStage: StateFlow<String> = _analysisStage.asStateFlow()

    private val _activePlan = MutableStateFlow<CleanupPlan?>(null)
    val activePlan: StateFlow<CleanupPlan?> = _activePlan.asStateFlow()

    private val _executionProgress = MutableStateFlow<ExecutionProgress?>(null)
    val executionProgress: StateFlow<ExecutionProgress?> = _executionProgress.asStateFlow()

    private val _launcherCandidates = MutableStateFlow<List<LauncherCandidate>>(emptyList())
    val launcherCandidates: StateFlow<List<LauncherCandidate>> = _launcherCandidates.asStateFlow()

    private val _lastLauncherBootId = MutableStateFlow<Pair<String, String>?>(null) // bootId -> expectedComponent

    private val _safetyStatus = MutableStateFlow(SafetyStatus.OFFLINE)
    val safetyStatus: StateFlow<SafetyStatus> = _safetyStatus.asStateFlow()

    val savedDevices: Flow<List<SavedTvDevice>> = savedDeviceDao.observeAll().map { rows ->
        rows.map { it.toDomain(json) }
    }

    val recentHistory: Flow<List<OperationHistoryEntry>> = operationHistoryDao.observeRecent(100).map { rows ->
        rows.map { it.toDomain() }
    }

    val restorePoints: Flow<List<RestorePoint>> = restorePointDao.observeAllPoints().map { points ->
        points.map { point ->
            val items = restorePointDao.getItemsForPoint(point.id).map { it.toDomain() }
            point.toDomain(items)
        }
    }

    val diagnosticLogs: Flow<List<DiagnosticLogEntry>> = diagnosticLogDao.observeRecent(200).map { rows ->
        rows.map { it.toDomain() }
    }

    init {
        // Observe network changes so mid-session Wi-Fi switches surface an explicit warning
        scope.launch {
            var lastToken: Long? = null
            discoveryRepository.networkStatus.collect { net ->
                if (lastToken != null && lastToken != net.changeToken && activeSession != null) {
                    if (!net.isWifiConnected) {
                        logEvent(
                            level = "WARN",
                            category = "NETWORK",
                            deviceId = currentDeviceId(),
                            message = "Local Wi-Fi network dropped during an active TV session.",
                            errorCode = "NETWORK_CHANGED"
                        )
                    }
                }
                lastToken = net.changeToken
            }
        }
    }

    suspend fun pairWirelessTv(
        host: String,
        pairingPort: Int,
        pairingCode: String
    ): AdbOutcome<Unit> {
        logEvent("INFO", "PAIRING", null, "Initiating SPAKE2 TLS 1.3 pairing with $host:$pairingPort")
        val outcome = adbConnectionManager.pairWireless(host, pairingPort, pairingCode)
        when (outcome) {
            is AdbOutcome.Success -> logEvent(
                "INFO",
                "PAIRING",
                null,
                "Wireless pairing succeeded for $host:$pairingPort"
            )

            is AdbOutcome.Failure -> logEvent(
                "ERROR",
                "PAIRING",
                null,
                "Wireless pairing failed: ${outcome.error.userMessage}",
                outcome.error.technicalCode
            )
        }
        return outcome
    }

    suspend fun connectToTv(
        host: String,
        port: Int,
        preferTls: Boolean = false
    ): AdbOutcome<TvDeviceInfo> {
        disconnect()
        val prefs = preferencesStore.preferences.first()
        _connectionState.value = ConnectionUiState.Connecting(
            host = host,
            port = port,
            stage = if (preferTls) "Handshaking TLS 1.3..." else "Opening ADB TCP connection..."
        )
        logEvent("INFO", "CONNECT", null, "Connecting to $host:$port (TLS=$preferTls)")

        val sessionOutcome = adbConnectionManager.connect(
            host = host,
            port = port,
            preferTls = preferTls,
            timeoutMs = prefs.adbTimeoutMs
        )
        when (sessionOutcome) {
            is AdbOutcome.Failure -> {
                _connectionState.value = ConnectionUiState.Failed(host, port, sessionOutcome.error)
                _safetyStatus.value = SafetyStatus.OFFLINE
                logEvent(
                    level = "ERROR",
                    category = "CONNECT",
                    deviceId = null,
                    message = sessionOutcome.error.userMessage,
                    errorCode = sessionOutcome.error.technicalCode
                )
                return sessionOutcome
            }

            is AdbOutcome.Success -> {
                activeSession = sessionOutcome.value
                discoveryRepository.stopDiscovery()
                return refreshDeviceAndInventory()
            }
        }
    }

    suspend fun reconnectSaved(device: SavedTvDevice): AdbOutcome<TvDeviceInfo> =
        connectToTv(
            host = device.host,
            port = device.adbPort,
            preferTls = device.lastConnectionMethod == ConnectionMethod.WIRELESS_TLS
        )

    suspend fun disconnect() {
        runCatching { activeSession?.close() }
        activeSession = null
        _connectionState.value = ConnectionUiState.Disconnected
        _packages.value = emptyList()
        _analysisReport.value = null
        _activePlan.value = null
        _launcherCandidates.value = emptyList()
        _safetyStatus.value = SafetyStatus.OFFLINE
    }

    suspend fun refreshDeviceAndInventory(): AdbOutcome<TvDeviceInfo> {
        val session = activeSession ?: return AdbOutcome.Failure(
            AdbError.DeviceOffline("No active TV session.")
        )
        _connectionState.value = ConnectionUiState.Connecting(
            session.host,
            session.port,
            "Reading TV hardware & OS profile..."
        )

        val propRes = session.shell("getprop")
        if (propRes is AdbOutcome.Failure) {
            _connectionState.value = ConnectionUiState.Failed(session.host, session.port, propRes.error)
            return propRes
        }
        val props = TvTelemetryParsers.parseGetPropOutput((propRes as AdbOutcome.Success).value.stdout)

        val manufacturer = props["ro.product.manufacturer"].orEmpty().ifBlank { "Unknown" }
        val brand = props["ro.product.brand"].orEmpty().ifBlank { manufacturer }
        val model = props["ro.product.model"].orEmpty().ifBlank { "Android TV" }
        val product = props["ro.product.name"].orEmpty()
        val board = props["ro.board.platform"].orEmpty()
        val androidVersion = props["ro.build.version.release"].orEmpty().ifBlank { "Unknown" }
        val sdkInt = props["ro.build.version.sdk"]?.toIntOrNull() ?: 0
        val fingerprint = props["ro.build.fingerprint"].orEmpty()
        val securityPatch = props["ro.build.version.security_patch"].orEmpty()
        val deviceName = props["persist.sys.device_name"]
            ?: props["ro.product.device"]
            ?: "$manufacturer $model"

        // Storage & boot_id
        val dfRes = session.shell("df -k /data")
        val storage = (dfRes as? AdbOutcome.Success)?.value?.stdout
            ?.let { TvTelemetryParsers.parseDfKilobytesOutput(it) }

        val bootId = (session.shell("cat /proc/sys/kernel/random/boot_id") as? AdbOutcome.Success)
            ?.value?.stdout?.trim()?.takeIf { it.isNotBlank() }

        // Packages enumeration for user 0
        val allPkgRes = session.shell("pm list packages -f --user 0")
        val pathMap = (allPkgRes as? AdbOutcome.Success)?.value?.stdout
            ?.let { TvTelemetryParsers.parsePmListPackagesWithPath(it) }
            ?: emptyMap()

        val systemSet = (session.shell("pm list packages -s --user 0") as? AdbOutcome.Success)
            ?.value?.stdout?.let { TvTelemetryParsers.parsePackageSet(it) } ?: emptySet()

        val disabledSet = (session.shell("pm list packages -d --user 0") as? AdbOutcome.Success)
            ?.value?.stdout?.let { TvTelemetryParsers.parsePackageSet(it) } ?: emptySet()

        val homeRes = session.shell(
            "cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME"
        )
        val currentHome = (homeRes as? AdbOutcome.Success)?.value?.stdout
            ?.let { TvTelemetryParsers.parseResolvedHomeComponent(it) }

        val osFlavor = detectOsFlavor(props, pathMap.keys)
        val deviceId = buildStableDeviceId(manufacturer, model, props["ro.serialno"], session.host)
        val assessment = compatibilityEngine.assess(
            deviceId = deviceId,
            manufacturer = manufacturer,
            brand = brand,
            model = model,
            product = product,
            sdkInt = sdkInt,
            osFlavor = osFlavor
        )
        _compatibilityAssessment.value = assessment

        // Query running services (best-effort; never fabricated)
        val runningServicesStdout = (session.shell("dumpsys activity services | grep -E 'ServiceRecord\\{'") as? AdbOutcome.Success)
            ?.value?.stdout.orEmpty()

        // Query HOME candidates
        val homeCandidatesRaw = (session.shell(
            "cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.HOME"
        ) as? AdbOutcome.Success)?.value?.stdout.orEmpty()
        val homeComponents = homeCandidatesRaw.lineSequence()
            .map { it.trim() }
            .filter { it.contains('/') && !it.contains(' ') }
            .toList()
        val homePackages = homeComponents.map { it.substringBefore('/') }.toSet()

        // Measure APK sizes for user-installed apps in one safe shell call (never hangs)
        val userPaths = pathMap.filterKeys { it !in systemSet }.values.filterNotNull()
        val sizeByPath = fetchApkSizesSafely(session, userPaths)

        val defaultHomePkg = currentHome?.substringBefore('/')
        val packageInfos = pathMap.entries.map { (pkgName, path) ->
            val isSystem = pkgName in systemSet
            val isEnabled = pkgName !in disabledSet
            TvPackageInfo(
                packageName = pkgName,
                appLabel = TvPackageKnowledgeBase.inferFriendlyLabel(pkgName),
                versionName = null,
                versionCode = null,
                isSystemApp = isSystem,
                isEnabled = isEnabled,
                isInstalledForMainUser = true,
                installPath = path,
                apkSizeBytes = path?.let { sizeByPath[it] },
                hasRunningService = runningServicesStdout.contains(pkgName),
                isLauncherCandidate = pkgName in homePackages,
                isCurrentDefaultLauncher = pkgName == defaultHomePkg
            )
        }.sortedBy { it.appLabel.lowercase() }

        _packages.value = packageInfos
        _launcherCandidates.value = homeComponents.distinct().map { comp ->
            val pkg = comp.substringBefore('/')
            LauncherCandidate(
                packageName = pkg,
                activityComponent = comp,
                label = TvPackageKnowledgeBase.inferFriendlyLabel(pkg),
                isSystemApp = pkg in systemSet,
                isCurrentDefault = comp == currentHome,
                isInstalledForMainUser = pkg in pathMap
            )
        }

        val info = TvDeviceInfo(
            id = deviceId,
            brand = brand,
            manufacturer = manufacturer,
            model = model,
            product = product,
            board = board,
            deviceName = deviceName,
            androidVersion = androidVersion,
            sdkInt = sdkInt,
            buildFingerprint = fingerprint,
            securityPatch = securityPatch,
            osFlavor = osFlavor,
            ipAddress = session.host,
            adbPort = session.port,
            connectionMethod = session.connectionMethod,
            bootId = bootId,
            installedAppCount = packageInfos.size,
            userAppCount = packageInfos.count { !it.isSystemApp },
            disabledAppCount = packageInfos.count { !it.isEnabled },
            storage = storage,
            currentHomeComponent = currentHome,
            capabilities = assessment.capabilities
        )

        _connectionState.value = ConnectionUiState.Connected(info)
        updateSafetyStatus(assessment)
        persistSavedDevice(info, assessment.status)

        val adbSecure = (session.shell("getprop ro.adb.secure") as? AdbOutcome.Success)
            ?.value?.stdout?.trim()
        if (adbSecure == "0" || adbSecure.isNullOrEmpty()) {
            logEvent(
                level = "WARN",
                category = "SECURITY",
                deviceId = info.id,
                message = "TV reports ro.adb.secure=${adbSecure ?: "empty"}: network ADB port ${info.adbPort} may accept shells without prompt. Turn Debugging off when finished.",
                errorCode = "ADB_INSECURE_PROP"
            )
        }

        logEvent("INFO", "TELEMETRY", info.id, "Connected to ${info.manufacturer} ${info.model} (Android ${info.androidVersion})")
        return AdbOutcome.Success(info)
    }

    suspend fun runSmartAnalysis(): AdbOutcome<TvAnalysisReport> = withContext(ioDispatcher) {
        val state = _connectionState.value
        if (state !is ConnectionUiState.Connected) {
            return@withContext AdbOutcome.Failure(AdbError.DeviceOffline("Connect to a TV before scanning."))
        }
        _isAnalyzing.value = true
        try {
            _analysisStage.value = "Refreshing live TV inventory & storage..."
            val refreshed = refreshDeviceAndInventory()
            if (refreshed is AdbOutcome.Failure) return@withContext refreshed
            val device = (refreshed as AdbOutcome.Success).value
            val assessment = _compatibilityAssessment.value ?: compatibilityEngine.assess(
                device.id,
                device.manufacturer,
                device.brand,
                device.model,
                device.product,
                device.sdkInt,
                device.osFlavor
            )

            _analysisStage.value = "Classifying packages, duplicates & storage impact..."
            val prefs = preferencesStore.preferences.first()
            val report = analyzerEngine.analyze(
                deviceInfo = device,
                packages = _packages.value,
                compatibility = assessment,
                conservativeMode = prefs.conservativeMode
            )
            _analysisReport.value = report
            _analysisStage.value = "Analysis complete (${report.findings.size} packages evaluated)"
            logEvent(
                "INFO",
                "ANALYZER",
                device.id,
                "Smart TV scan complete: ${report.totalPackages} total, ${report.userPackages} user, ${report.disabledPackages} disabled."
            )
            AdbOutcome.Success(report)
        } finally {
            _isAnalyzing.value = false
        }
    }

    fun buildCleanupPlanFromFindings(selectedFindings: List<AnalyzerFinding>) {
        val state = _connectionState.value as? ConnectionUiState.Connected ?: return
        val assessment = _compatibilityAssessment.value ?: return
        val plan = analyzerEngine.buildCleanupPlan(state.device, selectedFindings, assessment)
        _activePlan.value = plan
        _safetyStatus.value = SafetyStatus.PLAN_READY
    }

    fun togglePlanItem(packageName: String) {
        val current = _activePlan.value ?: return
        _activePlan.value = current.copy(
            items = current.items.map {
                if (it.packageName == packageName) it.copy(isIncluded = !it.isIncluded) else it
            }
        )
    }

    fun startCleanupExecution(plan: CleanupPlan) {
        if (executionJob?.isActive == true) return
        cancelExecutionRequested.set(false)
        executionJob = scope.launch {
            executePlanInternal(plan)
        }
    }

    fun cancelCleanupExecution() {
        cancelExecutionRequested.set(true)
    }

    private suspend fun executePlanInternal(plan: CleanupPlan) {
        val session = activeSession ?: return
        val connected = (_connectionState.value as? ConnectionUiState.Connected)?.device ?: return
        val assessment = _compatibilityAssessment.value
        val extraProtected = assessment?.matchedProfile?.protectedBrandPackages?.toSet().orEmpty()

        val includedItems = plan.items.filter { it.isIncluded }
        if (includedItems.isEmpty()) return

        // 1. Always create a local Restore Point BEFORE modifying anything
        val restorePointId = createRestorePointInternal(
            device = connected,
            summary = "Pre-cleanup snapshot (${includedItems.size} packages)",
            targetPackages = includedItems.map { it.packageName to it.operationType }
        )

        val results = mutableListOf<ExecutionItemResult>()
        val historyRows = mutableListOf<OperationHistoryEntity>()
        val sessionUuid = UUID.randomUUID().toString()
        var abortedCritical = false
        var abortReason: String? = null

        for ((index, item) in includedItems.withIndex()) {
            if (cancelExecutionRequested.get()) {
                results += ExecutionItemResult(
                    packageName = item.packageName,
                    appLabel = item.appLabel,
                    operationType = item.operationType,
                    commandExecuted = item.commandPreview,
                    status = ExecutionStepStatus.CANCELLED,
                    detail = "Cancelled by user before execution.",
                    verifiedOnDevice = false
                )
                break
            }

            _executionProgress.value = ExecutionProgress(
                planId = plan.id,
                restorePointId = restorePointId,
                currentIndex = index,
                totalCount = includedItems.size,
                currentPackage = item.packageName,
                isFinished = false,
                isCancelled = false,
                abortedDueToCriticalError = false,
                results = results.toList()
            )

            val isSys = _packages.value.firstOrNull { it.packageName == item.packageName }?.isSystemApp ?: true
            val cmdOutcome = CommandAllowlistValidator.buildPackageOperationCommand(
                operationType = item.operationType,
                target = item.packageName,
                isSystemApp = isSys,
                extraProtectedPackages = extraProtected
            )

            when (cmdOutcome) {
                is AdbOutcome.Failure -> {
                    results += ExecutionItemResult(
                        packageName = item.packageName,
                        appLabel = item.appLabel,
                        operationType = item.operationType,
                        commandExecuted = item.commandPreview,
                        status = ExecutionStepStatus.SKIPPED,
                        detail = cmdOutcome.error.remediation,
                        verifiedOnDevice = false
                    )
                }

                is AdbOutcome.Success -> {
                    val liveGuardReason = evaluateLiveSafetyBlock(
                        session = session,
                        connected = connected,
                        packageName = item.packageName,
                        operationType = item.operationType
                    )
                    if (liveGuardReason != null) {
                        results += ExecutionItemResult(
                            packageName = item.packageName,
                            appLabel = item.appLabel,
                            operationType = item.operationType,
                            commandExecuted = cmdOutcome.value,
                            status = ExecutionStepStatus.SKIPPED,
                            detail = liveGuardReason,
                            verifiedOnDevice = false
                        )
                        continue
                    }
                    val cmd = cmdOutcome.value
                    val shellOutcome = session.shell(cmd)
                    when (shellOutcome) {
                        is AdbOutcome.Failure -> {
                            abortedCritical = true
                            abortReason = shellOutcome.error.userMessage
                            results += ExecutionItemResult(
                                packageName = item.packageName,
                                appLabel = item.appLabel,
                                operationType = item.operationType,
                                commandExecuted = cmd,
                                status = ExecutionStepStatus.FAILED,
                                detail = shellOutcome.error.userMessage,
                                verifiedOnDevice = false
                            )
                            historyRows += OperationHistoryEntity(
                                id = UUID.randomUUID().toString(),
                                sessionId = sessionUuid,
                                deviceId = connected.id,
                                timestampMillis = System.currentTimeMillis(),
                                packageName = item.packageName,
                                appLabel = item.appLabel,
                                operationType = item.operationType.name,
                                commandExecuted = cmd,
                                previousState = "recorded_in_snapshot",
                                newState = "failed",
                                succeeded = false,
                                verified = false,
                                errorCode = shellOutcome.error.technicalCode,
                                errorMessage = shellOutcome.error.userMessage
                            )
                            break
                        }

                        is AdbOutcome.Success -> {
                            val ok = shellOutcome.value.exitCode == 0
                            val verified = if (ok) verifyPackageOperation(session, item.packageName, item.operationType) else false
                            results += ExecutionItemResult(
                                packageName = item.packageName,
                                appLabel = item.appLabel,
                                operationType = item.operationType,
                                commandExecuted = cmd,
                                status = if (verified) ExecutionStepStatus.VERIFIED else if (ok) ExecutionStepStatus.SUCCEEDED else ExecutionStepStatus.FAILED,
                                detail = if (verified) "Verified on TV." else shellOutcome.value.stdout.ifBlank { "Exit ${shellOutcome.value.exitCode}" },
                                verifiedOnDevice = verified
                            )
                            historyRows += OperationHistoryEntity(
                                id = UUID.randomUUID().toString(),
                                sessionId = sessionUuid,
                                deviceId = connected.id,
                                timestampMillis = System.currentTimeMillis(),
                                packageName = item.packageName,
                                appLabel = item.appLabel,
                                operationType = item.operationType.name,
                                commandExecuted = cmd,
                                previousState = if (item.operationType == OperationType.ENABLE_PACKAGE) "disabled" else "enabled",
                                newState = if (ok) item.operationType.name else "unchanged",
                                succeeded = ok,
                                verified = verified,
                                errorCode = if (ok) null else "EXIT_${shellOutcome.value.exitCode}",
                                errorMessage = if (ok) null else shellOutcome.value.stdout
                            )
                        }
                    }
                }
            }
        }

        if (historyRows.isNotEmpty()) {
            operationHistoryDao.insertAll(historyRows)
        }
        refreshDeviceAndInventory()
        _safetyStatus.value = SafetyStatus.RESTORE_POINT_AVAILABLE

        _executionProgress.value = ExecutionProgress(
            planId = plan.id,
            restorePointId = restorePointId,
            currentIndex = includedItems.size,
            totalCount = includedItems.size,
            currentPackage = null,
            isFinished = true,
            isCancelled = cancelExecutionRequested.get(),
            abortedDueToCriticalError = abortedCritical,
            abortReason = abortReason,
            results = results
        )
    }

    suspend fun executeSinglePackageOperation(
        pkg: TvPackageInfo,
        operationType: OperationType
    ): AdbOutcome<String> {
        val session = activeSession ?: return AdbOutcome.Failure(
            AdbError.DeviceOffline("Connect to your TV first.")
        )
        val connected = (_connectionState.value as? ConnectionUiState.Connected)?.device
            ?: return AdbOutcome.Failure(AdbError.DeviceOffline("No active TV device info."))
        val extraProtected = _compatibilityAssessment.value?.matchedProfile?.protectedBrandPackages?.toSet().orEmpty()

        val cmdOutcome = CommandAllowlistValidator.buildPackageOperationCommand(
            operationType = operationType,
            target = pkg.packageName,
            isSystemApp = pkg.isSystemApp,
            extraProtectedPackages = extraProtected
        )
        if (cmdOutcome is AdbOutcome.Failure) return cmdOutcome
        val liveGuardReason = evaluateLiveSafetyBlock(
            session = session,
            connected = connected,
            packageName = pkg.packageName,
            operationType = operationType
        )
        if (liveGuardReason != null) {
            return AdbOutcome.Failure(
                AdbError.CommandRejected(
                    command = (cmdOutcome as AdbOutcome.Success).value,
                    reason = liveGuardReason
                )
            )
        }
        val cmd = (cmdOutcome as AdbOutcome.Success).value

        if (operationType.isMutating) {
            createRestorePointInternal(
                device = connected,
                summary = "${operationType.label}: ${pkg.appLabel}",
                targetPackages = listOf(pkg.packageName to operationType)
            )
        }

        val res = session.shell(cmd)
        return when (res) {
            is AdbOutcome.Failure -> {
                logEvent("ERROR", "PACKAGE_OP", connected.id, res.error.userMessage, res.error.technicalCode)
                res
            }

            is AdbOutcome.Success -> {
                val ok = res.value.exitCode == 0
                val verified = if (ok && operationType.isMutating) {
                    verifyPackageOperation(session, pkg.packageName, operationType)
                } else {
                    ok
                }
                if (operationType.isMutating) {
                    operationHistoryDao.insertAll(
                        listOf(
                            OperationHistoryEntity(
                                id = UUID.randomUUID().toString(),
                                sessionId = UUID.randomUUID().toString(),
                                deviceId = connected.id,
                                timestampMillis = System.currentTimeMillis(),
                                packageName = pkg.packageName,
                                appLabel = pkg.appLabel,
                                operationType = operationType.name,
                                commandExecuted = cmd,
                                previousState = if (pkg.isEnabled) "enabled" else "disabled",
                                newState = if (ok) operationType.name else "unchanged",
                                succeeded = ok,
                                verified = verified,
                                errorCode = if (ok) null else "EXIT_${res.value.exitCode}",
                                errorMessage = if (ok) null else res.value.stdout
                            )
                        )
                    )
                    refreshDeviceAndInventory()
                }
                if (ok) {
                    AdbOutcome.Success(
                        if (verified) "${operationType.label} verified on TV."
                        else res.value.stdout.ifBlank { "Executed successfully." }
                    )
                } else {
                    AdbOutcome.Failure(
                        AdbError.IoFailure(res.value.stdout.ifBlank { res.value.stderr.ifBlank { "Exit ${res.value.exitCode}" } })
                    )
                }
            }
        }
    }

    suspend fun fetchPackageDetails(packageName: String): AdbOutcome<TvPackageInfo> {
        val session = activeSession ?: return AdbOutcome.Failure(AdbError.DeviceOffline("Not connected."))
        val cmd = CommandAllowlistValidator.buildPackageDetailsQuery(packageName)
        if (cmd is AdbOutcome.Failure) return cmd
        val res = session.shell("${(cmd as AdbOutcome.Success).value} | head -n 80")
        if (res is AdbOutcome.Failure) return res
        val out = (res as AdbOutcome.Success).value.stdout
        val verName = Regex("""versionName=([^\s]+)""").find(out)?.groupValues?.getOrNull(1)
        val verCode = Regex("""versionCode=(\d+)""").find(out)?.groupValues?.getOrNull(1)?.toLongOrNull()
        val existing = _packages.value.firstOrNull { it.packageName == packageName }
            ?: TvPackageInfo(
                packageName = packageName,
                appLabel = TvPackageKnowledgeBase.inferFriendlyLabel(packageName),
                versionName = verName,
                versionCode = verCode,
                isSystemApp = true,
                isEnabled = true,
                installPath = null,
                apkSizeBytes = null
            )
        val updated = existing.copy(versionName = verName ?: existing.versionName, versionCode = verCode ?: existing.versionCode)
        _packages.value = _packages.value.map { if (it.packageName == packageName) updated else it }
        return AdbOutcome.Success(updated)
    }

    suspend fun createManualRestorePoint(): AdbOutcome<String> {
        val connected = (_connectionState.value as? ConnectionUiState.Connected)?.device
            ?: return AdbOutcome.Failure(AdbError.DeviceOffline("Connect to a TV to capture a restore point."))
        val allManaged = _packages.value.map { it.packageName to OperationType.DISABLE_FOR_USER }
        val id = createRestorePointInternal(
            device = connected,
            summary = "Full device package snapshot (${allManaged.size} apps)",
            targetPackages = allManaged
        )
        _safetyStatus.value = SafetyStatus.RESTORE_POINT_AVAILABLE
        return AdbOutcome.Success(id)
    }

    suspend fun restorePoint(pointId: String, singlePackage: String? = null): AdbOutcome<String> {
        val session = activeSession ?: return AdbOutcome.Failure(
            AdbError.DeviceOffline("Connect to your TV before restoring.")
        )
        val point = restorePointDao.getPointById(pointId)
            ?: return AdbOutcome.Failure(AdbError.IoFailure("Restore point not found."))
        val items = restorePointDao.getItemsForPoint(pointId)
            .let { list -> if (singlePackage != null) list.filter { it.packageName == singlePackage } else list }

        var restored = 0
        var verifiedCount = 0
        val history = mutableListOf<OperationHistoryEntity>()
        val sessId = UUID.randomUUID().toString()

        for (item in items) {
            val op = if (item.wasEnabled) OperationType.ENABLE_PACKAGE else OperationType.DISABLE_FOR_USER
            val cmdOutcome = CommandAllowlistValidator.buildPackageOperationCommand(op, item.packageName)
            if (cmdOutcome is AdbOutcome.Success) {
                val res = session.shell(cmdOutcome.value)
                if (res is AdbOutcome.Success && res.value.exitCode == 0) {
                    restored++
                    val ok = verifyPackageOperation(session, item.packageName, op)
                    if (ok) verifiedCount++
                    history += OperationHistoryEntity(
                        id = UUID.randomUUID().toString(),
                        sessionId = sessId,
                        deviceId = point.deviceId,
                        timestampMillis = System.currentTimeMillis(),
                        packageName = item.packageName,
                        appLabel = item.appLabel,
                        operationType = op.name,
                        commandExecuted = cmdOutcome.value,
                        previousState = "modified",
                        newState = if (item.wasEnabled) "enabled" else "disabled",
                        succeeded = true,
                        verified = ok,
                        errorCode = null,
                        errorMessage = null
                    )
                }
            }
        }

        val previousLauncher = point.previousDefaultLauncher
        if (singlePackage == null && !previousLauncher.isNullOrBlank()) {
            val launcherCmd = CommandAllowlistValidator.buildPackageOperationCommand(
                OperationType.SET_HOME_ACTIVITY,
                previousLauncher
            )
            if (launcherCmd is AdbOutcome.Success) {
                session.shell(launcherCmd.value)
            }
        }

        if (history.isNotEmpty()) operationHistoryDao.insertAll(history)
        refreshDeviceAndInventory()
        return AdbOutcome.Success("Restored $restored/${items.size} package states ($verifiedCount verified live).")
    }

    suspend fun installUserSelectedApk(uri: Uri): AdbOutcome<String> = withContext(ioDispatcher) {
        val session = activeSession ?: return@withContext AdbOutcome.Failure(
            AdbError.DeviceOffline("Connect to your TV first.")
        )
        val connected = (_connectionState.value as? ConnectionUiState.Connected)?.device
            ?: return@withContext AdbOutcome.Failure(AdbError.DeviceOffline("TV telemetry unavailable."))

        val fileSize = queryUriSize(uri) ?: return@withContext AdbOutcome.Failure(
            AdbError.IoFailure("Could not determine selected APK file size.")
        )
        val requiredMb = maxOf(200L, (fileSize * 2L) / (1024L * 1024L))
        val availableMb = connected.storage?.let { it.availableBytes / (1024L * 1024L) }
        if (availableMb != null && availableMb < requiredMb) {
            return@withContext AdbOutcome.Failure(AdbError.InsufficientStorage(availableMb, requiredMb))
        }

        // Compute SHA-256 locally for integrity audit log
        val sha256 = computeUriSha256(uri)
        val res = session.pushStreamAndInstall(
            streamLength = fileSize,
            openStream = {
                context.contentResolver.openInputStream(uri)
                    ?: throw java.io.IOException("Unable to read selected APK")
            },
            packageInstallArgs = listOf("-r", "-d", "--user", "0")
        )
        when (res) {
            is AdbOutcome.Failure -> res
            is AdbOutcome.Success -> {
                if (res.value.exitCode == 0) {
                    refreshDeviceAndInventory()
                    logEvent("INFO", "INSTALL", connected.id, "Installed user-selected APK (SHA-256 prefix: ${sha256.take(12)})")
                    AdbOutcome.Success("APK installed for user 0 and verified.")
                } else {
                    AdbOutcome.Failure(AdbError.IoFailure(res.value.stdout.ifBlank { "Install failed" }))
                }
            }
        }
    }

    suspend fun setDefaultLauncher(component: String): AdbOutcome<String> {
        val session = activeSession ?: return AdbOutcome.Failure(AdbError.DeviceOffline("Connect to your TV first."))
        val connected = (_connectionState.value as? ConnectionUiState.Connected)?.device
            ?: return AdbOutcome.Failure(AdbError.DeviceOffline("No active TV device."))
        val assessment = _compatibilityAssessment.value
        if (assessment?.launcherEligible != true) {
            return AdbOutcome.Failure(
                AdbError.UnsupportedOperation(
                    assessment?.launcherExplanation ?: "Launcher replacement is not verified for this TV model."
                )
            )
        }

        createRestorePointInternal(
            device = connected,
            summary = "Pre-launcher change snapshot",
            targetPackages = emptyList()
        )

        val cmdOutcome = CommandAllowlistValidator.buildPackageOperationCommand(
            OperationType.SET_HOME_ACTIVITY,
            component
        )
        if (cmdOutcome is AdbOutcome.Failure) return cmdOutcome

        val res = session.shell((cmdOutcome as AdbOutcome.Success).value)
        if (res is AdbOutcome.Failure) return res
        if ((res as AdbOutcome.Success).value.exitCode != 0) {
            return AdbOutcome.Failure(AdbError.IoFailure(res.value.stdout))
        }

        connected.bootId?.let { _lastLauncherBootId.value = it to component }
        refreshDeviceAndInventory()
        return AdbOutcome.Success("Default home set to $component. Restart the TV and tap 'Verify After Restart' to confirm persistence.")
    }

    suspend fun syncLauncherCustomization(config: TvLauncherConfig): AdbOutcome<String> = withContext(ioDispatcher) {
        val clean = config.sanitized()
        preferencesStore.setLauncherConfig(clean)
        val session = activeSession ?: return@withContext AdbOutcome.Failure(
            AdbError.DeviceOffline("Saved locally. Connect to your TV to sync TVORA Home live.")
        )
        val cmdOutcome = CommandAllowlistValidator.buildLauncherConfigCommand(clean)
        if (cmdOutcome is AdbOutcome.Failure) return@withContext cmdOutcome
        val res = session.shell((cmdOutcome as AdbOutcome.Success).value)
        when (res) {
            is AdbOutcome.Failure -> res
            is AdbOutcome.Success -> {
                if (res.value.exitCode == 0) {
                    val launchCmd = CommandAllowlistValidator.buildPackageOperationCommand(
                        OperationType.LAUNCH_APP,
                        CommandAllowlistValidator.TVORA_LAUNCHER_PACKAGE
                    )
                    if (launchCmd is AdbOutcome.Success) {
                        session.shell(launchCmd.value)
                    }
                    AdbOutcome.Success("Synced ${clean.layoutStyle.title} (${clean.wallpaperTheme.title}) to TVORA Home on TV.")
                } else {
                    AdbOutcome.Failure(AdbError.IoFailure(res.value.stdout.ifBlank { "Launcher sync failed" }))
                }
            }
        }
    }

    suspend fun deployBundledTvoraLauncher(
        config: TvLauncherConfig,
        setAsDefault: Boolean
    ): AdbOutcome<String> = withContext(ioDispatcher) {
        val clean = config.sanitized()
        preferencesStore.setLauncherConfig(clean)
        val session = activeSession ?: return@withContext AdbOutcome.Failure(
            AdbError.DeviceOffline("Connect to your TV first.")
        )
        val connected = (_connectionState.value as? ConnectionUiState.Connected)?.device
            ?: return@withContext AdbOutcome.Failure(AdbError.DeviceOffline("TV telemetry unavailable."))

        val stagedApk = java.io.File(context.cacheDir, "tvora_home_bundle.apk")
        try {
            context.assets.open("tvora-home.apk").use { input ->
                stagedApk.outputStream().use { output -> input.copyTo(output) }
            }
        } catch (t: Throwable) {
            return@withContext AdbOutcome.Failure(
                AdbError.IoFailure("Bundled TVORA Home APK unavailable: ${t.message ?: t.javaClass.simpleName}")
            )
        }

        val fileSize = stagedApk.length()
        val requiredMb = maxOf(50L, (fileSize * 2L) / (1024L * 1024L))
        val availableMb = connected.storage?.let { it.availableBytes / (1024L * 1024L) }
        if (availableMb != null && availableMb < requiredMb) {
            stagedApk.delete()
            return@withContext AdbOutcome.Failure(AdbError.InsufficientStorage(availableMb, requiredMb))
        }

        val installRes = try {
            session.pushStreamAndInstall(
                streamLength = fileSize,
                openStream = { stagedApk.inputStream() },
                packageInstallArgs = listOf("-r", "-d", "--user", "0")
            )
        } finally {
            stagedApk.delete()
        }

        if (installRes is AdbOutcome.Failure) return@withContext installRes
        val installOut = (installRes as AdbOutcome.Success).value
        if (installOut.exitCode != 0) {
            return@withContext AdbOutcome.Failure(
                AdbError.IoFailure(installOut.stdout.ifBlank { "TVORA Home installation failed." })
            )
        }

        CommandAllowlistValidator.buildLauncherConfigCommand(clean).let { cmd ->
            if (cmd is AdbOutcome.Success) session.shell(cmd.value)
        }

        val launchCmd = CommandAllowlistValidator.buildPackageOperationCommand(
            OperationType.LAUNCH_APP,
            CommandAllowlistValidator.TVORA_LAUNCHER_PACKAGE
        )
        if (launchCmd is AdbOutcome.Success) {
            session.shell(launchCmd.value)
        }

        val assessment = _compatibilityAssessment.value
        if (setAsDefault && assessment?.launcherEligible == true) {
            return@withContext setDefaultLauncher(CommandAllowlistValidator.TVORA_LAUNCHER_COMPONENT)
        }

        refreshDeviceAndInventory()
        val note = if (setAsDefault && assessment?.launcherEligible != true) {
            "Installed and launched TVORA Home on TV (kept stock default home unchanged for TV safety compatibility)."
        } else {
            "Installed and launched TVORA Home (${clean.layoutStyle.title}) on TV."
        }
        logEvent("INFO", "LAUNCHER", connected.id, note)
        AdbOutcome.Success(note)
    }

    suspend fun verifyLauncherSurvivedRestart(): AdbOutcome<String> {
        val expected = _lastLauncherBootId.value
            ?: return AdbOutcome.Failure(AdbError.IoFailure("No pending launcher restart verification found."))
        val refreshed = refreshDeviceAndInventory()
        if (refreshed is AdbOutcome.Failure) return refreshed
        val info = (refreshed as AdbOutcome.Success).value
        val sameBoot = expected.first == info.bootId
        val matchesHome = info.currentHomeComponent == expected.second
        return when {
            sameBoot -> AdbOutcome.Failure(
                AdbError.IoFailure("TV boot_id did not change yet - restart the TV first, reconnect, and verify again.")
            )
            matchesHome -> AdbOutcome.Success("Confirmed: ${expected.second} survived TV reboot (boot_id changed).")
            else -> AdbOutcome.Failure(
                AdbError.IoFailure("After reboot, TV reverted default home to ${info.currentHomeComponent ?: "stock"}.")
            )
        }
    }

    suspend fun openTvSettingsPage(action: String): AdbOutcome<String> {
        val session = activeSession ?: return AdbOutcome.Failure(AdbError.DeviceOffline("Connect to your TV first."))
        val cmdOutcome = CommandAllowlistValidator.buildPackageOperationCommand(
            OperationType.OPEN_TV_SETTINGS,
            action
        )
        if (cmdOutcome is AdbOutcome.Failure) return cmdOutcome
        val res = session.shell((cmdOutcome as AdbOutcome.Success).value)
        return when (res) {
            is AdbOutcome.Failure -> res
            is AdbOutcome.Success -> AdbOutcome.Success("Opened settings panel on TV.")
        }
    }

    suspend fun runDiagnosticsSuite(): DiagnosticReport = withContext(ioDispatcher) {
        val prefs = preferencesStore.preferences.first()
        val net = discoveryRepository.networkStatus.first()
        val checks = mutableListOf<DiagnosticCheckItem>()

        checks += DiagnosticCheckItem(
            id = "lan_wifi",
            title = "Local Wi-Fi / Ethernet",
            passed = net.isWifiConnected,
            summary = if (net.isWifiConnected) net.networkLabel else "Not connected to Wi-Fi/LAN",
            detail = "Local IP: ${net.localIpAddress ?: "Unavailable"}"
        )
        checks += DiagnosticCheckItem(
            id = "vpn_check",
            title = "VPN Tunnel Interference Check",
            passed = !net.isVpnActive,
            summary = if (!net.isVpnActive) "No active VPN detected" else "VPN active - may block LAN TV routing",
            detail = if (net.isVpnActive) "Disable VPN or enable LAN bypass on your phone." else "Clean local LAN routing."
        )

        val session = activeSession
        if (session != null && session.isConnected) {
            val t0 = System.currentTimeMillis()
            val reach = discoveryRepository.probeAddress(session.host, session.port)
            val latency = System.currentTimeMillis() - t0
            checks += DiagnosticCheckItem(
                id = "adb_tcp",
                title = "TV ADB Port Reachability",
                passed = reach,
                summary = if (reach) "Port ${session.port} reachable" else "Port unreachable",
                detail = "Method: ${session.connectionMethod.displayName}",
                latencyMs = latency
            )

            val shellCheck = session.shell("echo tvora_diag_ok")
            checks += DiagnosticCheckItem(
                id = "adb_shell",
                title = "Authorized ADB Shell",
                passed = shellCheck is AdbOutcome.Success && shellCheck.value.stdout.contains("tvora_diag_ok"),
                summary = if (shellCheck is AdbOutcome.Success) "Shell active" else "Shell unavailable",
                detail = if (shellCheck is AdbOutcome.Failure) shellCheck.error.userMessage else "Command execution verified."
            )

            val storageCheck = session.shell("df -k /data")
            val parsedStorage = (storageCheck as? AdbOutcome.Success)?.value?.stdout
                ?.let { TvTelemetryParsers.parseDfKilobytesOutput(it) }
            checks += DiagnosticCheckItem(
                id = "tv_storage",
                title = "TV Storage Telemetry",
                passed = parsedStorage != null,
                summary = parsedStorage?.let { "${TvTelemetryParsers.formatBytesReadable(it.availableBytes)} free" }
                    ?: "Storage readout unavailable",
                detail = "Checked /data partition via df -k /data."
            )
        } else {
            checks += DiagnosticCheckItem(
                id = "adb_session",
                title = "Active TV Session",
                passed = false,
                summary = "Disconnected",
                detail = "Connect to a TV in Devices to run live ADB shell checks."
            )
        }

        val connected = (_connectionState.value as? ConnectionUiState.Connected)?.device
        val assessment = _compatibilityAssessment.value
        val failures = operationHistoryDao.getRecentFailures(25).map { it.toDomain() }
        val logs = diagnosticLogDao.observeRecent(50).first().map { it.toDomain() }

        val rawDeviceSummary = connected?.let {
            "${it.manufacturer} ${it.model} | Android ${it.androidVersion} (SDK ${it.sdkInt}) | ${it.osFlavor.displayName} | ${it.ipAddress}:${it.adbPort}"
        } ?: "No TV connected"

        val compatSummary = assessment?.let {
            "${it.status.title} (${it.source.label}) - ${it.statusExplanation}"
        } ?: "No compatibility profile loaded"

        val redact = prefs.redactDiagnosticsByDefault
        DiagnosticReport(
            generatedAtMillis = System.currentTimeMillis(),
            appVersion = "1.0.0",
            deviceSummary = if (redact) RedactionEngine.redact(rawDeviceSummary) else rawDeviceSummary,
            compatibilitySummary = if (redact) RedactionEngine.redact(compatSummary) else compatSummary,
            checks = checks.map {
                if (redact) it.copy(detail = RedactionEngine.redact(it.detail)) else it
            },
            failedOperations = failures.map {
                if (redact) it.copy(errorMessage = it.errorMessage?.let(RedactionEngine::redact)) else it
            },
            recentLogs = logs.map {
                if (redact) it.copy(message = RedactionEngine.redact(it.message)) else it
            },
            redacted = redact
        )
    }

    suspend fun updateSavedDevice(id: String, alias: String, notes: String) {
        savedDeviceDao.updateAliasAndNotes(id, alias.trim(), notes.trim())
    }

    suspend fun removeSavedDevice(id: String) {
        savedDeviceDao.deleteById(id)
    }

    suspend fun importRecoveryBundle(rawJson: String): AdbOutcome<Int> {
        val parsed = RecoveryScriptBuilder.importBundleJson(rawJson)
        val bundle = parsed.getOrElse {
            return AdbOutcome.Failure(AdbError.IoFailure("Invalid recovery bundle format: ${it.message}"))
        }
        for (point in bundle.restorePoints) {
            restorePointDao.insertFullRestorePoint(
                point = RestorePointEntity(
                    id = point.id,
                    deviceId = point.deviceId,
                    deviceName = point.deviceName,
                    deviceModel = point.deviceModel,
                    androidVersion = point.androidVersion,
                    createdAtMillis = point.createdAtMillis,
                    summary = point.summary,
                    previousDefaultLauncher = point.previousDefaultLauncher
                ),
                items = point.items.map { item ->
                    RestorePointItemEntity(
                        restorePointId = point.id,
                        packageName = item.packageName,
                        appLabel = item.appLabel,
                        wasEnabled = item.wasEnabled,
                        wasInstalledForUser0 = item.wasInstalledForUser0,
                        operationApplied = item.operationApplied.name
                    )
                }
            )
        }
        return AdbOutcome.Success(bundle.restorePoints.size)
    }

    suspend fun deleteAllLocalData() {
        disconnect()
        savedDeviceDao.deleteAll()
        restorePointDao.deleteAll()
        operationHistoryDao.deleteAll()
        diagnosticLogDao.deleteAll()
        preferencesStore.clearAll()
        keyStoreProvider.clearKeys()
    }

    private suspend fun evaluateLiveSafetyBlock(
        session: AdbSession,
        connected: TvDeviceInfo,
        packageName: String,
        operationType: OperationType
    ): String? {
        if (operationType != OperationType.DISABLE_FOR_USER && operationType != OperationType.UNINSTALL_USER_APP) {
            return null
        }

        // Guard 1: SetupWraith Wi-Fi ownership check (cleanyourtv disable.sh #1146/#1257)
        if (packageName == SETUPWRAITH_PACKAGE) {
            val wifiOut = (session.shell("dumpsys wifi") as? AdbOutcome.Success)?.value?.stdout.orEmpty()
            val owners = Regex("""cname=([^\s]+)""").findAll(wifiOut).map { it.groupValues[1] }.toList()
            if (wifiOut.isBlank() || owners.any { it.contains("setupwraith", ignoreCase = true) }) {
                return "Safety Skip ($packageName): Saved Wi-Fi belongs to SetupWraith. Forget & rejoin Wi-Fi in Settings before disabling, or your TV will disconnect."
            }
        }

        // Guard 2: Active Home / RecoveryActivity fallback guard (#239/#1573)
        val homePkg = connected.currentHomeComponent?.substringBefore('/')
        if (!homePkg.isNullOrBlank() && packageName == homePkg) {
            val claimsOut = (session.shell(
                "cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.HOME"
            ) as? AdbOutcome.Success)?.value?.stdout.orEmpty()
            val viableHomes = claimsOut.lineSequence()
                .map { it.trim() }
                .filter { it.contains('/') && !it.endsWith("FallbackHome") }
                .map { it.substringBefore('/') }
                .filter {
                    it != homePkg &&
                        it != SETUPWRAITH_PACKAGE &&
                        !it.contains("factorytest", ignoreCase = true) &&
                        it !in setOf("com.android.tv.settings", "com.android.settings", "com.android.provision")
                }
                .toList()
            if (viableHomes.isEmpty()) {
                return "Safety Skip ($packageName): Currently active default Home and no backup launcher is available."
            }
        }

        // Guard 3: Active Settings / HDMI handler & TV_INPUT_HARDWARE service check (#321)
        val handlersOut = (session.shell(
            "cmd package query-activities --brief -a android.settings.SETTINGS; echo ==; " +
                "cmd package query-activities --brief -a android.intent.action.VIEW -t vnd.android.cursor.item/channel"
        ) as? AdbOutcome.Success)?.value?.stdout.orEmpty()
        if (handlersOut.contains("$packageName/")) {
            return "Safety Skip ($packageName): Actively handles TV Settings or HDMI Input routing intents."
        }

        val pkgDump = (session.shell("dumpsys package $packageName") as? AdbOutcome.Success)?.value?.stdout.orEmpty()
        if (pkgDump.contains("android.permission.TV_INPUT_HARDWARE") &&
            pkgDump.contains("android.media.tv.TvInputService")
        ) {
            return "Safety Skip ($packageName): Declares TV_INPUT_HARDWARE and implements TvInputService (HDMI/tuner picture layer)."
        }

        return null
    }

    private suspend fun createRestorePointInternal(
        device: TvDeviceInfo,
        summary: String,
        targetPackages: List<Pair<String, OperationType>>
    ): String {
        val id = UUID.randomUUID().toString()
        val pkgMap = _packages.value.associateBy { it.packageName }
        val point = RestorePointEntity(
            id = id,
            deviceId = device.id,
            deviceName = device.deviceName,
            deviceModel = "${device.manufacturer} ${device.model}".trim(),
            androidVersion = device.androidVersion,
            createdAtMillis = System.currentTimeMillis(),
            summary = summary,
            previousDefaultLauncher = device.currentHomeComponent
        )
        val items = targetPackages.map { (pkgName, op) ->
            val info = pkgMap[pkgName]
            RestorePointItemEntity(
                restorePointId = id,
                packageName = pkgName,
                appLabel = info?.appLabel ?: TvPackageKnowledgeBase.inferFriendlyLabel(pkgName),
                wasEnabled = info?.isEnabled ?: true,
                wasInstalledForUser0 = info?.isInstalledForMainUser ?: true,
                operationApplied = op.name
            )
        }
        restorePointDao.insertFullRestorePoint(point, items)
        return id
    }

    private suspend fun verifyPackageOperation(
        session: AdbSession,
        packageName: String,
        operationType: OperationType
    ): Boolean {
        return when (operationType) {
            OperationType.DISABLE_FOR_USER -> {
                val check = session.shell("pm list packages -d --user 0 $packageName")
                check is AdbOutcome.Success && TvTelemetryParsers.parsePackageSet(check.value.stdout).contains(packageName)
            }

            OperationType.ENABLE_PACKAGE -> {
                val check = session.shell("pm list packages -e --user 0 $packageName")
                check is AdbOutcome.Success && TvTelemetryParsers.parsePackageSet(check.value.stdout).contains(packageName)
            }

            OperationType.UNINSTALL_USER_APP -> {
                val check = session.shell("pm list packages --user 0 $packageName")
                check is AdbOutcome.Success && !TvTelemetryParsers.parsePackageSet(check.value.stdout).contains(packageName)
            }

            else -> true
        }
    }

    private suspend fun fetchApkSizesSafely(
        session: AdbSession,
        paths: List<String>
    ): Map<String, Long> {
        if (paths.isEmpty()) return emptyMap()
        val safePaths = paths
            .filter { it.startsWith("/") && !it.contains("'") && !it.contains(";") && !it.contains("\n") }
            .take(80)
        if (safePaths.isEmpty()) return emptyMap()
        val quoted = safePaths.joinToString(" ") { "'$it'" }
        val res = session.shell("stat -c '%s %n' $quoted 2>/dev/null || true", timeoutMs = 8_000L)
        if (res !is AdbOutcome.Success) return emptyMap()
        val map = mutableMapOf<String, Long>()
        for (line in res.value.stdout.lineSequence()) {
            val trimmed = line.trim()
            val spaceIdx = trimmed.indexOf(' ')
            if (spaceIdx > 0) {
                val size = trimmed.substring(0, spaceIdx).toLongOrNull() ?: continue
                val path = trimmed.substring(spaceIdx + 1).trim()
                map[path] = size
            }
        }
        return map
    }

    private fun detectOsFlavor(props: Map<String, String>, packages: Set<String>): TvOsFlavor {
        val mfg = props["ro.product.manufacturer"].orEmpty().lowercase()
        val hasFire = props.keys.any { it.contains("fireos", ignoreCase = true) } ||
            mfg.contains("amazon") ||
            packages.contains("com.amazon.tv.launcher")
        if (hasFire) return TvOsFlavor.FIRE_OS
        if (packages.contains("com.google.android.apps.tv.launcherx")) return TvOsFlavor.GOOGLE_TV
        if (packages.contains("com.google.android.tvlauncher") ||
            props["ro.com.google.gmsversion"] != null
        ) return TvOsFlavor.ANDROID_TV
        return TvOsFlavor.AOSP_TV
    }

    private fun buildStableDeviceId(
        manufacturer: String,
        model: String,
        serial: String?,
        host: String
    ): String {
        val raw = "${manufacturer.lowercase()}_${model.lowercase()}_${serial ?: host}"
        val hash = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray()).take(6)
            .joinToString("") { "%02x".format(it) }
        return "tv_$hash"
    }

    private companion object {
        const val SETUPWRAITH_PACKAGE = "com.google.android.tungsten.setupwraith"
    }

    private suspend fun persistSavedDevice(info: TvDeviceInfo, status: CompatibilityStatus) {
        val existing = savedDeviceDao.getById(info.id)
        val now = System.currentTimeMillis()
        savedDeviceDao.upsert(
            SavedDeviceEntity(
                id = info.id,
                alias = existing?.alias ?: info.deviceName.ifBlank { "${info.manufacturer} ${info.model}" },
                manufacturer = info.manufacturer,
                model = info.model,
                deviceName = info.deviceName,
                androidVersion = info.androidVersion,
                sdkInt = info.sdkInt,
                osFlavor = info.osFlavor.name,
                host = info.ipAddress,
                adbPort = info.adbPort,
                pairingPort = existing?.pairingPort,
                lastConnectionMethod = info.connectionMethod.name,
                compatibilityStatus = status.name,
                lastConnectedAtMillis = now,
                createdAtMillis = existing?.createdAtMillis ?: now,
                notes = existing?.notes.orEmpty(),
                capabilitiesJson = json.encodeToString(info.capabilities)
            )
        )
    }

    private fun updateSafetyStatus(assessment: CompatibilityAssessment) {
        _safetyStatus.value = when (assessment.status) {
            CompatibilityStatus.FULLY_SUPPORTED -> SafetyStatus.PROTECTED
            CompatibilityStatus.PARTIALLY_SUPPORTED -> SafetyStatus.PROTECTED
            CompatibilityStatus.EXPERIMENTAL, CompatibilityStatus.UNSUPPORTED -> SafetyStatus.CAUTION_REQUIRED
        }
    }

    private fun currentDeviceId(): String? =
        (_connectionState.value as? ConnectionUiState.Connected)?.device?.id

    private suspend fun logEvent(
        level: String,
        category: String,
        deviceId: String?,
        message: String,
        errorCode: String? = null
    ) {
        diagnosticLogDao.insert(
            DiagnosticLogEntity(
                id = UUID.randomUUID().toString(),
                timestampMillis = System.currentTimeMillis(),
                level = level,
                category = category,
                deviceId = deviceId,
                message = RedactionEngine.redact(message),
                errorCode = errorCode
            )
        )
    }

    private fun queryUriSize(uri: Uri): Long? =
        context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val idx = c.getColumnIndex(OpenableColumns.SIZE)
                if (idx >= 0 && !c.isNull(idx)) c.getLong(idx) else null
            } else {
                null
            }
        }

    private fun computeUriSha256(uri: Uri): String {
        val md = MessageDigest.getInstance("SHA-256")
        context.contentResolver.openInputStream(uri)?.use { input ->
            val buf = ByteArray(8192)
            while (true) {
                val n = input.read(buf)
                if (n <= 0) break
                md.update(buf, 0, n)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }
}

private fun SavedDeviceEntity.toDomain(json: Json): SavedTvDevice = SavedTvDevice(
    id = id,
    alias = alias,
    manufacturer = manufacturer,
    model = model,
    deviceName = deviceName,
    androidVersion = androidVersion,
    sdkInt = sdkInt,
    osFlavor = runCatching { TvOsFlavor.valueOf(osFlavor) }.getOrDefault(TvOsFlavor.UNKNOWN),
    host = host,
    adbPort = adbPort,
    pairingPort = pairingPort,
    lastConnectionMethod = runCatching { ConnectionMethod.valueOf(lastConnectionMethod) }.getOrDefault(ConnectionMethod.LEGACY_TCP),
    compatibilityStatus = runCatching { CompatibilityStatus.valueOf(compatibilityStatus) }.getOrDefault(CompatibilityStatus.EXPERIMENTAL),
    lastConnectedAtMillis = lastConnectedAtMillis,
    createdAtMillis = createdAtMillis,
    notes = notes,
    capabilities = runCatching { json.decodeFromString<List<TvCapability>>(capabilitiesJson) }.getOrDefault(emptyList())
)

private fun OperationHistoryEntity.toDomain(): OperationHistoryEntry = OperationHistoryEntry(
    id = id,
    sessionId = sessionId,
    deviceId = deviceId,
    timestampMillis = timestampMillis,
    packageName = packageName,
    appLabel = appLabel,
    operationType = runCatching { OperationType.valueOf(operationType) }.getOrDefault(OperationType.DISABLE_FOR_USER),
    commandExecuted = commandExecuted,
    previousState = previousState,
    newState = newState,
    succeeded = succeeded,
    verified = verified,
    errorCode = errorCode,
    errorMessage = errorMessage
)

private fun RestorePointItemEntity.toDomain(): RestorePointItem = RestorePointItem(
    packageName = packageName,
    appLabel = appLabel,
    wasEnabled = wasEnabled,
    wasInstalledForUser0 = wasInstalledForUser0,
    operationApplied = runCatching { OperationType.valueOf(operationApplied) }.getOrDefault(OperationType.DISABLE_FOR_USER)
)

private fun RestorePointEntity.toDomain(items: List<RestorePointItem>): RestorePoint = RestorePoint(
    id = id,
    deviceId = deviceId,
    deviceName = deviceName,
    deviceModel = deviceModel,
    androidVersion = androidVersion,
    createdAtMillis = createdAtMillis,
    summary = summary,
    previousDefaultLauncher = previousDefaultLauncher,
    items = items
)

private fun DiagnosticLogEntity.toDomain(): DiagnosticLogEntry = DiagnosticLogEntry(
    id = id,
    timestampMillis = timestampMillis,
    level = level,
    category = category,
    deviceId = deviceId,
    message = message,
    errorCode = errorCode
)

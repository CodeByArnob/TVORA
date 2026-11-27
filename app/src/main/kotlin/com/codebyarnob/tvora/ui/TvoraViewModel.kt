package com.codebyarnob.tvora.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.codebyarnob.tvora.core.analyzer.scan.TvScanEngine
import com.codebyarnob.tvora.core.compatibility.TvCompatibilityEngine
import com.codebyarnob.tvora.core.model.AdbKeyStoreProvider
import com.codebyarnob.tvora.core.model.AdbOutcome
import com.codebyarnob.tvora.core.model.AnalyzerFinding
import com.codebyarnob.tvora.core.model.AppPreferences
import com.codebyarnob.tvora.core.model.CleanupPlan
import com.codebyarnob.tvora.core.model.CompatibilityAssessment
import com.codebyarnob.tvora.core.model.CustomLauncherTheme
import com.codebyarnob.tvora.core.model.DiagnosticReport
import com.codebyarnob.tvora.core.model.DiscoveredTvDevice
import com.codebyarnob.tvora.core.model.FullScanResult
import com.codebyarnob.tvora.core.model.NetworkStatus
import com.codebyarnob.tvora.core.model.OperationType
import com.codebyarnob.tvora.core.model.PackageSafetyTier
import com.codebyarnob.tvora.core.model.PackageScanResult
import com.codebyarnob.tvora.core.model.SavedTvDevice
import com.codebyarnob.tvora.core.model.ScanProgress
import com.codebyarnob.tvora.core.model.ThemeMode
import com.codebyarnob.tvora.core.model.TvCompatibilityProfile
import com.codebyarnob.tvora.core.model.TvDiscoveryRepository
import com.codebyarnob.tvora.core.model.TvLauncherConfig
import com.codebyarnob.tvora.core.model.TvLauncherThemeCodec
import com.codebyarnob.tvora.core.model.TvPackageInfo
import com.codebyarnob.tvora.core.model.UpstreamThemeEntry
import kotlinx.serialization.json.Json
import com.codebyarnob.tvora.data.AndroidLocalScanDataSource
import com.codebyarnob.tvora.data.ConnectionUiState
import com.codebyarnob.tvora.data.TvSessionCoordinator
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import android.content.Context
import kotlinx.coroutines.Job
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject

@HiltViewModel
class TvoraViewModel @Inject constructor(
    @param:ApplicationContext private val appContext: Context,
    val coordinator: TvSessionCoordinator,
    private val discoveryRepository: TvDiscoveryRepository,
    private val keyStoreProvider: AdbKeyStoreProvider
) : ViewModel() {

    private val compatCatalog = TvCompatibilityEngine()

    val preferences: StateFlow<AppPreferences> = coordinator.preferencesStore.preferences
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppPreferences())

    private val _draftLauncherConfig = MutableStateFlow<TvLauncherConfig?>(null)
    val draftLauncherConfig: StateFlow<TvLauncherConfig> = combine(
        preferences,
        _draftLauncherConfig
    ) { prefs, draft ->
        draft ?: prefs.launcherConfig
    }.stateIn(viewModelScope, SharingStarted.Eagerly, TvLauncherConfig())

    val hasDraftLauncherChanges: StateFlow<Boolean> = combine(
        preferences,
        _draftLauncherConfig
    ) { prefs, draft ->
        draft != null && draft.sanitized() != prefs.launcherConfig.sanitized()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val connectionState: StateFlow<ConnectionUiState> = coordinator.connectionState
    val compatibility: StateFlow<CompatibilityAssessment?> = coordinator.compatibilityAssessment
    val packages: StateFlow<List<TvPackageInfo>> = coordinator.packages
    val analysisReport = coordinator.analysisReport
    val isAnalyzing = coordinator.isAnalyzing
    val analysisStage = coordinator.analysisStage
    val activePlan = coordinator.activePlan
    val executionProgress = coordinator.executionProgress
    val launcherCandidates = coordinator.launcherCandidates
    val safetyStatus = coordinator.safetyStatus

    val discoveredDevices: StateFlow<List<DiscoveredTvDevice>> = discoveryRepository.discoveredDevices
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val isScanning: StateFlow<Boolean> = discoveryRepository.isScanning
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
    val networkStatus: StateFlow<NetworkStatus> = discoveryRepository.networkStatus
        .stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            NetworkStatus(false, false, null, "Checking network...", 0L)
        )

    val savedDevices = coordinator.savedDevices
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val recentHistory = coordinator.recentHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val restorePoints = coordinator.restorePoints
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val diagnosticLogs = coordinator.diagnosticLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _actionBanner = MutableStateFlow<String?>(null)
    val actionBanner: StateFlow<String?> = _actionBanner.asStateFlow()

    private val _diagnosticReport = MutableStateFlow<DiagnosticReport?>(null)
    val diagnosticReport: StateFlow<DiagnosticReport?> = _diagnosticReport.asStateFlow()

    private val _keyFingerprint = MutableStateFlow("Loading...")
    val keyFingerprint: StateFlow<String> = _keyFingerprint.asStateFlow()

    // ─── LOCAL SCAN ENGINE (runs on-device using PackageManager) ───────────────
    private val scanEngine: TvScanEngine by lazy {
        TvScanEngine(AndroidLocalScanDataSource(appContext))
    }
    private var _scanJob: Job? = null
    @Volatile
    private var _scanPaused: Boolean = false

    private val _scanProgress = MutableStateFlow<ScanProgress?>(null)
    val scanProgress: StateFlow<ScanProgress?> = _scanProgress.asStateFlow()

    private val _fullScanResult = MutableStateFlow<FullScanResult?>(null)
    val fullScanResult: StateFlow<FullScanResult?> = _fullScanResult.asStateFlow()

    private val _isScanRunning = MutableStateFlow(false)
    val isScanRunning: StateFlow<Boolean> = _isScanRunning.asStateFlow()

    private val _selectedScanPackages = MutableStateFlow<Set<String>>(emptySet())
    val selectedScanPackages: StateFlow<Set<String>> = _selectedScanPackages.asStateFlow()

    val compatibilityProfiles: List<TvCompatibilityProfile> = compatCatalog.allProfiles()

    val upstreamThemes: List<UpstreamThemeEntry> by lazy {
        val json = Json { ignoreUnknownKeys = true }
        runCatching {
            appContext.assets.open("cleanyourtv_themes.json").bufferedReader().use { reader ->
                json.decodeFromString<List<UpstreamThemeEntry>>(reader.readText())
            }
        }.getOrDefault(emptyList())
    }

    fun toggleFavoriteLauncherTheme(themeId: String) {
        viewModelScope.launch {
            val current = preferences.value.favoriteLauncherThemes.toMutableSet()
            val added = if (themeId in current) {
                current.remove(themeId)
                false
            } else {
                current.add(themeId)
                true
            }
            coordinator.preferencesStore.setFavoriteLauncherThemes(current)
            _actionBanner.value = if (added) "Pinned theme to favorites." else "Removed theme from favorites."
        }
    }

    init {
        refreshKeyFingerprint()
    }

    // ─── LOCAL SCAN ACTIONS ────────────────────────────────────────────────────
    fun startLocalScan(onCompleted: () -> Unit = {}) {
        if (_isScanRunning.value) return
        _scanPaused = false
        _scanProgress.value = null
        _fullScanResult.value = null
        _selectedScanPackages.value = emptySet()
        _isScanRunning.value = true
        _scanJob = viewModelScope.launch {
            var completedOk = false
            runCatching {
                scanEngine.scan(
                    protectedPackages = preferences.value.protectedPackages,
                    isPausedProvider = { _scanPaused }
                ).collect { progress ->
                    _scanProgress.value = progress
                }
                completedOk = scanEngine.lastResult != null
            }.onFailure { err ->
                if (err !is kotlinx.coroutines.CancellationException) {
                    _actionBanner.value = "Scan failed: ${err.message}"
                }
            }
            _fullScanResult.value = scanEngine.lastResult
            _isScanRunning.value = false
            if (completedOk) onCompleted()
        }
    }

    fun toggleScanPause() {
        _scanPaused = !_scanPaused
    }

    fun cancelLocalScan() {
        _scanPaused = false
        _scanJob?.cancel()
        _scanJob = null
        _isScanRunning.value = false
        _actionBanner.value = "Scan cancelled."
    }

    fun toggleProtectedPackage(packageName: String) {
        viewModelScope.launch {
            val current = preferences.value.protectedPackages.toMutableSet()
            val added = if (packageName in current) {
                current.remove(packageName)
                false
            } else {
                current.add(packageName)
                true
            }
            coordinator.preferencesStore.setProtectedPackages(current)
            if (added) {
                _selectedScanPackages.value = _selectedScanPackages.value - packageName
            }
            _actionBanner.value = if (added) {
                "Added $packageName to protected list."
            } else {
                "Removed $packageName from protected list."
            }
        }
    }

    fun toggleScanPackageSelection(packageName: String) {
        if (packageName in preferences.value.protectedPackages) {
            _actionBanner.value = "$packageName is protected. Unprotect it first to select."
            return
        }
        val current = _selectedScanPackages.value.toMutableSet()
        if (packageName in current) current.remove(packageName) else current.add(packageName)
        _selectedScanPackages.value = current
    }

    fun selectAllScanPackagesByTier(tier: PackageSafetyTier) {
        val result = _fullScanResult.value ?: return
        val prot = preferences.value.protectedPackages
        val names = result.packages
            .filter { it.tier == tier && it.packageName !in prot && (it.canDisable || it.canUninstall) }
            .map { it.packageName }
            .toSet()
        _selectedScanPackages.value = _selectedScanPackages.value + names
    }

    fun clearScanSelection() {
        _selectedScanPackages.value = emptySet()
    }

    fun clearScanResult() {
        _fullScanResult.value = null
        _scanProgress.value = null
        _selectedScanPackages.value = emptySet()
    }

    fun clearBanner() {
        _actionBanner.value = null
    }

    fun showBanner(message: String) {
        _actionBanner.value = message
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            coordinator.preferencesStore.setOnboardingCompleted(true)
        }
    }

    fun toggleDiscovery(start: Boolean) {
        viewModelScope.launch {
            if (start) discoveryRepository.startDiscovery() else discoveryRepository.stopDiscovery()
        }
    }

    fun connect(host: String, port: Int, preferTls: Boolean) {
        viewModelScope.launch {
            val res = coordinator.connectToTv(host, port, preferTls)
            if (res is AdbOutcome.Failure) {
                _actionBanner.value = res.error.userMessage
            } else if (res is AdbOutcome.Success) {
                _actionBanner.value = "Connected to ${res.value.manufacturer} ${res.value.model}"
            }
        }
    }

    fun pairAndConnect(host: String, pairingPort: Int, pairingCode: String, connectPort: Int?) {
        viewModelScope.launch {
            val pairOutcome = coordinator.pairWirelessTv(host, pairingPort, pairingCode)
            when (pairOutcome) {
                is AdbOutcome.Failure -> _actionBanner.value = "${pairOutcome.error.userMessage} ${pairOutcome.error.remediation}"
                is AdbOutcome.Success -> {
                    _actionBanner.value = "Wireless pairing succeeded!"
                    if (connectPort != null && connectPort in 1..65535) {
                        connect(host, connectPort, preferTls = true)
                    }
                }
            }
        }
    }

    fun probeTarget(host: String, port: Int) {
        viewModelScope.launch {
            val ok = discoveryRepository.probeAddress(host, port)
            _actionBanner.value = if (ok) {
                "Port $port on $host responded to TCP reachability probe."
            } else {
                "No response on $host:$port. Confirm Debugging is enabled on the TV."
            }
        }
    }

    fun reconnectSaved(device: SavedTvDevice) {
        viewModelScope.launch {
            val res = coordinator.reconnectSaved(device)
            if (res is AdbOutcome.Failure) {
                _actionBanner.value = res.error.userMessage
            }
        }
    }

    fun refreshTelemetry() {
        viewModelScope.launch {
            val res = coordinator.refreshDeviceAndInventory()
            if (res is AdbOutcome.Failure) {
                _actionBanner.value = res.error.userMessage
            }
        }
    }

    fun disconnect() {
        viewModelScope.launch {
            coordinator.disconnect()
            _actionBanner.value = "Disconnected from TV."
        }
    }

    fun runAnalyzer() {
        viewModelScope.launch {
            val res = coordinator.runSmartAnalysis()
            if (res is AdbOutcome.Failure) {
                _actionBanner.value = res.error.userMessage
            }
        }
    }

    fun buildPlan(selectedFindings: List<AnalyzerFinding>) {
        coordinator.buildCleanupPlanFromFindings(selectedFindings)
    }

    fun togglePlanItem(packageName: String) {
        coordinator.togglePlanItem(packageName)
    }

    fun executePlan(plan: CleanupPlan) {
        coordinator.startCleanupExecution(plan)
    }

    fun cancelExecution() {
        coordinator.cancelCleanupExecution()
    }

    fun executeSinglePackageOp(pkg: TvPackageInfo, op: OperationType) {
        viewModelScope.launch {
            val res = coordinator.executeSinglePackageOperation(pkg, op)
            _actionBanner.value = when (res) {
                is AdbOutcome.Success -> res.value
                is AdbOutcome.Failure -> "${res.error.userMessage} (${res.error.remediation})"
            }
        }
    }

    fun executeBatchPackages(pkgs: List<TvPackageInfo>, op: OperationType) {
        viewModelScope.launch {
            var ok = 0
            for (pkg in pkgs) {
                val res = coordinator.executeSinglePackageOperation(pkg, op)
                if (res is AdbOutcome.Success) ok++
            }
            _actionBanner.value = "${op.label}: succeeded on $ok/${pkgs.size} selected apps."
        }
    }

    fun loadPackageDetails(packageName: String) {
        viewModelScope.launch {
            coordinator.fetchPackageDetails(packageName)
        }
    }

    fun createRestorePoint() {
        viewModelScope.launch {
            val res = coordinator.createManualRestorePoint()
            _actionBanner.value = when (res) {
                is AdbOutcome.Success -> "Restore point saved locally."
                is AdbOutcome.Failure -> res.error.userMessage
            }
        }
    }

    fun restorePoint(pointId: String, singlePackage: String? = null) {
        viewModelScope.launch {
            val res = coordinator.restorePoint(pointId, singlePackage)
            _actionBanner.value = when (res) {
                is AdbOutcome.Success -> res.value
                is AdbOutcome.Failure -> res.error.userMessage
            }
        }
    }

    fun restoreAllLatest() {
        viewModelScope.launch {
            val latest = restorePoints.value.firstOrNull()
            if (latest == null) {
                _actionBanner.value = "No saved restore points found."
            } else {
                restorePoint(latest.id, null)
            }
        }
    }

    fun importRecoveryJson(rawJson: String) {
        viewModelScope.launch {
            val res = coordinator.importRecoveryBundle(rawJson)
            _actionBanner.value = when (res) {
                is AdbOutcome.Success -> "Imported ${res.value} restore point(s)."
                is AdbOutcome.Failure -> res.error.userMessage
            }
        }
    }

    fun installLauncherApk(uri: Uri) {
        viewModelScope.launch {
            _actionBanner.value = "Streaming APK to TV (user 0)..."
            val res = coordinator.installUserSelectedApk(uri)
            _actionBanner.value = when (res) {
                is AdbOutcome.Success -> res.value
                is AdbOutcome.Failure -> "${res.error.userMessage} ${res.error.remediation}"
            }
        }
    }

    fun setDefaultLauncher(component: String) {
        viewModelScope.launch {
            val res = coordinator.setDefaultLauncher(component)
            _actionBanner.value = when (res) {
                is AdbOutcome.Success -> res.value
                is AdbOutcome.Failure -> "${res.error.userMessage} ${res.error.remediation}"
            }
        }
    }

    fun previewLauncherConfig(config: TvLauncherConfig) {
        _draftLauncherConfig.value = config.sanitized()
    }

    fun revertLauncherDraft() {
        _draftLauncherConfig.value = null
        _actionBanner.value = "Reverted to saved TVORA Home configuration."
    }

    fun applyLauncherDraft(syncToTv: Boolean = true) {
        val target = (_draftLauncherConfig.value ?: preferences.value.launcherConfig).sanitized()
        viewModelScope.launch {
            coordinator.preferencesStore.setLauncherConfig(target)
            _draftLauncherConfig.value = null
            if (syncToTv && connectionState.value is ConnectionUiState.Connected) {
                val res = coordinator.syncLauncherCustomization(target)
                _actionBanner.value = when (res) {
                    is AdbOutcome.Success -> res.value
                    is AdbOutcome.Failure -> "${res.error.userMessage} (${res.error.remediation})"
                }
            } else {
                _actionBanner.value = "Applied ${target.themeName} (${target.layoutStyle.title})."
            }
        }
    }

    fun resetLauncherToDefault() {
        viewModelScope.launch {
            val clean = TvLauncherConfig.defaultObsidianCinema()
            _draftLauncherConfig.value = null
            coordinator.preferencesStore.setLauncherConfig(clean)
            if (connectionState.value is ConnectionUiState.Connected) {
                coordinator.syncLauncherCustomization(clean)
            }
            _actionBanner.value = "Restored Obsidian Cinema default configuration."
        }
    }

    fun saveCustomTheme(name: String) {
        val cleanName = name.trim().take(40)
        if (cleanName.isEmpty()) return
        viewModelScope.launch {
            val currentCfg = (_draftLauncherConfig.value ?: preferences.value.launcherConfig)
                .copy(themeName = cleanName, customWallpaperUri = null)
                .sanitized()
            val entry = CustomLauncherTheme(
                id = "custom_${System.currentTimeMillis()}",
                name = cleanName,
                updatedAtMillis = System.currentTimeMillis(),
                config = currentCfg
            )
            val updated = (listOf(entry) + preferences.value.customThemes).take(24)
            coordinator.preferencesStore.setCustomThemes(updated)
            _actionBanner.value = "Saved custom theme '$cleanName'."
        }
    }

    fun applySavedCustomTheme(custom: CustomLauncherTheme) {
        _draftLauncherConfig.value = custom.config.copy(themeName = custom.name).sanitized()
        _actionBanner.value = "Loaded '${custom.name}' into preview. Tap Apply to save."
    }

    fun renameCustomTheme(id: String, newName: String) {
        val cleanName = newName.trim().take(40)
        if (cleanName.isEmpty()) return
        viewModelScope.launch {
            val updated = preferences.value.customThemes.map {
                if (it.id == id) it.copy(name = cleanName, config = it.config.copy(themeName = cleanName)) else it
            }
            coordinator.preferencesStore.setCustomThemes(updated)
            _actionBanner.value = "Renamed custom theme to '$cleanName'."
        }
    }

    fun duplicateCustomTheme(id: String) {
        viewModelScope.launch {
            val source = preferences.value.customThemes.firstOrNull { it.id == id } ?: return@launch
            val copyName = "${source.name.take(33)} Copy"
            val copy = source.copy(
                id = "custom_${System.currentTimeMillis()}",
                name = copyName,
                updatedAtMillis = System.currentTimeMillis(),
                config = source.config.copy(themeName = copyName)
            )
            coordinator.preferencesStore.setCustomThemes((listOf(copy) + preferences.value.customThemes).take(24))
            _actionBanner.value = "Duplicated '$copyName'."
        }
    }

    fun deleteCustomTheme(id: String) {
        viewModelScope.launch {
            val updated = preferences.value.customThemes.filterNot { it.id == id }
            coordinator.preferencesStore.setCustomThemes(updated)
            _actionBanner.value = "Removed custom theme."
        }
    }

    fun importCustomThemeJson(rawJson: String) {
        viewModelScope.launch {
            val res = TvLauncherThemeCodec.importThemeJson(rawJson)
            res.onSuccess { imported ->
                val updated = (listOf(imported) + preferences.value.customThemes).take(24)
                coordinator.preferencesStore.setCustomThemes(updated)
                _draftLauncherConfig.value = imported.config
                _actionBanner.value = "Imported '${imported.name}' into preview."
            }.onFailure { err ->
                _actionBanner.value = "Could not import theme JSON: ${err.message ?: "Invalid format"}"
            }
        }
    }

    fun exportDraftThemeJson(): String {
        val cfg = _draftLauncherConfig.value ?: preferences.value.launcherConfig
        return TvLauncherThemeCodec.exportThemeJson(cfg.themeName, cfg)
    }

    fun setLocalPreviewPhoto(uri: Uri) {
        viewModelScope.launch {
            val path = withContext(Dispatchers.IO) {
                runCatching {
                    val resolver = appContext.contentResolver
                    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
                    if (opts.outWidth <= 0 || opts.outHeight <= 0) return@runCatching null
                    var sample = 1
                    while (opts.outWidth / sample > 1920 || opts.outHeight / sample > 1080) sample *= 2
                    val bmp = resolver.openInputStream(uri)?.use {
                        BitmapFactory.decodeStream(
                            it,
                            null,
                            BitmapFactory.Options().apply {
                                inSampleSize = sample
                                inPreferredConfig = Bitmap.Config.RGB_565
                            }
                        )
                    } ?: return@runCatching null
                    val out = File(appContext.filesDir, "studio_preview_photo.jpg")
                    FileOutputStream(out).use { fos -> bmp.compress(Bitmap.CompressFormat.JPEG, 86, fos) }
                    bmp.recycle()
                    out.absolutePath
                }.getOrNull()
            }
            if (path != null) {
                val base = _draftLauncherConfig.value ?: preferences.value.launcherConfig
                _draftLauncherConfig.value = base.copy(customWallpaperUri = path).sanitized()
                _actionBanner.value = "Loaded custom local photo into Studio preview."
            } else {
                _actionBanner.value = "Unable to decode selected image file."
            }
        }
    }

    fun updateLauncherConfig(config: TvLauncherConfig) {
        previewLauncherConfig(config)
    }

    fun syncLauncherConfigToTv(config: TvLauncherConfig) {
        viewModelScope.launch {
            _actionBanner.value = "Syncing TVORA Home customization..."
            _draftLauncherConfig.value = null
            val res = coordinator.syncLauncherCustomization(config)
            _actionBanner.value = when (res) {
                is AdbOutcome.Success -> res.value
                is AdbOutcome.Failure -> "${res.error.userMessage} ${res.error.remediation}"
            }
        }
    }

    fun deployTvoraHome(config: TvLauncherConfig, setAsDefault: Boolean) {
        viewModelScope.launch {
            _actionBanner.value = "Installing TVORA Home onto TV..."
            _draftLauncherConfig.value = null
            val res = coordinator.deployBundledTvoraLauncher(config, setAsDefault)
            _actionBanner.value = when (res) {
                is AdbOutcome.Success -> res.value
                is AdbOutcome.Failure -> "${res.error.userMessage} ${res.error.remediation}"
            }
        }
    }

    fun verifyLauncherReboot() {
        viewModelScope.launch {
            val res = coordinator.verifyLauncherSurvivedRestart()
            _actionBanner.value = when (res) {
                is AdbOutcome.Success -> res.value
                is AdbOutcome.Failure -> res.error.userMessage
            }
        }
    }

    fun openTvSettings(action: String) {
        viewModelScope.launch {
            val res = coordinator.openTvSettingsPage(action)
            if (res is AdbOutcome.Failure) {
                _actionBanner.value = res.error.userMessage
            } else if (res is AdbOutcome.Success) {
                _actionBanner.value = res.value
            }
        }
    }

    fun runDiagnostics() {
        viewModelScope.launch {
            _diagnosticReport.value = coordinator.runDiagnosticsSuite()
        }
    }

    fun updateSavedDevice(id: String, alias: String, notes: String) {
        viewModelScope.launch {
            coordinator.updateSavedDevice(id, alias, notes)
            _actionBanner.value = "Device profile updated."
        }
    }

    fun removeSavedDevice(id: String) {
        viewModelScope.launch {
            coordinator.removeSavedDevice(id)
            _actionBanner.value = "Saved device removed."
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { coordinator.preferencesStore.setThemeMode(mode) }
    }

    fun setLanguageTag(tag: String) {
        viewModelScope.launch { coordinator.preferencesStore.setLanguageTag(tag) }
    }

    fun setHaptics(enabled: Boolean) {
        viewModelScope.launch { coordinator.preferencesStore.setHapticFeedback(enabled) }
    }

    fun setRedactDiagnostics(redact: Boolean) {
        viewModelScope.launch { coordinator.preferencesStore.setRedactDiagnostics(redact) }
    }

    fun setConservativeMode(enabled: Boolean) {
        viewModelScope.launch { coordinator.preferencesStore.setConservativeMode(enabled) }
    }

    fun rotateAdbKeys() {
        viewModelScope.launch {
            val material = keyStoreProvider.rotateKeyPair()
            _keyFingerprint.value = material.fingerprintSha256
            _actionBanner.value = "Rotated ADB RSA keypair in Android Keystore. Re-authorize TVs on next connect."
        }
    }

    fun refreshKeyFingerprint() {
        viewModelScope.launch {
            _keyFingerprint.value = runCatching { keyStoreProvider.getPublicKeyFingerprintSha256() }
                .getOrElse { err -> "Unavailable (${err.javaClass.simpleName})" }
        }
    }

    fun deleteAllLocalData() {
        viewModelScope.launch {
            coordinator.deleteAllLocalData()
            _keyFingerprint.value = "Cleared"
            _diagnosticReport.value = null
            _actionBanner.value = "All local TVORA data and keys deleted."
        }
    }
}

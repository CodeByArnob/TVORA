package com.codebyarnob.tvora.launcher

import androidx.activity.compose.BackHandler
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.drawable.BitmapDrawable
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.runtime.produceState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderDelete
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.codebyarnob.tvora.core.analyzer.scan.TvScanEngine
import com.codebyarnob.tvora.core.model.CleanupActionKind
import com.codebyarnob.tvora.core.model.CleanupItemStatus
import com.codebyarnob.tvora.core.model.FullScanResult
import com.codebyarnob.tvora.core.model.LargeFileEntry
import com.codebyarnob.tvora.core.model.LocalCleanupQueueItem
import com.codebyarnob.tvora.core.model.PackageSafetyTier
import com.codebyarnob.tvora.core.model.PackageScanResult
import com.codebyarnob.tvora.core.model.ScanProgress
import com.codebyarnob.tvora.core.model.ScanStage
import com.codebyarnob.tvora.core.model.ScanStageState
import com.codebyarnob.tvora.core.model.ScanStageStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private val TvEmerald = Color(0xFF14E096)
private val TvCyan = Color(0xFF26D0CE)
private val TvAmber = Color(0xFFF5A524)
private val TvCritical = Color(0xFFF45866)

@Composable
internal fun TvLiquidGlassBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    accentRim: Color? = null,
    elevated: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val fill = Brush.linearGradient(
        colorStops = arrayOf(
            0.00f to Color(if (elevated) 0xEB1A2636 else 0xD6151F2C),
            0.50f to Color(if (elevated) 0xE2111924 else 0xCC0F1620),
            1.00f to Color(if (elevated) 0xEB0A0F16 else 0xDA0A0E14)
        )
    )
    val rim = if (accentRim != null) {
        Brush.linearGradient(
            listOf(accentRim.copy(alpha = 0.88f), Color(0x66FFFFFF), accentRim.copy(alpha = 0.22f))
        )
    } else {
        Brush.linearGradient(
            listOf(Color(0x62FFFFFF), Color(0x28FFFFFF), Color(0x14FFFFFF))
        )
    }
    Box(
        modifier = modifier
            .clip(shape)
            .background(fill, shape)
            .border(if (elevated) 1.25.dp else 1.dp, rim, shape)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (elevated) 68.dp else 44.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0x20FFFFFF), Color.Transparent)
                    )
                )
        )
        content()
    }
}

@Composable
fun TvOptimizationHubOverlay(
    accent: Color,
    reducedMotion: Boolean,
    systemStrip: TvSystemStrip?,
    onLaunchApp: (String) -> Unit,
    onOpenAppInfo: (String) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val protectedPackages by TvOptimizationStore.protectedPackages.collectAsState()
    val history by TvOptimizationStore.history.collectAsState()

    val screenCfg = LocalConfiguration.current
    val tvScale = if (screenCfg.screenWidthDp >= 1200) 1.05f else 1f

    val scanEngine = remember(context) { TvScanEngine(TvLocalScanDataSource(context)) }
    var scanJob by remember { mutableStateOf<Job?>(null) }
    var isScanning by remember { mutableStateOf(false) }
    var isPaused by remember { mutableStateOf(false) }
    var scanProgress by remember { mutableStateOf<ScanProgress?>(null) }
    var scanResult by remember { mutableStateOf<FullScanResult?>(null) }
    var scanError by remember { mutableStateOf<String?>(null) }

    var activeTab by remember { mutableIntStateOf(0) } // 0=Scan, 1=Packages, 2=Storage, 3=Cleanup, 4=Protection
    var selectedPkgNames by remember { mutableStateOf<Set<String>>(emptySet()) }
    var selectedFilePaths by remember { mutableStateOf<Set<String>>(emptySet()) }
    var selectedEmptyDirs by remember { mutableStateOf<Set<String>>(emptySet()) }
    var inspectPkg by remember { mutableStateOf<PackageScanResult?>(null) }

    var cleanupQueue by remember { mutableStateOf<List<LocalCleanupQueueItem>>(emptyList()) }
    var isExecutingCleanup by remember { mutableStateOf(false) }
    var cancelCleanupRequested by remember { mutableStateOf(false) }
    var showConfirmExecuteModal by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        TvOptimizationStore.load(context)
    }

    val lifecycleOwner = context as? LifecycleOwner
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE,
                Lifecycle.Event.ON_STOP -> {
                    if (isScanning) isPaused = true
                }
                Lifecycle.Event.ON_RESUME -> {
                    if (cleanupQueue.any { it.status == CleanupItemStatus.REQUIRES_CONFIRMATION }) {
                        cleanupQueue = cleanupQueue.map { TvSafeCleanupExecutor.verifyPendingItem(context, it) }
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner?.lifecycle?.addObserver(observer)
        onDispose {
            lifecycleOwner?.lifecycle?.removeObserver(observer)
            scanJob?.cancel()
            scanJob = null
            isScanning = false
        }
    }

    fun startScan() {
        if (isScanning) return
        scanError = null
        isPaused = false
        scanProgress = null
        scanResult = null
        selectedPkgNames = emptySet()
        selectedFilePaths = emptySet()
        selectedEmptyDirs = emptySet()
        isScanning = true
        activeTab = 0
        scanJob = scope.launch {
            runCatching {
                scanEngine.scan(
                    protectedPackages = TvOptimizationStore.protectedPackages.value,
                    isPausedProvider = { isPaused }
                ).collect { p ->
                    scanProgress = p
                }
                scanResult = scanEngine.lastResult
                if (scanEngine.lastResult != null) {
                    activeTab = 1
                }
            }.onFailure { err ->
                if (err !is CancellationException) {
                    scanError = err.message ?: "Scan interrupted"
                }
            }
            isScanning = false
        }
    }

    fun cancelScan() {
        isPaused = false
        scanJob?.cancel()
        scanJob = null
        isScanning = false
    }

    fun buildQueueFromSelection(): List<LocalCleanupQueueItem> {
        val result = scanResult ?: return emptyList()
        val pkgItems = result.packages
            .filter { it.packageName in selectedPkgNames && it.packageName !in protectedPackages }
            .map { pkg ->
                val action = if (pkg.canUninstall && !pkg.isSystemApp) {
                    CleanupActionKind.UNINSTALL_USER_APP
                } else {
                    CleanupActionKind.OPEN_APP_INFO
                }
                LocalCleanupQueueItem(
                    id = "pkg_${pkg.packageName}",
                    title = pkg.appLabel,
                    subtitle = pkg.packageName,
                    actionKind = action,
                    packageName = pkg.packageName,
                    estimatedBytes = pkg.estimatedApkBytes,
                    isReversible = pkg.isReversible,
                    riskWarning = pkg.potentialConsequences,
                    tier = pkg.tier
                )
            }
        val allFiles = (result.storage.tempFiles +
            result.storage.largeFiles +
            result.storage.duplicateFileGroups.flatMap { it.files.drop(1) })
            .distinctBy { it.path }
        val fileItems = allFiles
            .filter { it.path in selectedFilePaths }
            .map { file ->
                LocalCleanupQueueItem(
                    id = "file_${file.path.hashCode()}",
                    title = file.name,
                    subtitle = file.path,
                    actionKind = CleanupActionKind.DELETE_ACCESSIBLE_FILE,
                    filePath = file.path,
                    estimatedBytes = file.sizeBytes,
                    isReversible = false,
                    riskWarning = "Deleting files from shared storage is permanent (${file.category}).",
                    tier = PackageSafetyTier.CAUTION
                )
            }
        val dirItems = result.storage.emptyDirectoryPaths
            .filter { it in selectedEmptyDirs }
            .map { path ->
                LocalCleanupQueueItem(
                    id = "dir_${path.hashCode()}",
                    title = path.substringAfterLast('/').ifBlank { path },
                    subtitle = path,
                    actionKind = CleanupActionKind.REMOVE_EMPTY_DIR,
                    filePath = path,
                    estimatedBytes = 0L,
                    isReversible = false,
                    riskWarning = "Removes verified empty folder.",
                    tier = PackageSafetyTier.SAFE_TO_REVIEW
                )
            }
        return pkgItems + fileItems + dirItems
    }

    fun runCleanupQueue() {
        val initial = cleanupQueue.ifEmpty { buildQueueFromSelection() }
        if (initial.isEmpty() || isExecutingCleanup) return
        cleanupQueue = initial
        isExecutingCleanup = true
        cancelCleanupRequested = false
        scope.launch {
            val working = initial.toMutableList()
            for (idx in working.indices) {
                if (cancelCleanupRequested) break
                working[idx] = working[idx].copy(status = CleanupItemStatus.PROCESSING, detail = "Running...")
                cleanupQueue = working.toList()
                delay(120)
                val updated = TvSafeCleanupExecutor.executeItem(context, working[idx])
                working[idx] = updated
                cleanupQueue = working.toList()
                TvOptimizationStore.appendHistory(
                    context,
                    TvCleanupHistoryRecord(
                        id = UUID.randomUUID().toString(),
                        timestampMs = System.currentTimeMillis(),
                        title = updated.title,
                        packageName = updated.packageName,
                        actionLabel = updated.actionKind.label,
                        statusLabel = updated.status.label,
                        detail = updated.detail,
                        reversible = updated.isReversible
                    )
                )
            }
            isExecutingCleanup = false
        }
    }

    BackHandler {
        when {
            inspectPkg != null -> inspectPkg = null
            isScanning -> cancelScan()
            else -> onClose()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFA05080C))
            .safeDrawingPadding()
            .padding(horizontal = (32 * tvScale).dp, vertical = 18.dp)
    ) {
        // Subtle ambient OLED emerald & cyan field
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(TvEmerald.copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(size.width * 0.15f, size.height * 0.18f),
                    radius = size.maxDimension * 0.55f
                )
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(TvCyan.copy(alpha = 0.10f), Color.Transparent),
                    center = Offset(size.width * 0.88f, size.height * 0.82f),
                    radius = size.maxDimension * 0.5f
                )
            )
        }

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top TV Header Bar (Row 1: Title + Back pill, Row 2: Horizontal D-pad Tab Bar)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(TvEmerald.copy(alpha = 0.18f))
                                .border(1.dp, TvEmerald.copy(alpha = 0.55f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.CleaningServices, contentDescription = null, tint = TvEmerald, modifier = Modifier.size(20.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "TVORA Optimizer & Debloat Engine",
                                color = Color.White,
                                fontSize = (20 * tvScale).sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = systemStrip?.formatSummary() ?: "Safe Android TV cleanup, inspection, protection & recovery",
                                color = Color(0xFFA9B7C6),
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    TvActionPill(
                        label = "Back to Home",
                        iconOnly = false,
                        icon = Icons.Rounded.Close,
                        accent = accent,
                        glassStyle = com.codebyarnob.tvora.core.model.LauncherGlassStyle.LIQUID_FROST,
                        reducedMotion = reducedMotion,
                        onClick = onClose
                    )
                }

                val queueCount = selectedPkgNames.size + selectedFilePaths.size + selectedEmptyDirs.size
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        TvHubTabPill(
                            label = "1. System Scan",
                            selected = activeTab == 0,
                            accent = TvEmerald,
                            reducedMotion = reducedMotion,
                            onClick = { activeTab = 0 }
                        )
                    }
                    item {
                        TvHubTabPill(
                            label = "2. Apps & Review (${scanResult?.packages?.size ?: 0})",
                            selected = activeTab == 1,
                            accent = TvEmerald,
                            reducedMotion = reducedMotion,
                            onClick = { activeTab = 1 }
                        )
                    }
                    item {
                        TvHubTabPill(
                            label = "3. Storage & Files",
                            selected = activeTab == 2,
                            accent = TvEmerald,
                            reducedMotion = reducedMotion,
                            onClick = { activeTab = 2 }
                        )
                    }
                    item {
                        TvHubTabPill(
                            label = "4. Cleanup Queue ($queueCount)",
                            selected = activeTab == 3,
                            accent = TvEmerald,
                            reducedMotion = reducedMotion,
                            onClick = {
                                cleanupQueue = buildQueueFromSelection()
                                activeTab = 3
                            }
                        )
                    }
                    item {
                        TvHubTabPill(
                            label = "5. Protection & Recovery",
                            selected = activeTab == 4,
                            accent = TvEmerald,
                            reducedMotion = reducedMotion,
                            onClick = { activeTab = 4 }
                        )
                    }
                }
            }

            // Tab Content
            Box(modifier = Modifier.weight(1f)) {
                when (activeTab) {
                    0 -> TvScanOverviewAndRadarPane(
                        isScanning = isScanning,
                        isPaused = isPaused,
                        progress = scanProgress,
                        result = scanResult,
                        error = scanError,
                        protectedCount = protectedPackages.size,
                        reducedMotion = reducedMotion,
                        onStartScan = ::startScan,
                        onTogglePause = { isPaused = !isPaused },
                        onCancelScan = ::cancelScan,
                        onOpenResults = { activeTab = 1 }
                    )

                    1 -> TvPackageResultsPane(
                        result = scanResult,
                        selectedPkgNames = selectedPkgNames,
                        protectedPackages = protectedPackages,
                        onStartScan = ::startScan,
                        onToggleSelect = { pkg ->
                            if (pkg in protectedPackages) return@TvPackageResultsPane
                            selectedPkgNames = if (pkg in selectedPkgNames) selectedPkgNames - pkg else selectedPkgNames + pkg
                        },
                        onSelectEligible = {
                            val eligible = scanResult?.safeToReview
                                ?.filter { it.packageName !in protectedPackages && (it.canUninstall || it.canDisable) }
                                ?.map { it.packageName }
                                ?.toSet()
                                .orEmpty()
                            selectedPkgNames = selectedPkgNames + eligible
                        },
                        onClearSelection = { selectedPkgNames = emptySet() },
                        onInspectPackage = { inspectPkg = it },
                        onReviewCleanup = {
                            cleanupQueue = buildQueueFromSelection()
                            activeTab = 3
                        }
                    )

                    2 -> TvStoragePane(
                        result = scanResult,
                        selectedFilePaths = selectedFilePaths,
                        selectedEmptyDirs = selectedEmptyDirs,
                        onStartScan = ::startScan,
                        onToggleFile = { path ->
                            selectedFilePaths = if (path in selectedFilePaths) selectedFilePaths - path else selectedFilePaths + path
                        },
                        onToggleEmptyDir = { path ->
                            selectedEmptyDirs = if (path in selectedEmptyDirs) selectedEmptyDirs - path else selectedEmptyDirs + path
                        },
                        onClearOwnCache = {
                            val item = LocalCleanupQueueItem(
                                id = "own_cache_now",
                                title = "TVORA Own Cache",
                                subtitle = context.cacheDir.absolutePath,
                                actionKind = CleanupActionKind.CLEAR_OWN_CACHE
                            )
                            val done = TvSafeCleanupExecutor.executeItem(context, item)
                            TvOptimizationStore.appendHistory(
                                context,
                                TvCleanupHistoryRecord(
                                    id = UUID.randomUUID().toString(),
                                    timestampMs = System.currentTimeMillis(),
                                    title = done.title,
                                    packageName = null,
                                    actionLabel = done.actionKind.label,
                                    statusLabel = done.status.label,
                                    detail = done.detail,
                                    reversible = true
                                )
                            )
                            startScan()
                        }
                    )

                    3 -> TvCleanupExecutionPane(
                        queue = cleanupQueue.ifEmpty { buildQueueFromSelection() },
                        isExecuting = isExecutingCleanup,
                        onExecute = {
                            val activeQ = cleanupQueue.ifEmpty { buildQueueFromSelection() }
                            if (activeQ.any { !it.isReversible }) {
                                showConfirmExecuteModal = true
                            } else {
                                runCleanupQueue()
                            }
                        },
                        onCancel = { cancelCleanupRequested = true },
                        onOpenApps = { activeTab = 1 }
                    )

                    4 -> TvProtectionAndRecoveryPane(
                        result = scanResult,
                        protectedPackages = protectedPackages,
                        history = history,
                        onToggleProtect = { TvOptimizationStore.toggleProtected(context, it) },
                        onOpenAppInfo = onOpenAppInfo
                    )
                }
            }
        }

            inspectPkg?.let { pkg ->
                val isProt = pkg.packageName in protectedPackages
                TvPackageInspectorModal(
                    pkg = pkg,
                    isSelected = pkg.packageName in selectedPkgNames,
                    isProtected = isProt,
                    onToggleSelect = {
                        if (!isProt && pkg.tier != PackageSafetyTier.SYSTEM_CRITICAL && pkg.tier != PackageSafetyTier.UNKNOWN) {
                            selectedPkgNames = if (pkg.packageName in selectedPkgNames) {
                                selectedPkgNames - pkg.packageName
                            } else {
                                selectedPkgNames + pkg.packageName
                            }
                        }
                    },
                    onToggleProtect = {
                        val nowProt = TvOptimizationStore.toggleProtected(context, pkg.packageName)
                        if (nowProt) selectedPkgNames = selectedPkgNames - pkg.packageName
                    },
                    onLaunchApp = {
                        inspectPkg = null
                        onLaunchApp(pkg.packageName)
                    },
                    onOpenAppInfo = {
                        onOpenAppInfo(pkg.packageName)
                    },
                    onUninstallUserApp = {
                        val res = TvSafeCleanupExecutor.executeItem(
                            context,
                            LocalCleanupQueueItem(
                                id = "direct_${pkg.packageName}",
                                title = pkg.appLabel,
                                subtitle = pkg.packageName,
                                actionKind = CleanupActionKind.UNINSTALL_USER_APP,
                                packageName = pkg.packageName,
                                tier = pkg.tier
                            )
                        )
                        TvOptimizationStore.appendHistory(
                            context,
                            TvCleanupHistoryRecord(
                                id = UUID.randomUUID().toString(),
                                timestampMs = System.currentTimeMillis(),
                                title = pkg.appLabel,
                                packageName = pkg.packageName,
                                actionLabel = "Uninstall Request",
                                statusLabel = res.status.label,
                                detail = res.detail,
                                reversible = false
                            )
                        )
                        inspectPkg = null
                    },
                    onClose = { inspectPkg = null }
                )
            }

            if (showConfirmExecuteModal) {
                val activeQ = cleanupQueue.ifEmpty { buildQueueFromSelection() }
                val irreversibleCount = activeQ.count { !it.isReversible }
                val estimatedBytes = activeQ.sumOf { it.estimatedBytes }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.72f))
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                            showConfirmExecuteModal = false
                        },
                    contentAlignment = Alignment.Center
                ) {
                    TvLiquidGlassBox(
                        modifier = Modifier
                            .width(600.dp)
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
                        accentRim = TvAmber,
                        elevated = true
                    ) {
                        Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Rounded.WarningAmber, null, tint = TvAmber)
                                Text("Confirm Permanent Actions", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                text = "$irreversibleCount of ${activeQ.size} selected item(s) are permanent (app uninstalls or direct file deletions)" +
                                    if (estimatedBytes > 0L) " totaling ${TvScanEngine.formatBytes(estimatedBytes)}." else ".",
                                color = Color(0xFFD6E0EA),
                                fontSize = 14.sp
                            )
                            Text(
                                text = "System-critical and unknown apps stay locked. User app uninstalls open Android's system dialog for final approval.",
                                color = Color(0xFF9FB0C2),
                                fontSize = 13.sp
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                OutlinedButton(
                                    onClick = { showConfirmExecuteModal = false },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Cancel", color = Color.White)
                                }
                                Button(
                                    onClick = {
                                        showConfirmExecuteModal = false
                                        runCleanupQueue()
                                    },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = TvEmerald, contentColor = Color(0xFF032117))
                                ) {
                                    Text("Confirm & Execute", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
    }
}

@Composable
private fun TvHubTabPill(
    label: String,
    selected: Boolean,
    accent: Color,
    reducedMotion: Boolean,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (focused && !reducedMotion) 1.06f else 1f,
        animationSpec = if (reducedMotion) snap() else spring(),
        label = "tv_tab_scale"
    )
    val shape = RoundedCornerShape(50)
    Surface(
        modifier = Modifier
            .scale(scale)
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick),
        color = when {
            focused -> accent
            selected -> accent.copy(alpha = 0.24f)
            else -> Color(0x28FFFFFF)
        },
        border = BorderStroke(
            width = if (focused) 1.5.dp else 1.dp,
            color = when {
                focused -> Color.White
                selected -> accent.copy(alpha = 0.7f)
                else -> Color(0x38FFFFFF)
            }
        ),
        shape = shape
    ) {
        Text(
            text = label,
            color = if (focused) Color(0xFF04140D) else Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun TvScanOverviewAndRadarPane(
    isScanning: Boolean,
    isPaused: Boolean,
    progress: ScanProgress?,
    result: FullScanResult?,
    error: String?,
    protectedCount: Int,
    reducedMotion: Boolean,
    onStartScan: () -> Unit,
    onTogglePause: () -> Unit,
    onCancelScan: () -> Unit,
    onOpenResults: () -> Unit
) {
    if (isScanning || progress != null && result == null && error == null) {
        val active = progress ?: ScanProgress(ScanStage.INIT, isIndeterminate = true)
        val animateRadar = isScanning && !isPaused && !reducedMotion
        val transition = rememberInfiniteTransition(label = "tv_radar_anim")
        val sweep by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Restart),
            label = "tv_radar_sweep"
        )
        val pulse by transition.animateFloat(
            initialValue = 0.88f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(tween(1500, easing = EaseInOutSine), RepeatMode.Reverse),
            label = "tv_radar_pulse"
        )

        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Left 16:9 radar visualization card
            TvLiquidGlassBox(
                modifier = Modifier
                    .weight(0.45f)
                    .fillMaxHeight(),
                accentRim = TvEmerald,
                elevated = true
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isPaused) "PAUSED" else active.stage.label.uppercase(Locale.US),
                            color = if (isPaused) TvAmber else TvEmerald,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.1.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (active.isIndeterminate) "Measuring..." else "${(active.percentComplete * 100).toInt()}%",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    Box(modifier = Modifier.size(172.dp), contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val maxR = size.minDimension / 2f - 8.dp.toPx()
                            listOf(0.32f, 0.56f, 0.78f, 1.0f).forEachIndexed { idx, frac ->
                                val sc = if (animateRadar && idx >= 2) pulse else 1f
                                drawCircle(
                                    color = if (idx == 3) TvEmerald.copy(alpha = 0.45f) else TvCyan.copy(alpha = 0.22f),
                                    radius = maxR * frac * sc,
                                    center = center,
                                    style = Stroke(width = if (idx == 3) 2.2.dp.toPx() else 1.2.dp.toPx())
                                )
                            }
                            if (animateRadar) {
                                rotate(degrees = sweep, pivot = center) {
                                    drawArc(
                                        brush = Brush.sweepGradient(
                                            0.0f to Color.Transparent,
                                            0.72f to Color.Transparent,
                                            0.93f to TvEmerald.copy(alpha = 0.30f),
                                            1.0f to TvEmerald.copy(alpha = 0.78f)
                                        ),
                                        startAngle = 0f,
                                        sweepAngle = 360f,
                                        useCenter = true,
                                        topLeft = Offset(center.x - maxR, center.y - maxR),
                                        size = Size(maxR * 2f, maxR * 2f)
                                    )
                                    drawLine(
                                        brush = Brush.linearGradient(listOf(TvEmerald, TvCyan)),
                                        start = center,
                                        end = Offset(center.x + maxR, center.y),
                                        strokeWidth = 2.8.dp.toPx(),
                                        cap = StrokeCap.Round
                                    )
                                }
                            }
                            drawCircle(
                                color = TvEmerald.copy(alpha = if (animateRadar) 0.95f else 0.5f),
                                radius = 9.dp.toPx(),
                                center = center
                            )
                        }
                    }

                    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        LinearProgressIndicator(
                            progress = { active.percentComplete.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = TvEmerald,
                            trackColor = Color(0x28FFFFFF)
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                text = "Packages: ${active.packagesScanned}/${active.totalPackages}",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = String.format(Locale.US, "Time: %.1fs", active.elapsedMs / 1000.0),
                                color = TvCyan,
                                fontSize = 14.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        if (active.currentPackageName.isNotBlank()) {
                            Text(
                                text = active.currentPackageName,
                                color = Color(0xFF9FB0C2),
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = onTogglePause,
                                modifier = Modifier.weight(1f).height(42.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isPaused) "Resume" else "Pause", color = Color.White, maxLines = 1)
                            }
                            Button(
                                onClick = onCancelScan,
                                modifier = Modifier.weight(1f).height(42.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0x40F45866), contentColor = TvCritical)
                            ) {
                                Icon(Icons.Rounded.Close, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Cancel", maxLines = 1)
                            }
                        }
                    }
                }
            }

            // Right 10-stage inspection pipeline list
            TvLiquidGlassBox(
                modifier = Modifier
                    .weight(0.55f)
                    .fillMaxHeight()
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Text("10-Stage System Analysis Pipeline", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                    }
                    items(active.stageStates, key = { it.stage.name }) { st ->
                        TvStageStatusRow(st)
                    }
                }
            }
        }
        return
    }

    // Idle / Completed Hero View
    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        TvLiquidGlassBox(
            modifier = Modifier
                .weight(0.55f)
                .fillMaxHeight(),
            accentRim = TvEmerald,
            elevated = true
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(28.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "SMART TV DEBLOAT & CLEANUP ENGINE",
                        color = TvEmerald,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.6.sp
                    )
                    Text(
                        text = if (result == null) "Inspect, Protect & Clean Your Android TV" else "Scan Complete on ${result.deviceModel}",
                        color = Color.White,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (result == null) {
                            "Analyzes every installed user and system package with multi-evidence safety tiers, checks declared background components, inspects accessible storage & Downloads, and protects critical TV services."
                        } else {
                            "Scanned ${result.packages.size} packages in ${String.format(Locale.US, "%.1fs", result.scanDurationMs / 1000.0)}. ${result.safeToReview.size} safe to review, ${result.systemCritical.size} critical locked."
                        },
                        color = Color(0xFFB8C4D0),
                        fontSize = 15.sp
                    )
                    if (!error.isNullOrBlank()) {
                        Text("Error: $error", color = TvCritical, fontSize = 14.sp)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = onStartScan,
                        colors = ButtonDefaults.buttonColors(containerColor = TvEmerald, contentColor = Color(0xFF032117))
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (result == null) "Start 10-Stage Scan" else "Re-Scan TV", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                    if (result != null) {
                        OutlinedButton(onClick = onOpenResults) {
                            Text("Review ${result.safeToReview.size} Candidates", color = Color.White, fontSize = 15.sp)
                        }
                    }
                }
            }
        }

        TvLiquidGlassBox(
            modifier = Modifier
                .weight(0.45f)
                .fillMaxHeight()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Safety & Transparency Guarantees", color = TvCyan, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                GuaranteeRow("Critical TV services, HDMI inputs, Bluetooth & Settings stay locked.")
                GuaranteeRow("Unknown system packages are never selected for bulk actions.")
                GuaranteeRow("Standard TV apps cannot wipe third-party caches or silently disable ROM apps without authorized ADB — limitations are always shown honestly.")
                HorizontalDivider(color = Color(0x28FFFFFF))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("User Protected Overrides:", color = Color(0xFFA9B7C6), fontSize = 14.sp)
                    Text("$protectedCount pkg(s)", color = TvEmerald, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun GuaranteeRow(text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
        Icon(Icons.Rounded.Shield, contentDescription = null, tint = TvEmerald, modifier = Modifier.size(18.dp))
        Text(text, color = Color(0xFFD6E0EA), fontSize = 14.sp)
    }
}

@Composable
private fun TvStageStatusRow(st: ScanStageState) {
    val active = st.status == ScanStageStatus.RUNNING
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (active) TvEmerald.copy(alpha = 0.16f) else Color(0x10FFFFFF))
            .border(
                width = if (active) 1.dp else 0.5.dp,
                color = if (active) TvEmerald.copy(alpha = 0.55f) else Color(0x18FFFFFF),
                shape = RoundedCornerShape(12.dp)
            )
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        when (st.status) {
            ScanStageStatus.COMPLETED -> Icon(Icons.Rounded.CheckCircle, null, tint = TvEmerald, modifier = Modifier.size(18.dp))
            ScanStageStatus.RUNNING -> CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = TvEmerald)
            ScanStageStatus.UNSUPPORTED,
            ScanStageStatus.SKIPPED -> Icon(Icons.Rounded.ErrorOutline, null, tint = TvAmber, modifier = Modifier.size(18.dp))
            ScanStageStatus.PENDING -> Icon(Icons.Rounded.RadioButtonUnchecked, null, tint = Color(0xFF7D8C9D), modifier = Modifier.size(18.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(st.stage.label, color = Color.White, fontSize = 14.sp, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal)
            if (st.detail.isNotBlank()) {
                Text(st.detail, color = Color(0xFF9FB0C2), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun TvPackageResultsPane(
    result: FullScanResult?,
    selectedPkgNames: Set<String>,
    protectedPackages: Set<String>,
    onStartScan: () -> Unit,
    onToggleSelect: (String) -> Unit,
    onSelectEligible: () -> Unit,
    onClearSelection: () -> Unit,
    onInspectPackage: (PackageScanResult) -> Unit,
    onReviewCleanup: () -> Unit
) {
    if (result == null) {
        TvLiquidGlassBox(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Run a 10-Stage Scan First", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                Text("Inspect live Android TV packages with safety tiers and evidence.", color = Color(0xFFA9B7C6), fontSize = 15.sp)
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = onStartScan,
                    colors = ButtonDefaults.buttonColors(containerColor = TvEmerald, contentColor = Color(0xFF032117))
                ) {
                    Text("Start Scan Now", fontWeight = FontWeight.Bold)
                }
            }
        }
        return
    }

    var filterIdx by remember(result) {
        mutableIntStateOf(if (result.safeToReview.isNotEmpty()) 0 else 1)
    }
    var search by remember { mutableStateOf("") }

    val servicesPackagesCount = remember(result) {
        result.packages.count { it.declaredServicesCount > 0 || it.bootReceiversCount > 0 }
    }
    val categories = remember(result) {
        listOf(
            "Review (${result.safeToReview.size})",
            "All (${result.packages.size})",
            "Keep (${result.recommendedToKeep.size})",
            "Caution (${result.cautionPackages.size})",
            "Critical (${result.systemCritical.size})",
            "Unknown (${result.unknownPackages.size})",
            "Disabled (${result.disabledPackages.size})",
            "User Apps (${result.userInstalledPackages.size})",
            "Services & Startup ($servicesPackagesCount)"
        )
    }

    val filtered = remember(result, filterIdx, search) {
        val base = when (filterIdx) {
            0 -> result.safeToReview
            1 -> result.packages
            2 -> result.recommendedToKeep
            3 -> result.cautionPackages
            4 -> result.systemCritical
            5 -> result.unknownPackages
            6 -> result.disabledPackages
            7 -> result.userInstalledPackages
            else -> result.packages.filter { it.declaredServicesCount > 0 || it.bootReceiversCount > 0 }
        }
        if (search.isBlank()) base else base.filter {
            it.appLabel.contains(search, ignoreCase = true) ||
                it.packageName.contains(search, ignoreCase = true)
        }
    }

    val chipColors = FilterChipDefaults.filterChipColors(
        containerColor = Color(0x1EFFFFFF),
        labelColor = Color(0xFFE2E8F0),
        selectedContainerColor = TvEmerald.copy(alpha = 0.25f),
        selectedLabelColor = Color.White
    )

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Filter apps by name or package ID...", color = Color(0xFF8A99AA)) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = TvEmerald,
                    unfocusedBorderColor = Color(0x38FFFFFF)
                ),
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(onClick = onSelectEligible) {
                Text("Select Eligible", color = Color.White)
            }
            OutlinedButton(onClick = onClearSelection) {
                Text("Clear (${selectedPkgNames.size})", color = Color.White)
            }
            Button(
                onClick = onReviewCleanup,
                enabled = selectedPkgNames.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TvEmerald,
                    contentColor = Color(0xFF032117),
                    disabledContainerColor = Color(0x22FFFFFF),
                    disabledContentColor = Color(0xFF8A99AA)
                )
            ) {
                Text("Review Selected (${selectedPkgNames.size})", fontWeight = FontWeight.Bold)
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            categories.forEachIndexed { idx, label ->
                item {
                    FilterChip(
                        selected = filterIdx == idx,
                        onClick = { filterIdx = idx },
                        label = { Text(label) },
                        colors = chipColors
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            TvLiquidGlassBox(modifier = Modifier.weight(1f).fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(28.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("No packages in this category", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    Text("Switch filter tabs above (e.g., All, Caution, Keep, or Disabled) to inspect installed TV packages.", color = Color(0xFFA9B7C6), fontSize = 13.sp)
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(filtered, key = { it.packageName }) { pkg ->
                    val isProt = pkg.packageName in protectedPackages
                    val selectable = !isProt &&
                        pkg.tier != PackageSafetyTier.SYSTEM_CRITICAL &&
                        pkg.tier != PackageSafetyTier.UNKNOWN &&
                        (pkg.canDisable || pkg.canUninstall)
                    TvPackageCardTile(
                        pkg = pkg,
                        selected = pkg.packageName in selectedPkgNames,
                        isProtected = isProt,
                        selectable = selectable,
                        onToggleSelect = { onToggleSelect(pkg.packageName) },
                        onInspect = { onInspectPackage(pkg) }
                    )
                }
            }
        }
    }
}

@Composable
private fun rememberPackageIcon(packageName: String): ImageBitmap? {
    val context = LocalContext.current
    val icon by produceState<ImageBitmap?>(initialValue = null, packageName) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val drawable = context.packageManager.getApplicationIcon(packageName)
                if (drawable is BitmapDrawable && drawable.bitmap != null) {
                    drawable.bitmap.asImageBitmap()
                } else {
                    val w = drawable.intrinsicWidth.takeIf { it > 0 }?.coerceAtMost(96) ?: 96
                    val h = drawable.intrinsicHeight.takeIf { it > 0 }?.coerceAtMost(96) ?: 96
                    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                    val c = AndroidCanvas(bmp)
                    drawable.setBounds(0, 0, c.width, c.height)
                    drawable.draw(c)
                    bmp.asImageBitmap()
                }
            }.getOrNull()
        }
    }
    return icon
}

@Composable
private fun TvPackageCardTile(
    pkg: PackageScanResult,
    selected: Boolean,
    isProtected: Boolean,
    selectable: Boolean,
    onToggleSelect: () -> Unit,
    onInspect: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val appIcon = rememberPackageIcon(pkg.packageName)
    val tierColor = when (pkg.tier) {
        PackageSafetyTier.SAFE_TO_REVIEW -> TvEmerald
        PackageSafetyTier.RECOMMENDED_TO_KEEP -> TvCyan
        PackageSafetyTier.CAUTION -> TvAmber
        PackageSafetyTier.SYSTEM_CRITICAL -> TvCritical
        PackageSafetyTier.UNKNOWN -> Color(0xFF94A3B8)
    }

    TvLiquidGlassBox(
        modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable(onClick = onInspect),
        accentRim = if (focused) TvEmerald else if (selected) tierColor else null,
        elevated = focused
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Checkbox(
                checked = selected,
                enabled = selectable,
                onCheckedChange = { onToggleSelect() }
            )
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0x1EFFFFFF))
                    .border(0.8.dp, Color(0x2EFFFFFF), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (appIcon != null) {
                    Image(bitmap = appIcon, contentDescription = pkg.appLabel, modifier = Modifier.size(30.dp))
                } else {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = tierColor, modifier = Modifier.size(20.dp))
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(pkg.appLabel, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(pkg.packageName, color = Color(0xFF9FB0C2), fontSize = 12.sp, fontFamily = FontFamily.Monospace, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(pkg.tier.label, color = tierColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    if (isProtected) Text("PROTECTED", color = TvCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    if (!pkg.isEnabled) Text("DISABLED", color = TvAmber, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    if (pkg.bootReceiversCount > 0) Text("BOOT:${pkg.bootReceiversCount}", color = TvAmber, fontSize = 11.sp)
                    if (pkg.sizeMeasured) Text(TvScanEngine.formatBytes(pkg.estimatedApkBytes), color = Color(0xFFD6E0EA), fontSize = 11.sp)
                }
            }
            Icon(Icons.Rounded.Info, contentDescription = "Inspect", tint = Color(0xFFA9B7C6), modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun TvStoragePane(
    result: FullScanResult?,
    selectedFilePaths: Set<String>,
    selectedEmptyDirs: Set<String>,
    onStartScan: () -> Unit,
    onToggleFile: (String) -> Unit,
    onToggleEmptyDir: (String) -> Unit,
    onClearOwnCache: () -> Unit
) {
    if (result == null) {
        TvLiquidGlassBox(modifier = Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                Button(
                    onClick = onStartScan,
                    colors = ButtonDefaults.buttonColors(containerColor = TvEmerald, contentColor = Color(0xFF032117))
                ) {
                    Text("Scan Storage Now", fontWeight = FontWeight.Bold)
                }
            }
        }
        return
    }
    val st = result.storage
    val total = st.internalTotalBytes.coerceAtLeast(1L)
    val ratio = (st.internalUsedBytes.toFloat() / total.toFloat()).coerceIn(0f, 1f)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            TvLiquidGlassBox(accentRim = TvCyan, elevated = true) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("TV Internal Storage", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "${TvScanEngine.formatBytes(st.internalFreeBytes)} free / ${TvScanEngine.formatBytes(st.internalTotalBytes)}",
                            color = TvEmerald,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    LinearProgressIndicator(
                        progress = { ratio },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                        color = TvEmerald,
                        trackColor = Color(0x28FFFFFF)
                    )
                    Text(st.measurementNote, color = Color(0xFFA9B7C6), fontSize = 13.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("TVORA Own Cache: ${TvScanEngine.formatBytes(st.appCacheSizeBytes)}", color = Color.White, fontSize = 14.sp)
                        OutlinedButton(onClick = onClearOwnCache) {
                            Text("Clear TVORA Cache", color = TvEmerald)
                        }
                    }
                }
            }
        }

        if (st.duplicateFileGroups.isNotEmpty()) {
            item {
                Text(
                    "SHA-256 Verified Duplicate Files (${st.duplicateFileGroups.size} group(s))",
                    color = TvAmber,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            st.duplicateFileGroups.forEach { grp ->
                items(grp.files.drop(1), key = { "dup_${grp.sha256Prefix}_${it.path}" }) { dupCopy ->
                    val checked = dupCopy.path in selectedFilePaths
                    TvLiquidGlassBox(
                        modifier = Modifier.clickable { onToggleFile(dupCopy.path) },
                        accentRim = if (checked) TvAmber else null
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Checkbox(checked = checked, onCheckedChange = { onToggleFile(dupCopy.path) })
                            Icon(Icons.Rounded.FolderDelete, contentDescription = null, tint = TvAmber)
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${dupCopy.name} (Duplicate · SHA ${grp.sha256Prefix}…)", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                Text(dupCopy.path, color = Color(0xFF9FB0C2), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Text(TvScanEngine.formatBytes(dupCopy.sizeBytes), color = TvCyan, fontSize = 14.sp, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }
        }

        val allFiles: List<LargeFileEntry> = (st.tempFiles + st.largeFiles).distinctBy { it.path }
        if (allFiles.isEmpty() && st.duplicateFileGroups.isEmpty() && st.emptyDirectoryPaths.isEmpty()) {
            item {
                TvLiquidGlassBox {
                    Text(
                        "No large (>25 MB), temporary, duplicate files or empty folders found in TVORA-accessible shared storage.",
                        color = Color(0xFFB8C4D0),
                        fontSize = 14.sp,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        } else {
            items(allFiles, key = { it.path }) { file ->
                val checked = file.path in selectedFilePaths
                TvLiquidGlassBox(
                    modifier = Modifier.clickable { onToggleFile(file.path) },
                    accentRim = if (checked) TvAmber else null
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Checkbox(checked = checked, onCheckedChange = { onToggleFile(file.path) })
                        Icon(Icons.Rounded.FolderDelete, contentDescription = null, tint = TvAmber)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${file.name} · ${file.category}", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Text(file.path, color = Color(0xFF9FB0C2), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Text(TvScanEngine.formatBytes(file.sizeBytes), color = TvCyan, fontSize = 14.sp, fontFamily = FontFamily.Monospace)
                    }
                }
            }
            if (st.emptyDirectoryPaths.isNotEmpty()) {
                item {
                    Text(
                        "Verified Empty Folders (${st.emptyDirectoryPaths.size})",
                        color = TvCyan,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(st.emptyDirectoryPaths, key = { "empty_$it" }) { dirPath ->
                    val checked = dirPath in selectedEmptyDirs
                    TvLiquidGlassBox(
                        modifier = Modifier.clickable { onToggleEmptyDir(dirPath) },
                        accentRim = if (checked) TvEmerald else null
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Checkbox(checked = checked, onCheckedChange = { onToggleEmptyDir(dirPath) })
                            Column(modifier = Modifier.weight(1f)) {
                                Text(dirPath.substringAfterLast('/').ifBlank { dirPath }, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Text(dirPath, color = Color(0xFF9FB0C2), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Text("0 B · Safe", color = TvEmerald, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TvCleanupExecutionPane(
    queue: List<LocalCleanupQueueItem>,
    isExecuting: Boolean,
    onExecute: () -> Unit,
    onCancel: () -> Unit,
    onOpenApps: () -> Unit
) {
    if (queue.isEmpty()) {
        TvLiquidGlassBox(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("No Items Selected for Cleanup", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text("Select user apps, optional bloatware, or accessible files first.", color = Color(0xFFA9B7C6), fontSize = 14.sp)
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = onOpenApps,
                    colors = ButtonDefaults.buttonColors(containerColor = TvEmerald, contentColor = Color(0xFF032117))
                ) {
                    Text("Browse Scanned Apps")
                }
            }
        }
        return
    }

    val measuredBytes = queue.sumOf { it.estimatedBytes }
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TvLiquidGlassBox(accentRim = TvAmber, elevated = true) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Cleanup Review & Live Execution (${queue.size} items)", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = if (measuredBytes > 0L) "Measured footprint: ${TvScanEngine.formatBytes(measuredBytes)} · Each action reports real OS outcome."
                        else "User apps prompt Android TV Uninstall; preinstalled apps open App Info unless controlled over ADB.",
                        color = Color(0xFFB8C4D0),
                        fontSize = 13.sp
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (isExecuting) {
                        OutlinedButton(onClick = onCancel) {
                            Text("Stop Queue", color = TvCritical)
                        }
                    } else {
                        Button(
                            onClick = onExecute,
                            colors = ButtonDefaults.buttonColors(containerColor = TvEmerald, contentColor = Color(0xFF032117))
                        ) {
                            Text("Execute Selected (${queue.size})", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(queue, key = { it.id }) { item ->
                val statusCol = when (item.status) {
                    CleanupItemStatus.COMPLETED -> TvEmerald
                    CleanupItemStatus.REQUIRES_CONFIRMATION -> TvCyan
                    CleanupItemStatus.PROCESSING -> TvAmber
                    CleanupItemStatus.FAILED -> TvCritical
                    CleanupItemStatus.SKIPPED, CleanupItemStatus.PENDING -> Color(0xFFA9B7C6)
                }
                TvLiquidGlassBox(accentRim = if (item.status == CleanupItemStatus.PROCESSING) TvAmber else null) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${item.title} · ${item.actionKind.label}", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Text(item.detail.ifBlank { item.riskWarning }, color = Color(0xFFA9B7C6), fontSize = 12.sp)
                        }
                        Text(item.status.label, color = statusCol, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun TvProtectionAndRecoveryPane(
    result: FullScanResult?,
    protectedPackages: Set<String>,
    history: List<TvCleanupHistoryRecord>,
    onToggleProtect: (String) -> Unit,
    onOpenAppInfo: (String) -> Unit
) {
    val dateFmt = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }
    val disabledApps = result?.disabledPackages.orEmpty()

    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        TvLiquidGlassBox(modifier = Modifier.weight(0.5f).fillMaxHeight()) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Text("Protected & Disabled Packages", color = TvCyan, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text("User-protected packages stay locked out of cleanup batches.", color = Color(0xFF9FB0C2), fontSize = 12.sp)
                }
                if (protectedPackages.isEmpty()) {
                    item { Text("No custom protected overrides added yet.", color = Color(0xFFA9B7C6), fontSize = 13.sp) }
                } else {
                    items(protectedPackages.sorted().toList(), key = { "prot_$it" }) { pkg ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(pkg, color = Color.White, fontSize = 13.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(1f))
                            OutlinedButton(onClick = { onToggleProtect(pkg) }) {
                                Text("Unprotect", color = TvAmber, fontSize = 12.sp)
                            }
                        }
                    }
                }
                item { HorizontalDivider(color = Color(0x28FFFFFF)) }
                item {
                    Text("Currently Disabled Packages (${disabledApps.size})", color = TvEmerald, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
                items(disabledApps, key = { "dis_${it.packageName}" }) { app ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(app.appLabel, color = Color.White, fontSize = 14.sp)
                            Text("ADB restore: pm enable --user 0 ${app.packageName}", color = Color(0xFF9FB0C2), fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                        }
                        OutlinedButton(onClick = { onOpenAppInfo(app.packageName) }) {
                            Text("App Info", color = Color.White, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        TvLiquidGlassBox(modifier = Modifier.weight(0.5f).fillMaxHeight()) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.History, null, tint = TvEmerald)
                        Text("Cleanup & Recovery Audit Log", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    }
                }
                if (history.isEmpty()) {
                    item { Text("No cleanup actions executed yet.", color = Color(0xFFA9B7C6), fontSize = 13.sp) }
                } else {
                    items(history, key = { it.id }) { row ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0x14FFFFFF))
                                .padding(10.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${row.title} (${row.actionLabel})", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Text(dateFmt.format(Date(row.timestampMs)), color = Color(0xFF9FB0C2), fontSize = 11.sp)
                            }
                            Text("${row.statusLabel}: ${row.detail}", color = TvCyan, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TvPackageInspectorModal(
    pkg: PackageScanResult,
    isSelected: Boolean,
    isProtected: Boolean,
    onToggleSelect: () -> Unit,
    onToggleProtect: () -> Unit,
    onLaunchApp: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onUninstallUserApp: () -> Unit,
    onClose: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClose),
        contentAlignment = Alignment.Center
    ) {
        TvLiquidGlassBox(
            modifier = Modifier
                .width(740.dp)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
            accentRim = TvEmerald,
            elevated = true
        ) {
            val modalIcon = rememberPackageIcon(pkg.packageName)
            Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0x20FFFFFF))
                                .border(1.dp, Color(0x38FFFFFF), RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (modalIcon != null) {
                                Image(bitmap = modalIcon, contentDescription = pkg.appLabel, modifier = Modifier.size(38.dp))
                            } else {
                                Icon(Icons.Rounded.Shield, contentDescription = null, tint = TvEmerald, modifier = Modifier.size(24.dp))
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(pkg.appLabel, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                            Text(pkg.packageName, color = TvCyan, fontSize = 13.sp, fontFamily = FontFamily.Monospace)
                        }
                    }
                    OutlinedButton(onClick = onClose) { Text("Close", color = Color.White) }
                }

                Text(
                    "Type: ${if (pkg.isSystemApp) "System / Preinstalled" else "User-Installed"} · Version ${pkg.versionName} (${pkg.versionCode}) · State: ${if (pkg.isEnabled) "Enabled" else "Disabled"} · Launcher UI: ${if (pkg.hasLeanbackIntent) "TV Leanback" else if (pkg.hasLaunchIntent) "Standard" else "Background / No Icon"}",
                    color = Color(0xFFD6E0EA),
                    fontSize = 13.sp
                )
                Text(
                    "Classification: ${pkg.tier.label} · Reversible: ${if (pkg.isReversible) "Yes" else "Permanent uninstall"} · Services: ${pkg.declaredServicesCount}, Receivers: ${pkg.declaredReceiversCount} (Boot: ${pkg.bootReceiversCount})",
                    color = TvEmerald,
                    fontSize = 13.sp
                )
                if (pkg.dependencies.isNotEmpty()) {
                    Text(
                        "Related domain/role: ${pkg.dependencies.joinToString(", ")}",
                        color = TvCyan,
                        fontSize = 12.sp
                    )
                }
                Text(
                    text = pkg.backgroundNote,
                    color = Color(0xFF9FB0C2),
                    fontSize = 12.sp
                )
                pkg.tierReasons.forEach { reason ->
                    Text("• $reason", color = Color.White, fontSize = 13.sp)
                }
                Text("Consequences: ${pkg.potentialConsequences}", color = TvAmber, fontSize = 13.sp)

                HorizontalDivider(color = Color(0x28FFFFFF))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onToggleProtect, modifier = Modifier.weight(1f)) {
                        Icon(if (isProtected) Icons.Rounded.Lock else Icons.Rounded.LockOpen, null, tint = TvCyan, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isProtected) "Unprotect" else "Keep & Protect", color = Color.White)
                    }
                    if (!isProtected && pkg.tier != PackageSafetyTier.SYSTEM_CRITICAL && pkg.tier != PackageSafetyTier.UNKNOWN) {
                        OutlinedButton(onClick = onToggleSelect, modifier = Modifier.weight(1f)) {
                            Text(if (isSelected) "Remove Selection" else "Select for Review", color = TvEmerald)
                        }
                    }
                    if (pkg.hasLeanbackIntent || pkg.hasLaunchIntent) {
                        OutlinedButton(onClick = onLaunchApp, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Launch", color = Color.White)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onOpenAppInfo, modifier = Modifier.weight(1f)) {
                        Text("Open Android App Info", color = Color.White)
                    }
                    if (pkg.canUninstall && !pkg.isSystemApp && !isProtected) {
                        Button(
                            onClick = onUninstallUserApp,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0x45F45866), contentColor = TvCritical)
                        ) {
                            Icon(Icons.Rounded.DeleteForever, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Uninstall (System Dialog)")
                        }
                    }
                }
            }
        }
    }
}

package com.codebyarnob.tvora.ui

import androidx.activity.compose.LocalActivity
import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.codebyarnob.tvora.R
import com.codebyarnob.tvora.core.model.AppPreferences
import com.codebyarnob.tvora.data.ConnectionUiState
import com.codebyarnob.tvora.ui.analyzer.AnalyzerScreen
import com.codebyarnob.tvora.ui.analyzer.CleanupPlanScreen
import com.codebyarnob.tvora.ui.apps.AppsScreen
import com.codebyarnob.tvora.ui.components.TvoraBrandMark
import com.codebyarnob.tvora.ui.components.TvoraGlassBottomBar
import com.codebyarnob.tvora.ui.dashboard.DashboardScreen
import com.codebyarnob.tvora.ui.devices.DevicesScreen
import com.codebyarnob.tvora.ui.diagnostics.DiagnosticsScreen
import com.codebyarnob.tvora.ui.launcher.LauncherStudioScreen
import com.codebyarnob.tvora.ui.onboarding.OnboardingScreen
import com.codebyarnob.tvora.ui.recovery.RecoveryScreen
import com.codebyarnob.tvora.ui.scan.CleanupConfirmScreen
import com.codebyarnob.tvora.ui.scan.ScanProgressScreen
import com.codebyarnob.tvora.ui.scan.ScanResultsScreen
import com.codebyarnob.tvora.ui.settings.SettingsScreen
import com.codebyarnob.tvora.ui.theme.TvoraColors

sealed class TvoraRoute(val route: String, val label: String) {
    data object Onboarding : TvoraRoute("onboarding", "Welcome")
    data object Dashboard : TvoraRoute("dashboard", "Dashboard")
    data object Devices : TvoraRoute("devices", "Devices")
    data object Analyzer : TvoraRoute("analyzer", "Analyzer")
    data object Apps : TvoraRoute("apps", "Apps")
    data object Settings : TvoraRoute("settings", "Settings")
    data object CleanupPlan : TvoraRoute("cleanup_plan", "Cleanup Plan")
    data object Recovery : TvoraRoute("recovery", "Recovery Center")
    data object LauncherStudio : TvoraRoute("launcher_studio", "Launcher Studio")
    data object Diagnostics : TvoraRoute("diagnostics", "Diagnostics")
    data object ScanProgress : TvoraRoute("scan_progress", "Scanning Device")
    data object ScanResults : TvoraRoute("scan_results", "Scan Results")
    data object ScanCleanup : TvoraRoute("scan_cleanup", "Review & Cleanup")
}

private data class TopNavItem(
    val route: TvoraRoute,
    val icon: ImageVector,
    @param:StringRes val labelRes: Int
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3WindowSizeClassApi::class)
@Composable
fun TvoraAppRoot(
    preferences: AppPreferences,
    viewModel: TvoraViewModel = hiltViewModel()
) {
    val colors = TvoraColors.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val connectionState by viewModel.connectionState.collectAsState()
    val compatibility by viewModel.compatibility.collectAsState()
    val packages by viewModel.packages.collectAsState()
    val analysisReport by viewModel.analysisReport.collectAsState()
    val isAnalyzing by viewModel.isAnalyzing.collectAsState()
    val analysisStage by viewModel.analysisStage.collectAsState()
    val activePlan by viewModel.activePlan.collectAsState()
    val executionProgress by viewModel.executionProgress.collectAsState()
    val launcherCandidates by viewModel.launcherCandidates.collectAsState()
    val safetyStatus by viewModel.safetyStatus.collectAsState()
    val discoveredDevices by viewModel.discoveredDevices.collectAsState()
    val isScanning by viewModel.isScanning.collectAsState()
    val networkStatus by viewModel.networkStatus.collectAsState()
    val savedDevices by viewModel.savedDevices.collectAsState()
    val recentHistory by viewModel.recentHistory.collectAsState()
    val restorePoints by viewModel.restorePoints.collectAsState()
    val draftLauncherConfig by viewModel.draftLauncherConfig.collectAsState()
    val hasDraftLauncherChanges by viewModel.hasDraftLauncherChanges.collectAsState()
    val diagnosticLogs by viewModel.diagnosticLogs.collectAsState()
    val diagnosticReport by viewModel.diagnosticReport.collectAsState()
    val actionBanner by viewModel.actionBanner.collectAsState()
    val scanProgress by viewModel.scanProgress.collectAsState()
    val fullScanResult by viewModel.fullScanResult.collectAsState()
    val isScanRunning by viewModel.isScanRunning.collectAsState()
    val selectedScanPackages by viewModel.selectedScanPackages.collectAsState()

    LaunchedEffect(actionBanner) {
        val msg = actionBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    if (!preferences.onboardingCompleted) {
        OnboardingScreen(
            hapticsEnabled = preferences.hapticFeedbackEnabled,
            onComplete = { viewModel.completeOnboarding() }
        )
        return
    }

    val topDestinations = remember {
        listOf(
            TopNavItem(TvoraRoute.Dashboard, Icons.Rounded.Dashboard, R.string.nav_dashboard),
            TopNavItem(TvoraRoute.Devices, Icons.Rounded.Devices, R.string.nav_devices),
            TopNavItem(TvoraRoute.Analyzer, Icons.Rounded.CleaningServices, R.string.nav_analyzer),
            TopNavItem(TvoraRoute.Apps, Icons.Rounded.Apps, R.string.nav_apps),
            TopNavItem(TvoraRoute.Settings, Icons.Rounded.Settings, R.string.nav_settings)
        )
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = navBackStackEntry?.destination
    val isTopRoute = topDestinations.any { it.route.route == currentDest?.route }

    val activity = LocalActivity.current
    val useRail = if (activity != null) {
        calculateWindowSizeClass(activity).widthSizeClass != WindowWidthSizeClass.Compact
    } else {
        false
    }

    fun navigateTop(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val currentTitle = when (currentDest?.route) {
        TvoraRoute.Dashboard.route -> "TVORA"
        TvoraRoute.Devices.route -> "Devices & Discovery"
        TvoraRoute.Analyzer.route -> "Smart TV Analyzer"
        TvoraRoute.Apps.route -> "Application Manager"
        TvoraRoute.Settings.route -> "Settings"
        TvoraRoute.CleanupPlan.route -> "Cleanup Plan & Execution"
        TvoraRoute.Recovery.route -> "Restore & Recovery Center"
        TvoraRoute.LauncherStudio.route -> "Launcher & Customization"
        TvoraRoute.Diagnostics.route -> "Diagnostics & Compatibility"
        TvoraRoute.ScanProgress.route -> "Scanning Device"
        TvoraRoute.ScanResults.route -> "Scan Results"
        TvoraRoute.ScanCleanup.route -> "Review & Cleanup"
        else -> "TVORA"
    }

    val isDark = colors.canvas.red < 0.2f

    Box(modifier = Modifier.fillMaxSize().background(colors.canvas)) {
        // Subtle atmospheric ambient light field behind Liquid Glass panels
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        colors.emerald.copy(alpha = if (isDark) 0.14f else 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.16f, size.height * 0.12f),
                    radius = size.maxDimension * 0.55f
                )
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        colors.cyan.copy(alpha = if (isDark) 0.11f else 0.07f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.88f, size.height * 0.78f),
                    radius = size.maxDimension * 0.50f
                )
            )
        }

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = colors.surface.copy(alpha = if (isDark) 0.78f else 0.86f),
                        titleContentColor = colors.textPrimary
                    ),
                    navigationIcon = {
                        if (!isTopRoute) {
                            IconButton(onClick = { navController.popBackStack() }) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                            }
                        } else {
                            Box(modifier = Modifier.padding(start = 14.dp, end = 6.dp)) {
                                TvoraBrandMark(size = 28.dp)
                            }
                        }
                    },
                    title = { Text(currentTitle) }
                )
                HorizontalDivider(color = if (isDark) Color(0x28FFFFFF) else colors.border.copy(alpha = 0.65f))
            }
        },
        bottomBar = {
            if (!useRail && isTopRoute) {
                TvoraGlassBottomBar {
                    NavigationBar(containerColor = Color.Transparent) {
                        topDestinations.forEach { item ->
                            val selected = currentDest?.hierarchy?.any { it.route == item.route.route } == true
                            val navLabel = stringResource(item.labelRes)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTop(item.route.route) },
                                icon = { Icon(item.icon, contentDescription = navLabel) },
                                label = { Text(navLabel) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = colors.emerald,
                                    selectedTextColor = colors.emerald,
                                    indicatorColor = colors.emeraldContainer,
                                    unselectedIconColor = colors.textMuted,
                                    unselectedTextColor = colors.textMuted
                                )
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (useRail && isTopRoute) {
                NavigationRail(
                    containerColor = colors.surface,
                    modifier = Modifier.windowInsetsPadding(
                        WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start)
                    )
                ) {
                    topDestinations.forEach { item ->
                        val selected = currentDest?.hierarchy?.any { it.route == item.route.route } == true
                        val navLabel = stringResource(item.labelRes)
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTop(item.route.route) },
                            icon = { Icon(item.icon, contentDescription = navLabel) },
                            label = { Text(navLabel) }
                        )
                    }
                }
            }

            NavHost(
                navController = navController,
                startDestination = TvoraRoute.Dashboard.route,
                modifier = Modifier.weight(1f)
            ) {
                composable(TvoraRoute.Dashboard.route) {
                    DashboardScreen(
                        connectionState = connectionState,
                        compatibility = compatibility,
                        analysisReport = analysisReport,
                        safetyStatus = safetyStatus,
                        savedDevices = savedDevices,
                        recentOperations = recentHistory,
                        installedPackages = packages,
                        launcherConfig = draftLauncherConfig,
                        hasDraftLauncherChanges = hasDraftLauncherChanges,
                        hapticsEnabled = preferences.hapticFeedbackEnabled,
                        onSelectNightTheme = { nt ->
                            viewModel.previewLauncherConfig(nt.applyPresetTo(draftLauncherConfig))
                        },
                        onApplyLauncherTheme = { viewModel.applyLauncherDraft(syncToTv = true) },
                        onRevertLauncherTheme = { viewModel.revertLauncherDraft() },
                        onOpenDiscovery = { navigateTop(TvoraRoute.Devices.route) },
                        onOpenAnalyzer = { navigateTop(TvoraRoute.Analyzer.route) },
                        onOpenApps = { navigateTop(TvoraRoute.Apps.route) },
                        onOpenRecovery = { navController.navigate(TvoraRoute.Recovery.route) },
                        onOpenLauncherStudio = { navController.navigate(TvoraRoute.LauncherStudio.route) },
                        onOpenDiagnostics = { navController.navigate(TvoraRoute.Diagnostics.route) },
                        onStartLocalScan = {
                            navController.navigate(TvoraRoute.ScanProgress.route)
                            viewModel.startLocalScan {
                                navController.navigate(TvoraRoute.ScanResults.route) {
                                    popUpTo(TvoraRoute.ScanProgress.route) { inclusive = true }
                                }
                            }
                        },
                        protectedCount = preferences.protectedPackages.size,
                        onReconnectSaved = { viewModel.reconnectSaved(it) },
                        onRefreshTelemetry = { viewModel.refreshTelemetry() },
                        onDisconnect = { viewModel.disconnect() }
                    )
                }

                composable(TvoraRoute.Devices.route) {
                    DevicesScreen(
                        connectionState = connectionState,
                        networkStatus = networkStatus,
                        isScanning = isScanning,
                        discoveredDevices = discoveredDevices,
                        savedDevices = savedDevices,
                        hapticsEnabled = preferences.hapticFeedbackEnabled,
                        onToggleScan = { viewModel.toggleDiscovery(it) },
                        onConnect = { host, port, tls -> viewModel.connect(host, port, tls) },
                        onPairAndConnect = { host, pairPort, code, connPort ->
                            viewModel.pairAndConnect(host, pairPort, code, connPort)
                        },
                        onProbeAddress = { host, port -> viewModel.probeTarget(host, port) },
                        onReconnectSaved = { viewModel.reconnectSaved(it) },
                        onUpdateSaved = { id, alias, notes -> viewModel.updateSavedDevice(id, alias, notes) },
                        onRemoveSaved = { viewModel.removeSavedDevice(it) },
                        onDisconnect = { viewModel.disconnect() }
                    )
                }

                composable(TvoraRoute.Analyzer.route) {
                    AnalyzerScreen(
                        connectionState = connectionState,
                        report = analysisReport,
                        isAnalyzing = isAnalyzing,
                        analysisStage = analysisStage,
                        onRunScan = { viewModel.runAnalyzer() },
                        onRunLocalScan = {
                            navController.navigate(TvoraRoute.ScanProgress.route)
                            viewModel.startLocalScan {
                                navController.navigate(TvoraRoute.ScanResults.route) {
                                    popUpTo(TvoraRoute.ScanProgress.route) { inclusive = true }
                                }
                            }
                        },
                        onOpenDevices = { navigateTop(TvoraRoute.Devices.route) },
                        onBuildCleanupPlan = { selected ->
                            viewModel.buildPlan(selected)
                            navController.navigate(TvoraRoute.CleanupPlan.route)
                        }
                    )
                }

                composable(TvoraRoute.CleanupPlan.route) {
                    CleanupPlanScreen(
                        plan = activePlan,
                        executionProgress = executionProgress,
                        hapticsEnabled = preferences.hapticFeedbackEnabled,
                        onToggleItem = { viewModel.togglePlanItem(it) },
                        onExecutePlan = { viewModel.executePlan(it) },
                        onCancelExecution = { viewModel.cancelExecution() },
                        onOpenRecovery = { navController.navigate(TvoraRoute.Recovery.route) },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(TvoraRoute.Apps.route) {
                    AppsScreen(
                        connectionState = connectionState,
                        packages = packages,
                        protectedPackages = preferences.protectedPackages,
                        onOpenDevices = { navigateTop(TvoraRoute.Devices.route) },
                        onRefresh = { viewModel.refreshTelemetry() },
                        onInspectPackage = { viewModel.loadPackageDetails(it) },
                        onToggleProtect = { viewModel.toggleProtectedPackage(it) },
                        onExecuteOp = { pkg, op -> viewModel.executeSinglePackageOp(pkg, op) },
                        onExecuteBatch = { list, op -> viewModel.executeBatchPackages(list, op) },
                        onOpenTvAppSettings = {
                            viewModel.openTvSettings("android.settings.MANAGE_APPLICATIONS_SETTINGS")
                        }
                    )
                }

                composable(TvoraRoute.Recovery.route) {
                    RecoveryScreen(
                        connectionState = connectionState,
                        restorePoints = restorePoints,
                        history = recentHistory,
                        onCreateSnapshot = { viewModel.createRestorePoint() },
                        onRestorePoint = { id, pkg -> viewModel.restorePoint(id, pkg) },
                        onRestoreAllLatest = { viewModel.restoreAllLatest() },
                        onImportBundleJson = { viewModel.importRecoveryJson(it) },
                        onShowMessage = { viewModel.showBanner(it) }
                    )
                }

                composable(TvoraRoute.LauncherStudio.route) {
                    LauncherStudioScreen(
                        connectionState = connectionState,
                        compatibility = compatibility,
                        candidates = launcherCandidates,
                        installedPackages = packages,
                        draftConfig = draftLauncherConfig,
                        appliedConfig = preferences.launcherConfig,
                        hasDraftChanges = hasDraftLauncherChanges,
                        customThemes = preferences.customThemes,
                        upstreamThemes = viewModel.upstreamThemes,
                        favoriteThemeIds = preferences.favoriteLauncherThemes,
                        onToggleFavoriteTheme = { viewModel.toggleFavoriteLauncherTheme(it) },
                        onPreviewConfig = { viewModel.previewLauncherConfig(it) },
                        onRevertDraft = { viewModel.revertLauncherDraft() },
                        onApplyDraft = { viewModel.applyLauncherDraft(syncToTv = true) },
                        onResetDefault = { viewModel.resetLauncherToDefault() },
                        onSaveCustomTheme = { viewModel.saveCustomTheme(it) },
                        onApplyCustomTheme = { viewModel.applySavedCustomTheme(it) },
                        onRenameCustomTheme = { id, name -> viewModel.renameCustomTheme(id, name) },
                        onDuplicateCustomTheme = { viewModel.duplicateCustomTheme(it) },
                        onDeleteCustomTheme = { viewModel.deleteCustomTheme(it) },
                        onImportThemeJson = { viewModel.importCustomThemeJson(it) },
                        onExportThemeJson = { viewModel.exportDraftThemeJson() },
                        onPickLocalPhoto = { viewModel.setLocalPreviewPhoto(it) },
                        onDeployTvoraHome = { cfg, setDefault -> viewModel.deployTvoraHome(cfg, setDefault) },
                        onSyncTvoraHome = { cfg -> viewModel.syncLauncherConfigToTv(cfg) },
                        onInstallLauncherApk = { viewModel.installLauncherApk(it) },
                        onSetDefaultLauncher = { viewModel.setDefaultLauncher(it) },
                        onVerifyReboot = { viewModel.verifyLauncherReboot() },
                        onOpenTvSettings = { viewModel.openTvSettings(it) },
                        onOpenRecovery = { navController.navigate(TvoraRoute.Recovery.route) }
                    )
                }

                composable(TvoraRoute.Diagnostics.route) {
                    DiagnosticsScreen(
                        connectionState = connectionState,
                        compatibility = compatibility,
                        profiles = viewModel.compatibilityProfiles,
                        diagnosticReport = diagnosticReport,
                        logs = diagnosticLogs,
                        redactEnabled = preferences.redactDiagnosticsByDefault,
                        onRunDiagnostics = { viewModel.runDiagnostics() },
                        onShowMessage = { viewModel.showBanner(it) }
                    )
                }

                composable(TvoraRoute.Settings.route) {
                    SettingsScreen(
                        preferences = preferences,
                        onSetTheme = { viewModel.setThemeMode(it) },
                        onSetLanguage = { viewModel.setLanguageTag(it) },
                        onSetHaptics = { viewModel.setHaptics(it) },
                        onSetRedact = { viewModel.setRedactDiagnostics(it) },
                        onSetConservative = { viewModel.setConservativeMode(it) },
                        onOpenDevices = { navigateTop(TvoraRoute.Devices.route) },
                        onOpenRecovery = { navController.navigate(TvoraRoute.Recovery.route) },
                        onOpenDiagnostics = { navController.navigate(TvoraRoute.Diagnostics.route) },
                        onDeleteAllData = { viewModel.deleteAllLocalData() }
                    )
                }

                // ─── LOCAL SCAN ROUTES ─────────────────────────────────────────────────
                composable(TvoraRoute.ScanProgress.route) {
                    ScanProgressScreen(
                        progress = scanProgress,
                        onTogglePause = { viewModel.toggleScanPause() },
                        onCancel = {
                            viewModel.cancelLocalScan()
                            navController.popBackStack()
                        }
                    )
                }

                composable(TvoraRoute.ScanResults.route) {
                    val result = fullScanResult
                    if (result != null) {
                        ScanResultsScreen(
                            result = result,
                            selectedPackages = selectedScanPackages,
                            protectedPackages = preferences.protectedPackages,
                            onTogglePackage = { viewModel.toggleScanPackageSelection(it) },
                            onToggleProtect = { viewModel.toggleProtectedPackage(it) },
                            onSelectAllTier = { viewModel.selectAllScanPackagesByTier(it) },
                            onClearSelection = { viewModel.clearScanSelection() },
                            onProceedToCleanup = { navController.navigate(TvoraRoute.ScanCleanup.route) },
                            onRescan = {
                                viewModel.clearScanResult()
                                navController.navigate(TvoraRoute.ScanProgress.route) {
                                    popUpTo(TvoraRoute.ScanResults.route) { inclusive = true }
                                }
                                viewModel.startLocalScan {
                                    navController.navigate(TvoraRoute.ScanResults.route) {
                                        popUpTo(TvoraRoute.ScanProgress.route) { inclusive = true }
                                    }
                                }
                            }
                        )
                    } else {
                        navController.popBackStack()
                    }
                }

                composable(TvoraRoute.ScanCleanup.route) {
                    val result = fullScanResult
                    if (result != null) {
                        val selectedPkgs = result.packages.filter { it.packageName in selectedScanPackages }
                        CleanupConfirmScreen(
                            selectedPackages = selectedPkgs,
                            onConfirmCleanup = { pkgs ->
                                if (connectionState is ConnectionUiState.Connected) {
                                    viewModel.showBanner("Reviewed ${pkgs.size} local packages. Use Smart TV Analyzer to apply changes on your connected TV.")
                                    navigateTop(TvoraRoute.Analyzer.route)
                                } else {
                                    viewModel.showBanner("Confirmed ${pkgs.size} items. Connect to your TV in Devices to run ADB cleanup, or install TVORA on your TV.")
                                    navController.popBackStack(TvoraRoute.Dashboard.route, false)
                                }
                            },
                            onBack = { navController.popBackStack() }
                        )
                    } else {
                        navController.popBackStack()
                    }
                }
            }
        }
    }
    }
}

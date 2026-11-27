package com.codebyarnob.tvora.ui.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.codebyarnob.tvora.core.adb.TvTelemetryParsers
import com.codebyarnob.tvora.core.model.CompatibilityAssessment
import com.codebyarnob.tvora.core.model.OperationHistoryEntry
import com.codebyarnob.tvora.core.model.PackageRiskLevel
import com.codebyarnob.tvora.core.model.SafetyStatus
import com.codebyarnob.tvora.core.model.SavedTvDevice
import com.codebyarnob.tvora.core.model.TvAnalysisReport
import com.codebyarnob.tvora.core.model.TvDeviceInfo
import com.codebyarnob.tvora.core.model.TvLauncherConfig
import com.codebyarnob.tvora.core.model.TvNightTheme
import com.codebyarnob.tvora.core.model.TvPackageInfo
import com.codebyarnob.tvora.core.security.CommandAllowlistValidator
import com.codebyarnob.tvora.data.ConnectionUiState
import com.codebyarnob.tvora.ui.components.CompatibilityBadge
import com.codebyarnob.tvora.ui.components.ErrorNoticeCard
import com.codebyarnob.tvora.ui.components.SectionHeader
import com.codebyarnob.tvora.ui.components.StatusPill
import com.codebyarnob.tvora.ui.components.StorageUsageMeter
import com.codebyarnob.tvora.ui.components.TvoraActionListRow
import com.codebyarnob.tvora.ui.components.TvoraCard
import com.codebyarnob.tvora.ui.components.TvoraGroupedSurface
import com.codebyarnob.tvora.ui.components.confirmIfEnabled
import com.codebyarnob.tvora.ui.launcher.TvStudioLivePreview
import com.codebyarnob.tvora.ui.theme.TvoraColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
    connectionState: ConnectionUiState,
    compatibility: CompatibilityAssessment?,
    analysisReport: TvAnalysisReport?,
    safetyStatus: SafetyStatus,
    savedDevices: List<SavedTvDevice>,
    recentOperations: List<OperationHistoryEntry>,
    installedPackages: List<TvPackageInfo>,
    launcherConfig: TvLauncherConfig,
    hasDraftLauncherChanges: Boolean,
    hapticsEnabled: Boolean,
    onSelectNightTheme: (TvNightTheme) -> Unit,
    onApplyLauncherTheme: () -> Unit,
    onRevertLauncherTheme: () -> Unit,
    onOpenDiscovery: () -> Unit,
    onOpenAnalyzer: () -> Unit,
    onOpenApps: () -> Unit,
    onOpenRecovery: () -> Unit,
    onOpenLauncherStudio: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onStartLocalScan: () -> Unit = {},
    protectedCount: Int = 0,
    onReconnectSaved: (SavedTvDevice) -> Unit,
    onRefreshTelemetry: () -> Unit,
    onDisconnect: () -> Unit
) {
    val colors = TvoraColors.current
    val haptics = LocalHapticFeedback.current
    val isConnected = connectionState is ConnectionUiState.Connected
    val previewLabels = remember(isConnected, installedPackages, launcherConfig.pinnedPackages, launcherConfig.hiddenPackages) {
        if (isConnected && installedPackages.isNotEmpty()) {
            val active = installedPackages.filter {
                it.isEnabled &&
                    it.packageName != CommandAllowlistValidator.TVORA_LAUNCHER_PACKAGE &&
                    it.packageName !in launcherConfig.hiddenPackages
            }
            val byPkg = active.associateBy { it.packageName }
            val pinned = launcherConfig.pinnedPackages.mapNotNull { byPkg[it]?.appLabel }
            val rest = active.filter { it.packageName !in launcherConfig.pinnedPackages }.map { it.appLabel }
            (pinned + rest).take(6)
        } else {
            emptyList()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            ConnectionHeroCard(
                connectionState = connectionState,
                compatibility = compatibility,
                safetyStatus = safetyStatus,
                onOpenDiscovery = onOpenDiscovery,
                onRefresh = {
                    haptics.confirmIfEnabled(hapticsEnabled)
                    onRefreshTelemetry()
                },
                onDisconnect = {
                    haptics.confirmIfEnabled(hapticsEnabled)
                    onDisconnect()
                }
            )
        }

        if (connectionState is ConnectionUiState.Failed) {
            item {
                ErrorNoticeCard(
                    title = "Connection Error (${connectionState.error.technicalCode})",
                    message = connectionState.error.userMessage,
                    remediation = connectionState.error.remediation,
                    primaryActionLabel = "Open Devices & Setup",
                    onPrimaryAction = onOpenDiscovery,
                    secondaryActionLabel = "Run Diagnostics",
                    onSecondaryAction = onOpenDiagnostics
                )
            }
        }

        if (connectionState is ConnectionUiState.Connected) {
            item {
                HardwareOverviewCard(
                    device = connectionState.device,
                    compatibility = compatibility
                )
            }

            item {
                OptimizationSummaryCard(
                    report = analysisReport,
                    onOpenAnalyzer = onOpenAnalyzer
                )
            }
        } else {
            item {
                TvoraCard(accentBorder = colors.cyan.copy(alpha = 0.45f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "System Scan & Protection Engine",
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.textPrimary
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Run a real 10-stage local package & storage inspection right now, or connect to your TV over Wi-Fi ADB to analyze & debloat it remotely.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    if (protectedCount > 0) {
                        StatusPill(
                            text = "$protectedCount User-Protected Package(s)",
                            color = colors.cyan,
                            containerColor = colors.cyanContainer,
                            icon = Icons.Rounded.Shield
                        )
                        Spacer(Modifier.height(10.dp))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onStartLocalScan,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.emerald,
                                contentColor = Color(0xFF032117)
                            )
                        ) {
                            Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Run Local Scan")
                        }
                        OutlinedButton(
                            onClick = onOpenDiscovery,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Icon(Icons.Rounded.Router, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Connect TV")
                        }
                    }
                }
            }
        }

        item {
            TvHomeShowcaseCard(
                isConnected = isConnected,
                launcherConfig = launcherConfig,
                hasDraftChanges = hasDraftLauncherChanges,
                previewLabels = previewLabels,
                onSelectNightTheme = { nt ->
                    haptics.confirmIfEnabled(hapticsEnabled)
                    onSelectNightTheme(nt)
                },
                onApplyTheme = onApplyLauncherTheme,
                onRevertTheme = onRevertLauncherTheme,
                onOpenLauncherStudio = onOpenLauncherStudio
            )
        }

        item {
            SectionHeader(
                title = "Tools & Workflows",
                subtitle = "Everything needed to inspect, clean, and recover your TV"
            )
        }

        item {
            QuickActionsList(
                isConnected = connectionState is ConnectionUiState.Connected,
                onOpenDiscovery = onOpenDiscovery,
                onOpenAnalyzer = onOpenAnalyzer,
                onOpenApps = onOpenApps,
                onOpenRecovery = onOpenRecovery,
                onOpenLauncherStudio = onOpenLauncherStudio,
                onOpenDiagnostics = onOpenDiagnostics
            )
        }

        if (savedDevices.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Recently Connected TVs",
                    subtitle = "${savedDevices.size} saved locally",
                    trailing = {
                        OutlinedButton(onClick = onOpenDiscovery) {
                            Text("Manage")
                        }
                    }
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(savedDevices, key = { it.id }) { dev ->
                        SavedTvQuickCard(
                            device = dev,
                            onReconnect = {
                                haptics.confirmIfEnabled(hapticsEnabled)
                                onReconnectSaved(dev)
                            }
                        )
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = "Recent Operations",
                subtitle = if (recentOperations.isEmpty()) "No modifications recorded yet" else "Verified local audit trail",
                trailing = {
                    OutlinedButton(onClick = onOpenRecovery) {
                        Text("Recovery")
                    }
                }
            )
        }

        if (recentOperations.isEmpty()) {
            item {
                TvoraCard {
                    Text(
                        text = "No package modifications have been executed yet. TVORA creates an automatic Restore Point before every cleanup or launcher operation.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                }
            }
        } else {
            items(recentOperations.take(8), key = { it.id }) { op ->
                RecentOperationRow(op)
            }
        }
    }
}

@Composable
private fun ConnectionHeroCard(
    connectionState: ConnectionUiState,
    compatibility: CompatibilityAssessment?,
    safetyStatus: SafetyStatus,
    onOpenDiscovery: () -> Unit,
    onRefresh: () -> Unit,
    onDisconnect: () -> Unit
) {
    val colors = TvoraColors.current
    val isConnected = connectionState is ConnectionUiState.Connected

    TvoraCard(
        accentBorder = if (isConnected) colors.emerald.copy(alpha = 0.55f) else colors.border
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusPill(
                text = when (connectionState) {
                    is ConnectionUiState.Connected -> "Connected | ${connectionState.device.connectionMethod.displayName}"
                    is ConnectionUiState.Connecting -> connectionState.stage
                    is ConnectionUiState.Failed -> "Connection Failed"
                    ConnectionUiState.Disconnected -> "No TV Connected"
                },
                color = when (connectionState) {
                    is ConnectionUiState.Connected -> colors.emerald
                    is ConnectionUiState.Connecting -> colors.cyan
                    is ConnectionUiState.Failed -> colors.critical
                    ConnectionUiState.Disconnected -> colors.textSecondary
                },
                containerColor = when (connectionState) {
                    is ConnectionUiState.Connected -> colors.emeraldContainer
                    is ConnectionUiState.Connecting -> colors.cyanContainer
                    is ConnectionUiState.Failed -> colors.criticalContainer
                    ConnectionUiState.Disconnected -> colors.surfaceElevated
                },
                icon = if (isConnected) Icons.Rounded.CheckCircle else Icons.Rounded.Tv
            )

            if (isConnected) {
                StatusPill(
                    text = safetyStatus.displayName,
                    color = colors.cyan,
                    containerColor = colors.cyanContainer,
                    icon = Icons.Rounded.Shield
                )
            } else {
                StatusPill(
                    text = "Local & Private",
                    color = colors.emerald,
                    containerColor = colors.emeraldContainer,
                    icon = Icons.Rounded.Lock
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        when (connectionState) {
            is ConnectionUiState.Connected -> {
                val dev = connectionState.device
                Text(
                    text = dev.deviceName.ifBlank { "${dev.manufacturer} ${dev.model}" },
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${dev.manufacturer} ${dev.model} | ${dev.osFlavor.displayName} (Android ${dev.androidVersion})",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
                Text(
                    text = "${dev.ipAddress}:${dev.adbPort}",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                    color = colors.cyan
                )
                Spacer(modifier = Modifier.height(10.dp))
                if (compatibility != null) {
                    CompatibilityBadge(status = compatibility.status)
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onRefresh,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.emerald,
                            contentColor = Color(0xFF032117)
                        )
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Refresh TV")
                    }
                    OutlinedButton(onClick = onDisconnect) {
                        Icon(Icons.Rounded.LinkOff, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Disconnect")
                    }
                }
            }

            is ConnectionUiState.Connecting -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = colors.emerald,
                        strokeWidth = 2.5.dp
                    )
                    Column {
                        Text(
                            text = "Connecting to ${connectionState.host}:${connectionState.port}",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Check your TV screen if an ADB authorization dialog appears.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                    }
                }
            }

            else -> {
                Text(
                    text = "Ready to tidy your Smart TV",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Find your TV on Wi-Fi, inspect installed packages, clean ad bloat reversibly, and protect your stock setup.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onOpenDiscovery,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.emerald,
                        contentColor = Color(0xFF032117)
                    )
                ) {
                    Icon(Icons.Rounded.Router, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Discover or Connect TV")
                }
            }
        }
    }
}

@Composable
private fun HardwareOverviewCard(
    device: TvDeviceInfo,
    compatibility: CompatibilityAssessment?
) {
    val colors = TvoraColors.current
    TvoraCard {
        Text(
            text = "Live TV Telemetry",
            style = MaterialTheme.typography.titleLarge,
            color = colors.textPrimary
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MetricTile(
                label = "Installed Apps",
                value = device.installedAppCount?.toString() ?: "Unavailable",
                detail = if (device.userAppCount != null && device.disabledAppCount != null) {
                    "${device.userAppCount} user | ${device.disabledAppCount} disabled"
                } else {
                    "Live inventory"
                },
                modifier = Modifier.weight(1f)
            )
            MetricTile(
                label = "Active Home",
                value = device.currentHomeComponent?.substringBefore('/')?.substringAfterLast('.') ?: "Unavailable",
                detail = device.currentHomeComponent ?: "Could not resolve HOME",
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        if (device.storage != null) {
            StorageUsageMeter(
                usedBytes = device.storage!!.usedBytes,
                totalBytes = device.storage!!.totalBytes,
                availableLabel = TvTelemetryParsers.formatBytesReadable(device.storage!!.availableBytes),
                totalLabel = TvTelemetryParsers.formatBytesReadable(device.storage!!.totalBytes)
            )
        } else {
            Text(
                text = "TV Storage: Unavailable (TV firmware restricted /data readout)",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textMuted
            )
        }
        if (compatibility != null) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = compatibility.statusExplanation,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    detail: String,
    modifier: Modifier = Modifier
) {
    val colors = TvoraColors.current
    Surface(
        modifier = modifier,
        color = colors.surfaceElevated,
        shape = MaterialTheme.shapes.medium
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
                maxLines = 1
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun OptimizationSummaryCard(
    report: TvAnalysisReport?,
    onOpenAnalyzer: () -> Unit
) {
    val colors = TvoraColors.current
    TvoraCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Optimization Analysis",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary
                )
                if (report == null) {
                    Text(
                        text = "Run a live scan to inspect optional ad services, duplicate utilities, and storage-heavy apps.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                } else {
                    val safeCount = report.riskCounts[PackageRiskLevel.SAFE_TO_REVIEW] ?: 0
                    val lowCount = report.riskCounts[PackageRiskLevel.LOW_RISK] ?: 0
                    val cautionCount = report.riskCounts[PackageRiskLevel.CAUTION] ?: 0
                    Text(
                        text = "$safeCount safe to review | $lowCount low risk | $cautionCount caution | ${report.duplicateGroups.size} duplicate groups",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.emerald
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Button(
                onClick = onOpenAnalyzer,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.emerald,
                    contentColor = Color(0xFF032117)
                )
            ) {
                Text(if (report == null) "Analyze" else "View Report")
            }
        }
    }
}

private data class QuickActionSpec(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val alwaysActive: Boolean,
    val onClick: () -> Unit
)

@Composable
private fun QuickActionsList(
    isConnected: Boolean,
    onOpenDiscovery: () -> Unit,
    onOpenAnalyzer: () -> Unit,
    onOpenApps: () -> Unit,
    onOpenRecovery: () -> Unit,
    onOpenLauncherStudio: () -> Unit,
    onOpenDiagnostics: () -> Unit
) {
    val items = listOf(
        QuickActionSpec("Discover & Pair TVs", "Automatic Wi-Fi scan, wireless pairing, or manual IP", Icons.Rounded.Router, true, onOpenDiscovery),
        QuickActionSpec("Smart TV Analyzer", "Inspect ad clutter, duplicate utilities, and risks", Icons.Rounded.CleaningServices, false, onOpenAnalyzer),
        QuickActionSpec("Application Manager", "Search, sort, toggle, launch, or uninstall packages", Icons.Rounded.Apps, false, onOpenApps),
        QuickActionSpec("Restore & Recovery Center", "Snapshots, one-tap rollback, and ADB scripts", Icons.Rounded.Restore, true, onOpenRecovery),
        QuickActionSpec("Launcher Studio", "Inspect HOME apps, switch safely, and check restarts", Icons.Rounded.Home, false, onOpenLauncherStudio),
        QuickActionSpec("Diagnostics & Compatibility", "Connection tests, device support matrix, and logs", Icons.Rounded.BugReport, true, onOpenDiagnostics)
    )
    TvoraGroupedSurface {
        items.forEachIndexed { idx, spec ->
            TvoraActionListRow(
                title = spec.title,
                subtitle = spec.subtitle,
                icon = spec.icon,
                activeTint = isConnected || spec.alwaysActive,
                showDivider = idx < items.lastIndex,
                onClick = spec.onClick
            )
        }
    }
}

@Composable
private fun SavedTvQuickCard(
    device: SavedTvDevice,
    onReconnect: () -> Unit
) {
    val colors = TvoraColors.current
    TvoraCard(modifier = Modifier.width(235.dp)) {
        Text(
            text = device.alias,
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary,
            maxLines = 1
        )
        Text(
            text = "${device.manufacturer} ${device.model}",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
            maxLines = 1
        )
        Text(
            text = "${device.host}:${device.adbPort} | Android ${device.androidVersion}",
            style = MaterialTheme.typography.labelMedium,
            color = colors.textMuted,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
            onClick = onReconnect,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Reconnect")
        }
    }
}

@Composable
private fun RecentOperationRow(entry: OperationHistoryEntry) {
    val colors = TvoraColors.current
    val dateFmt = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())
    TvoraCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${entry.operationType.label}: ${entry.appLabel}",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                Text(
                    text = "${entry.packageName} | ${dateFmt.format(Date(entry.timestampMillis))}",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textMuted
                )
            }
            StatusPill(
                text = if (entry.verified) "Verified" else if (entry.succeeded) "Executed" else "Failed",
                color = if (entry.succeeded) colors.emerald else colors.critical,
                containerColor = if (entry.succeeded) colors.emeraldContainer else colors.criticalContainer
            )
        }
    }
}

@Composable
private fun TvHomeShowcaseCard(
    isConnected: Boolean,
    launcherConfig: TvLauncherConfig,
    hasDraftChanges: Boolean,
    previewLabels: List<String>,
    onSelectNightTheme: (TvNightTheme) -> Unit,
    onApplyTheme: () -> Unit,
    onRevertTheme: () -> Unit,
    onOpenLauncherStudio: () -> Unit
) {
    val colors = TvoraColors.current
    TvoraCard(accentBorder = colors.emerald.copy(alpha = 0.45f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "TVORA Home Launcher",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary
                )
                Text(
                    text = "43 themes (33 CleanYourTV + 10 TVORA OLED) with live preview",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
            }
            Spacer(Modifier.width(12.dp))
            OutlinedButton(
                onClick = onOpenLauncherStudio,
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text("Customize")
            }
        }

        Spacer(Modifier.height(10.dp))

        TvStudioLivePreview(
            config = launcherConfig,
            isConnected = isConnected,
            isDraftPreview = hasDraftChanges,
            previewAppLabels = previewLabels
        )

        Spacer(Modifier.height(10.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(TvNightTheme.entries, key = { it.id }) { nt ->
                val selected = launcherConfig.theme == nt
                val accentC = Color(nt.primaryHex)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(nt.canvasHex), Color(nt.surfaceHex))
                            )
                        )
                        .border(
                            width = if (selected) 1.8.dp else 1.dp,
                            color = if (selected) accentC else colors.border,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable { onSelectNightTheme(nt) }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(accentC))
                        Text(
                            text = nt.title,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (hasDraftChanges) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onRevertTheme,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Revert")
                }
                Button(
                    onClick = onApplyTheme,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.emerald,
                        contentColor = Color(0xFF032117)
                    )
                ) {
                    Text(if (isConnected) "Apply & Sync" else "Apply Theme")
                }
            }
        }
    }
}

package com.codebyarnob.tvora.ui.apps

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.codebyarnob.tvora.core.adb.TvTelemetryParsers
import com.codebyarnob.tvora.core.analyzer.TvPackageKnowledgeBase
import com.codebyarnob.tvora.core.model.OperationType
import com.codebyarnob.tvora.core.model.PackageRiskLevel
import com.codebyarnob.tvora.core.model.TvPackageInfo
import com.codebyarnob.tvora.core.security.CommandAllowlistValidator
import com.codebyarnob.tvora.data.ConnectionUiState
import com.codebyarnob.tvora.ui.components.RiskLevelBadge
import com.codebyarnob.tvora.ui.components.StatusPill
import com.codebyarnob.tvora.ui.components.TvoraCard
import com.codebyarnob.tvora.ui.theme.TvoraColors

private enum class AppFilter(val label: String) {
    ALL("All"),
    USER("User Apps"),
    SYSTEM("System Apps"),
    DISABLED("Disabled"),
    LAUNCHERS("Launchers")
}

private enum class AppSort(val label: String) {
    NAME("Name"),
    SIZE("Size"),
    STATUS("Disabled First")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppsScreen(
    connectionState: ConnectionUiState,
    packages: List<TvPackageInfo>,
    protectedPackages: Set<String> = emptySet(),
    onOpenDevices: () -> Unit,
    onRefresh: () -> Unit,
    onInspectPackage: (String) -> Unit,
    onToggleProtect: (String) -> Unit = {},
    onExecuteOp: (TvPackageInfo, OperationType) -> Unit,
    onExecuteBatch: (List<TvPackageInfo>, OperationType) -> Unit,
    onOpenTvAppSettings: () -> Unit
) {
    val colors = TvoraColors.current
    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(AppFilter.ALL) }
    var sort by remember { mutableStateOf(AppSort.NAME) }
    var batchMode by remember { mutableStateOf(false) }
    val selected = remember { mutableStateMapOf<String, Boolean>() }
    var detailPkgName by remember { mutableStateOf<String?>(null) }
    var confirmUninstallPkg by remember { mutableStateOf<TvPackageInfo?>(null) }
    var confirmBatchOp by remember { mutableStateOf<OperationType?>(null) }

    if (connectionState !is ConnectionUiState.Connected) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.Center
        ) {
            TvoraCard {
                Text("Connect a TV to Manage Applications", style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(8.dp))
                Text(
                    "Browse all user and system TV packages, inspect versions and sizes, launch apps, toggle states, or uninstall user-installed apps.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = onOpenDevices,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.emerald,
                        contentColor = Color(0xFF032117)
                    )
                ) {
                    Text("Connect TV")
                }
            }
        }
        return
    }

    val filtered = remember(packages, search, filter, sort) {
        packages
            .filter { pkg ->
                val filterMatch = when (filter) {
                    AppFilter.ALL -> true
                    AppFilter.USER -> !pkg.isSystemApp
                    AppFilter.SYSTEM -> pkg.isSystemApp
                    AppFilter.DISABLED -> !pkg.isEnabled
                    AppFilter.LAUNCHERS -> pkg.isLauncherCandidate
                }
                val queryMatch = search.isBlank() ||
                    pkg.appLabel.contains(search, ignoreCase = true) ||
                    pkg.packageName.contains(search, ignoreCase = true)
                filterMatch && queryMatch
            }
            .let { list ->
                when (sort) {
                    AppSort.NAME -> list.sortedBy { it.appLabel.lowercase() }
                    AppSort.SIZE -> list.sortedByDescending { it.totalKnownSizeBytes ?: -1L }
                    AppSort.STATUS -> list.sortedBy { it.isEnabled }
                }
            }
    }

    val batchSelectedPackages = packages.filter { selected[it.packageName] == true }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    label = { Text("Search name or package ID") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh app list")
                }
                IconButton(onClick = {
                    batchMode = !batchMode
                    if (!batchMode) selected.clear()
                }) {
                    Icon(
                        Icons.Rounded.SelectAll,
                        contentDescription = "Batch selection",
                        tint = if (batchMode) colors.emerald else colors.textSecondary
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AppFilter.entries) { f ->
                    FilterChip(
                        selected = filter == f,
                        onClick = { filter = f },
                        label = { Text(f.label) }
                    )
                }
                items(AppSort.entries) { s ->
                    FilterChip(
                        selected = sort == s,
                        onClick = { sort = s },
                        label = { Text("Sort: ${s.label}") }
                    )
                }
            }

            if (batchMode && batchSelectedPackages.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { confirmBatchOp = OperationType.DISABLE_FOR_USER },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.amber,
                            contentColor = Color(0xFF281800)
                        )
                    ) {
                        Text("Disable (${batchSelectedPackages.size})")
                    }
                    OutlinedButton(
                        onClick = { confirmBatchOp = OperationType.ENABLE_PACKAGE },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Enable (${batchSelectedPackages.size})")
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(filtered, key = { it.packageName }) { pkg ->
                val isCritical = CommandAllowlistValidator.isSystemCriticalPackage(pkg.packageName)
                TvoraCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                detailPkgName = pkg.packageName
                                onInspectPackage(pkg.packageName)
                            },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (batchMode) {
                            Checkbox(
                                checked = selected[pkg.packageName] == true,
                                enabled = !isCritical,
                                onCheckedChange = { checked -> selected[pkg.packageName] = checked }
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = pkg.appLabel,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = pkg.packageName,
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                                color = colors.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusPill(
                                    text = if (pkg.isSystemApp) "System" else "User",
                                    color = if (pkg.isSystemApp) colors.cyan else colors.emerald,
                                    containerColor = if (pkg.isSystemApp) colors.cyanContainer else colors.emeraldContainer
                                )
                                StatusPill(
                                    text = if (pkg.isEnabled) "Enabled" else "Disabled",
                                    color = if (pkg.isEnabled) colors.emerald else colors.amber,
                                    containerColor = if (pkg.isEnabled) colors.emeraldContainer else colors.amberContainer
                                )
                                pkg.totalKnownSizeBytes?.let { sz ->
                                    StatusPill(
                                        text = TvTelemetryParsers.formatBytesReadable(sz),
                                        color = colors.textSecondary,
                                        containerColor = colors.surfaceElevated
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val activeDetail = detailPkgName?.let { name -> packages.firstOrNull { it.packageName == name } }
    if (activeDetail != null) {
        val rule = TvPackageKnowledgeBase.matchRule(activeDetail.packageName)
        val isUserProtected = activeDetail.packageName in protectedPackages
        val isCritical = isUserProtected ||
            CommandAllowlistValidator.isSystemCriticalPackage(activeDetail.packageName) ||
            rule?.riskLevel == PackageRiskLevel.SYSTEM_CRITICAL
        ModalBottomSheet(
            onDismissRequest = { detailPkgName = null },
            containerColor = colors.surfaceElevated
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(activeDetail.appLabel, style = MaterialTheme.typography.headlineMedium)
                Text(activeDetail.packageName, style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RiskLevelBadge(rule?.riskLevel ?: if (isCritical) PackageRiskLevel.SYSTEM_CRITICAL else PackageRiskLevel.UNKNOWN)
                    StatusPill(
                        text = if (activeDetail.isEnabled) "Enabled" else "Disabled",
                        color = if (activeDetail.isEnabled) colors.emerald else colors.amber,
                        containerColor = if (activeDetail.isEnabled) colors.emeraldContainer else colors.amberContainer
                    )
                    if (isUserProtected) {
                        StatusPill(
                            text = "User Protected",
                            color = colors.cyan,
                            containerColor = colors.cyanContainer
                        )
                    }
                }
                Text(
                    "Version: ${activeDetail.versionName ?: "Fetching / Unavailable"} (code ${activeDetail.versionCode ?: "?"})",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    "Size: ${TvTelemetryParsers.formatBytesReadable(activeDetail.totalKnownSizeBytes)} | Path: ${activeDetail.installPath ?: "Unavailable"}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
                if (rule != null) {
                    Text(
                        text = "Evidence: ${rule.reason} (${rule.evidence})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textPrimary
                    )
                    Text(
                        text = "Potential impact: ${rule.sideEffects}",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.amber
                    )
                }
                OutlinedButton(
                    onClick = { onToggleProtect(activeDetail.packageName) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isUserProtected) "Remove from Protected List" else "Keep & Add to Protected List")
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onExecuteOp(activeDetail, OperationType.LAUNCH_APP) },
                        enabled = activeDetail.isEnabled,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Launch")
                    }
                    OutlinedButton(
                        onClick = onOpenTvAppSettings,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("TV Settings")
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (activeDetail.isEnabled) {
                        Button(
                            onClick = {
                                onExecuteOp(activeDetail, OperationType.DISABLE_FOR_USER)
                                detailPkgName = null
                            },
                            enabled = !isCritical,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.amber,
                                contentColor = Color(0xFF281800)
                            )
                        ) {
                            Icon(Icons.Rounded.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isCritical) "Protected" else "Disable")
                        }
                    } else {
                        Button(
                            onClick = {
                                onExecuteOp(activeDetail, OperationType.ENABLE_PACKAGE)
                                detailPkgName = null
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.emerald,
                                contentColor = Color(0xFF032117)
                            )
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Enable")
                        }
                    }
                    if (!activeDetail.isSystemApp) {
                        OutlinedButton(
                            onClick = { confirmUninstallPkg = activeDetail },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = colors.critical, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Uninstall", color = colors.critical)
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    confirmUninstallPkg?.let { pkg ->
        AlertDialog(
            onDismissRequest = { confirmUninstallPkg = null },
            title = { Text("Uninstall ${pkg.appLabel}?") },
            text = {
                Text("This permanently uninstalls user-installed app ${pkg.packageName} from the TV. System apps can never be uninstalled here.")
            },
            dismissButton = { TextButton(onClick = { confirmUninstallPkg = null }) { Text("Cancel") } },
            confirmButton = {
                Button(
                    onClick = {
                        onExecuteOp(pkg, OperationType.UNINSTALL_USER_APP)
                        confirmUninstallPkg = null
                        detailPkgName = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.critical)
                ) { Text("Uninstall") }
            }
        )
    }

    confirmBatchOp?.let { op ->
        AlertDialog(
            onDismissRequest = { confirmBatchOp = null },
            title = { Text("${op.label} (${batchSelectedPackages.size} apps)?") },
            text = {
                Text("TVORA will record a Restore Point first, execute each operation sequentially, and verify results live.")
            },
            dismissButton = { TextButton(onClick = { confirmBatchOp = null }) { Text("Cancel") } },
            confirmButton = {
                Button(
                    onClick = {
                        onExecuteBatch(batchSelectedPackages, op)
                        confirmBatchOp = null
                        batchMode = false
                        selected.clear()
                    }
                ) { Text("Confirm") }
            }
        )
    }
}

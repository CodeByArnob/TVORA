package com.codebyarnob.tvora.ui.scan

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.codebyarnob.tvora.core.analyzer.scan.TvScanEngine
import com.codebyarnob.tvora.core.model.FullScanResult
import com.codebyarnob.tvora.core.model.PackageSafetyTier
import com.codebyarnob.tvora.core.model.PackageScanResult
import com.codebyarnob.tvora.ui.components.GlassElevation
import com.codebyarnob.tvora.ui.components.SafetyTierBadge
import com.codebyarnob.tvora.ui.components.StatusPill
import com.codebyarnob.tvora.ui.components.TvoraCard
import com.codebyarnob.tvora.ui.components.TvoraGlassBottomBar
import com.codebyarnob.tvora.ui.components.tierColors
import com.codebyarnob.tvora.ui.theme.TvoraColors
import java.util.Locale

@Composable
fun ScanResultsScreen(
    result: FullScanResult,
    selectedPackages: Set<String>,
    protectedPackages: Set<String> = emptySet(),
    onTogglePackage: (String) -> Unit,
    onToggleProtect: (String) -> Unit = {},
    onSelectAllTier: (PackageSafetyTier) -> Unit,
    onClearSelection: () -> Unit,
    onProceedToCleanup: () -> Unit,
    onRescan: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = TvoraColors.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }

    val tabs = remember(result) {
        listOf(
            "Review (${result.safeToReview.size})",
            "All (${result.packages.size})",
            "Keep (${result.recommendedToKeep.size})",
            "Caution (${result.cautionPackages.size})",
            "Critical (${result.systemCritical.size})",
            "Unknown (${result.unknownPackages.size})"
        )
    }

    val filtered = remember(result, selectedTab, searchQuery) {
        val base = when (selectedTab) {
            0 -> result.safeToReview
            1 -> result.packages
            2 -> result.recommendedToKeep
            3 -> result.cautionPackages
            4 -> result.systemCritical
            else -> result.unknownPackages
        }
        if (searchQuery.isBlank()) base else {
            base.filter {
                it.appLabel.contains(searchQuery, ignoreCase = true) ||
                    it.packageName.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                TvoraCard(
                    accentBorder = colors.emerald.copy(alpha = 0.45f),
                    elevation = GlassElevation.ELEVATED
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(result.deviceModel, style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = "${result.androidVersion} · ${String.format(Locale.US, "%.1fs", result.scanDurationMs / 1000.0)} scan",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary
                            )
                        }
                        IconButton(onClick = onRescan) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Rescan", tint = colors.emerald)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            val (fg, bg) = tierColors(PackageSafetyTier.SAFE_TO_REVIEW, colors)
                            StatusPill("${result.safeToReview.size} Review", fg, bg)
                        }
                        item {
                            val (fg, bg) = tierColors(PackageSafetyTier.RECOMMENDED_TO_KEEP, colors)
                            StatusPill("${result.recommendedToKeep.size} Keep", fg, bg)
                        }
                        item {
                            val (fg, bg) = tierColors(PackageSafetyTier.CAUTION, colors)
                            StatusPill("${result.cautionPackages.size} Caution", fg, bg)
                        }
                        item {
                            val (fg, bg) = tierColors(PackageSafetyTier.SYSTEM_CRITICAL, colors)
                            StatusPill("${result.systemCritical.size} Critical", fg, bg)
                        }
                        item {
                            StatusPill("${result.unknownPackages.size} Unknown", colors.textSecondary, colors.surfaceElevated)
                        }
                    }
                }
            }

            item {
                val total = result.storage.internalTotalBytes.coerceAtLeast(1L)
                val usedRatio = (result.storage.internalUsedBytes.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                TvoraCard {
                    Text("Accessible Storage Summary", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "${TvScanEngine.formatBytes(result.storage.internalFreeBytes)} free of ${TvScanEngine.formatBytes(result.storage.internalTotalBytes)}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.emerald
                    )
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { usedRatio },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = colors.emerald,
                        trackColor = colors.surfaceElevated
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = result.storage.measurementNote,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textMuted
                    )
                    if (result.storage.largeFiles.isNotEmpty() || result.storage.tempFiles.isNotEmpty() || result.storage.duplicateFileGroups.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Found ${result.storage.largeFiles.size} large/download file(s), ${result.storage.tempFiles.size} temp file(s), ${result.storage.duplicateFileGroups.size} SHA-256 verified duplicate group(s), and ${result.storage.emptyDirectoryPaths.size} empty folder(s).",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.cyan
                        )
                    }
                }
            }

            if (result.unsupportedCapabilities.isNotEmpty()) {
                item {
                    TvoraCard(accentBorder = colors.amber.copy(alpha = 0.45f)) {
                        Text("Android Platform Scope Notes", style = MaterialTheme.typography.titleMedium, color = colors.amber)
                        Spacer(Modifier.height(4.dp))
                        result.unsupportedCapabilities.forEach { note ->
                            Text("• $note", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Search scanned packages") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    tabs.forEachIndexed { idx, label ->
                        item {
                            FilterChip(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    TvoraCard {
                        Text("No packages match this filter.", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                    }
                }
            } else {
                items(filtered, key = { it.packageName }) { pkg ->
                    val isUserProtected = pkg.packageName in protectedPackages || pkg.isProtectedByUser
                    val canSelect = pkg.tier != PackageSafetyTier.SYSTEM_CRITICAL &&
                        pkg.tier != PackageSafetyTier.UNKNOWN &&
                        !isUserProtected &&
                        (pkg.canDisable || pkg.canUninstall)
                    ScanResultPackageRow(
                        pkg = pkg,
                        selected = pkg.packageName in selectedPackages,
                        isUserProtected = isUserProtected,
                        canSelect = canSelect,
                        onToggleSelect = { onTogglePackage(pkg.packageName) },
                        onToggleProtect = { onToggleProtect(pkg.packageName) }
                    )
                }
            }
        }

        TvoraGlassBottomBar {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${selectedPackages.size} selected",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = {
                        if (selectedPackages.isNotEmpty()) onClearSelection()
                        else onSelectAllTier(PackageSafetyTier.SAFE_TO_REVIEW)
                    }
                ) {
                    Text(if (selectedPackages.isNotEmpty()) "Clear" else "Select Eligible")
                }
                Button(
                    onClick = onProceedToCleanup,
                    enabled = selectedPackages.isNotEmpty(),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.emerald,
                        contentColor = Color(0xFF032117)
                    )
                ) {
                    Text("Review Selected")
                }
            }
        }
    }
}

@Composable
private fun ScanResultPackageRow(
    pkg: PackageScanResult,
    selected: Boolean,
    isUserProtected: Boolean,
    canSelect: Boolean,
    onToggleSelect: () -> Unit,
    onToggleProtect: () -> Unit
) {
    val colors = TvoraColors.current
    var expanded by remember { mutableStateOf(false) }

    TvoraCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = selected,
                enabled = canSelect,
                onCheckedChange = { onToggleSelect() }
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(pkg.appLabel, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    pkg.packageName,
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                    color = colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SafetyTierBadge(pkg.tier)
                    if (isUserProtected) {
                        StatusPill("Protected", colors.cyan, colors.cyanContainer, icon = Icons.Rounded.Shield)
                    }
                    if (!pkg.isEnabled) {
                        StatusPill("Disabled", colors.amber, colors.amberContainer)
                    }
                    if (pkg.sizeMeasured) {
                        StatusPill(TvScanEngine.formatBytes(pkg.estimatedApkBytes), colors.textSecondary, colors.surfaceElevated)
                    }
                }
            }
            IconButton(onClick = onToggleProtect) {
                Icon(
                    imageVector = if (isUserProtected) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                    contentDescription = "Protect package",
                    tint = if (isUserProtected) colors.cyan else colors.textMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = "Details",
                tint = colors.textSecondary
            )
        }

        if (expanded) {
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                pkg.tierReasons.forEach { reason ->
                    Text("• $reason", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                }
                Text(
                    "Version: ${pkg.versionName} (${pkg.versionCode}) · ${if (pkg.isSystemApp) "System" else "User"} app",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary
                )
                Text(
                    "Components declared: ${pkg.declaredServicesCount} services, ${pkg.declaredReceiversCount} receivers (Boot/Startup: ${pkg.bootReceiversCount}). ${pkg.backgroundNote}",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textMuted
                )
                Text(
                    "Impact: ${pkg.potentialConsequences}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.amber
                )
            }
        }
    }
}

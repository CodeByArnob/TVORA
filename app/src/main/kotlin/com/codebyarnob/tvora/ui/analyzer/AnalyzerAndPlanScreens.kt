package com.codebyarnob.tvora.ui.analyzer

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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.codebyarnob.tvora.core.adb.TvTelemetryParsers
import com.codebyarnob.tvora.core.model.AnalyzerFinding
import com.codebyarnob.tvora.core.model.CleanupPlan
import com.codebyarnob.tvora.core.model.ExecutionProgress
import com.codebyarnob.tvora.core.model.ExecutionStepStatus
import com.codebyarnob.tvora.core.model.PackageCategory
import com.codebyarnob.tvora.core.model.PackageRiskLevel
import com.codebyarnob.tvora.core.model.TvAnalysisReport
import com.codebyarnob.tvora.data.ConnectionUiState
import com.codebyarnob.tvora.ui.components.CompatibilityBadge
import com.codebyarnob.tvora.ui.components.RiskLevelBadge
import com.codebyarnob.tvora.ui.components.SectionHeader
import com.codebyarnob.tvora.ui.components.StatusPill
import com.codebyarnob.tvora.ui.components.TvoraCard
import com.codebyarnob.tvora.ui.components.TvoraGroupedSurface
import com.codebyarnob.tvora.ui.components.confirmIfEnabled
import com.codebyarnob.tvora.ui.theme.TvoraColors

@Composable
fun AnalyzerScreen(
    connectionState: ConnectionUiState,
    report: TvAnalysisReport?,
    isAnalyzing: Boolean,
    analysisStage: String,
    onRunScan: () -> Unit,
    onRunLocalScan: () -> Unit = {},
    onOpenDevices: () -> Unit,
    onBuildCleanupPlan: (List<AnalyzerFinding>) -> Unit
) {
    val colors = TvoraColors.current
    var selectedRiskFilter by remember { mutableStateOf<PackageRiskLevel?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    val selectedPackages = remember { mutableStateMapOf<String, Boolean>() }

    LaunchedEffect(report) {
        if (report != null) {
            selectedPackages.clear()
            report.findings.forEach { f ->
                if (f.selectedForPlan) selectedPackages[f.packageInfo.packageName] = true
            }
        }
    }

    if (connectionState !is ConnectionUiState.Connected) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            TvoraCard {
                Text(
                    text = "Connect a TV to Run Remote ADB Analysis",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textPrimary
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Smart TV Analyzer inspects live packages, vendor ad components, duplicate apps, and storage usage on your TV over ADB — or you can inspect this Android device locally.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
                Spacer(Modifier.height(14.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onOpenDevices,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.emerald,
                            contentColor = Color(0xFF032117)
                        )
                    ) {
                        Text("Go to Devices & Discovery")
                    }
                    OutlinedButton(
                        onClick = onRunLocalScan,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text("Run 10-Stage On-Device Scan")
                    }
                }
            }
        }
        return
    }

    val chosenFindings = remember(report, selectedPackages.toMap()) {
        report?.findings?.filter { selectedPackages[it.packageInfo.packageName] == true }.orEmpty()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            TvoraCard(accentBorder = colors.emerald.copy(alpha = 0.45f)) {
                Text(
                    text = "Smart TV Analyzer",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Scans live TV packages, explains why each item is classified, and never disables unknown or system-critical components automatically.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
                if (isAnalyzing) {
                    Spacer(Modifier.height(12.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = colors.emerald,
                            strokeWidth = 2.5.dp
                        )
                        Text(analysisStage, style = MaterialTheme.typography.bodyMedium, color = colors.cyan)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onRunScan,
                        enabled = !isAnalyzing,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.emerald,
                            contentColor = Color(0xFF032117)
                        )
                    ) {
                        Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (report == null) "Scan TV Now" else "Re-Scan TV")
                    }
                    if (chosenFindings.isNotEmpty()) {
                        OutlinedButton(onClick = { onBuildCleanupPlan(chosenFindings) }) {
                            Text("Preview Plan (${chosenFindings.size})")
                        }
                    }
                }
            }
        }

        if (report != null) {
            item {
                val safeToReviewCount = report.findings.count {
                    it.riskLevel == PackageRiskLevel.SAFE_TO_REVIEW || it.riskLevel == PackageRiskLevel.LOW_RISK
                }
                val adCount = report.findings.count { PackageCategory.VENDOR_ADS in it.categories }
                val telemetryCount = report.findings.count { PackageCategory.TELEMETRY_TRACKING in it.categories }
                val bloatCount = report.findings.count { PackageCategory.PARTNER_BLOAT in it.categories }
                val userCount = report.findings.count { PackageCategory.USER_INSTALLED in it.categories }

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "WE FOUND",
                                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.6.sp),
                                color = colors.textMuted
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "$safeToReviewCount",
                                    style = MaterialTheme.typography.headlineLarge.copy(
                                        fontSize = 44.sp,
                                        fontWeight = FontWeight.Light
                                    ),
                                    color = colors.emerald
                                )
                                Text(
                                    text = "packages worth\nreviewing",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = colors.textPrimary
                                )
                            }
                            Text(
                                text = "${report.deviceTitle} | ${report.totalPackages} total packages",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary
                            )
                        }
                        CompatibilityBadge(status = report.compatibilityAssessment.status)
                    }

                    TvoraGroupedSurface {
                        val rows = listOf(
                            "Ad & promo services" to adCount,
                            "Tracking & analytics" to telemetryCount,
                            "Brand bloatware & extras" to bloatCount,
                            "User-installed apps" to userCount
                        )
                        rows.forEachIndexed { idx, (label, count) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(label, style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
                                Text(
                                    text = "$count",
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace),
                                    color = if (count > 0) colors.emerald else colors.textMuted
                                )
                            }
                            if (idx < rows.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    color = colors.border.copy(alpha = 0.45f)
                                )
                            }
                        }
                    }

                    Text(
                        text = "What stays untouched: Streaming apps you use, Live TV, HDMI inputs, remotes, keyboard, Settings, and core Android services.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = colors.emerald,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "A Restore Point is saved first, so every change can be put back.",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textSecondary
                        )
                    }

                    if (chosenFindings.isNotEmpty()) {
                        Button(
                            onClick = { onBuildCleanupPlan(chosenFindings) },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.emerald,
                                contentColor = Color(0xFF032117)
                            )
                        ) {
                            Text("Preview Cleanup Plan (${chosenFindings.size} selected)")
                        }
                    }
                }
            }

            if (report.duplicateGroups.isNotEmpty()) {
                item {
                    TvoraCard(accentBorder = colors.amber.copy(alpha = 0.5f)) {
                        Text(
                            "Duplicate Applications Detected",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.amber
                        )
                        Spacer(Modifier.height(6.dp))
                        report.duplicateGroups.forEach { dup ->
                            Text(
                                "- ${dup.groupTitle}: ${dup.packageNames.joinToString(", ")}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary
                            )
                            Text(
                                "  ${dup.note}",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary
                            )
                        }
                    }
                }
            }

            if (report.storageHeavyPackages.isNotEmpty()) {
                item {
                    TvoraCard {
                        Text(
                            "Storage-Heavy Applications (Measured APK Size)",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.cyan
                        )
                        Spacer(Modifier.height(6.dp))
                        report.storageHeavyPackages.take(5).forEach { pkg ->
                            Text(
                                "- ${pkg.appLabel} (${pkg.packageName}) - ${TvTelemetryParsers.formatBytesReadable(pkg.totalKnownSizeBytes)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary
                            )
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Search analyzed packages") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedRiskFilter == null,
                            onClick = { selectedRiskFilter = null },
                            label = { Text("All (${report.findings.size})") }
                        )
                    }
                    items(PackageRiskLevel.entries) { level ->
                        val count = report.riskCounts[level] ?: 0
                        FilterChip(
                            selected = selectedRiskFilter == level,
                            onClick = {
                                selectedRiskFilter = if (selectedRiskFilter == level) null else level
                            },
                            label = { Text("${level.label} ($count)") }
                        )
                    }
                }
            }

            val filtered = report.findings.filter { f ->
                (selectedRiskFilter == null || f.riskLevel == selectedRiskFilter) &&
                    (searchQuery.isBlank() ||
                        f.packageInfo.appLabel.contains(searchQuery, ignoreCase = true) ||
                        f.packageInfo.packageName.contains(searchQuery, ignoreCase = true))
            }

            items(filtered, key = { it.packageInfo.packageName }) { finding ->
                AnalyzerFindingCard(
                    finding = finding,
                    isSelected = selectedPackages[finding.packageInfo.packageName] == true,
                    onToggleSelect = { checked ->
                        if (finding.riskLevel != PackageRiskLevel.SYSTEM_CRITICAL) {
                            selectedPackages[finding.packageInfo.packageName] = checked
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun AnalyzerFindingCard(
    finding: AnalyzerFinding,
    isSelected: Boolean,
    onToggleSelect: (Boolean) -> Unit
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
                checked = isSelected,
                enabled = finding.riskLevel != PackageRiskLevel.SYSTEM_CRITICAL && finding.packageInfo.isEnabled,
                onCheckedChange = onToggleSelect
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = finding.packageInfo.appLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                Text(
                    text = finding.packageInfo.packageName,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textMuted
                )
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    RiskLevelBadge(finding.riskLevel)
                    if (!finding.packageInfo.isEnabled) {
                        StatusPill("Disabled", colors.textMuted, colors.surfaceElevated)
                    }
                    if (finding.packageInfo.hasRunningService) {
                        StatusPill("Active Service", colors.amber, colors.amberContainer)
                    }
                }
            }
            Icon(
                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = "Details",
                tint = colors.textSecondary
            )
        }

        if (expanded) {
            Spacer(Modifier.height(10.dp))
            Surface(
                color = colors.surfaceElevated,
                shape = MaterialTheme.shapes.small
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Why classified: ${finding.reason}", style = MaterialTheme.typography.bodyMedium)
                    Text("Evidence: ${finding.evidence}", style = MaterialTheme.typography.labelMedium, color = colors.cyan)
                    Text("Expected impact: ${finding.expectedImpact}", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                    Text("Possible side effects: ${finding.potentialSideEffects}", style = MaterialTheme.typography.bodyMedium, color = colors.amber)
                    Text(
                        "Restore: ${if (finding.restoreAvailable) "Reversible via Restore Point (pm enable)" else "Protected"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.emerald
                    )
                }
            }
        }
    }
}

@Composable
fun CleanupPlanScreen(
    plan: CleanupPlan?,
    executionProgress: ExecutionProgress?,
    hapticsEnabled: Boolean,
    onToggleItem: (String) -> Unit,
    onExecutePlan: (CleanupPlan) -> Unit,
    onCancelExecution: () -> Unit,
    onOpenRecovery: () -> Unit,
    onBack: () -> Unit
) {
    val colors = TvoraColors.current
    val haptics = LocalHapticFeedback.current
    var confirmedReview by remember { mutableStateOf(false) }

    if (plan == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.Center
        ) {
            TvoraCard {
                Text("No Cleanup Plan Selected", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text(
                    "Select applications in the Smart TV Analyzer first to preview exact commands before execution.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
                Spacer(Modifier.height(12.dp))
                Button(onClick = onBack) { Text("Back to Analyzer") }
            }
        }
        return
    }

    val activeExecution = executionProgress?.takeIf { it.planId == plan.id }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            TvoraCard(accentBorder = colors.cyan.copy(alpha = 0.5f)) {
                Text("Cleanup Plan Preview - ${plan.deviceModel}", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Nothing executes until you explicitly confirm below. TVORA creates an automatic local Restore Point before applying step 1.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
                if (plan.compatibilityNotes.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    plan.compatibilityNotes.forEach { note ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = colors.amber, modifier = Modifier.size(16.dp))
                            Text(note, style = MaterialTheme.typography.bodyMedium, color = colors.amber)
                        }
                    }
                }
            }
        }

        if (activeExecution != null) {
            item {
                ExecutionProgressCard(
                    progress = activeExecution,
                    onCancel = onCancelExecution,
                    onOpenRecovery = onOpenRecovery
                )
            }
        }

        item {
            val included = plan.items.count { it.isIncluded }
            SectionHeader(
                title = "Planned Operations ($included/${plan.items.size})",
                subtitle = "Exact commands verified against allowlist"
            )
        }

        items(plan.items, key = { it.packageName }) { item ->
            TvoraCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = item.isIncluded,
                        enabled = activeExecution == null || activeExecution.isFinished,
                        onCheckedChange = { onToggleItem(item.packageName) }
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.appLabel, style = MaterialTheme.typography.titleMedium)
                        Text(item.packageName, style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                    }
                    RiskLevelBadge(item.riskLevel)
                }
                Spacer(Modifier.height(6.dp))
                Text("Operation: ${item.operationType.label}", style = MaterialTheme.typography.bodyMedium, color = colors.cyan)
                Spacer(Modifier.height(4.dp))
                Surface(
                    color = colors.surfaceElevated,
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        text = item.commandPreview,
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                        color = colors.textPrimary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text("Expected result: ${item.expectedImpact}", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                Text("Side effects: ${item.sideEffects}", style = MaterialTheme.typography.bodyMedium, color = colors.amber)
                Text("Restore: ${item.restoreInstructions}", style = MaterialTheme.typography.labelMedium, color = colors.emerald)
            }
        }

        item {
            TvoraCard(accentBorder = colors.emerald.copy(alpha = 0.5f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = confirmedReview,
                        onCheckedChange = { confirmedReview = it }
                    )
                    Text(
                        text = "I have reviewed each package, its side effects, and confirm creating a Restore Point and applying the selected items.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onBack, modifier = Modifier.weight(1f)) {
                        Text("Cancel Safely")
                    }
                    Button(
                        onClick = {
                            haptics.confirmIfEnabled(hapticsEnabled)
                            onExecutePlan(plan)
                        },
                        enabled = confirmedReview &&
                            plan.items.any { it.isIncluded } &&
                            (activeExecution == null || activeExecution.isFinished),
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.emerald,
                            contentColor = Color(0xFF032117)
                        )
                    ) {
                        Text("Apply Cleanup")
                    }
                }
            }
        }
    }
}

@Composable
private fun ExecutionProgressCard(
    progress: ExecutionProgress,
    onCancel: () -> Unit,
    onOpenRecovery: () -> Unit
) {
    val colors = TvoraColors.current
    val ratio = if (progress.totalCount > 0) {
        progress.results.size.toFloat() / progress.totalCount.toFloat()
    } else {
        1f
    }

    TvoraCard(
        accentBorder = if (progress.abortedDueToCriticalError) colors.critical else colors.emerald
    ) {
        Text(
            text = when {
                progress.abortedDueToCriticalError -> "Execution Halted (Critical Error)"
                progress.isCancelled -> "Execution Cancelled"
                progress.isFinished -> "Cleanup Complete & Verified"
                else -> "Executing step ${progress.currentIndex + 1} of ${progress.totalCount}..."
            },
            style = MaterialTheme.typography.titleLarge,
            color = if (progress.abortedDueToCriticalError) colors.critical else colors.emerald
        )
        if (!progress.abortReason.isNullOrBlank()) {
            Text(progress.abortReason!!, style = MaterialTheme.typography.bodyMedium, color = colors.critical)
        }
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { ratio },
            modifier = Modifier.fillMaxWidth(),
            color = if (progress.abortedDueToCriticalError) colors.critical else colors.emerald
        )
        Spacer(Modifier.height(10.dp))
        progress.results.forEach { res ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${res.appLabel} (${res.status.label})",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = if (res.status == ExecutionStepStatus.VERIFIED || res.status == ExecutionStepStatus.SUCCEEDED) {
                        Icons.Rounded.CheckCircle
                    } else {
                        Icons.Rounded.ErrorOutline
                    },
                    contentDescription = null,
                    tint = if (res.status == ExecutionStepStatus.FAILED) colors.critical else colors.emerald,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        if (progress.isFinished && !progress.abortedDueToCriticalError && !progress.isCancelled) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = colors.emerald, modifier = Modifier.size(16.dp))
                    Text("Restore point saved on this phone.", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = colors.emerald, modifier = Modifier.size(16.dp))
                    Text("Verified live package states on TV.", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                }
            }
            Spacer(Modifier.height(10.dp))
        }
        if (!progress.isFinished) {
            OutlinedButton(onClick = onCancel, shape = RoundedCornerShape(50)) { Text("Stop After Current Step") }
        } else {
            OutlinedButton(onClick = onOpenRecovery, shape = RoundedCornerShape(50), modifier = Modifier.fillMaxWidth()) {
                Text("Open Recovery Center")
            }
        }
    }
}

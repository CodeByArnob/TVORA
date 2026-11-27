package com.codebyarnob.tvora.ui.scan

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.codebyarnob.tvora.core.analyzer.scan.TvScanEngine
import com.codebyarnob.tvora.core.model.PackageScanResult
import com.codebyarnob.tvora.ui.components.GlassElevation
import com.codebyarnob.tvora.ui.components.SafetyTierBadge
import com.codebyarnob.tvora.ui.components.StatusPill
import com.codebyarnob.tvora.ui.components.TvoraCard
import com.codebyarnob.tvora.ui.theme.TvoraColors

@Composable
fun CleanupConfirmScreen(
    selectedPackages: List<PackageScanResult>,
    onConfirmCleanup: (List<PackageScanResult>) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = TvoraColors.current
    val totalApkBytes = selectedPackages.sumOf { it.estimatedApkBytes }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            TvoraCard(
                accentBorder = colors.amber.copy(alpha = 0.6f),
                elevation = GlassElevation.ELEVATED
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = colors.amber)
                    Text("Review Before Applying Changes", style = MaterialTheme.typography.titleLarge)
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Verify each selected item below. For user-installed apps, Android prompts you to uninstall; for system packages, TVORA uses reversible `pm disable-user --user 0` over authorized ADB or directs you to App Info.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
                if (totalApkBytes > 0L) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Measured APK footprint of selected user apps: ${TvScanEngine.formatBytes(totalApkBytes)} (actual OS storage reclaimed depends on uninstall vs disable).",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.emerald
                    )
                }
            }
        }

        items(selectedPackages, key = { it.packageName }) { pkg ->
            TvoraCard {
                Text(pkg.appLabel, style = MaterialTheme.typography.titleMedium)
                Text(
                    pkg.packageName,
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                    color = colors.textMuted
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SafetyTierBadge(pkg.tier)
                    StatusPill(
                        text = if (pkg.canUninstall && !pkg.isSystemApp) "Uninstall" else "Disable (Reversible)",
                        color = if (pkg.canUninstall && !pkg.isSystemApp) colors.critical else colors.emerald,
                        containerColor = if (pkg.canUninstall && !pkg.isSystemApp) colors.criticalContainer else colors.emeraldContainer
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = pkg.potentialConsequences,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
            }
        }

        item {
            TvoraCard(accentBorder = colors.emerald.copy(alpha = 0.4f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = colors.emerald, modifier = Modifier.size(18.dp))
                    Text(
                        text = "System-critical and unknown packages are never silently modified.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onBack,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text("Back")
                    }
                    Button(
                        onClick = { onConfirmCleanup(selectedPackages) },
                        enabled = selectedPackages.isNotEmpty(),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.emerald,
                            contentColor = Color(0xFF032117)
                        )
                    ) {
                        Text("Proceed (${selectedPackages.size})")
                    }
                }
            }
        }
    }
}

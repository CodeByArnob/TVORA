package com.codebyarnob.tvora.ui.diagnostics

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.codebyarnob.tvora.core.model.CompatibilityAssessment
import com.codebyarnob.tvora.core.model.DiagnosticLogEntry
import com.codebyarnob.tvora.core.model.DiagnosticReport
import com.codebyarnob.tvora.core.model.TvCompatibilityProfile
import com.codebyarnob.tvora.data.ConnectionUiState
import com.codebyarnob.tvora.ui.components.CompatibilityBadge
import com.codebyarnob.tvora.ui.components.SectionHeader
import com.codebyarnob.tvora.ui.components.StatusPill
import com.codebyarnob.tvora.ui.components.TvoraCard
import com.codebyarnob.tvora.ui.theme.TvoraColors
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Composable
fun DiagnosticsScreen(
    connectionState: ConnectionUiState,
    compatibility: CompatibilityAssessment?,
    profiles: List<TvCompatibilityProfile>,
    diagnosticReport: DiagnosticReport?,
    logs: List<DiagnosticLogEntry>,
    redactEnabled: Boolean,
    onRunDiagnostics: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val colors = TvoraColors.current
    val context = LocalContext.current
    val json = Json { prettyPrint = true }

    var searchQuery by remember { mutableStateOf("") }
    var selectedBrand by remember { mutableStateOf("All") }

    val topBrands = remember(profiles) {
        val counts = profiles.groupingBy { it.brand }.eachCount()
        listOf("All") + counts.entries.sortedByDescending { it.value }.take(12).map { it.key }
    }

    val filteredProfiles = remember(profiles, searchQuery, selectedBrand) {
        profiles.filter { p ->
            val brandOk = selectedBrand == "All" || p.brand.equals(selectedBrand, ignoreCase = true)
            val qOk = searchQuery.isBlank() ||
                p.displayTitle.contains(searchQuery, ignoreCase = true) ||
                p.brand.contains(searchQuery, ignoreCase = true) ||
                p.id.contains(searchQuery, ignoreCase = true) ||
                p.riskNotes.contains(searchQuery, ignoreCase = true)
            brandOk && qOk
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            TvoraCard(accentBorder = colors.cyan.copy(alpha = 0.5f)) {
                Text("Diagnostics & Support Center", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (redactEnabled) {
                        "Auto-Redaction ON: IP addresses, serial numbers, pairing PINs, and ADB keys are stripped automatically before copying or sharing."
                    } else {
                        "Auto-Redaction OFF: Diagnostic exports include full network details."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onRunDiagnostics,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.emerald,
                            contentColor = Color(0xFF032117)
                        )
                    ) {
                        Icon(Icons.Rounded.BugReport, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Run Checks")
                    }
                    OutlinedButton(
                        onClick = {
                            val rep = diagnosticReport
                            if (rep == null) {
                                onShowMessage("Run diagnostics first.")
                            } else {
                                val text = json.encodeToString(rep)
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("TVORA Diagnostics", text))
                                onShowMessage("Redacted report copied to clipboard.")
                            }
                        },
                        enabled = diagnosticReport != null,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Copy")
                    }
                }
                if (diagnosticReport != null) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            val text = json.encodeToString(diagnosticReport)
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "TVORA Diagnostic Report")
                                putExtra(Intent.EXTRA_TEXT, text)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Share Diagnostic Report"))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Share Diagnostic Report")
                    }
                }
            }
        }

        if (diagnosticReport != null) {
            item {
                SectionHeader(
                    title = "Live Connection & Capability Checks",
                    subtitle = diagnosticReport.deviceSummary
                )
            }
            items(diagnosticReport.checks, key = { it.id }) { check ->
                TvoraCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(check.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        StatusPill(
                            text = if (check.passed) "PASS" else "FAIL",
                            color = if (check.passed) colors.emerald else colors.critical,
                            containerColor = if (check.passed) colors.emeraldContainer else colors.criticalContainer
                        )
                    }
                    Text(check.summary, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                    Text(check.detail, style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                }
            }
        }

        if (compatibility != null) {
            item {
                TvoraCard {
                    Text("Active TV Compatibility Report", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    CompatibilityBadge(compatibility.status)
                    Spacer(Modifier.height(6.dp))
                    Text(compatibility.statusExplanation, style = MaterialTheme.typography.bodyMedium)
                    Text("Provenance: ${compatibility.source.label}", style = MaterialTheme.typography.labelMedium, color = colors.cyan)
                }
            }
        }

        item {
            SectionHeader(
                title = "TV Compatibility Catalog (${profiles.size})",
                subtitle = "${filteredProfiles.size} matching profiles across verified reference & CleanYourTV community entries"
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search TV model, brand, chipset, or note...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(topBrands) { brand ->
                    FilterChip(
                        selected = selectedBrand == brand,
                        onClick = { selectedBrand = brand },
                        label = { Text(brand) }
                    )
                }
            }
        }

        items(filteredProfiles.take(60), key = { it.id }) { profile ->
            TvoraCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = profile.displayTitle,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "${profile.brand} | ${profile.osFlavor.displayName} | ${profile.source.label}",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textMuted
                        )
                    }
                    CompatibilityBadge(profile.status)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = profile.riskNotes,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Launcher Switch: ${if (profile.launcherReplacementEligible) "Allowed" else "Locked"} | Safe Review List: ${profile.safeCleanupPackages.size} pkgs | ${profile.contributorRef}",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.cyan
                )
            }
        }

        item {
            SectionHeader(
                title = "Application Logs (Local)",
                subtitle = "${logs.size} recent events"
            )
        }

        items(logs.take(30), key = { it.id }) { log ->
            TvoraCard {
                Text("[${log.level}] ${log.category}", style = MaterialTheme.typography.labelLarge, color = colors.cyan)
                Text(log.message, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                if (!log.errorCode.isNullOrBlank()) {
                    Text(
                        "Code: ${log.errorCode}",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                        color = colors.critical
                    )
                }
            }
        }
    }
}

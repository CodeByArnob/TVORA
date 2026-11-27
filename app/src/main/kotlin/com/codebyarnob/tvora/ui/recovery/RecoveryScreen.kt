package com.codebyarnob.tvora.ui.recovery

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.codebyarnob.tvora.core.analyzer.RecoveryScriptBuilder
import com.codebyarnob.tvora.core.model.OperationHistoryEntry
import com.codebyarnob.tvora.core.model.RestorePoint
import com.codebyarnob.tvora.data.ConnectionUiState
import com.codebyarnob.tvora.ui.components.SectionHeader
import com.codebyarnob.tvora.ui.components.StatusPill
import com.codebyarnob.tvora.ui.components.TvoraCard
import com.codebyarnob.tvora.ui.theme.TvoraColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun RecoveryScreen(
    connectionState: ConnectionUiState,
    restorePoints: List<RestorePoint>,
    history: List<OperationHistoryEntry>,
    onCreateSnapshot: () -> Unit,
    onRestorePoint: (String, String?) -> Unit,
    onRestoreAllLatest: () -> Unit,
    onImportBundleJson: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val colors = TvoraColors.current
    val context = LocalContext.current
    val dateFmt = SimpleDateFormat("MMM d, yyyy HH:mm", Locale.getDefault())
    val isConnected = connectionState is ConnectionUiState.Connected

    val importPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val content = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (content != null) {
                onImportBundleJson(content)
            } else {
                onShowMessage("Unable to read selected recovery JSON file.")
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            TvoraCard(accentBorder = colors.amber.copy(alpha = 0.45f)) {
                Text("Restore Point & Recovery Center", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = RecoveryScriptBuilder.RECOVERY_DISCLAIMER,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onCreateSnapshot,
                        enabled = isConnected,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.emerald,
                            contentColor = Color(0xFF032117)
                        )
                    ) {
                        Icon(Icons.Rounded.Backup, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Create Snapshot")
                    }
                    OutlinedButton(
                        onClick = onRestoreAllLatest,
                        enabled = isConnected && restorePoints.isNotEmpty(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Restore, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Restore Latest")
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { importPicker.launch(arrayOf("application/json", "*/*")) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.FileOpen, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Import JSON")
                    }
                    OutlinedButton(
                        onClick = {
                            val first = restorePoints.firstOrNull()
                            if (first == null) {
                                onShowMessage("Create a restore point before exporting recovery instructions.")
                            } else {
                                val bundle = RecoveryScriptBuilder.exportBundleJson(
                                    deviceId = first.deviceId,
                                    deviceModel = first.deviceModel,
                                    androidVersion = first.androidVersion,
                                    restorePoints = restorePoints
                                )
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "TVORA Recovery Script & Bundle")
                                    putExtra(Intent.EXTRA_TEXT, bundle)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Export TVORA Recovery Data"))
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Export Recovery")
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = "Saved Restore Points",
                subtitle = "${restorePoints.size} snapshot(s)"
            )
        }

        if (restorePoints.isEmpty()) {
            item {
                TvoraCard {
                    Text(
                        "No restore points yet. TVORA automatically creates one before executing any cleanup plan or package toggle.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                }
            }
        } else {
            items(restorePoints, key = { it.id }) { point ->
                TvoraCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(point.summary, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${point.deviceModel} | Android ${point.androidVersion} | ${dateFmt.format(Date(point.createdAtMillis))}",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textMuted
                            )
                        }
                        StatusPill(
                            text = "${point.items.size} apps",
                            color = colors.cyan,
                            containerColor = colors.cyanContainer
                        )
                    }
                    if (!point.previousDefaultLauncher.isNullOrBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Default Home recorded: ${point.previousDefaultLauncher}",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.emerald
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    point.items.take(6).forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "${item.appLabel} (${if (item.wasEnabled) "was enabled" else "was disabled"})",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = { onRestorePoint(point.id, item.packageName) },
                                enabled = isConnected
                            ) {
                                Text("Undo")
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onRestorePoint(point.id, null) },
                            enabled = isConnected,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.emerald,
                                contentColor = Color(0xFF032117)
                            )
                        ) {
                            Text("Restore Entire Session")
                        }
                        OutlinedButton(
                            onClick = {
                                val script = RecoveryScriptBuilder.buildShellRollbackScript(point)
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, script)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share ADB Rollback Script"))
                            }
                        ) {
                            Text("ADB Script")
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = "Operation History",
                subtitle = "${history.size} recorded operations"
            )
        }

        items(history.take(25), key = { it.id }) { entry ->
            TvoraCard {
                Text("${entry.operationType.label}: ${entry.appLabel}", style = MaterialTheme.typography.titleMedium)
                Text(
                    entry.commandExecuted,
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                    color = colors.textMuted
                )
                Text(
                    if (entry.verified) "Verified live on TV" else if (entry.succeeded) "Executed" else "Failed: ${entry.errorMessage ?: entry.errorCode}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (entry.succeeded) colors.emerald else colors.critical
                )
            }
        }
    }
}

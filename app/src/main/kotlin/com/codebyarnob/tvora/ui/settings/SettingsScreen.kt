package com.codebyarnob.tvora.ui.settings

import android.content.Intent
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.codebyarnob.tvora.BuildConfig
import com.codebyarnob.tvora.core.model.AppPreferences
import com.codebyarnob.tvora.core.model.ThemeMode
import com.codebyarnob.tvora.ui.components.SectionHeader
import com.codebyarnob.tvora.ui.components.TvoraCard
import com.codebyarnob.tvora.ui.components.TvoraGroupedSurface
import com.codebyarnob.tvora.ui.theme.TvoraColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    preferences: AppPreferences,
    onSetTheme: (ThemeMode) -> Unit,
    onSetLanguage: (String) -> Unit,
    onSetHaptics: (Boolean) -> Unit,
    onSetRedact: (Boolean) -> Unit,
    onSetConservative: (Boolean) -> Unit,
    onOpenDevices: () -> Unit,
    onOpenRecovery: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onDeleteAllData: () -> Unit
) {
    val colors = TvoraColors.current
    val context = LocalContext.current
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showLicensesDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val languages = remember {
        listOf(
            "en" to "English",
            "bn" to "বাংলা",
            "es" to "Español",
            "de" to "Deutsch",
            "hi" to "हिन्दी"
        )
    }
    val activeLanguageLabel = languages.firstOrNull { it.first == preferences.languageTag }?.second ?: "English"

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { SectionHeader(title = "Appearance & Feedback") }

        item {
            TvoraCard {
                Text("Theme", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    ThemeMode.entries.forEachIndexed { index, mode ->
                        val selected = preferences.themeMode == mode
                        SegmentedButton(
                            selected = selected,
                            onClick = { onSetTheme(mode) },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = ThemeMode.entries.size
                            ),
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = colors.emeraldContainer,
                                activeContentColor = colors.emerald,
                                activeBorderColor = colors.emerald.copy(alpha = 0.5f),
                                inactiveContainerColor = colors.surfaceElevated,
                                inactiveContentColor = colors.textSecondary,
                                inactiveBorderColor = colors.border
                            )
                        ) {
                            Text(mode.name.lowercase().replaceFirstChar { it.uppercase() })
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = colors.border.copy(alpha = 0.45f))
                SettingActionRow(
                    icon = Icons.Rounded.Language,
                    title = "App Language",
                    subtitle = activeLanguageLabel,
                    onClick = { showLanguageDialog = true }
                )
                HorizontalDivider(color = colors.border.copy(alpha = 0.45f))
                Spacer(Modifier.height(10.dp))
                SettingToggleRow(
                    title = "Haptic Feedback",
                    subtitle = "Subtle tactile confirmation on connect and cleanup actions",
                    checked = preferences.hapticFeedbackEnabled,
                    onCheckedChange = onSetHaptics
                )
            }
        }

        item { SectionHeader(title = "Safety & Privacy") }

        item {
            TvoraCard {
                SettingToggleRow(
                    title = "Conservative Analyzer Mode",
                    subtitle = "Require explicit manual review outside verified safe TV profiles",
                    checked = preferences.conservativeMode,
                    onCheckedChange = onSetConservative
                )
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = colors.border.copy(alpha = 0.45f))
                Spacer(Modifier.height(10.dp))
                SettingToggleRow(
                    title = "Auto-Redact Diagnostic Exports",
                    subtitle = "Scrub IP addresses, serial numbers, and pairing codes before sharing",
                    checked = preferences.redactDiagnosticsByDefault,
                    onCheckedChange = onSetRedact
                )
            }
        }

        item { SectionHeader(title = "Local Data & Tools") }

        item {
            TvoraGroupedSurface {
                Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)) {
                    SettingActionRow(
                        icon = Icons.Rounded.Devices,
                        title = "Saved TV Profiles",
                        subtitle = "Manage connection details, custom aliases, and notes",
                        onClick = onOpenDevices
                    )
                    HorizontalDivider(color = colors.border.copy(alpha = 0.45f))
                    SettingActionRow(
                        icon = Icons.Rounded.Restore,
                        title = "Recovery Center",
                        subtitle = "View restore points, undo changes, or export ADB rollback scripts",
                        onClick = onOpenRecovery
                    )
                    HorizontalDivider(color = colors.border.copy(alpha = 0.45f))
                    SettingActionRow(
                        icon = Icons.Rounded.BugReport,
                        title = "Diagnostics & Logs",
                        subtitle = "Inspect compatibility profiles and copy redacted reports",
                        onClick = onOpenDiagnostics
                    )
                    HorizontalDivider(color = colors.border.copy(alpha = 0.45f))
                    SettingActionRow(
                        icon = Icons.Rounded.DeleteForever,
                        title = "Delete All Local Data",
                        subtitle = "Erase saved TVs, restore snapshots, logs, and pairing trust",
                        tint = colors.critical,
                        onClick = { showDeleteConfirm = true }
                    )
                }
            }
        }

        item { SectionHeader(title = "About TVORA") }

        item {
            TvoraCard {
                Text("TVORA - Take Control of Your TV.", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(2.dp))
                Text(
                    "Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) | MIT License",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    "Zero accounts | Zero analytics | 100% offline-first",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.emerald
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { showPrivacyDialog = true },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.weight(1f)
                    ) { Text("Privacy Policy") }
                    OutlinedButton(
                        onClick = { showLicensesDialog = true },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.weight(1f)
                    ) { Text("Licenses") }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        val intent = Intent(
                            Intent.ACTION_VIEW,
                            "https://github.com/CodeByArnob/TVORA".toUri()
                        )
                        context.startActivity(intent)
                    },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Source & Releases: github.com/CodeByArnob/TVORA")
                }
            }
        }
    }

    if (showLanguageDialog) {
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            title = { Text("Select Language") },
            text = {
                Column {
                    languages.forEach { (tag, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSetLanguage(tag)
                                    showLanguageDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            RadioButton(
                                selected = preferences.languageTag == tag,
                                onClick = {
                                    onSetLanguage(tag)
                                    showLanguageDialog = false
                                }
                            )
                            Text(label, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLanguageDialog = false }) { Text("Close") }
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("TVORA Privacy Policy") },
            text = {
                Text(
                    "TVORA is offline-first and privacy-first:\n\n" +
                        "- Collects zero analytics, telemetry, ads, or crash uploads.\n" +
                        "- Requires no user account or cloud backend.\n" +
                        "- Stores saved TVs, restore points, and device pairing trust strictly inside your phone's protected private storage.\n" +
                        "- Redacts sensitive identifiers by default in manually exported reports.\n" +
                        "- Allows full local wipe anytime via Delete All Local Data."
                )
            },
            confirmButton = { Button(onClick = { showPrivacyDialog = false }) { Text("Close") } }
        )
    }

    if (showLicensesDialog) {
        AlertDialog(
            onDismissRequest = { showLicensesDialog = false },
            title = { Text("Open-Source Licenses & Notices") },
            text = {
                Text(
                    "TVORA is licensed under the MIT License.\n\n" +
                        "Third-party components:\n" +
                        "- AndroidX Jetpack Compose, Room, DataStore, Navigation, Hilt (Apache-2.0)\n" +
                        "- Kotlin Coroutines & Kotlinx Serialization (Apache-2.0)\n" +
                        "- Square Okio (Apache-2.0)\n" +
                        "- Bouncy Castle Crypto & TLS (bcprov, bcpkix, bctls - MIT Bouncy Castle License)\n\n" +
                        "TVORA was inspired by ecosystem capabilities of Clean Your TV (udhaykumarbala/cleanyourtv-app / Gathin23/cleanyourtv, MIT) while written independently from scratch."
                )
            },
            confirmButton = { Button(onClick = { showLicensesDialog = false }) { Text("Close") } }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete All Local TVORA Data?") },
            text = {
                Text("This permanently deletes all saved TVs, restore points, operation logs, preferences, and local pairing trust on this phone.")
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") } },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteAllData()
                        showDeleteConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.critical)
                ) { Text("Delete Everything") }
            }
        )
    }
}

@Composable
private fun SettingActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: Color? = null,
    onClick: () -> Unit
) {
    val colors = TvoraColors.current
    val effectiveTint = tint ?: colors.textPrimary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint ?: colors.emerald,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = effectiveTint)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.textMuted
        )
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = TvoraColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

package com.codebyarnob.tvora.ui.devices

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.codebyarnob.tvora.core.model.DiscoveredTvDevice
import com.codebyarnob.tvora.core.model.NetworkStatus
import com.codebyarnob.tvora.core.model.SavedTvDevice
import com.codebyarnob.tvora.data.ConnectionUiState
import com.codebyarnob.tvora.ui.components.CompatibilityBadge
import com.codebyarnob.tvora.ui.components.RadarDiscoveryPulse
import com.codebyarnob.tvora.ui.components.SectionHeader
import com.codebyarnob.tvora.ui.components.StatusPill
import com.codebyarnob.tvora.ui.components.TvoraCard
import com.codebyarnob.tvora.ui.components.TvoraDevGuidePreview
import com.codebyarnob.tvora.ui.components.confirmIfEnabled
import com.codebyarnob.tvora.ui.theme.TvoraColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DevicesScreen(
    connectionState: ConnectionUiState,
    networkStatus: NetworkStatus,
    isScanning: Boolean,
    discoveredDevices: List<DiscoveredTvDevice>,
    savedDevices: List<SavedTvDevice>,
    hapticsEnabled: Boolean,
    onToggleScan: (Boolean) -> Unit,
    onConnect: (String, Int, Boolean) -> Unit,
    onPairAndConnect: (String, Int, String, Int?) -> Unit,
    onProbeAddress: (String, Int) -> Unit,
    onReconnectSaved: (SavedTvDevice) -> Unit,
    onUpdateSaved: (String, String, String) -> Unit,
    onRemoveSaved: (String) -> Unit,
    onDisconnect: () -> Unit
) {
    val colors = TvoraColors.current
    val haptics = LocalHapticFeedback.current

    var showManualDialog by remember { mutableStateOf(false) }
    var showPairingDialog by remember { mutableStateOf(false) }
    var showSetupHelp by remember { mutableStateOf(false) }
    var pairTargetHost by remember { mutableStateOf("") }
    var pairTargetPort by remember { mutableStateOf("") }
    var editingDevice by remember { mutableStateOf<SavedTvDevice?>(null) }
    var showCompareDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Network Status Card
        item {
            TvoraCard(
                accentBorder = if (networkStatus.isVpnActive) colors.amber else colors.border
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (networkStatus.isWifiConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                        contentDescription = null,
                        tint = if (networkStatus.isWifiConnected) colors.emerald else colors.critical
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = networkStatus.networkLabel,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Phone IP: ${networkStatus.localIpAddress ?: "Unavailable"}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                    }
                    if (networkStatus.isVpnActive) {
                        StatusPill(
                            text = "VPN Active",
                            color = colors.amber,
                            containerColor = colors.amberContainer
                        )
                    }
                }
                if (networkStatus.isVpnActive) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "An active VPN may block local LAN routing to your TV. Disable VPN or allow local LAN bypass if discovery fails.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.amber
                    )
                }
            }
        }

        // Discovery Hero
        item {
            TvoraCard(accentBorder = if (isScanning) colors.emerald.copy(alpha = 0.5f) else colors.border) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    RadarDiscoveryPulse(isScanning = isScanning)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isScanning) "Scanning local network..." else "TV Network Discovery",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Uses mDNS/NSD for Network ADB (_adb._tcp), Wireless Debugging (_adb-tls-connect), Pairing (_adb-tls-pairing), and Cast TVs.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            haptics.confirmIfEnabled(hapticsEnabled)
                            onToggleScan(!isScanning)
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isScanning) colors.surfaceElevated else colors.emerald,
                            contentColor = if (isScanning) colors.textPrimary else Color(0xFF032117)
                        )
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (isScanning) "Stop Scan" else "Scan LAN")
                    }
                    OutlinedButton(
                        onClick = { showManualDialog = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Lan, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Manual IP")
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            pairTargetHost = ""
                            pairTargetPort = ""
                            showPairingDialog = true
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Key, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Pair Code")
                    }
                    OutlinedButton(
                        onClick = { showSetupHelp = !showSetupHelp },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (showSetupHelp) "Hide Guide" else "TV Setup Guide")
                    }
                }
            }
        }

        if (connectionState is ConnectionUiState.Connecting) {
            item {
                TvoraCard(accentBorder = colors.cyan.copy(alpha = 0.6f)) {
                    Text(
                        text = "Look at your TV",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Connecting to ${connectionState.host}:${connectionState.port}. If an authorization dialog appears on screen, tick 'Always allow from this computer' and press OK with your remote.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                    Spacer(Modifier.height(10.dp))
                    TvoraDevGuidePreview(stepIndex = 2)
                }
            }
        }

        if (showSetupHelp) {
            item {
                TvSetupGuideCard()
            }
        }

        // Discovered TVs
        item {
            SectionHeader(
                title = "Discovered Devices",
                subtitle = if (discoveredDevices.isEmpty()) "No mDNS ADB/Cast TVs found yet" else "${discoveredDevices.size} unique TV(s) on LAN"
            )
        }

        if (discoveredDevices.isEmpty()) {
            item {
                TvoraCard {
                    Text(
                        text = "Tap 'Scan LAN' to discover TVs automatically, or use 'Manual IP' if your router blocks multicast mDNS.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                }
            }
        } else {
            items(discoveredDevices, key = { it.id }) { dev ->
                TvoraCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = dev.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary
                            )
                            Text(
                                text = "${dev.host}:${dev.adbPort ?: dev.pairingPort ?: 5555}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                                color = colors.textSecondary
                            )
                        }
                        StatusPill(
                            text = dev.discoverySource,
                            color = if (dev.requiresPairing) colors.amber else colors.cyan,
                            containerColor = if (dev.requiresPairing) colors.amberContainer else colors.cyanContainer
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (dev.pairingPort != null) {
                            OutlinedButton(
                                onClick = {
                                    pairTargetHost = dev.host
                                    pairTargetPort = dev.pairingPort.toString()
                                    showPairingDialog = true
                                }
                            ) {
                                Text("Pair (${dev.pairingPort})")
                            }
                        }
                        val targetPort = dev.adbPort ?: 5555
                        val isTls = dev.serviceTypes.contains("_adb-tls-connect._tcp")
                        Button(
                            onClick = {
                                haptics.confirmIfEnabled(hapticsEnabled)
                                onConnect(dev.host, targetPort, isTls)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.emerald,
                                contentColor = Color(0xFF032117)
                            )
                        ) {
                            Text("Connect ($targetPort)")
                        }
                    }
                }
            }
        }

        // Saved TVs Section
        item {
            SectionHeader(
                title = "Saved TV Profiles",
                subtitle = "${savedDevices.size} saved locally",
                trailing = if (savedDevices.size >= 2) {
                    {
                        OutlinedButton(onClick = { showCompareDialog = true }) {
                            Icon(Icons.AutoMirrored.Rounded.CompareArrows, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Compare")
                        }
                    }
                } else null
            )
        }

        if (savedDevices.isEmpty()) {
            item {
                TvoraCard {
                    Text(
                        text = "Connected TVs are saved here automatically with their compatibility profile, history, and custom alias.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                }
            }
        } else {
            val dateFmt = SimpleDateFormat("MMM d, yyyy HH:mm", Locale.getDefault())
            items(savedDevices, key = { it.id }) { saved ->
                val isCurrent = (connectionState as? ConnectionUiState.Connected)?.device?.id == saved.id
                TvoraCard(accentBorder = if (isCurrent) colors.emerald else colors.border) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = saved.alias,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary
                            )
                            Text(
                                text = "${saved.manufacturer} ${saved.model} | Android ${saved.androidVersion}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary
                            )
                            Text(
                                text = "${saved.host}:${saved.adbPort} | Last seen ${dateFmt.format(Date(saved.lastConnectedAtMillis))}",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textMuted
                            )
                        }
                        Row {
                            IconButton(onClick = { editingDevice = saved }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Rename device")
                            }
                            IconButton(onClick = { onRemoveSaved(saved.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete saved device", tint = colors.critical)
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    CompatibilityBadge(status = saved.compatibilityStatus)
                    if (saved.notes.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Note: ${saved.notes}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    if (isCurrent) {
                        OutlinedButton(onClick = onDisconnect) { Text("Disconnect Active Session") }
                    } else {
                        Button(
                            onClick = { onReconnectSaved(saved) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.emerald,
                                contentColor = Color(0xFF032117)
                            )
                        ) {
                            Text("Reconnect")
                        }
                    }
                }
            }
        }
    }

    if (showManualDialog) {
        ManualConnectDialog(
            onDismiss = { showManualDialog = false },
            onProbe = onProbeAddress,
            onConnect = { host, port, tls ->
                showManualDialog = false
                onConnect(host, port, tls)
            }
        )
    }

    if (showPairingDialog) {
        WirelessPairingDialog(
            initialHost = pairTargetHost,
            initialPairingPort = pairTargetPort,
            onDismiss = { showPairingDialog = false },
            onPair = { host, pairPort, code, connPort ->
                showPairingDialog = false
                onPairAndConnect(host, pairPort, code, connPort)
            }
        )
    }

    editingDevice?.let { dev ->
        RenameDeviceDialog(
            device = dev,
            onDismiss = { editingDevice = null },
            onSave = { alias, notes ->
                onUpdateSaved(dev.id, alias, notes)
                editingDevice = null
            }
        )
    }

    if (showCompareDialog && savedDevices.size >= 2) {
        CompareDevicesDialog(
            devices = savedDevices,
            onDismiss = { showCompareDialog = false }
        )
    }
}

@Composable
private fun TvSetupGuideCard() {
    val colors = TvoraColors.current
    val brands = listOf("Google TV", "Sony", "Xiaomi", "TCL", "Hisense", "Philips", "Amazon", "Other")
    var selectedBrand by remember { mutableStateOf("Google TV") }
    var stepIndex by remember { mutableIntStateOf(0) }

    val stepTitle = when (stepIndex) {
        0 -> "Step 1 of 3: Unlock Developer Options"
        1 -> "Step 2 of 3: Switch on TV Debugging"
        else -> "Step 3 of 3: Approve Phone on TV"
    }

    val stepBody = when (stepIndex) {
        0 -> when (selectedBrand) {
            "Xiaomi", "TCL", "Hisense", "Philips" ->
                "On $selectedBrand TV, open Settings (gear icon) > Device Preferences > About. Press OK on Build 7 times until the TV says you are now a developer."
            "Amazon" ->
                "On Fire TV, open Settings > My Fire TV > About. Press OK on your Fire TV device name 7 times until Developer Options appears."
            else ->
                "On $selectedBrand, open Settings (gear icon) > System > About. Press OK on Android TV OS build 7 times until Developer Options unlocks."
        }
        1 -> when (selectedBrand) {
            "Amazon" ->
                "Go back to Developer Options and turn ON ADB Debugging. Wait 5 seconds, then tap Scan LAN or Manual IP in TVORA."
            else ->
                "Go back into Developer Options and enable USB debugging + Network debugging (or Wireless debugging on Android 11+ TVs)."
        }
        else ->
            "Tap Connect or Pair Code in TVORA. On the TV screen, tick 'Always allow from this computer' and select OK (or enter the 6-digit Wireless Pairing code)."
    }

    TvoraCard(accentBorder = colors.cyan.copy(alpha = 0.5f)) {
        Text(
            text = "Let the Phone In",
            style = MaterialTheme.typography.titleLarge,
            color = colors.textPrimary
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Pick your TV brand below. This takes about a minute with the TV remote.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary
        )
        Spacer(Modifier.height(10.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(brands) { brand ->
                FilterChip(
                    selected = selectedBrand == brand,
                    onClick = { selectedBrand = brand },
                    label = { Text(brand) }
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        TvoraDevGuidePreview(stepIndex = stepIndex)
        Spacer(Modifier.height(10.dp))
        Text(
            text = stepTitle,
            style = MaterialTheme.typography.titleMedium,
            color = colors.emerald
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stepBody,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary
        )
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            OutlinedButton(
                onClick = { if (stepIndex > 0) stepIndex-- },
                enabled = stepIndex > 0,
                shape = RoundedCornerShape(50)
            ) {
                Text("Previous")
            }
            Button(
                onClick = { stepIndex = (stepIndex + 1) % 3 },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.emerald,
                    contentColor = Color(0xFF032117)
                )
            ) {
                Text(if (stepIndex == 2) "Restart Guide" else "Next Step")
            }
        }
    }
}

@Composable
private fun ManualConnectDialog(
    onDismiss: () -> Unit,
    onProbe: (String, Int) -> Unit,
    onConnect: (String, Int, Boolean) -> Unit
) {
    var host by remember { mutableStateOf("") }
    var portStr by remember { mutableStateOf("5555") }
    var useTls by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Manual TV Connection") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = host,
                    onValueChange = { host = it },
                    label = { Text("TV IP Address (e.g. 192.168.1.45)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = portStr,
                    onValueChange = { portStr = it.filter { ch -> ch.isDigit() } },
                    label = { Text("ADB Port (5555 or Wireless Connect Port)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Use Android 11+ TLS Mode", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = useTls, onCheckedChange = { useTls = it })
                }
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                TextButton(
                    onClick = {
                        val port = portStr.toIntOrNull() ?: 5555
                        if (host.isNotBlank()) onProbe(host.trim(), port)
                    }
                ) { Text("Test Port") }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val port = portStr.toIntOrNull() ?: 5555
                    if (host.isNotBlank()) onConnect(host.trim(), port, useTls)
                }
            ) { Text("Connect") }
        }
    )
}

@Composable
private fun WirelessPairingDialog(
    initialHost: String,
    initialPairingPort: String,
    onDismiss: () -> Unit,
    onPair: (String, Int, String, Int?) -> Unit
) {
    var host by remember { mutableStateOf(initialHost) }
    var pairingPort by remember { mutableStateOf(initialPairingPort) }
    var pairingCode by remember { mutableStateOf("") }
    var connectPort by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Wireless Debugging Pairing (Android 11+)") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Uses native TLS 1.3 + SPAKE2 cryptographic pairing. Never exposes your PIN in logs.",
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value = host,
                    onValueChange = { host = it },
                    label = { Text("TV IP Address") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = pairingPort,
                    onValueChange = { pairingPort = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Pairing Port (from TV pairing dialog)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = pairingCode,
                    onValueChange = { if (it.length <= 6) pairingCode = it.filter { ch -> ch.isDigit() } },
                    label = { Text("6-Digit Pairing Code") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = connectPort,
                    onValueChange = { connectPort = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Connect Port (optional, auto-connect after pair)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        confirmButton = {
            Button(
                onClick = {
                    val pPort = pairingPort.toIntOrNull()
                    val cPort = connectPort.toIntOrNull()
                    if (host.isNotBlank() && pPort != null && pairingCode.length == 6) {
                        onPair(host.trim(), pPort, pairingCode, cPort)
                    }
                }
            ) { Text("Pair TV") }
        }
    )
}

@Composable
private fun RenameDeviceDialog(
    device: SavedTvDevice,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var alias by remember { mutableStateOf(device.alias) }
    var notes by remember { mutableStateOf(device.notes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit TV Profile") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = alias,
                    onValueChange = { alias = it },
                    label = { Text("Display Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Profile Notes") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        confirmButton = {
            Button(onClick = { if (alias.isNotBlank()) onSave(alias, notes) }) { Text("Save") }
        }
    )
}

@Composable
private fun CompareDevicesDialog(
    devices: List<SavedTvDevice>,
    onDismiss: () -> Unit
) {
    val first = devices[0]
    val second = devices[1]
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Compare Saved TV Profiles") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CompareRow("TV Name", first.alias, second.alias)
                CompareRow("Model", "${first.manufacturer} ${first.model}", "${second.manufacturer} ${second.model}")
                CompareRow("OS", "${first.osFlavor.displayName} (${first.androidVersion})", "${second.osFlavor.displayName} (${second.androidVersion})")
                CompareRow("Compatibility", first.compatibilityStatus.title, second.compatibilityStatus.title)
                CompareRow("Connection", first.lastConnectionMethod.displayName, second.lastConnectionMethod.displayName)
            }
        },
        confirmButton = { Button(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
private fun CompareRow(label: String, a: String, b: String) {
    val colors = TvoraColors.current
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = colors.emerald)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(a, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Text(b, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        }
    }
}

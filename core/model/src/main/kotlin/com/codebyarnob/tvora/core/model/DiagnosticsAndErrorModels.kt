package com.codebyarnob.tvora.core.model

import kotlinx.serialization.Serializable

sealed class AdbError(
    open val userMessage: String,
    open val remediation: String,
    open val technicalCode: String
) {
    data class ConnectionRefused(
        val host: String,
        val port: Int
    ) : AdbError(
        userMessage = "The TV actively refused the ADB connection on port $port.",
        remediation = "Network or Wireless Debugging is currently turned off on the TV. Enable Developer Options -> Network/Wireless Debugging on the TV, then retry.",
        technicalCode = "ECONNREFUSED"
    )

    data class Unauthorized(
        val host: String
    ) : AdbError(
        userMessage = "The TV has not authorized this phone's RSA key yet.",
        remediation = "Look at your TV screen, tick 'Always allow from this computer', and select OK with the TV remote.",
        technicalCode = "ADB_UNAUTHORIZED"
    )

    data class PairingCodeInvalid(
        val detail: String
    ) : AdbError(
        userMessage = "Wireless pairing rejected - pairing code or session expired.",
        remediation = "Generate a fresh 6-digit pairing code on the TV under Wireless Debugging -> Pair device with pairing code, check the pairing port, and retry.",
        technicalCode = "PAIRING_AUTH_FAILED"
    )

    data class TlsHandshakeError(
        val detail: String
    ) : AdbError(
        userMessage = "Secure TLS 1.3 handshake with the TV failed.",
        remediation = "Verify the TV runs Android 11+ Wireless Debugging and the port matches the Connect port (not the Pairing port). If previously paired, forget and pair again.",
        technicalCode = "TLS_HANDSHAKE_FAILED"
    )

    data class DeviceOffline(
        val detail: String
    ) : AdbError(
        userMessage = "The TV went offline or dropped the ADB session.",
        remediation = "Confirm the TV is awake, on the same Wi-Fi/LAN subnet, and AP/client isolation is disabled on your router.",
        technicalCode = "DEVICE_OFFLINE"
    )

    data class Timeout(
        val operation: String,
        val timeoutMs: Long
    ) : AdbError(
        userMessage = "Timed out while waiting for the TV during $operation.",
        remediation = "Check that phone and TV share the same local Wi-Fi network, disable VPNs on the phone, and confirm the TV's IP address.",
        technicalCode = "TIMEOUT"
    )

    data class NetworkChanged(
        val detail: String
    ) : AdbError(
        userMessage = "Your phone's Wi-Fi network changed mid-session.",
        remediation = "Reconnect to the same Wi-Fi network as your TV and tap Reconnect.",
        technicalCode = "NETWORK_CHANGED"
    )

    data class InsufficientStorage(
        val availableMb: Long,
        val requiredMb: Long
    ) : AdbError(
        userMessage = "The TV lacks sufficient free storage ($availableMb MB free, ~$requiredMb MB needed).",
        remediation = "Free up space on the TV in TV Settings -> Storage before installing packages.",
        technicalCode = "ENOSPC"
    )

    data class CommandRejected(
        val command: String,
        val reason: String
    ) : AdbError(
        userMessage = "TVORA safety guard blocked an unsafe command.",
        remediation = reason,
        technicalCode = "COMMAND_REJECTED"
    )

    data class UnsupportedOperation(
        val reason: String
    ) : AdbError(
        userMessage = "This TV or Android version does not support this operation.",
        remediation = reason,
        technicalCode = "UNSUPPORTED"
    )

    data class IoFailure(
        val detail: String
    ) : AdbError(
        userMessage = "Communication error with the TV: $detail",
        remediation = "Retry the connection or check Connection Diagnostics.",
        technicalCode = "IO_ERROR"
    )
}

@Serializable
data class DiagnosticCheckItem(
    val id: String,
    val title: String,
    val passed: Boolean,
    val summary: String,
    val detail: String,
    val latencyMs: Long? = null
)

@Serializable
data class DiagnosticLogEntry(
    val id: String,
    val timestampMillis: Long,
    val level: String,
    val category: String,
    val deviceId: String?,
    val message: String,
    val errorCode: String? = null
)

@Serializable
data class DiagnosticReport(
    val generatedAtMillis: Long,
    val appVersion: String,
    val deviceSummary: String,
    val compatibilitySummary: String,
    val checks: List<DiagnosticCheckItem>,
    val failedOperations: List<OperationHistoryEntry>,
    val recentLogs: List<DiagnosticLogEntry>,
    val redacted: Boolean
)

@Serializable
data class LauncherCandidate(
    val packageName: String,
    val activityComponent: String,
    val label: String,
    val isSystemApp: Boolean,
    val isCurrentDefault: Boolean,
    val isInstalledForMainUser: Boolean
)

@Serializable
enum class ThemeMode(val label: String) {
    DARK("Dark (Default)"),
    LIGHT("Light"),
    SYSTEM("Follow System")
}

@Serializable
data class AppPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val languageTag: String = "en",
    val hapticFeedbackEnabled: Boolean = true,
    val onboardingCompleted: Boolean = false,
    val redactDiagnosticsByDefault: Boolean = true,
    val conservativeMode: Boolean = true,
    val adbTimeoutMs: Long = 10_000L,
    val launcherConfig: TvLauncherConfig = TvLauncherConfig(),
    val customThemes: List<CustomLauncherTheme> = emptyList(),
    val protectedPackages: Set<String> = emptySet(),
    val favoriteLauncherThemes: Set<String> = emptySet()
)

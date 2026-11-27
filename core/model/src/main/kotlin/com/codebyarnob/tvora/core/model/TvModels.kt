package com.codebyarnob.tvora.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class ConnectionMethod(val displayName: String) {
    LEGACY_TCP("Network ADB (TCP)"),
    WIRELESS_TLS("Wireless Debugging (TLS)"),
    MANUAL_TCP("Manual Host & Port"),
    UNCONNECTED("Not Connected")
}

@Serializable
enum class TvOsFlavor(val displayName: String) {
    ANDROID_TV("Android TV"),
    GOOGLE_TV("Google TV"),
    FIRE_OS("Fire OS"),
    AOSP_TV("AOSP TV"),
    UNKNOWN("Unknown Android")
}

@Serializable
enum class SafetyStatus(val displayName: String) {
    PROTECTED("Protected & Reversible"),
    PLAN_READY("Plan Awaiting Review"),
    RESTORE_POINT_AVAILABLE("Restore Point Saved"),
    CAUTION_REQUIRED("Conservative Mode Active"),
    OFFLINE("No Active TV Session")
}

@Serializable
data class TvStorageInfo(
    val totalBytes: Long,
    val availableBytes: Long,
    val usedBytes: Long,
    val mountPoint: String = "/data"
)

@Serializable
data class TvCapability(
    val id: String,
    val label: String,
    val supported: Boolean,
    val detail: String
)

@Serializable
data class TvDeviceInfo(
    val id: String,
    val brand: String,
    val manufacturer: String,
    val model: String,
    val product: String,
    val board: String,
    val deviceName: String,
    val androidVersion: String,
    val sdkInt: Int,
    val buildFingerprint: String,
    val securityPatch: String,
    val osFlavor: TvOsFlavor,
    val ipAddress: String,
    val adbPort: Int,
    val connectionMethod: ConnectionMethod,
    val bootId: String?,
    val installedAppCount: Int?,
    val userAppCount: Int?,
    val disabledAppCount: Int?,
    val storage: TvStorageInfo?,
    val currentHomeComponent: String?,
    val capabilities: List<TvCapability>
)

@Serializable
data class DiscoveredTvDevice(
    val id: String,
    val displayName: String,
    val host: String,
    val adbPort: Int?,
    val pairingPort: Int?,
    val serviceTypes: Set<String>,
    val requiresPairing: Boolean,
    val discoverySource: String,
    val lastSeenMillis: Long
)

@Serializable
data class SavedTvDevice(
    val id: String,
    val alias: String,
    val manufacturer: String,
    val model: String,
    val deviceName: String,
    val androidVersion: String,
    val sdkInt: Int,
    val osFlavor: TvOsFlavor,
    val host: String,
    val adbPort: Int,
    val pairingPort: Int?,
    val lastConnectionMethod: ConnectionMethod,
    val compatibilityStatus: CompatibilityStatus,
    val lastConnectedAtMillis: Long,
    val createdAtMillis: Long,
    val notes: String = "",
    val capabilities: List<TvCapability> = emptyList()
)

@Serializable
data class NetworkStatus(
    val isWifiConnected: Boolean,
    val isVpnActive: Boolean,
    val localIpAddress: String?,
    val networkLabel: String,
    val changeToken: Long
)

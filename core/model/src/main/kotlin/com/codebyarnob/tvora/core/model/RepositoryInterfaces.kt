package com.codebyarnob.tvora.core.model

import kotlinx.coroutines.flow.Flow

sealed interface AdbOutcome<out T> {
    data class Success<T>(val value: T) : AdbOutcome<T>
    data class Failure(val error: AdbError) : AdbOutcome<Nothing>
}

data class ShellCommandResult(
    val command: String,
    val exitCode: Int,
    val stdout: String,
    val stderr: String
)

interface AdbSession {
    val host: String
    val port: Int
    val connectionMethod: ConnectionMethod
    val isConnected: Boolean

    suspend fun shell(command: String, timeoutMs: Long = 15_000L): AdbOutcome<ShellCommandResult>
    suspend fun pushStreamAndInstall(
        streamLength: Long,
        openStream: suspend () -> java.io.InputStream,
        packageInstallArgs: List<String> = listOf("-r", "-d", "--user", "0")
    ): AdbOutcome<ShellCommandResult>

    suspend fun close()
}

interface AdbKeyStoreProvider {
    suspend fun getOrCreateKeyPair(): AdbKeyMaterial
    suspend fun getPublicKeyFingerprintSha256(): String
    suspend fun rotateKeyPair(): AdbKeyMaterial
    suspend fun clearKeys()
}

data class AdbKeyMaterial(
    val privateKeyPkcs8: ByteArray,
    val publicKeyX509: ByteArray,
    val certificateDer: ByteArray,
    val adbPublicKeyBase64Line: String,
    val fingerprintSha256: String
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is AdbKeyMaterial) return false
        return fingerprintSha256 == other.fingerprintSha256
    }

    override fun hashCode(): Int = fingerprintSha256.hashCode()
}

interface AdbConnectionManager {
    suspend fun pairWireless(
        host: String,
        pairingPort: Int,
        pairingCode: String
    ): AdbOutcome<Unit>

    suspend fun connect(
        host: String,
        port: Int,
        preferTls: Boolean = false,
        timeoutMs: Long = 10_000L
    ): AdbOutcome<AdbSession>
}

interface TvDiscoveryRepository {
    val discoveredDevices: Flow<List<DiscoveredTvDevice>>
    val isScanning: Flow<Boolean>
    val networkStatus: Flow<NetworkStatus>

    suspend fun startDiscovery()
    suspend fun stopDiscovery()
    suspend fun probeAddress(host: String, port: Int, timeoutMs: Long = 2_500L): Boolean
}

interface CompatibilityMatcher {
    fun assess(
        deviceId: String,
        manufacturer: String,
        brand: String,
        model: String,
        product: String,
        sdkInt: Int,
        osFlavor: TvOsFlavor
    ): CompatibilityAssessment

    fun allProfiles(): List<TvCompatibilityProfile>
}

package com.codebyarnob.tvora.core.adb

import com.codebyarnob.tvora.core.model.AdbConnectionManager
import com.codebyarnob.tvora.core.model.AdbError
import com.codebyarnob.tvora.core.model.AdbKeyStoreProvider
import com.codebyarnob.tvora.core.model.AdbOutcome
import com.codebyarnob.tvora.core.model.AdbSession
import com.codebyarnob.tvora.core.model.ConnectionMethod

/**
 * Coordinates both legacy TCP RSA ADB sessions and Android 11+ Wireless Debugging TLS sessions.
 * Automatically tries TLS when [preferTls] is true and gracefully falls back if plain TCP is active.
 */
class PureKotlinAdbConnectionManager(
    private val keyStoreProvider: AdbKeyStoreProvider
) : AdbConnectionManager {

    override suspend fun pairWireless(
        host: String,
        pairingPort: Int,
        pairingCode: String
    ): AdbOutcome<Unit> {
        if (!isValidHostOrIp(host)) {
            return AdbOutcome.Failure(AdbError.IoFailure("Invalid host or IP address: $host"))
        }
        if (pairingPort !in 1..65535) {
            return AdbOutcome.Failure(AdbError.IoFailure("Invalid pairing port: $pairingPort"))
        }
        val keyMaterial = keyStoreProvider.getOrCreateKeyPair()
        return AdbTlsTransport.pairWireless(
            host = host.trim(),
            pairingPort = pairingPort,
            pairingCode = pairingCode,
            keyMaterial = keyMaterial
        )
    }

    override suspend fun connect(
        host: String,
        port: Int,
        preferTls: Boolean,
        timeoutMs: Long
    ): AdbOutcome<AdbSession> {
        val cleanHost = host.trim()
        if (!isValidHostOrIp(cleanHost)) {
            return AdbOutcome.Failure(AdbError.IoFailure("Invalid host or IP address: $cleanHost"))
        }
        if (port !in 1..65535) {
            return AdbOutcome.Failure(AdbError.IoFailure("Invalid port: $port"))
        }

        val keyMaterial = keyStoreProvider.getOrCreateKeyPair()

        return if (preferTls) {
            val tlsOutcome = AdbTlsTransport.connectTls(
                host = cleanHost,
                port = port,
                keyMaterial = keyMaterial,
                timeoutMs = timeoutMs
            )
            if (tlsOutcome is AdbOutcome.Success) {
                tlsOutcome
            } else if (port == 5555) {
                // Fallback to plain TCP on port 5555 when mDNS misreported or device uses legacy TCP
                PureKotlinAdbSession.connectPlainTcp(
                    host = cleanHost,
                    port = port,
                    keyMaterial = keyMaterial,
                    connectionMethod = ConnectionMethod.LEGACY_TCP,
                    timeoutMs = timeoutMs
                )
            } else {
                tlsOutcome
            }
        } else {
            val tcpOutcome = PureKotlinAdbSession.connectPlainTcp(
                host = cleanHost,
                port = port,
                keyMaterial = keyMaterial,
                connectionMethod = if (port == 5555) ConnectionMethod.LEGACY_TCP else ConnectionMethod.MANUAL_TCP,
                timeoutMs = timeoutMs
            )
            // If plain TCP failed because a non-5555 port expects TLS (Wireless Debugging), try TLS once
            if (tcpOutcome is AdbOutcome.Failure && port != 5555 &&
                tcpOutcome.error !is AdbError.ConnectionRefused
            ) {
                val tlsRetry = AdbTlsTransport.connectTls(
                    host = cleanHost,
                    port = port,
                    keyMaterial = keyMaterial,
                    timeoutMs = timeoutMs
                )
                if (tlsRetry is AdbOutcome.Success) tlsRetry else tcpOutcome
            } else {
                tcpOutcome
            }
        }
    }

    companion object {
        private val HOST_REGEX = Regex("""^[a-zA-Z0-9.\-:]+$""")

        fun isValidHostOrIp(host: String): Boolean {
            val trimmed = host.trim()
            return trimmed.isNotEmpty() && trimmed.length <= 253 && HOST_REGEX.matches(trimmed)
        }
    }
}

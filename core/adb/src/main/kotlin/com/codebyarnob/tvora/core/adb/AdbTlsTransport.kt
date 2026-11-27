package com.codebyarnob.tvora.core.adb

import com.codebyarnob.tvora.core.model.AdbError
import com.codebyarnob.tvora.core.model.AdbKeyMaterial
import com.codebyarnob.tvora.core.model.AdbOutcome
import com.codebyarnob.tvora.core.model.ConnectionMethod
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okio.buffer
import okio.sink
import okio.source
import org.bouncycastle.crypto.params.AsymmetricKeyParameter
import org.bouncycastle.crypto.util.PrivateKeyFactory
import org.bouncycastle.tls.Certificate
import org.bouncycastle.tls.CertificateRequest
import org.bouncycastle.tls.DefaultTlsClient
import org.bouncycastle.tls.HashAlgorithm
import org.bouncycastle.tls.ProtocolVersion
import org.bouncycastle.tls.SignatureAlgorithm
import org.bouncycastle.tls.SignatureAndHashAlgorithm
import org.bouncycastle.tls.TlsAuthentication
import org.bouncycastle.tls.TlsClientProtocol
import org.bouncycastle.tls.TlsCredentialedSigner
import org.bouncycastle.tls.TlsServerCertificate
import org.bouncycastle.tls.crypto.TlsCertificate
import org.bouncycastle.tls.crypto.TlsCryptoParameters
import org.bouncycastle.tls.crypto.impl.bc.BcDefaultTlsCredentialedSigner
import org.bouncycastle.tls.crypto.impl.bc.BcTlsCrypto
import java.io.Closeable
import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.SecureRandom
import java.util.Vector

/**
 * Pure-Kotlin TLS 1.3 transport and Android 11+ Wireless Debugging SPAKE2 pairer
 * powered by BouncyCastle `bctls-jdk18on` and `Ed25519Group` / `Spake2Engine`.
 */
object AdbTlsTransport {
    private const val EXPORT_LABEL = "adb-label"
    private const val EXPORT_LENGTH = 64

    private const val PAIRING_HEADER_VERSION: Byte = 1
    private const val PAIRING_TYPE_SPAKE2_MSG: Byte = 0
    private const val PAIRING_TYPE_PEER_INFO: Byte = 1
    private const val PEER_INFO_SIZE = 8192
    private const val PEER_INFO_RSA_PUBKEY: Byte = 0

    suspend fun pairWireless(
        host: String,
        pairingPort: Int,
        pairingCode: String,
        keyMaterial: AdbKeyMaterial,
        timeoutMs: Long = 12_000L
    ): AdbOutcome<Unit> = withContext(Dispatchers.IO) {
        val trimmedCode = pairingCode.trim()
        if (trimmedCode.length != 6 || !trimmedCode.all { it.isDigit() }) {
            return@withContext AdbOutcome.Failure(
                AdbError.PairingCodeInvalid("Pairing code must be 6 digits.")
            )
        }

        val socket = Socket()
        var tlsProtocol: TlsClientProtocol? = null
        try {
            socket.tcpNoDelay = true
            socket.soTimeout = timeoutMs.toInt()
            socket.connect(InetSocketAddress(host, pairingPort), timeoutMs.toInt())

            val crypto = BcTlsCrypto(SecureRandom())
            val client = AdbMutualTlsClient(crypto, keyMaterial)
            val protocol = TlsClientProtocol(socket.getInputStream(), socket.getOutputStream())
            tlsProtocol = protocol
            protocol.connect(client)

            val tlsContext = client.capturedContext
                ?: return@withContext AdbOutcome.Failure(
                    AdbError.TlsHandshakeError("TLS context unavailable after handshake.")
                )

            val exported = tlsContext.exportKeyingMaterial(EXPORT_LABEL, null, EXPORT_LENGTH)
            val password = trimmedCode.toByteArray(Charsets.US_ASCII) + exported

            val spake2 = Spake2Engine(Spake2Engine.Role.ALICE)
            val ourSpakeMsg = spake2.generateMessage(password)

            val tlsIn = DataInputStream(protocol.inputStream)
            val tlsOut = DataOutputStream(protocol.outputStream)

            // 1. Exchange SPAKE2_MSG packets
            writePairingPacket(tlsOut, PAIRING_TYPE_SPAKE2_MSG, ourSpakeMsg)
            val peerSpakePacket = readPairingPacket(tlsIn, expectedType = PAIRING_TYPE_SPAKE2_MSG)
                ?: return@withContext AdbOutcome.Failure(
                    AdbError.PairingCodeInvalid("Invalid SPAKE2 packet header from TV.")
                )

            val sharedKey = spake2.processMessage(peerSpakePacket)
                ?: return@withContext AdbOutcome.Failure(
                    AdbError.PairingCodeInvalid("TV SPAKE2 message could not be verified.")
                )

            // 2. Derive AES-128-GCM session cipher and exchange 8192-byte PeerInfo
            val cipher = AdbPairingAesGcm(sharedKey)
            val ourPeerInfo = buildPeerInfo(keyMaterial.adbPublicKeyBase64Line)
            val encryptedPeerInfo = cipher.encrypt(ourPeerInfo)
            writePairingPacket(tlsOut, PAIRING_TYPE_PEER_INFO, encryptedPeerInfo)

            val encryptedTheirPeerInfo = readPairingPacket(tlsIn, expectedType = PAIRING_TYPE_PEER_INFO)
                ?: return@withContext AdbOutcome.Failure(
                    AdbError.PairingCodeInvalid("Missing peer confirmation packet - check pairing code.")
                )

            val decryptedTheirInfo = cipher.decrypt(encryptedTheirPeerInfo)
                ?: return@withContext AdbOutcome.Failure(
                    AdbError.PairingCodeInvalid("Pairing code did not match (AEAD decryption failed).")
                )

            if (decryptedTheirInfo.size != PEER_INFO_SIZE) {
                return@withContext AdbOutcome.Failure(
                    AdbError.PairingCodeInvalid("Unexpected PeerInfo size: ${decryptedTheirInfo.size}")
                )
            }

            AdbOutcome.Success(Unit)
        } catch (t: Throwable) {
            AdbOutcome.Failure(
                when (t) {
                    is java.net.ConnectException -> AdbError.ConnectionRefused(host, pairingPort)
                    is java.net.SocketTimeoutException -> AdbError.Timeout("wireless pairing", timeoutMs)
                    is org.bouncycastle.tls.TlsFatalAlert -> AdbError.TlsHandshakeError(
                        t.message ?: "TLS alert ${t.alertDescription}"
                    )
                    else -> AdbError.PairingCodeInvalid(t.message ?: t.javaClass.simpleName)
                }
            )
        } finally {
            runCatching { tlsProtocol?.close() }
            runCatching { socket.close() }
        }
    }

    suspend fun connectTls(
        host: String,
        port: Int,
        keyMaterial: AdbKeyMaterial,
        timeoutMs: Long = 10_000L
    ): AdbOutcome<PureKotlinAdbSession> = withContext(Dispatchers.IO) {
        val socket = Socket()
        var tlsProtocol: TlsClientProtocol? = null
        try {
            socket.tcpNoDelay = true
            socket.soTimeout = timeoutMs.toInt()
            socket.connect(InetSocketAddress(host, port), timeoutMs.toInt())

            val crypto = BcTlsCrypto(SecureRandom())
            val client = AdbMutualTlsClient(crypto, keyMaterial)
            val protocol = TlsClientProtocol(socket.getInputStream(), socket.getOutputStream())
            tlsProtocol = protocol
            protocol.connect(client)

            // Clear read timeout for long-lived multiplexed ADB stream reader
            socket.soTimeout = 0

            val resource = Closeable {
                runCatching { protocol.close() }
                runCatching { socket.close() }
            }

            PureKotlinAdbSession.openOverStream(
                host = host,
                port = port,
                connectionMethod = ConnectionMethod.WIRELESS_TLS,
                source = protocol.inputStream.source().buffer(),
                sink = protocol.outputStream.sink().buffer(),
                closableResource = resource,
                keyMaterial = keyMaterial,
                handshakeTimeoutMs = maxOf(timeoutMs, 12_000L)
            )
        } catch (t: Throwable) {
            runCatching { tlsProtocol?.close() }
            runCatching { socket.close() }
            AdbOutcome.Failure(
                when (t) {
                    is java.net.ConnectException -> AdbError.ConnectionRefused(host, port)
                    is java.net.SocketTimeoutException -> AdbError.Timeout("TLS connection", timeoutMs)
                    is org.bouncycastle.tls.TlsFatalAlert -> AdbError.TlsHandshakeError(
                        t.message ?: "TLS alert ${t.alertDescription}"
                    )
                    else -> PureKotlinAdbSession.mapThrowableToAdbError(t, host, port)
                }
            )
        }
    }

    private fun buildPeerInfo(adbPublicKeyLine: String): ByteArray {
        val peerInfo = ByteArray(PEER_INFO_SIZE)
        peerInfo[0] = PEER_INFO_RSA_PUBKEY
        val keyBytes = (adbPublicKeyLine + "\u0000").toByteArray(Charsets.US_ASCII)
        val copyLen = minOf(keyBytes.size, PEER_INFO_SIZE - 1)
        System.arraycopy(keyBytes, 0, peerInfo, 1, copyLen)
        return peerInfo
    }

    private fun writePairingPacket(out: DataOutputStream, type: Byte, payload: ByteArray) {
        val header = ByteBuffer.allocate(6).order(ByteOrder.BIG_ENDIAN)
        header.put(PAIRING_HEADER_VERSION)
        header.put(type)
        header.putInt(payload.size)
        out.write(header.array())
        out.write(payload)
        out.flush()
    }

    private fun readPairingPacket(input: DataInputStream, expectedType: Byte): ByteArray? {
        val headerBytes = ByteArray(6)
        input.readFully(headerBytes)
        val buf = ByteBuffer.wrap(headerBytes).order(ByteOrder.BIG_ENDIAN)
        val version = buf.get()
        val type = buf.get()
        val length = buf.int
        if (version != PAIRING_HEADER_VERSION || type != expectedType) return null
        if (length <= 0 || length > PEER_INFO_SIZE * 2) return null
        val payload = ByteArray(length)
        input.readFully(payload)
        return payload
    }

    private class AdbMutualTlsClient(
        private val bcCrypto: BcTlsCrypto,
        private val keyMaterial: AdbKeyMaterial
    ) : DefaultTlsClient(bcCrypto) {

        var capturedContext: org.bouncycastle.tls.TlsContext? = null
            private set

        override fun getSupportedVersions(): Array<ProtocolVersion> =
            arrayOf(ProtocolVersion.TLSv13)

        override fun init(context: org.bouncycastle.tls.TlsClientContext) {
            super.init(context)
            capturedContext = context
        }

        override fun getAuthentication(): TlsAuthentication {
            return object : TlsAuthentication {
                override fun notifyServerCertificate(serverCertificate: TlsServerCertificate) {
                    // Server identity is authenticated cryptographically via SPAKE2 pairing binding
                    // or previously enrolled ADB TLS identity.
                }

                override fun getClientCredentials(certificateRequest: CertificateRequest): TlsCredentialedSigner {
                    val cert: TlsCertificate = bcCrypto.createCertificate(keyMaterial.certificateDer)
                    val chain = Certificate(arrayOf(cert))
                    val privateParam: AsymmetricKeyParameter =
                        PrivateKeyFactory.createKey(keyMaterial.privateKeyPkcs8)
                    val sigAndHash = selectSignatureAlgorithm(certificateRequest)
                    return BcDefaultTlsCredentialedSigner(
                        TlsCryptoParameters(context),
                        bcCrypto,
                        privateParam,
                        chain,
                        sigAndHash
                    )
                }
            }
        }

        @Suppress("UNCHECKED_CAST")
        private fun selectSignatureAlgorithm(
            request: CertificateRequest
        ): SignatureAndHashAlgorithm {
            val supported = request.supportedSignatureAlgorithms as? Vector<SignatureAndHashAlgorithm>
            val rsaPss256 = SignatureAndHashAlgorithm(HashAlgorithm.sha256, SignatureAlgorithm.rsa_pss_rsae_sha256)
            val rsaPkcs256 = SignatureAndHashAlgorithm(HashAlgorithm.sha256, SignatureAlgorithm.rsa)
            if (supported != null) {
                for (alg in supported) {
                    if (alg.signature == SignatureAlgorithm.rsa_pss_rsae_sha256 ||
                        alg.signature == SignatureAlgorithm.rsa_pss_pss_sha256
                    ) {
                        return alg
                    }
                }
                for (alg in supported) {
                    if (alg.signature == SignatureAlgorithm.rsa && alg.hash == HashAlgorithm.sha256) {
                        return alg
                    }
                }
            }
            return rsaPss256
        }
    }
}

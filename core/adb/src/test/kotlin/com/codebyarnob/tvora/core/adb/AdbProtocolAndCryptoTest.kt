package com.codebyarnob.tvora.core.adb

import com.codebyarnob.tvora.core.model.AdbError
import com.codebyarnob.tvora.core.model.AdbOutcome
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import okio.Buffer
import okio.buffer
import okio.sink
import okio.source
import org.junit.Test
import java.net.ServerSocket
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.KeyFactory
import java.security.spec.X509EncodedKeySpec
import javax.crypto.Cipher
import kotlin.concurrent.thread

class AdbProtocolAndCryptoTest {

    @Test
    fun `spake2 alice and bob derive identical key with matching password`() {
        val tlsExport = ByteArray(64) { (it * 7 + 3).toByte() }
        val password = "482913".toByteArray(Charsets.US_ASCII) + tlsExport

        val alice = Spake2Engine(Spake2Engine.Role.ALICE)
        val bob = Spake2Engine(Spake2Engine.Role.BOB)

        val aliceMsg = alice.generateMessage(password)
        val bobMsg = bob.generateMessage(password)

        assertThat(aliceMsg).hasLength(32)
        assertThat(bobMsg).hasLength(32)

        val aliceKey = alice.processMessage(bobMsg)
        val bobKey = bob.processMessage(aliceMsg)

        assertThat(aliceKey).isNotNull()
        assertThat(bobKey).isNotNull()
        assertThat(aliceKey).isEqualTo(bobKey)

        // Verify AES-128-GCM roundtrip using derived key
        val aesAlice = AdbPairingAesGcm(aliceKey!!)
        val aesBob = AdbPairingAesGcm(bobKey!!)
        val peerInfo = ByteArray(8192).apply { this[0] = 0; this[1] = 'A'.code.toByte() }
        val encrypted = aesAlice.encrypt(peerInfo)
        val decrypted = aesBob.decrypt(encrypted)
        assertThat(decrypted).isEqualTo(peerInfo)
    }

    @Test
    fun `spake2 rejects mismatched pairing code via aead tag failure`() {
        val tlsExport = ByteArray(64) { 0x5A.toByte() }
        val alice = Spake2Engine(Spake2Engine.Role.ALICE)
        val bob = Spake2Engine(Spake2Engine.Role.BOB)

        val aliceMsg = alice.generateMessage("123456".toByteArray() + tlsExport)
        val bobMsg = bob.generateMessage("654321".toByteArray() + tlsExport)

        val aliceKey = alice.processMessage(bobMsg)!!
        val bobKey = bob.processMessage(aliceMsg)!!
        assertThat(aliceKey).isNotEqualTo(bobKey)

        val encrypted = AdbPairingAesGcm(aliceKey).encrypt("secret_peer_info".toByteArray())
        val decrypted = AdbPairingAesGcm(bobKey).decrypt(encrypted)
        assertThat(decrypted).isNull()
    }

    @Test
    fun `ed25519 constants B, M, and N decode cleanly and roundtrip`() {
        val bBytes = Ed25519Group.encodePoint(Ed25519Group.B)
        val mBytes = Ed25519Group.encodePoint(Ed25519Group.M)
        val nBytes = Ed25519Group.encodePoint(Ed25519Group.N)

        assertThat(Ed25519Group.decodePoint(bBytes)).isNotNull()
        assertThat(Ed25519Group.decodePoint(mBytes)).isNotNull()
        assertThat(Ed25519Group.decodePoint(nBytes)).isNotNull()
        assertThat(Ed25519Group.decodePoint(ByteArray(31))).isNull()
    }

    @Test
    fun `rsa key codec creates valid aosp pubkey and signs 20-byte token`() {
        val key = AdbKeyCodec.generateKeyMaterial()
        assertThat(key.adbPublicKeyBase64Line).endsWith(" tvora@android")
        assertThat(key.certificateDer).isNotEmpty()
        assertThat(key.fingerprintSha256).contains(":")

        val token = ByteArray(20) { (it + 1).toByte() }
        val sig = AdbKeyCodec.signAdbToken(token, key.privateKeyPkcs8)
        assertThat(sig).hasLength(256)

        val pub = KeyFactory.getInstance("RSA").generatePublic(X509EncodedKeySpec(key.publicKeyX509))
        val cipher = Cipher.getInstance("RSA/ECB/PKCS1Padding")
        cipher.init(Cipher.DECRYPT_MODE, pub)
        val unwrapped = cipher.doFinal(sig)
        assertThat(unwrapped.copyOfRange(unwrapped.size - 20, unwrapped.size)).isEqualTo(token)
    }

    @Test
    fun `adb packet framing detects corrupt magic header`() {
        val buf = Buffer()
        AdbProtocol.writePacket(buf, AdbPacket(AdbProtocol.A_CNXN, 1, 2, "host::".toByteArray()))
        val parsed = AdbProtocol.readPacket(buf)
        assertThat(parsed.command).isEqualTo(AdbProtocol.A_CNXN)
        assertThat(parsed.payload.toString(Charsets.UTF_8)).isEqualTo("host::")

        val bad = Buffer()
        bad.write(ByteArray(24) { 0x11 })
        val thrown = runCatching { AdbProtocol.readPacket(bad) }.exceptionOrNull()
        assertThat(thrown).isInstanceOf(IllegalStateException::class.java)
    }

    @Test
    fun `tcp adb session authenticates via rsa and executes shell_v2 command against mock server`() = runTest {
        val key = AdbKeyCodec.generateKeyMaterial()
        val serverSocket = ServerSocket(0)
        val port = serverSocket.localPort

        val serverThread = thread {
            serverSocket.use { srv ->
                val client = srv.accept()
                client.use { sock ->
                    val src = sock.getInputStream().source().buffer()
                    val sink = sock.getOutputStream().sink().buffer()

                    val cnxn = AdbProtocol.readPacket(src)
                    assertThat(cnxn.command).isEqualTo(AdbProtocol.A_CNXN)

                    // Challenge with token
                    AdbProtocol.writePacket(
                        sink,
                        AdbPacket(AdbProtocol.A_AUTH, AdbProtocol.AUTH_TOKEN, 0, ByteArray(20) { 0x42 })
                    )
                    val authSig = AdbProtocol.readPacket(src)
                    assertThat(authSig.command).isEqualTo(AdbProtocol.A_AUTH)
                    assertThat(authSig.arg0).isEqualTo(AdbProtocol.AUTH_SIGNATURE)

                    // Accept connection with shell_v2 banner
                    AdbProtocol.writePacket(
                        sink,
                        AdbPacket(
                            AdbProtocol.A_CNXN,
                            AdbProtocol.A_VERSION,
                            64 * 1024,
                            "device::ro.product.model=BRAVIA;features=shell_v2,cmd\u0000".toByteArray()
                        )
                    )

                    val open = AdbProtocol.readPacket(src)
                    assertThat(open.command).isEqualTo(AdbProtocol.A_OPEN)
                    val localId = open.arg0
                    val remoteId = 99
                    AdbProtocol.writePacket(sink, AdbPacket(AdbProtocol.A_OKAY, remoteId, localId))

                    // Emit Shell v2 STDOUT + EXIT(0) + CLSE
                    val msgBytes = "ro.product.model=BRAVIA\n".toByteArray()
                    val stdoutFrame = ByteBuffer.allocate(5 + msgBytes.size).order(ByteOrder.LITTLE_ENDIAN)
                        .put(AdbProtocol.SHELL_V2_ID_STDOUT)
                        .putInt(msgBytes.size)
                        .put(msgBytes)
                        .array()
                    AdbProtocol.writePacket(sink, AdbPacket(AdbProtocol.A_WRTE, remoteId, localId, stdoutFrame))
                    AdbProtocol.readPacket(src) // OKAY ack

                    val exitFrame = ByteBuffer.allocate(6).order(ByteOrder.LITTLE_ENDIAN)
                        .put(AdbProtocol.SHELL_V2_ID_EXIT)
                        .putInt(1)
                        .put(0.toByte())
                        .array()
                    AdbProtocol.writePacket(sink, AdbPacket(AdbProtocol.A_WRTE, remoteId, localId, exitFrame))
                    AdbProtocol.readPacket(src) // OKAY ack

                    AdbProtocol.writePacket(sink, AdbPacket(AdbProtocol.A_CLSE, remoteId, localId))
                }
            }
        }

        val outcome = PureKotlinAdbSession.connectPlainTcp("127.0.0.1", port, key)
        assertThat(outcome).isInstanceOf(AdbOutcome.Success::class.java)
        val session = (outcome as AdbOutcome.Success).value
        val shell = session.shell("getprop ro.product.model")
        assertThat(shell).isInstanceOf(AdbOutcome.Success::class.java)
        val res = (shell as AdbOutcome.Success).value
        assertThat(res.exitCode).isEqualTo(0)
        assertThat(res.stdout).contains("BRAVIA")
        session.close()
        serverThread.join(3000)
    }

    @Test
    fun `connecting to unused localhost port maps cleanly to connection refused`() = runTest {
        val closedPort = ServerSocket(0).use { it.localPort }
        val key = AdbKeyCodec.generateKeyMaterial()
        val res = PureKotlinAdbSession.connectPlainTcp("127.0.0.1", closedPort, key, timeoutMs = 2000)
        assertThat(res).isInstanceOf(AdbOutcome.Failure::class.java)
        val err = (res as AdbOutcome.Failure).error
        assertThat(err).isInstanceOf(AdbError.ConnectionRefused::class.java)
    }

    @Test
    fun `telemetry parsers decode getprop, df, pm list, and home activity`() {
        val props = TvTelemetryParsers.parseGetPropOutput(
            "[ro.product.manufacturer]: [Sony]\n[ro.build.version.sdk]: [31]\n"
        )
        assertThat(props["ro.product.manufacturer"]).isEqualTo("Sony")
        assertThat(props["ro.build.version.sdk"]).isEqualTo("31")

        val df = TvTelemetryParsers.parseDfKilobytesOutput(
            "Filesystem     1K-blocks    Used Available Use% Mounted on\n/dev/block/dm-5 10485760 4194304 6291456 40% /data\n"
        )
        assertThat(df).isNotNull()
        assertThat(df!!.availableBytes).isEqualTo(6291456L * 1024L)

        val pkgs = TvTelemetryParsers.parsePmListPackagesWithPath(
            "package:/data/app/com.test/base.apk=com.test.app\n"
        )
        assertThat(pkgs["com.test.app"]).isEqualTo("/data/app/com.test/base.apk")

        val home = TvTelemetryParsers.parseResolvedHomeComponent(
            "priority=0 preferredOrder=0 match=0x108000 specificIndex=-1 isDefault=true\ncom.google.android.tvlauncher/.MainActivity\n"
        )
        assertThat(home).isEqualTo("com.google.android.tvlauncher/.MainActivity")
    }
}

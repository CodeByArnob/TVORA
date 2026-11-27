package com.codebyarnob.tvora.core.adb

import com.codebyarnob.tvora.core.model.AdbError
import com.codebyarnob.tvora.core.model.AdbKeyMaterial
import com.codebyarnob.tvora.core.model.AdbOutcome
import com.codebyarnob.tvora.core.model.AdbSession
import com.codebyarnob.tvora.core.model.ConnectionMethod
import com.codebyarnob.tvora.core.model.ShellCommandResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okio.BufferedSink
import okio.BufferedSource
import okio.buffer
import okio.sink
import okio.source
import java.io.Closeable
import java.io.EOFException
import java.io.IOException
import java.io.InputStream
import java.net.ConnectException
import java.net.InetSocketAddress
import java.net.Socket
import java.net.SocketTimeoutException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

/**
 * Pure-Kotlin multiplexed ADB session supporting plain TCP (with RSA challenge/response)
 * and TLS 1.3 streams. Designed around [BufferedSource]/[BufferedSink] for full JVM testability.
 */
class PureKotlinAdbSession private constructor(
    override val host: String,
    override val port: Int,
    override val connectionMethod: ConnectionMethod,
    private val source: BufferedSource,
    private val sink: BufferedSink,
    private val closableResource: Closeable,
    val peerBanner: String,
    private val maxPayload: Int,
    private val supportsShellV2: Boolean
) : AdbSession {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val writeMutex = Mutex()
    private val nextLocalId = AtomicInteger(1)
    private val connectedFlag = AtomicBoolean(true)
    private val streams = ConcurrentHashMap<Int, ActiveStream>()

    override val isConnected: Boolean
        get() = connectedFlag.get()

    private class ActiveStream(
        val localId: Int
    ) {
        val openAck = CompletableDeferred<Int>() // remoteId
        val incoming = Channel<ByteArray>(Channel.UNLIMITED)
        val closed = AtomicBoolean(false)
    }

    init {
        scope.launch {
            readLoop()
        }
    }

    private suspend fun readLoop() {
        try {
            while (connectedFlag.get()) {
                val packet = AdbProtocol.readPacket(source, maxPayload.coerceAtLeast(AdbProtocol.DEFAULT_MAX_PAYLOAD))
                when (packet.command) {
                    AdbProtocol.A_OKAY -> {
                        val remoteId = packet.arg0
                        val localId = packet.arg1
                        val stream = streams[localId]
                        if (stream != null) {
                            stream.openAck.complete(remoteId)
                        }
                    }

                    AdbProtocol.A_WRTE -> {
                        val remoteId = packet.arg0
                        val localId = packet.arg1
                        val stream = streams[localId]
                        if (stream != null) {
                            stream.incoming.trySend(packet.payload)
                            sendPacket(AdbPacket(AdbProtocol.A_OKAY, localId, remoteId))
                        }
                    }

                    AdbProtocol.A_CLSE -> {
                        val localId = packet.arg1
                        val stream = streams.remove(localId)
                        if (stream != null) {
                            if (!stream.openAck.isCompleted) {
                                stream.openAck.completeExceptionally(
                                    IOException("Stream rejected or closed before opening")
                                )
                            }
                            stream.closed.set(true)
                            stream.incoming.close()
                        }
                    }
                }
            }
        } catch (_: Throwable) {
            markDisconnected()
        }
    }

    private fun markDisconnected() {
        if (connectedFlag.compareAndSet(true, false)) {
            streams.values.forEach { stream ->
                if (!stream.openAck.isCompleted) {
                    stream.openAck.completeExceptionally(IOException("ADB session closed"))
                }
                stream.incoming.close()
            }
            streams.clear()
            try {
                closableResource.close()
            } catch (_: Throwable) {
            }
        }
    }

    private suspend fun sendPacket(packet: AdbPacket) {
        writeMutex.withLock {
            if (!connectedFlag.get()) throw IOException("ADB session disconnected")
            AdbProtocol.writePacket(sink, packet)
        }
    }

    override suspend fun shell(command: String, timeoutMs: Long): AdbOutcome<ShellCommandResult> {
        if (!isConnected) {
            return AdbOutcome.Failure(AdbError.DeviceOffline("ADB connection is closed"))
        }
        return if (supportsShellV2) {
            executeShellV2(command, timeoutMs)
        } else {
            executeShellV1(command, timeoutMs)
        }
    }

    private suspend fun executeShellV2(command: String, timeoutMs: Long): AdbOutcome<ShellCommandResult> =
        withContext(Dispatchers.IO) {
            val localId = nextLocalId.getAndIncrement()
            val stream = ActiveStream(localId)
            streams[localId] = stream
            var remoteId = 0
            try {
                val service = "shell,v2,raw:$command\u0000".toByteArray(Charsets.UTF_8)
                sendPacket(AdbPacket(AdbProtocol.A_OPEN, localId, 0, service))
                remoteId = withTimeoutOrNull(timeoutMs) { stream.openAck.await() }
                    ?: return@withContext AdbOutcome.Failure(
                        AdbError.Timeout("opening shell stream", timeoutMs)
                    )

                val stdoutBuilder = okio.Buffer()
                val stderrBuilder = okio.Buffer()
                var exitCode = 0
                val rawBuffer = okio.Buffer()

                val completed = withTimeoutOrNull(timeoutMs) {
                    for (chunk in stream.incoming) {
                        rawBuffer.write(chunk)
                        while (rawBuffer.size >= 5) {
                            val packetId = rawBuffer.readByte()
                            val lenBytes = rawBuffer.readByteArray(4)
                            val len = ByteBuffer.wrap(lenBytes).order(ByteOrder.LITTLE_ENDIAN).int
                            if (len < 0 || len > 16 * 1024 * 1024) {
                                throw IOException("Invalid shell_v2 frame length: $len")
                            }
                            if (rawBuffer.size < len.toLong()) {
                                // Put header back to wait for remaining bytes
                                val partial = rawBuffer.readByteArray()
                                val restored = okio.Buffer()
                                restored.writeByte(packetId.toInt())
                                restored.write(lenBytes)
                                restored.write(partial)
                                rawBuffer.writeAll(restored)
                                break
                            }
                            val body = if (len > 0) rawBuffer.readByteArray(len.toLong()) else ByteArray(0)
                            when (packetId) {
                                AdbProtocol.SHELL_V2_ID_STDOUT -> stdoutBuilder.write(body)
                                AdbProtocol.SHELL_V2_ID_STDERR -> stderrBuilder.write(body)
                                AdbProtocol.SHELL_V2_ID_EXIT -> {
                                    if (body.isNotEmpty()) {
                                        exitCode = body[0].toInt() and 0xFF
                                    }
                                }
                            }
                        }
                    }
                    true
                }

                if (completed == null) {
                    sendClose(localId, remoteId)
                    return@withContext AdbOutcome.Failure(AdbError.Timeout("shell command", timeoutMs))
                }

                AdbOutcome.Success(
                    ShellCommandResult(
                        command = command,
                        exitCode = exitCode,
                        stdout = stdoutBuilder.readUtf8(),
                        stderr = stderrBuilder.readUtf8()
                    )
                )
            } catch (ce: CancellationException) {
                if (remoteId != 0) runCatching { sendClose(localId, remoteId) }
                throw ce
            } catch (t: Throwable) {
                AdbOutcome.Failure(mapThrowableToAdbError(t, host, port))
            } finally {
                streams.remove(localId)
            }
        }

    private suspend fun executeShellV1(command: String, timeoutMs: Long): AdbOutcome<ShellCommandResult> =
        withContext(Dispatchers.IO) {
            val localId = nextLocalId.getAndIncrement()
            val stream = ActiveStream(localId)
            streams[localId] = stream
            var remoteId = 0
            try {
                val marker = "__TVORA_EXIT__:"
                val wrappedCmd = "$command; echo $marker\$?"
                val service = "shell:$wrappedCmd\u0000".toByteArray(Charsets.UTF_8)
                sendPacket(AdbPacket(AdbProtocol.A_OPEN, localId, 0, service))
                remoteId = withTimeoutOrNull(timeoutMs) { stream.openAck.await() }
                    ?: return@withContext AdbOutcome.Failure(
                        AdbError.Timeout("opening shell stream", timeoutMs)
                    )

                val outBuf = okio.Buffer()
                val completed = withTimeoutOrNull(timeoutMs) {
                    for (chunk in stream.incoming) {
                        outBuf.write(chunk)
                    }
                    true
                }
                if (completed == null) {
                    sendClose(localId, remoteId)
                    return@withContext AdbOutcome.Failure(AdbError.Timeout("shell command", timeoutMs))
                }
                val raw = outBuf.readUtf8()
                val idx = raw.lastIndexOf(marker)
                val (stdout, code) = if (idx >= 0) {
                    val codeStr = raw.substring(idx + marker.length).trim().lines().firstOrNull()
                    raw.substring(0, idx) to (codeStr?.toIntOrNull() ?: 0)
                } else {
                    raw to 0
                }
                AdbOutcome.Success(
                    ShellCommandResult(
                        command = command,
                        exitCode = code,
                        stdout = stdout,
                        stderr = ""
                    )
                )
            } catch (ce: CancellationException) {
                if (remoteId != 0) runCatching { sendClose(localId, remoteId) }
                throw ce
            } catch (t: Throwable) {
                AdbOutcome.Failure(mapThrowableToAdbError(t, host, port))
            } finally {
                streams.remove(localId)
            }
        }

    override suspend fun pushStreamAndInstall(
        streamLength: Long,
        openStream: suspend () -> InputStream,
        packageInstallArgs: List<String>
    ): AdbOutcome<ShellCommandResult> = withContext(Dispatchers.IO) {
        if (!isConnected) {
            return@withContext AdbOutcome.Failure(AdbError.DeviceOffline("ADB connection is closed"))
        }
        val localId = nextLocalId.getAndIncrement()
        val stream = ActiveStream(localId)
        streams[localId] = stream
        var remoteId = 0
        try {
            val argsJoined = packageInstallArgs.joinToString(" ")
            val service = "exec:cmd package install $argsJoined -S $streamLength\u0000"
                .toByteArray(Charsets.UTF_8)
            sendPacket(AdbPacket(AdbProtocol.A_OPEN, localId, 0, service))
            remoteId = withTimeoutOrNull(15_000L) { stream.openAck.await() }
                ?: return@withContext AdbOutcome.Failure(
                    AdbError.Timeout("starting package install stream", 15_000L)
                )

            val chunkSize = minOf(maxPayload, 64 * 1024).coerceAtLeast(4096)
            val buffer = ByteArray(chunkSize)
            openStream().use { input ->
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    sendPacket(AdbPacket(AdbProtocol.A_WRTE, localId, remoteId, buffer.copyOf(read)))
                }
            }

            val resultBuffer = okio.Buffer()
            withTimeoutOrNull(120_000L) {
                for (chunk in stream.incoming) {
                    resultBuffer.write(chunk)
                }
            } ?: return@withContext AdbOutcome.Failure(
                AdbError.Timeout("waiting for TV package install confirmation", 120_000L)
            )

            val output = resultBuffer.readUtf8().trim()
            val succeeded = output.contains("Success", ignoreCase = true)
            AdbOutcome.Success(
                ShellCommandResult(
                    command = "cmd package install $argsJoined -S $streamLength",
                    exitCode = if (succeeded) 0 else 1,
                    stdout = output,
                    stderr = if (succeeded) "" else output
                )
            )
        } catch (ce: CancellationException) {
            if (remoteId != 0) runCatching { sendClose(localId, remoteId) }
            throw ce
        } catch (t: Throwable) {
            AdbOutcome.Failure(mapThrowableToAdbError(t, host, port))
        } finally {
            streams.remove(localId)
        }
    }

    private suspend fun sendClose(localId: Int, remoteId: Int) {
        if (connectedFlag.get()) {
            sendPacket(AdbPacket(AdbProtocol.A_CLSE, localId, remoteId))
        }
    }

    override suspend fun close() {
        markDisconnected()
        scope.cancel()
    }

    companion object {
        suspend fun openOverStream(
            host: String,
            port: Int,
            connectionMethod: ConnectionMethod,
            source: BufferedSource,
            sink: BufferedSink,
            closableResource: Closeable,
            keyMaterial: AdbKeyMaterial,
            handshakeTimeoutMs: Long = 12_000L
        ): AdbOutcome<PureKotlinAdbSession> = withContext(Dispatchers.IO) {
            try {
                val cnxn = AdbPacket(
                    command = AdbProtocol.A_CNXN,
                    arg0 = AdbProtocol.A_VERSION,
                    arg1 = AdbProtocol.DEFAULT_MAX_PAYLOAD,
                    payload = (AdbProtocol.CONNECT_PAYLOAD + "\u0000").toByteArray(Charsets.UTF_8)
                )
                AdbProtocol.writePacket(sink, cnxn)

                var sentSignature = false
                var response: AdbPacket? = null

                val deadlineResult = withTimeoutOrNull(handshakeTimeoutMs) {
                    while (true) {
                        val pkt = AdbProtocol.readPacket(source)
                        when (pkt.command) {
                            AdbProtocol.A_CNXN -> {
                                response = pkt
                                return@withTimeoutOrNull true
                            }

                            AdbProtocol.A_AUTH -> {
                                if (pkt.arg0 == AdbProtocol.AUTH_TOKEN) {
                                    if (!sentSignature) {
                                        val sig = AdbKeyCodec.signAdbToken(
                                            pkt.payload,
                                            keyMaterial.privateKeyPkcs8
                                        )
                                        AdbProtocol.writePacket(
                                            sink,
                                            AdbPacket(
                                                command = AdbProtocol.A_AUTH,
                                                arg0 = AdbProtocol.AUTH_SIGNATURE,
                                                arg1 = 0,
                                                payload = sig
                                            )
                                        )
                                        sentSignature = true
                                    } else {
                                        val pubBytes = (keyMaterial.adbPublicKeyBase64Line + "\u0000")
                                            .toByteArray(Charsets.US_ASCII)
                                        AdbProtocol.writePacket(
                                            sink,
                                            AdbPacket(
                                                command = AdbProtocol.A_AUTH,
                                                arg0 = AdbProtocol.AUTH_RSAPUBLICKEY,
                                                arg1 = 0,
                                                payload = pubBytes
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                    false
                }

                if (deadlineResult == null) {
                    runCatching { closableResource.close() }
                    return@withContext AdbOutcome.Failure(
                        if (sentSignature) AdbError.Unauthorized(host)
                        else AdbError.Timeout("ADB authorization handshake", handshakeTimeoutMs)
                    )
                }

                val cnxnResp = response ?: return@withContext AdbOutcome.Failure(
                    AdbError.IoFailure("Missing CNXN response from TV")
                )
                val banner = cnxnResp.payload.toString(Charsets.UTF_8).trimEnd('\u0000')
                val maxPayload = cnxnResp.arg1.coerceIn(4096, AdbProtocol.DEFAULT_MAX_PAYLOAD)
                val supportsShellV2 = banner.contains("shell_v2")

                AdbOutcome.Success(
                    PureKotlinAdbSession(
                        host = host,
                        port = port,
                        connectionMethod = connectionMethod,
                        source = source,
                        sink = sink,
                        closableResource = closableResource,
                        peerBanner = banner,
                        maxPayload = maxPayload,
                        supportsShellV2 = supportsShellV2
                    )
                )
            } catch (t: Throwable) {
                runCatching { closableResource.close() }
                AdbOutcome.Failure(mapThrowableToAdbError(t, host, port))
            }
        }

        suspend fun connectPlainTcp(
            host: String,
            port: Int,
            keyMaterial: AdbKeyMaterial,
            connectionMethod: ConnectionMethod = ConnectionMethod.LEGACY_TCP,
            timeoutMs: Long = 10_000L
        ): AdbOutcome<PureKotlinAdbSession> = withContext(Dispatchers.IO) {
            val socket = Socket()
            try {
                socket.tcpNoDelay = true
                socket.soTimeout = 0
                socket.connect(InetSocketAddress(host, port), timeoutMs.toInt())
                openOverStream(
                    host = host,
                    port = port,
                    connectionMethod = connectionMethod,
                    source = socket.getInputStream().source().buffer(),
                    sink = socket.getOutputStream().sink().buffer(),
                    closableResource = socket,
                    keyMaterial = keyMaterial,
                    handshakeTimeoutMs = maxOf(timeoutMs, 15_000L)
                )
            } catch (t: Throwable) {
                runCatching { socket.close() }
                AdbOutcome.Failure(mapThrowableToAdbError(t, host, port))
            }
        }

        fun mapThrowableToAdbError(t: Throwable, host: String, port: Int): AdbError = when (t) {
            is ConnectException -> {
                val msg = t.message.orEmpty()
                if (msg.contains("ECONNREFUSED", ignoreCase = true) ||
                    msg.contains("refused", ignoreCase = true)
                ) {
                    AdbError.ConnectionRefused(host, port)
                } else {
                    AdbError.DeviceOffline(msg.ifBlank { "Unable to reach $host:$port" })
                }
            }

            is SocketTimeoutException -> AdbError.Timeout("connecting to $host:$port", 10_000L)
            is EOFException -> AdbError.DeviceOffline("Connection closed unexpectedly by the TV.")
            is IOException -> {
                val msg = t.message.orEmpty()
                if (msg.contains("refused", ignoreCase = true)) {
                    AdbError.ConnectionRefused(host, port)
                } else {
                    AdbError.IoFailure(msg.ifBlank { t.javaClass.simpleName })
                }
            }

            else -> AdbError.IoFailure(t.message ?: t.javaClass.simpleName)
        }
    }
}

package com.codebyarnob.tvora.core.adb

import okio.BufferedSink
import okio.BufferedSource
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * ADB wire protocol constants and packet framing (24-byte header + payload).
 */
object AdbProtocol {
    const val A_SYNC = 0x434e5953
    const val A_CNXN = 0x4e584e43
    const val A_OPEN = 0x4e45504f
    const val A_OKAY = 0x59414b4f
    const val A_CLSE = 0x45534c43
    const val A_WRTE = 0x45545257
    const val A_AUTH = 0x48545541

    const val A_VERSION = 0x01000001
    const val A_VERSION_NO_CHECKSUM = 0x01000001
    const val DEFAULT_MAX_PAYLOAD = 1024 * 1024 // 1 MiB
    const val HEADER_SIZE = 24

    const val AUTH_TOKEN = 1
    const val AUTH_SIGNATURE = 2
    const val AUTH_RSAPUBLICKEY = 3

    // Shell v2 packet IDs
    const val SHELL_V2_ID_STDIN: Byte = 0
    const val SHELL_V2_ID_STDOUT: Byte = 1
    const val SHELL_V2_ID_STDERR: Byte = 2
    const val SHELL_V2_ID_EXIT: Byte = 3
    const val SHELL_V2_ID_CLOSE_STDIN: Byte = 4

    const val CONNECT_PAYLOAD = "host::features=shell_v2,cmd,stat_v2,ls_v2,apex,abb,abb_exec"

    fun checksum(payload: ByteArray): Int {
        var sum = 0
        for (b in payload) {
            sum += (b.toInt() and 0xFF)
        }
        return sum
    }

    fun writePacket(sink: BufferedSink, packet: AdbPacket) {
        val header = ByteBuffer.allocate(HEADER_SIZE).order(ByteOrder.LITTLE_ENDIAN)
        header.putInt(packet.command)
        header.putInt(packet.arg0)
        header.putInt(packet.arg1)
        header.putInt(packet.payload.size)
        header.putInt(checksum(packet.payload))
        header.putInt(packet.command xor -1)
        sink.write(header.array())
        if (packet.payload.isNotEmpty()) {
            sink.write(packet.payload)
        }
        sink.flush()
    }

    fun readPacket(source: BufferedSource, maxPayload: Int = 16 * 1024 * 1024): AdbPacket {
        val headerBytes = source.readByteArray(HEADER_SIZE.toLong())
        val buf = ByteBuffer.wrap(headerBytes).order(ByteOrder.LITTLE_ENDIAN)
        val command = buf.int
        val arg0 = buf.int
        val arg1 = buf.int
        val length = buf.int
        val crc = buf.int
        val magic = buf.int

        if (magic != (command xor -1)) {
            throw IllegalStateException("Corrupt ADB header magic: 0x${magic.toUInt().toString(16)}")
        }
        if (length < 0 || length > maxPayload) {
            throw IllegalStateException("ADB payload length out of bounds: $length")
        }
        val payload = if (length > 0) source.readByteArray(length.toLong()) else ByteArray(0)
        return AdbPacket(
            command = command,
            arg0 = arg0,
            arg1 = arg1,
            payload = payload,
            checksum = crc
        )
    }
}

data class AdbPacket(
    val command: Int,
    val arg0: Int,
    val arg1: Int,
    val payload: ByteArray = ByteArray(0),
    val checksum: Int = 0
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is AdbPacket) return false
        return command == other.command &&
            arg0 == other.arg0 &&
            arg1 == other.arg1 &&
            payload.contentEquals(other.payload)
    }

    override fun hashCode(): Int {
        var result = command
        result = 31 * result + arg0
        result = 31 * result + arg1
        result = 31 * result + payload.contentHashCode()
        return result
    }
}

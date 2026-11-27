package com.codebyarnob.tvora.core.adb

import java.math.BigInteger
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * BoringSSL-compatible Ed25519 SPAKE2 key exchange engine for Android 11+ Wireless Debugging.
 *
 * Implements the exact curve constants (kM, kN), cofactor-cleared password scalar alignment,
 * and SHA-512 transcript hashing used by BoringSSL `spake25519.cc` and AOSP `pairing_auth.cpp`.
 */
object Ed25519Group {
    // p = 2^255 - 19
    val P: BigInteger = BigInteger.ONE.shiftLeft(255).subtract(BigInteger.valueOf(19))

    // Prime subgroup order l = 2^252 + 27742317777372353535851937790883648493
    val L: BigInteger = BigInteger.ONE.shiftLeft(252).add(
        BigInteger("27742317777372353535851937790883648493")
    )

    // d = -121665 * inv(121666) mod p
    val D: BigInteger = BigInteger.valueOf(-121665)
        .multiply(BigInteger.valueOf(121666).modInverse(P))
        .mod(P)

    // sqrt(-1) mod p = 2^((p-1)/4) mod p
    private val SQRT_MINUS_1: BigInteger = BigInteger.valueOf(2)
        .modPow(P.subtract(BigInteger.ONE).shiftRight(2), P)

    private val TWO = BigInteger.valueOf(2)

    data class Point(val x: BigInteger, val y: BigInteger, val z: BigInteger, val t: BigInteger)

    val IDENTITY = Point(BigInteger.ZERO, BigInteger.ONE, BigInteger.ONE, BigInteger.ZERO)

    // Standard Ed25519 base point B (y = 4/5 mod p, positive even x)
    val B: Point = run {
        val y = BigInteger.valueOf(4).multiply(BigInteger.valueOf(5).modInverse(P)).mod(P)
        val x = recoverX(y, wantOddX = false)
        Point(x, y, BigInteger.ONE, x.multiply(y).mod(P))
    }

    // BoringSSL kM: 5ada7e4bf6ddd9adb6626d32131c6b5c51a1e347a3478f53cfcf441b88eed12e
    val M: Point = decodePoint(
        hexToBytes("5ada7e4bf6ddd9adb6626d32131c6b5c51a1e347a3478f53cfcf441b88eed12e")
    ) ?: error("Invalid BoringSSL M constant")

    // BoringSSL kN: 10e3df0ae37d8e7a99b5fe74b44672103dbddcbd06af680d71329a11693bc778
    val N: Point = decodePoint(
        hexToBytes("10e3df0ae37d8e7a99b5fe74b44672103dbddcbd06af680d71329a11693bc778")
    ) ?: error("Invalid BoringSSL N constant")

    fun add(p1: Point, p2: Point): Point {
        val a = p1.y.subtract(p1.x).multiply(p2.y.subtract(p2.x)).mod(P)
        val b = p1.y.add(p1.x).multiply(p2.y.add(p2.x)).mod(P)
        val c = TWO.multiply(p1.t).multiply(p2.t).multiply(D).mod(P)
        val d = TWO.multiply(p1.z).multiply(p2.z).mod(P)
        val e = b.subtract(a).mod(P)
        val f = d.subtract(c).mod(P)
        val g = d.add(c).mod(P)
        val h = b.add(a).mod(P)
        val x3 = e.multiply(f).mod(P)
        val y3 = g.multiply(h).mod(P)
        val t3 = e.multiply(h).mod(P)
        val z3 = f.multiply(g).mod(P)
        return Point(x3, y3, z3, t3)
    }

    fun negate(p: Point): Point = Point(P.subtract(p.x).mod(P), p.y, p.z, P.subtract(p.t).mod(P))

    fun subtract(p1: Point, p2: Point): Point = add(p1, negate(p2))

    fun scalarMultiply(point: Point, scalar: BigInteger): Point {
        var result = IDENTITY
        var current = point
        var k = scalar
        while (k > BigInteger.ZERO) {
            if (k.testBit(0)) {
                result = add(result, current)
            }
            current = add(current, current)
            k = k.shiftRight(1)
        }
        return result
    }

    fun encodePoint(p: Point): ByteArray {
        val zInv = p.z.modInverse(P)
        val x = p.x.multiply(zInv).mod(P)
        val y = p.y.multiply(zInv).mod(P)
        val encoded = bigIntToLittleEndian32(y)
        if (x.testBit(0)) {
            encoded[31] = (encoded[31].toInt() or 0x80).toByte()
        }
        return encoded
    }

    fun decodePoint(bytes: ByteArray): Point? {
        if (bytes.size != 32) return null
        val yBytes = bytes.copyOf()
        val xSign = (yBytes[31].toInt() and 0x80) != 0
        yBytes[31] = (yBytes[31].toInt() and 0x7F).toByte()
        val y = littleEndianToBigInt(yBytes)
        if (y >= P) return null
        val x = recoverXOrNull(y, wantOddX = xSign) ?: return null
        val pt = Point(x, y, BigInteger.ONE, x.multiply(y).mod(P))
        // Verify curve equation -x^2 + y^2 = 1 + d*x^2*y^2
        val x2 = x.multiply(x).mod(P)
        val y2 = y.multiply(y).mod(P)
        val lhs = y2.subtract(x2).mod(P)
        val rhs = BigInteger.ONE.add(D.multiply(x2).multiply(y2)).mod(P)
        return if (lhs == rhs) pt else null
    }

    private fun recoverX(y: BigInteger, wantOddX: Boolean): BigInteger =
        recoverXOrNull(y, wantOddX) ?: error("Point y not on Ed25519 curve")

    private fun recoverXOrNull(y: BigInteger, wantOddX: Boolean): BigInteger? {
        val y2 = y.multiply(y).mod(P)
        val u = y2.subtract(BigInteger.ONE).mod(P)
        val v = D.multiply(y2).add(BigInteger.ONE).mod(P)
        val v3 = v.pow(3).mod(P)
        val v7 = v3.multiply(v3).multiply(v).mod(P)
        // Candidate root: u * v^3 * (u * v^7)^((p - 5) / 8) mod p
        val uv7 = u.multiply(v7).mod(P)
        val exp = P.subtract(BigInteger.valueOf(5)).shiftRight(3)
        var x = u.multiply(v3).multiply(uv7.modPow(exp, P)).mod(P)
        val vx2 = v.multiply(x).multiply(x).mod(P)
        if (vx2 != u) {
            if (vx2 == u.negate().mod(P)) {
                x = x.multiply(SQRT_MINUS_1).mod(P)
            } else {
                return null
            }
        }
        if (x == BigInteger.ZERO && wantOddX) return null
        if (x.testBit(0) != wantOddX) {
            x = P.subtract(x).mod(P)
        }
        return x
    }

    fun littleEndianToBigInt(bytes: ByteArray): BigInteger {
        val be = bytes.reversedArray()
        return BigInteger(1, be)
    }

    fun bigIntToLittleEndian32(value: BigInteger): ByteArray {
        val be = value.toByteArray()
        val out = ByteArray(32)
        // be is big-endian, possibly with leading sign 0 byte
        val srcStart = if (be.size > 32 && be[0].toInt() == 0) 1 else 0
        val len = minOf(32, be.size - srcStart)
        for (i in 0 until len) {
            out[i] = be[be.size - 1 - i]
        }
        return out
    }

    fun hexToBytes(hex: String): ByteArray {
        require(hex.length % 2 == 0)
        return ByteArray(hex.length / 2) { i ->
            hex.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
    }
}

class Spake2Engine(
    private val role: Role,
    private val myName: ByteArray = defaultMyName(role),
    private val theirName: ByteArray = defaultTheirName(role),
    private val random: SecureRandom = SecureRandom()
) {
    enum class Role { ALICE, BOB }

    private var state = State.INIT
    private lateinit var privateScalar: BigInteger
    private lateinit var passwordScalar: BigInteger
    private lateinit var passwordHash: ByteArray
    private lateinit var myMsg: ByteArray

    private enum class State { INIT, MSG_GENERATED, KEY_GENERATED }

    fun generateMessage(password: ByteArray): ByteArray {
        check(state == State.INIT) { "generateMessage can only be called once" }

        val privRand = ByteArray(64).also { random.nextBytes(it) }
        val privModL = Ed25519Group.littleEndianToBigInt(privRand).mod(Ed25519Group.L)
        // Multiply by cofactor 8 (left_shift_3 in BoringSSL)
        privateScalar = privModL.shiftLeft(3)

        val pPoint = Ed25519Group.scalarMultiply(Ed25519Group.B, privateScalar)

        passwordHash = MessageDigest.getInstance("SHA-512").digest(password)
        var pwScalar = Ed25519Group.littleEndianToBigInt(passwordHash).mod(Ed25519Group.L)

        // BoringSSL cofactor alignment hack: ensure bottom 3 bits are 0 by adding l, 2l, 4l
        var orderMultiple = Ed25519Group.L
        if (pwScalar.testBit(0)) pwScalar = pwScalar.add(orderMultiple)
        orderMultiple = orderMultiple.shiftLeft(1)
        if (pwScalar.testBit(1)) pwScalar = pwScalar.add(orderMultiple)
        orderMultiple = orderMultiple.shiftLeft(1)
        if (pwScalar.testBit(2)) pwScalar = pwScalar.add(orderMultiple)
        passwordScalar = pwScalar

        val myBlindBase = if (role == Role.ALICE) Ed25519Group.M else Ed25519Group.N
        val mask = Ed25519Group.scalarMultiply(myBlindBase, passwordScalar)
        val pStar = Ed25519Group.add(pPoint, mask)
        myMsg = Ed25519Group.encodePoint(pStar)
        state = State.MSG_GENERATED
        return myMsg.copyOf()
    }

    fun processMessage(theirMsg: ByteArray): ByteArray? {
        if (state != State.MSG_GENERATED || theirMsg.size != 32) return null
        val qStar = Ed25519Group.decodePoint(theirMsg) ?: return null

        val peerBlindBase = if (role == Role.ALICE) Ed25519Group.N else Ed25519Group.M
        val peerMask = Ed25519Group.scalarMultiply(peerBlindBase, passwordScalar)
        val qPoint = Ed25519Group.subtract(qStar, peerMask)
        val dhShared = Ed25519Group.scalarMultiply(qPoint, privateScalar)
        val dhEncoded = Ed25519Group.encodePoint(dhShared)

        val sha = MessageDigest.getInstance("SHA-512")
        if (role == Role.ALICE) {
            updateWithLengthPrefix(sha, myName)
            updateWithLengthPrefix(sha, theirName)
            updateWithLengthPrefix(sha, myMsg)
            updateWithLengthPrefix(sha, theirMsg)
        } else {
            updateWithLengthPrefix(sha, theirName)
            updateWithLengthPrefix(sha, myName)
            updateWithLengthPrefix(sha, theirMsg)
            updateWithLengthPrefix(sha, myMsg)
        }
        updateWithLengthPrefix(sha, dhEncoded)
        updateWithLengthPrefix(sha, passwordHash)

        state = State.KEY_GENERATED
        return sha.digest()
    }

    private fun updateWithLengthPrefix(md: MessageDigest, data: ByteArray) {
        val lenLe = ByteArray(8)
        var l = data.size.toLong()
        for (i in 0 until 8) {
            lenLe[i] = (l and 0xFFL).toByte()
            l = l ushr 8
        }
        md.update(lenLe)
        md.update(data)
    }

    companion object {
        // AOSP pairing_auth.cpp uses sizeof(kClientName) / sizeof(kServerName) including NUL byte
        val AOSP_CLIENT_NAME = "adb pair client\u0000".toByteArray(Charsets.US_ASCII)
        val AOSP_SERVER_NAME = "adb pair server\u0000".toByteArray(Charsets.US_ASCII)

        private fun defaultMyName(role: Role) =
            if (role == Role.ALICE) AOSP_CLIENT_NAME else AOSP_SERVER_NAME

        private fun defaultTheirName(role: Role) =
            if (role == Role.ALICE) AOSP_SERVER_NAME else AOSP_CLIENT_NAME
    }
}

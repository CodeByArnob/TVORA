package com.codebyarnob.tvora.core.adb

import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * HKDF-SHA256 + AES-128-GCM cipher matching AOSP `adb/pairing_auth/aes_128_gcm.cpp`.
 */
class AdbPairingAesGcm(spakeKeyMaterial: ByteArray) {
    private val secretKey: SecretKeySpec
    private var encSeq: Long = 0L
    private var decSeq: Long = 0L

    init {
        val info = "adb pairing_auth aes-128-gcm key".toByteArray(Charsets.US_ASCII)
        val aesKey = hkdfSha256(ikm = spakeKeyMaterial, salt = ByteArray(0), info = info, length = 16)
        secretKey = SecretKeySpec(aesKey, "AES")
    }

    fun encrypt(plaintext: ByteArray): ByteArray {
        val nonce = sequenceToNonce(encSeq)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(128, nonce))
        val sealed = cipher.doFinal(plaintext)
        encSeq++
        return sealed
    }

    fun decrypt(ciphertext: ByteArray): ByteArray? {
        return try {
            val nonce = sequenceToNonce(decSeq)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(128, nonce))
            val opened = cipher.doFinal(ciphertext)
            decSeq++
            opened
        } catch (_: Exception) {
            null
        }
    }

    private fun sequenceToNonce(seq: Long): ByteArray {
        val buf = ByteBuffer.allocate(12).order(ByteOrder.LITTLE_ENDIAN)
        buf.putLong(seq)
        buf.putInt(0)
        return buf.array()
    }

    companion object {
        fun hkdfSha256(
            ikm: ByteArray,
            salt: ByteArray,
            info: ByteArray,
            length: Int
        ): ByteArray {
            val actualSalt = if (salt.isEmpty()) ByteArray(32) else salt
            val prkMac = Mac.getInstance("HmacSHA256")
            prkMac.init(SecretKeySpec(actualSalt, "HmacSHA256"))
            val prk = prkMac.doFinal(ikm)

            val expandMac = Mac.getInstance("HmacSHA256")
            expandMac.init(SecretKeySpec(prk, "HmacSHA256"))

            val out = ByteArray(length)
            var t = ByteArray(0)
            var offset = 0
            var counter = 1
            while (offset < length) {
                expandMac.reset()
                expandMac.update(t)
                expandMac.update(info)
                expandMac.update(counter.toByte())
                t = expandMac.doFinal()
                val copyLen = minOf(t.size, length - offset)
                System.arraycopy(t, 0, out, offset, copyLen)
                offset += copyLen
                counter++
            }
            return out
        }
    }
}

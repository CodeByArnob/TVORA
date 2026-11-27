package com.codebyarnob.tvora.core.adb

import com.codebyarnob.tvora.core.model.AdbKeyMaterial
import org.bouncycastle.asn1.x500.X500Name
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder
import java.io.ByteArrayInputStream
import java.math.BigInteger
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.cert.CertificateFactory
import java.security.interfaces.RSAPublicKey
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.X509EncodedKeySpec
import java.util.Base64
import java.util.Date
import javax.crypto.Cipher

/**
 * Generates and encodes AOSP-compatible 2048-bit RSA keys, ADB public key blobs,
 * PKCS#1 v1.5 SHA-1 token signatures, and self-signed X.509 certificates for TLS 1.3.
 */
object AdbKeyCodec {
    private const val MODULUS_BYTES = 256
    private const val MODULUS_WORDS = MODULUS_BYTES / 4 // 64
    private const val ADB_PUBKEY_STRUCT_BYTES = 4 + 4 + MODULUS_BYTES + MODULUS_BYTES + 4 // 524 bytes

    // ASN.1 DER DigestInfo prefix for SHA-1: 30 21 30 09 06 05 2b 0e 03 02 1a 05 00 04 14
    private val SHA1_DIGEST_INFO_PREFIX = byteArrayOf(
        0x30, 0x21, 0x30, 0x09, 0x06, 0x05, 0x2b, 0x0e,
        0x03, 0x02, 0x1a, 0x05, 0x00, 0x04, 0x14
    )

    fun generateKeyMaterial(label: String = "tvora@android"): AdbKeyMaterial {
        val kpg = KeyPairGenerator.getInstance("RSA")
        kpg.initialize(2048)
        val keyPair = kpg.generateKeyPair()
        return fromKeyPair(keyPair, label)
    }

    fun fromEncodedKeys(
        privateKeyPkcs8: ByteArray,
        publicKeyX509: ByteArray,
        certificateDer: ByteArray,
        label: String = "tvora@android"
    ): AdbKeyMaterial {
        val kf = KeyFactory.getInstance("RSA")
        val pub = kf.generatePublic(X509EncodedKeySpec(publicKeyX509)) as RSAPublicKey
        val adbStruct = encodeAospPublicKey(pub)
        val b64 = Base64.getEncoder().encodeToString(adbStruct)
        val line = "$b64 $label"
        val fingerprint = sha256Hex(pub.encoded)
        return AdbKeyMaterial(
            privateKeyPkcs8 = privateKeyPkcs8,
            publicKeyX509 = publicKeyX509,
            certificateDer = certificateDer,
            adbPublicKeyBase64Line = line,
            fingerprintSha256 = fingerprint
        )
    }

    fun fromKeyPair(keyPair: KeyPair, label: String = "tvora@android"): AdbKeyMaterial {
        val pub = keyPair.public as RSAPublicKey
        val cert = createSelfSignedCertificate(keyPair)
        val adbStruct = encodeAospPublicKey(pub)
        val b64 = Base64.getEncoder().encodeToString(adbStruct)
        return AdbKeyMaterial(
            privateKeyPkcs8 = keyPair.private.encoded,
            publicKeyX509 = pub.encoded,
            certificateDer = cert,
            adbPublicKeyBase64Line = "$b64 $label",
            fingerprintSha256 = sha256Hex(pub.encoded)
        )
    }

    /**
     * Encodes an RSA-2048 public key into AOSP's 524-byte RSAPublicKey wire struct.
     */
    fun encodeAospPublicKey(publicKey: RSAPublicKey): ByteArray {
        val n = publicKey.modulus
        require(n.bitLength() in 2040..2048) {
            "ADB requires a 2048-bit RSA modulus, got ${n.bitLength()} bits"
        }
        val r32 = BigInteger.ONE.shiftLeft(32)
        val n0 = n.mod(r32)
        val n0Inv = n0.modInverse(r32).negate().mod(r32).toLong()

        val r = BigInteger.ONE.shiftLeft(2048)
        val rr = r.multiply(r).mod(n)

        val buf = ByteBuffer.allocate(ADB_PUBKEY_STRUCT_BYTES).order(ByteOrder.LITTLE_ENDIAN)
        buf.putInt(MODULUS_WORDS)
        buf.putInt(n0Inv.toInt())
        writeLittleEndianWords(buf, n, MODULUS_WORDS)
        writeLittleEndianWords(buf, rr, MODULUS_WORDS)
        buf.putInt(publicKey.publicExponent.toInt())
        return buf.array()
    }

    /**
     * Signs the 20-byte ADB AUTH token matching AOSP's RSA_sign(NID_sha1, token, 20).
     * Note: adbd sends an already-random 20-byte token and expects PKCS#1 v1.5 DigestInfo wrapping
     * without double-hashing.
     */
    fun signAdbToken(token: ByteArray, privateKeyPkcs8: ByteArray): ByteArray {
        val kf = KeyFactory.getInstance("RSA")
        val privateKey: PrivateKey = kf.generatePrivate(PKCS8EncodedKeySpec(privateKeyPkcs8))
        val digestInfo = SHA1_DIGEST_INFO_PREFIX + token
        val cipher = Cipher.getInstance("RSA/ECB/PKCS1Padding")
        cipher.init(Cipher.ENCRYPT_MODE, privateKey)
        return cipher.doFinal(digestInfo)
    }

    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString(":") { "%02X".format(it) }
    }

    private fun writeLittleEndianWords(buf: ByteBuffer, value: BigInteger, words: Int) {
        var current = value
        val mask = BigInteger.valueOf(0xFFFFFFFFL)
        repeat(words) {
            buf.putInt(current.and(mask).toInt())
            current = current.shiftRight(32)
        }
    }

    private fun createSelfSignedCertificate(keyPair: KeyPair): ByteArray {
        val now = System.currentTimeMillis()
        val notBefore = Date(now - 24L * 60L * 60L * 1000L)
        val notAfter = Date(now + 10L * 365L * 24L * 60L * 60L * 1000L)
        val subject = X500Name("CN=TVORA")
        val serial = BigInteger.valueOf(now)
        val builder = JcaX509v3CertificateBuilder(
            subject,
            serial,
            notBefore,
            notAfter,
            subject,
            keyPair.public
        )
        val signer = JcaContentSignerBuilder("SHA256WithRSA").build(keyPair.private)
        val holder = builder.build(signer)
        val der = holder.encoded
        val cert = CertificateFactory.getInstance("X.509")
            .generateCertificate(ByteArrayInputStream(der))
        return cert.encoded
    }
}

package com.codebyarnob.tvora.core.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import com.codebyarnob.tvora.core.adb.AdbKeyCodec
import com.codebyarnob.tvora.core.model.AdbKeyMaterial
import com.codebyarnob.tvora.core.model.AdbKeyStoreProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Generates and stores TVORA's 2048-bit ADB RSA identity keypair encrypted at rest
 * with an Android Keystore AES-256-GCM master key inside `noBackupFilesDir`.
 */
@Singleton
class AndroidKeystoreKeyStoreProvider @Inject constructor(
    @ApplicationContext private val context: Context
) : AdbKeyStoreProvider {

    private val mutex = Mutex()
    private val keyFile: File
        get() = File(context.noBackupFilesDir, KEY_FILE_NAME)

    override suspend fun getOrCreateKeyPair(): AdbKeyMaterial = mutex.withLock {
        withContext(Dispatchers.IO) {
            loadExistingLocked() ?: generateAndSaveLocked()
        }
    }

    override suspend fun getPublicKeyFingerprintSha256(): String =
        getOrCreateKeyPair().fingerprintSha256

    override suspend fun rotateKeyPair(): AdbKeyMaterial = mutex.withLock {
        withContext(Dispatchers.IO) {
            generateAndSaveLocked()
        }
    }

    override suspend fun clearKeys() {
        mutex.withLock {
            withContext(Dispatchers.IO) {
                if (keyFile.exists()) {
                    keyFile.delete()
                }
                val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
                if (ks.containsAlias(MASTER_KEY_ALIAS)) {
                    ks.deleteEntry(MASTER_KEY_ALIAS)
                }
            }
        }
    }

    private fun loadExistingLocked(): AdbKeyMaterial? {
        if (!keyFile.exists()) return null
        return runCatching {
            val wrapped = keyFile.readBytes()
            val plain = decryptWithKeystore(wrapped)
            val dis = DataInputStream(ByteArrayInputStream(plain))
            val privLen = dis.readInt()
            val priv = ByteArray(privLen).also { dis.readFully(it) }
            val pubLen = dis.readInt()
            val pub = ByteArray(pubLen).also { dis.readFully(it) }
            val certLen = dis.readInt()
            val cert = ByteArray(certLen).also { dis.readFully(it) }
            AdbKeyCodec.fromEncodedKeys(priv, pub, cert)
        }.getOrNull()
    }

    private fun generateAndSaveLocked(): AdbKeyMaterial {
        val material = AdbKeyCodec.generateKeyMaterial()
        val baos = ByteArrayOutputStream()
        DataOutputStream(baos).use { dos ->
            dos.writeInt(material.privateKeyPkcs8.size)
            dos.write(material.privateKeyPkcs8)
            dos.writeInt(material.publicKeyX509.size)
            dos.write(material.publicKeyX509)
            dos.writeInt(material.certificateDer.size)
            dos.write(material.certificateDer)
        }
        val encrypted = encryptWithKeystore(baos.toByteArray())
        keyFile.parentFile?.mkdirs()
        keyFile.writeBytes(encrypted)
        return material
    }

    private fun getOrCreateMasterKey(): SecretKey {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (ks.getKey(MASTER_KEY_ALIAS, null) as? SecretKey)?.let { return it }

        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEYSTORE
        )
        val spec = KeyGenParameterSpec.Builder(
            MASTER_KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    private fun encryptWithKeystore(plaintext: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateMasterKey())
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plaintext)
        val out = ByteArrayOutputStream()
        DataOutputStream(out).use { dos ->
            dos.writeInt(iv.size)
            dos.write(iv)
            dos.writeInt(ciphertext.size)
            dos.write(ciphertext)
        }
        return out.toByteArray()
    }

    private fun decryptWithKeystore(blob: ByteArray): ByteArray {
        val dis = DataInputStream(ByteArrayInputStream(blob))
        val ivLen = dis.readInt()
        require(ivLen in 12..32) { "Invalid IV size" }
        val iv = ByteArray(ivLen).also { dis.readFully(it) }
        val ctLen = dis.readInt()
        require(ctLen > 0 && ctLen <= 65536) { "Invalid ciphertext size" }
        val ciphertext = ByteArray(ctLen).also { dis.readFully(it) }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateMasterKey(), GCMParameterSpec(128, iv))
        return cipher.doFinal(ciphertext)
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val MASTER_KEY_ALIAS = "tvora_adb_master_key_v1"
        private const val KEY_FILE_NAME = "tvora_adb_identity.enc"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
    }
}

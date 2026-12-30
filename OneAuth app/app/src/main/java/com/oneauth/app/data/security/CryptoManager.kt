package com.oneauth.app.data.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton

data class EncryptedData(
    val iv: ByteArray,
    val ciphertext: ByteArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as EncryptedData
        return iv.contentEquals(other.iv) && ciphertext.contentEquals(other.ciphertext)
    }
    override fun hashCode(): Int = 31 * iv.contentHashCode() + ciphertext.contentHashCode()
}

@Singleton
class CryptoManager @Inject constructor() {

    private val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).also { it.load(null) }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "oneauth_master_key"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_LENGTH = 128
        private const val IV_LENGTH = 12
    }

    /**
     * Get or create the AES-256-GCM key backed by AndroidKeyStore.
     */
    fun generateOrGetKey(): SecretKey {
        return if (keyStore.containsAlias(KEY_ALIAS)) {
            (keyStore.getEntry(KEY_ALIAS, null) as KeyStore.SecretKeyEntry).secretKey
        } else {
            val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
            keyGen.init(
                KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                )
                    .setKeySize(256)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setUserAuthenticationRequired(false)
                    .setUnlockedDeviceRequired(true)
                    .setInvalidatedByBiometricEnrollment(true)
                    .build()
            )
            keyGen.generateKey()
        }
    }

    fun encrypt(plaintext: ByteArray): EncryptedData {
        val key = generateOrGetKey()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plaintext)
        return EncryptedData(iv, ciphertext)
    }

    fun decrypt(encryptedData: EncryptedData): ByteArray {
        val key = generateOrGetKey()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        val spec = GCMParameterSpec(GCM_TAG_LENGTH, encryptedData.iv)
        cipher.init(Cipher.DECRYPT_MODE, key, spec)
        return cipher.doFinal(encryptedData.ciphertext)
    }

    fun encryptString(plaintext: String): EncryptedData =
        encrypt(plaintext.toByteArray(Charsets.UTF_8))

    fun decryptString(encryptedData: EncryptedData): String =
        decrypt(encryptedData).toString(Charsets.UTF_8)

    /**
     * Securely zero out a byte array after use.
     */
    fun wipe(data: ByteArray) {
        data.fill(0)
    }

    /**
     * Encrypt using a password-derived key (for backup). 
     * Uses PBKDF2WithHmacSHA256 with 310,000 iterations.
     */
    fun encryptWithPassword(plaintext: ByteArray, password: CharArray): ByteArray {
        val salt = generateSalt()
        val key = deriveKey(password, salt)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plaintext)

        // Format: [4-byte magic][1-byte version][32-byte salt][12-byte iv][N-byte ciphertext]
        val magic = byteArrayOf(0x4F, 0x41, 0x75, 0x74)  // "OAut"
        val version = byteArrayOf(0x01)
        val result = ByteArray(4 + 1 + 32 + 12 + ciphertext.size)
        var offset = 0
        magic.copyInto(result, offset); offset += 4
        version.copyInto(result, offset); offset += 1
        salt.copyInto(result, offset); offset += 32
        iv.copyInto(result, offset); offset += 12
        ciphertext.copyInto(result, offset)
        return result
    }

    fun decryptWithPassword(data: ByteArray, password: CharArray): ByteArray {
        var offset = 0
        // Skip magic (4) + version (1)
        offset += 5
        val salt = data.copyOfRange(offset, offset + 32); offset += 32
        val iv = data.copyOfRange(offset, offset + 12); offset += 12
        val ciphertext = data.copyOfRange(offset, data.size)

        val key = deriveKey(password, salt)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_LENGTH, iv))
        return cipher.doFinal(ciphertext)
    }

    private fun generateSalt(): ByteArray {
        val salt = ByteArray(32)
        java.security.SecureRandom().nextBytes(salt)
        return salt
    }

    private fun deriveKey(password: CharArray, salt: ByteArray): SecretKey {
        val factory = javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = javax.crypto.spec.PBEKeySpec(password, salt, 310_000, 256)
        val tmp = factory.generateSecret(spec)
        spec.clearPassword()
        return javax.crypto.spec.SecretKeySpec(tmp.encoded, "AES")
    }

    // ── Shared key encryption for LAN Sync (AES-256-GCM) ──────────

    fun encryptWithSharedKey(plaintext: ByteArray, sharedKey: ByteArray): ByteArray {
        val key = javax.crypto.spec.SecretKeySpec(sharedKey, "AES")
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plaintext)
        
        val result = ByteArray(iv.size + ciphertext.size)
        iv.copyInto(result, 0)
        ciphertext.copyInto(result, iv.size)
        return result
    }

    fun decryptWithSharedKey(data: ByteArray, sharedKey: ByteArray): ByteArray {
        val key = javax.crypto.spec.SecretKeySpec(sharedKey, "AES")
        val iv = data.copyOfRange(0, 12)
        val ciphertext = data.copyOfRange(12, data.size)
        
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_LENGTH, iv))
        return cipher.doFinal(ciphertext)
    }
}

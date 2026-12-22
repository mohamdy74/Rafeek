package com.rafeek.app.core.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

object SecurityManager {

    private const val KEY_ALIAS = "rafeek_local_master_key_v1"
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val AES_GCM = "AES/GCM/NoPadding"
    private const val GCM_TAG_BITS = 128
    private const val PIN_ITERATIONS = 100_000

    private fun getOrCreateKeystoreKey(): SecretKey {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        ks.getKey(KEY_ALIAS, null)?.let { return it as SecretKey }
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE).run {
            init(spec)
            generateKey()
        }
    }

    fun encryptLocal(plainText: String): String {
        if (plainText.isEmpty()) return ""
        return runCatching {
            val cipher = Cipher.getInstance(AES_GCM)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKeystoreKey())
            val iv = cipher.iv
            val encrypted = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
            val combined = ByteArray(1 + iv.size + encrypted.size)
            combined[0] = iv.size.toByte()
            System.arraycopy(iv, 0, combined, 1, iv.size)
            System.arraycopy(encrypted, 0, combined, 1 + iv.size, encrypted.size)
            "ENC1:" + Base64.encodeToString(combined, Base64.NO_WRAP)
        }.getOrDefault(plainText)
    }

    fun decryptLocal(stored: String): String {
        if (!stored.startsWith("ENC1:")) return stored
        return runCatching {
            val raw = Base64.decode(stored.removePrefix("ENC1:"), Base64.NO_WRAP)
            val ivSize = raw[0].toInt()
            val iv = raw.copyOfRange(1, 1 + ivSize)
            val cipherBytes = raw.copyOfRange(1 + ivSize, raw.size)
            val cipher = Cipher.getInstance(AES_GCM)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKeystoreKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        }.getOrDefault("")
    }

    fun hashPin(pin: String): Pair<String, String> {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = deriveKey(pin.toCharArray(), salt, 256)
        return Base64.encodeToString(hash, Base64.NO_WRAP) to
            Base64.encodeToString(salt, Base64.NO_WRAP)
    }

    fun verifyPin(pin: String, storedHashB64: String, storedSaltB64: String): Boolean {
        if (storedHashB64.isBlank() || storedSaltB64.isBlank()) return false
        val salt = Base64.decode(storedSaltB64, Base64.NO_WRAP)
        val expected = Base64.decode(storedHashB64, Base64.NO_WRAP)
        val actual = deriveKey(pin.toCharArray(), salt, expected.size * 8)
        if (actual.size != expected.size) return false
        var diff = 0
        for (i in actual.indices) diff = diff or (actual[i].toInt() xor expected[i].toInt())
        return diff == 0
    }

    fun encryptWithPassword(plainBytes: ByteArray, password: String): ByteArray {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val keyBytes = deriveKey(password.toCharArray(), salt, 256)
        val key = SecretKeySpec(keyBytes, "AES")
        val cipher = Cipher.getInstance(AES_GCM)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        val ct = cipher.doFinal(plainBytes)
        // Format: "RFK1" (4) + salt (16) + ivLen (1) + iv + ciphertext
        val magic = "RFK1".toByteArray(Charsets.US_ASCII)
        val out = ByteArray(magic.size + salt.size + 1 + iv.size + ct.size)
        var pos = 0
        System.arraycopy(magic, 0, out, pos, magic.size); pos += magic.size
        System.arraycopy(salt, 0, out, pos, salt.size); pos += salt.size
        out[pos++] = iv.size.toByte()
        System.arraycopy(iv, 0, out, pos, iv.size); pos += iv.size
        System.arraycopy(ct, 0, out, pos, ct.size)
        return out
    }

    fun decryptWithPassword(payload: ByteArray, password: String): ByteArray {
        require(payload.size > 22) { "ملف النسخة الاحتياطية غير صالح" }
        val magic = String(payload.copyOfRange(0, 4), Charsets.US_ASCII)
        require(magic == "RFK1") { "صيغة ملف غير مدعومة" }
        var pos = 4
        val salt = payload.copyOfRange(pos, pos + 16); pos += 16
        val ivLen = payload[pos++].toInt()
        val iv = payload.copyOfRange(pos, pos + ivLen); pos += ivLen
        val ct = payload.copyOfRange(pos, payload.size)
        val keyBytes = deriveKey(password.toCharArray(), salt, 256)
        val key = SecretKeySpec(keyBytes, "AES")
        val cipher = Cipher.getInstance(AES_GCM)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        return cipher.doFinal(ct)
    }

    private fun deriveKey(password: CharArray, salt: ByteArray, keyBits: Int): ByteArray {
        val spec = PBEKeySpec(password, salt, PIN_ITERATIONS, keyBits)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    }
}

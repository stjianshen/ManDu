package com.linxi.mandu.data.password

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * 压缩包密码保险箱：AES256-GCM 加密，主密钥保存在 Android Keystore（不落盘）。
 *
 * 注意：Keystore 密钥在设备恢复出厂/刷机后失效，此时解密返回 null，
 * 调用方应清除本地记录并提示重新输入密码。
 */
object PasswordCipher {

    private const val KEY_ALIAS = "mandu_archive_vault_v1"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val TAG_BITS = 128

    private fun secretKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        if (keyStore.containsAlias(KEY_ALIAS)) {
            return keyStore.getKey(KEY_ALIAS, null) as SecretKey
        }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    /** 加密明文，返回 base64(iv || ciphertext)；失败返回 null。 */
    fun encrypt(plain: CharArray): String? = try {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val iv = cipher.iv
        val encrypted = cipher.doFinal(String(plain).toByteArray(Charsets.UTF_8))
        Base64.getEncoder().encodeToString(iv + encrypted)
    } catch (e: Exception) {
        null
    }

    /** 解密；失败（含 Keystore 密钥失效）返回 null。 */
    fun decrypt(encoded: String?): CharArray? {
        if (encoded.isNullOrEmpty()) return null
        return try {
            val bytes = Base64.getDecoder().decode(encoded)
            if (bytes.size <= 12) return null
            val iv = bytes.copyOfRange(0, 12)
            val ciphertext = bytes.copyOfRange(12, bytes.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(TAG_BITS, iv))
            String(cipher.doFinal(ciphertext), Charsets.UTF_8).toCharArray()
        } catch (e: Exception) {
            null
        }
    }
}

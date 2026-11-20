package com.example.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.CipherInputStream
import javax.crypto.CipherOutputStream
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec

object VaultCryptoManager {
  private const val KEYSTORE_ALIAS = "lifemate_vault_aes_master_key"
  private const val ANDROID_KEYSTORE = "AndroidKeyStore"
  private const val TRANSFORMATION = "AES/GCM/NoPadding"
  private const val GCM_IV_BYTES = 12
  private const val GCM_TAG_BITS = 128
  private const val PBKDF2_ITERATIONS = 12000
  private const val PBKDF2_KEY_BITS = 256

  private val secureRandom = SecureRandom()

  fun generateSaltBase64(): String {
    val bytes = ByteArray(16)
    secureRandom.nextBytes(bytes)
    return Base64.encodeToString(bytes, Base64.NO_WRAP)
  }

  fun hashSecret(secret: String, saltBase64: String): String {
    val salt = Base64.decode(saltBase64, Base64.NO_WRAP)
    val spec = PBEKeySpec(secret.toCharArray(), salt, PBKDF2_ITERATIONS, PBKDF2_KEY_BITS)
    val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
    val hash = factory.generateSecret(spec).encoded
    spec.clearPassword()
    return Base64.encodeToString(hash, Base64.NO_WRAP)
  }

  fun verifySecret(secret: String, saltBase64: String?, expectedHashBase64: String?): Boolean {
    if (saltBase64.isNullOrBlank() || expectedHashBase64.isNullOrBlank()) return false
    val candidate = hashSecret(secret, saltBase64)
    return MessageDigest.isEqual(
      candidate.toByteArray(Charsets.UTF_8),
      expectedHashBase64.toByteArray(Charsets.UTF_8)
    )
  }

  fun computeSha256(file: File): String {
    if (!file.exists() || !file.isFile) return ""
    val digest = MessageDigest.getInstance("SHA-256")
    val buffer = ByteArray(16 * 1024)
    FileInputStream(file).use { input ->
      while (true) {
        val read = input.read(buffer)
        if (read <= 0) break
        digest.update(buffer, 0, read)
      }
    }
    return digest.digest().joinToString("") { "%02x".format(it) }
  }

  fun encryptFile(sourceFile: File, encryptedDest: File) {
    encryptedDest.parentFile?.mkdirs()
    val secretKey = getOrCreateMasterKey()
    val cipher = Cipher.getInstance(TRANSFORMATION)
    cipher.init(Cipher.ENCRYPT_MODE, secretKey)
    val iv = cipher.iv
    FileOutputStream(encryptedDest).use { fos ->
      fos.write(iv.size)
      fos.write(iv)
      CipherOutputStream(fos, cipher).use { cos ->
        FileInputStream(sourceFile).use { fis -> fis.copyTo(cos, bufferSize = 16 * 1024) }
      }
    }
  }

  fun decryptFile(encryptedSource: File, decryptedDest: File) {
    decryptedDest.parentFile?.mkdirs()
    val secretKey = getOrCreateMasterKey()
    FileInputStream(encryptedSource).use { fis ->
      val ivLen = fis.read()
      require(ivLen in 12..16) { "Invalid encrypted vault header" }
      val iv = ByteArray(ivLen)
      val read = fis.read(iv)
      require(read == ivLen) { "Corrupted encrypted vault IV" }
      val cipher = Cipher.getInstance(TRANSFORMATION)
      cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
      CipherInputStream(fis, cipher).use { cis ->
        FileOutputStream(decryptedDest).use { fos -> cis.copyTo(fos, bufferSize = 16 * 1024) }
      }
    }
  }

  private fun getOrCreateMasterKey(): SecretKey {
    val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
    val existing = keyStore.getKey(KEYSTORE_ALIAS, null) as? SecretKey
    if (existing != null) return existing

    val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
    val spec =
      KeyGenParameterSpec.Builder(
          KEYSTORE_ALIAS,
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
}

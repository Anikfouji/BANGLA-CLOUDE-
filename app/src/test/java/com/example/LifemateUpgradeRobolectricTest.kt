package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.data.local.LocalFileVaultEngine
import com.example.data.model.CloudFileItem
import com.example.share.QrCodeUtils
import com.example.share.ScannedQrPayload
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LifemateUpgradeRobolectricTest {

  @Test
  fun qrCodeUtils_parsesFastShareAndCloudSharePayloads() {
    val pair = QrCodeUtils.parseQrPayload("lifemate://pair?host=192.168.1.42&port=48211&name=Pixel9&token=abc12345")
    assertTrue(pair is ScannedQrPayload.FastSharePair)
    val p = pair as ScannedQrPayload.FastSharePair
    assertEquals("192.168.1.42", p.host)
    assertEquals(48211, p.port)
    assertEquals("Pixel9", p.deviceName)
    assertEquals("abc12345", p.token)

    val share = QrCodeUtils.parseQrPayload("lifemate://share?token=myShareToken99")
    assertTrue(share is ScannedQrPayload.ShareLink)
    assertEquals("myShareToken99", (share as ScannedQrPayload.ShareLink).token)

    val rawCode = QrCodeUtils.parseQrPayload("abcd1234efgh")
    assertTrue(rawCode is ScannedQrPayload.ShareLink)
  }

  @Test
  fun vaultEngine_createsNoteAndCompressesAndExtractsZip() = runBlocking {
    val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
    val engine = LocalFileVaultEngine(ctx)

    val note = engine.createNoteFile("Checklist", "Anik Das LIFEMATE test content")
    assertTrue(note.name.endsWith(".txt"))
    assertTrue(note.sizeBytes > 0L)
    assertTrue(note.sha256.isNotBlank())

    val item =
      CloudFileItem(
        id = "n1",
        name = note.name,
        mimeType = note.mimeType,
        sizeBytes = note.sizeBytes,
        localUri = note.localFilePath
      )
    val zip = engine.compressFilesToZip(listOf(item), "test_bundle")
    assertTrue(zip != null && zip.name.endsWith(".zip") && zip.sizeBytes > 0L)

    val extracted = engine.extractZipArchive(zip!!.localFilePath)
    assertEquals(1, extracted.size)
    assertEquals(note.name, extracted.first().name)
    assertEquals(note.sizeBytes, extracted.first().sizeBytes)
  }

  @Test
  fun vaultCryptoManager_pbkdf2HashAndVerify_succeedsForCorrectPinAndFailsOtherwise() {
    val salt = com.example.security.VaultCryptoManager.generateSaltBase64()
    val hash = com.example.security.VaultCryptoManager.hashSecret("246810", salt)
    assertTrue(com.example.security.VaultCryptoManager.verifySecret("246810", salt, hash))
    org.junit.Assert.assertFalse(com.example.security.VaultCryptoManager.verifySecret("000000", salt, hash))
    org.junit.Assert.assertFalse(com.example.security.VaultCryptoManager.verifySecret("246810", null, hash))
  }
}

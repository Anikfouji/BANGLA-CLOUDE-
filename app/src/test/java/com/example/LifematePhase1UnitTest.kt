package com.example

import com.example.data.model.CloudFileItem
import com.example.data.model.FileCategory
import com.example.data.model.StorageStats
import com.example.localization.AppLanguage
import com.example.localization.stringsFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LifematePhase1UnitTest {

  @Test
  fun defaultLanguage_isBengali() {
    assertEquals(AppLanguage.BENGALI, AppLanguage.fromCode(null))
    assertEquals(AppLanguage.BENGALI, AppLanguage.fromCode("unknown"))
    val bn = stringsFor(AppLanguage.BENGALI)
    assertEquals("হোম", bn.navHome)
    assertEquals("ফাইল", bn.navFiles)
    assertEquals("শেয়ার", bn.navShare)
    assertEquals("প্রোফাইল", bn.navProfile)
  }

  @Test
  fun allThreeLanguages_haveCompleteTranslations() {
    AppLanguage.entries.forEach { lang ->
      val s = stringsFor(lang)
      assertTrue(s.appName.isNotBlank())
      assertTrue(s.tagline.isNotBlank())
      assertTrue(s.signInWithGoogle.isNotBlank())
      assertTrue(s.storageOverview.isNotBlank())
      assertTrue(s.navHome.isNotBlank())
      assertTrue(s.settingsTitle.isNotBlank())
    }
  }

  @Test
  fun storageStats_computesRealUsedAndAvailableExcludesTrashed() {
    val files =
      listOf(
        CloudFileItem(id = "1", name = "photo.jpg", category = "photo", sizeBytes = 1000L, isTrashed = false),
        CloudFileItem(id = "2", name = "clip.mp4", category = "video", sizeBytes = 2000L, isTrashed = false),
        CloudFileItem(id = "3", name = "old.pdf", category = "document", sizeBytes = 5000L, isTrashed = true),
        CloudFileItem(id = "4", name = "Work", mimeType = CloudFileItem.FOLDER_MIME_TYPE, sizeBytes = 0L)
      )
    val stats = StorageStats.compute(files, quotaBytes = 10_000L)
    assertEquals(3000L, stats.usedBytes)
    assertEquals(7000L, stats.availableBytes)
    assertEquals(30, stats.usagePercent)
    assertEquals(1, stats.photosCount)
    assertEquals(1, stats.videosCount)
    assertEquals(0, stats.documentsCount)
    assertEquals(3, stats.totalActiveCount)
  }

  @Test
  fun fileCategoryDetection_mapsCommonMimeTypes() {
    assertEquals(FileCategory.PHOTO, FileCategory.detect("image/png", "avatar.png"))
    assertEquals(FileCategory.VIDEO, FileCategory.detect("video/mp4", "trip.mp4"))
    assertEquals(FileCategory.DOCUMENT, FileCategory.detect("application/pdf", "invoice.pdf"))
    assertEquals(FileCategory.AUDIO, FileCategory.detect("audio/mpeg", "song.mp3"))
    assertEquals(FileCategory.APK, FileCategory.detect("application/vnd.android.package-archive", "app.apk"))
    assertEquals(FileCategory.ARCHIVE, FileCategory.detect("application/zip", "backup.zip"))
    assertEquals(FileCategory.ARCHIVE, FileCategory.detect("application/octet-stream", "bundle.rar"))
  }

  @Test
  fun storageStats_supportsDeviceFreeBytesOverride() {
    val files =
      listOf(
        CloudFileItem(id = "1", name = "app.apk", category = "apk", sizeBytes = 400L),
        CloudFileItem(id = "2", name = "pack.zip", category = "archive", sizeBytes = 600L)
      )
    val stats = StorageStats.compute(files, quotaBytes = 10_000L, deviceFreeBytes = 2_500L)
    assertEquals(1000L, stats.usedBytes)
    assertEquals(2500L, stats.availableBytes)
    assertEquals(1, stats.apkCount)
    assertEquals(1, stats.archiveCount)
    assertEquals(75, stats.usagePercent)
  }

  @Test
  fun upgradeStrings_presentAcrossAllThreeLanguages() {
    AppLanguage.entries.forEach { lang ->
      val s = stringsFor(lang)
      assertTrue(s.fastShareTitle.isNotBlank())
      assertTrue(s.privateVaultTitle.isNotBlank())
      assertTrue(s.onboardingWelcomeTitle.isNotBlank())
      assertTrue(
        s.aboutDeveloperBody.contains("Anik Das") ||
          s.aboutDeveloperBody.contains("অনীক দাস") ||
          s.aboutDeveloperBody.contains("अनीक दास")
      )
    }
  }
}

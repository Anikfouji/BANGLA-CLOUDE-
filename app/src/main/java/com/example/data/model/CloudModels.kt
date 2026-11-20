package com.example.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class FileCategory(val key: String) {
  PHOTO("photo"),
  VIDEO("video"),
  DOCUMENT("document"),
  AUDIO("audio"),
  APK("apk"),
  ARCHIVE("archive"),
  OTHER("other");

  companion object {
    fun fromKey(key: String?): FileCategory =
      entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: OTHER

    fun detect(mimeType: String?, fileName: String): FileCategory {
      val mime = mimeType.orEmpty().lowercase()
      val ext = fileName.substringAfterLast('.', "").lowercase()
      return when {
        mime == "application/vnd.android.package-archive" || ext == "apk" -> APK
        ext in setOf("zip", "rar", "7z", "tar", "gz", "tgz") ||
          mime.contains("zip") ||
          mime.contains("rar") ||
          mime.contains("x-7z") ||
          mime.contains("compressed") -> ARCHIVE
        mime.startsWith("image/") || ext in setOf("jpg", "jpeg", "png", "webp", "gif", "heic", "bmp") ->
          PHOTO
        mime.startsWith("video/") || ext in setOf("mp4", "mkv", "mov", "avi", "webm", "3gp") -> VIDEO
        mime.startsWith("audio/") || ext in setOf("mp3", "wav", "m4a", "aac", "ogg", "flac", "opus") ->
          AUDIO
        mime == "application/pdf" ||
          mime.contains("document") ||
          mime.contains("word") ||
          mime.contains("spreadsheet") ||
          mime.contains("presentation") ||
          mime.startsWith("text/") ||
          ext in setOf("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "md", "csv", "json", "xml", "log") ->
          DOCUMENT
        else -> OTHER
      }
    }
  }
}

@IgnoreExtraProperties
data class UserProfile(
  val userId: String = "",
  val displayName: String = "",
  val email: String = "",
  val photoUrl: String? = null,
  val planTier: String = "free",
  val quotaBytes: Long = DEFAULT_FREE_QUOTA_BYTES,
  val preferredLanguage: String = "bn",
  val appearanceMode: String = "light",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  companion object {
    const val DEFAULT_FREE_QUOTA_BYTES = 5368709120L
  }
}

@IgnoreExtraProperties
data class CloudFileItem(
  @DocumentId val id: String = "",
  val userId: String = "",
  val name: String = "",
  val mimeType: String = "application/octet-stream",
  val category: String = FileCategory.OTHER.key,
  val sizeBytes: Long = 0L,
  val folderPath: String = "/",
  val localUri: String? = null,
  val sha256: String? = null,
  val isHidden: Boolean = false,
  val isFavorite: Boolean = false,
  val isTrashed: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  val fileCategory: FileCategory
    get() = FileCategory.fromKey(category)

  val isFolder: Boolean
    get() = mimeType == FOLDER_MIME_TYPE

  val fullChildFolderPath: String
    get() {
      val base = if (folderPath == "/") "" else folderPath.trimEnd('/')
      return "$base/$name"
    }

  companion object {
    const val FOLDER_MIME_TYPE = "application/vnd.lifemate.folder"
  }
}

@IgnoreExtraProperties
data class ActivityEvent(
  @DocumentId val id: String = "",
  val userId: String = "",
  val eventType: String = "upload",
  val title: String = "",
  val detail: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null
)

@IgnoreExtraProperties
data class ShareLinkRecord(
  @DocumentId val shareId: String = "",
  val token: String = "",
  val userId: String = "",
  val fileId: String = "",
  val fileName: String = "",
  val mimeType: String = "application/octet-stream",
  val sizeBytes: Long = 0L,
  val category: String = FileCategory.OTHER.key,
  val allowDownload: Boolean = true,
  val hasPassword: Boolean = false,
  val passwordSalt: String? = null,
  val passwordHash: String? = null,
  val expiresAtMs: Long = 0L,
  val isRevoked: Boolean = false,
  val createdAtMs: Long = 0L
) {
  fun isExpired(nowMs: Long = System.currentTimeMillis()): Boolean =
    expiresAtMs > 0L && nowMs > expiresAtMs
}

data class PrivateVaultEntry(
  val id: String,
  val originalName: String,
  val mimeType: String,
  val category: String,
  val originalSizeBytes: Long,
  val encryptedFileName: String,
  val addedAtMs: Long
)

data class DeviceSessionRecord(
  val id: String,
  val deviceName: String,
  val mode: String,
  val lastSeenMs: Long
)

enum class TransferDirection { SEND, RECEIVE }

enum class TransferStatus { QUEUED, IN_PROGRESS, PAUSED, COMPLETED, FAILED, CANCELLED }

data class TransferJob(
  val id: String,
  val fileName: String,
  val mimeType: String,
  val totalBytes: Long,
  val transferredBytes: Long,
  val speedBytesPerSec: Long,
  val etaSeconds: Long,
  val direction: TransferDirection,
  val status: TransferStatus,
  val peerName: String,
  val peerHost: String = "",
  val peerPort: Int = 0,
  val localFilePath: String? = null,
  val errorMessage: String? = null,
  val updatedAtMs: Long = System.currentTimeMillis()
) {
  val progressFraction: Float
    get() = if (totalBytes <= 0L) 0f else (transferredBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)

  val progressPercent: Int
    get() = (progressFraction * 100f).toInt().coerceIn(0, 100)
}

data class NearbyPeer(
  val serviceName: String,
  val deviceName: String,
  val host: String,
  val port: Int,
  val pairingToken: String = ""
)

data class StorageStats(
  val totalQuotaBytes: Long = 0L,
  val usedBytes: Long = 0L,
  val deviceFreeBytes: Long = -1L,
  val photosBytes: Long = 0L,
  val videosBytes: Long = 0L,
  val documentsBytes: Long = 0L,
  val audioBytes: Long = 0L,
  val apkBytes: Long = 0L,
  val archiveBytes: Long = 0L,
  val otherBytes: Long = 0L,
  val photosCount: Int = 0,
  val videosCount: Int = 0,
  val documentsCount: Int = 0,
  val audioCount: Int = 0,
  val apkCount: Int = 0,
  val archiveCount: Int = 0,
  val otherCount: Int = 0,
  val totalActiveCount: Int = 0
) {
  val availableBytes: Long
    get() = if (deviceFreeBytes >= 0L) deviceFreeBytes else (totalQuotaBytes - usedBytes).coerceAtLeast(0L)

  val usageFraction: Float
    get() =
      if (totalQuotaBytes <= 0L) 0f
      else {
        val ratio =
          if (deviceFreeBytes >= 0L) (totalQuotaBytes - deviceFreeBytes).toFloat() / totalQuotaBytes.toFloat()
          else usedBytes.toFloat() / totalQuotaBytes.toFloat()
        ratio.coerceIn(0f, 1f)
      }

  val usagePercent: Int
    get() = (usageFraction * 100f).toInt().coerceIn(0, 100)

  companion object {
    fun compute(
      files: List<CloudFileItem>,
      quotaBytes: Long,
      deviceFreeBytes: Long = -1L
    ): StorageStats {
      val active = files.filter { !it.isTrashed }
      var used = 0L
      var pBytes = 0L
      var vBytes = 0L
      var dBytes = 0L
      var aBytes = 0L
      var apkBytes = 0L
      var arcBytes = 0L
      var oBytes = 0L
      var pCount = 0
      var vCount = 0
      var dCount = 0
      var aCount = 0
      var apkCount = 0
      var arcCount = 0
      var oCount = 0

      for (file in active) {
        if (!file.isFolder) {
          used += file.sizeBytes
        }
        when (file.fileCategory) {
          FileCategory.PHOTO -> {
            pBytes += file.sizeBytes
            pCount++
          }
          FileCategory.VIDEO -> {
            vBytes += file.sizeBytes
            vCount++
          }
          FileCategory.DOCUMENT -> {
            dBytes += file.sizeBytes
            dCount++
          }
          FileCategory.AUDIO -> {
            aBytes += file.sizeBytes
            aCount++
          }
          FileCategory.APK -> {
            apkBytes += file.sizeBytes
            apkCount++
          }
          FileCategory.ARCHIVE -> {
            arcBytes += file.sizeBytes
            arcCount++
          }
          FileCategory.OTHER -> {
            oBytes += file.sizeBytes
            oCount++
          }
        }
      }

      return StorageStats(
        totalQuotaBytes = quotaBytes,
        usedBytes = used,
        deviceFreeBytes = deviceFreeBytes,
        photosBytes = pBytes,
        videosBytes = vBytes,
        documentsBytes = dBytes,
        audioBytes = aBytes,
        apkBytes = apkBytes,
        archiveBytes = arcBytes,
        otherBytes = oBytes,
        photosCount = pCount,
        videosCount = vCount,
        documentsCount = dCount,
        audioCount = aCount,
        apkCount = apkCount,
        archiveCount = arcCount,
        otherCount = oCount,
        totalActiveCount = active.size
      )
    }
  }
}

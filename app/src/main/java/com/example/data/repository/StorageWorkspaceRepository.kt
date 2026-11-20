package com.example.data.repository

import com.example.data.model.ActivityEvent
import com.example.data.model.CloudFileItem
import com.example.data.model.DeviceSessionRecord
import com.example.data.model.ShareLinkRecord
import com.example.data.model.UserProfile
import kotlinx.coroutines.flow.Flow

interface StorageWorkspaceRepository {
  fun observeUserProfile(userId: String): Flow<UserProfile?>

  fun observeFiles(userId: String): Flow<List<CloudFileItem>>

  fun observeActivity(userId: String): Flow<List<ActivityEvent>>

  fun observeShares(userId: String): Flow<List<ShareLinkRecord>>

  fun observeSessions(userId: String): Flow<List<DeviceSessionRecord>>

  suspend fun ensureUserProfile(
    userId: String,
    displayName: String,
    email: String,
    photoUrl: String?,
    preferredLanguage: String,
    appearanceMode: String
  )

  suspend fun updateUserPreferences(
    userId: String,
    preferredLanguage: String? = null,
    appearanceMode: String? = null
  )

  suspend fun registerFile(
    userId: String,
    name: String,
    mimeType: String,
    sizeBytes: Long,
    folderPath: String = "/",
    localUri: String? = null
  ): String

  suspend fun registerFileWithMeta(
    userId: String,
    name: String,
    mimeType: String,
    sizeBytes: Long,
    folderPath: String = "/",
    localUri: String? = null,
    sha256: String? = null,
    isHidden: Boolean = false
  ): String

  suspend fun createFolder(
    userId: String,
    folderName: String,
    parentPath: String = "/"
  ): String

  suspend fun toggleFavorite(userId: String, file: CloudFileItem)

  suspend fun toggleHidden(userId: String, file: CloudFileItem)

  suspend fun renameFile(userId: String, file: CloudFileItem, newName: String)

  suspend fun moveFileToFolder(userId: String, file: CloudFileItem, targetFolderPath: String)

  suspend fun setTrashed(userId: String, file: CloudFileItem, trashed: Boolean)

  suspend fun deletePermanently(userId: String, fileId: String)

  suspend fun createShareLink(userId: String, record: ShareLinkRecord): String

  suspend fun revokeShareLink(userId: String, share: ShareLinkRecord)

  suspend fun lookupShareByToken(token: String): ShareLinkRecord?

  suspend fun recordDeviceSession(userId: String, sessionId: String, deviceName: String, mode: String)

  suspend fun logCustomActivity(userId: String, eventType: String, title: String, detail: String)

  suspend fun deleteAllUserData(userId: String)
}

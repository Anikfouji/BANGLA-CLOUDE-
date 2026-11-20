package com.example.data.local

import android.content.Context
import com.example.data.model.ActivityEvent
import com.example.data.model.CloudFileItem
import com.example.data.model.DeviceSessionRecord
import com.example.data.model.FileCategory
import com.example.data.model.ShareLinkRecord
import com.example.data.model.UserProfile
import com.example.data.repository.StorageWorkspaceRepository
import com.google.firebase.Timestamp
import java.io.File
import java.util.Date
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Device-local guest workspace repository used ONLY when the user explicitly chooses
 * "Skip & Continue" without signing in. Never touches FirebaseFirestore or FirebaseAuth.
 */
class LocalGuestStorageRepository(private val context: Context) : StorageWorkspaceRepository {

  private val storeFile = File(context.applicationContext.filesDir, "lifemate_guest_workspace.json")

  private val _profileFlow = MutableStateFlow<UserProfile?>(null)
  private val _filesFlow = MutableStateFlow<List<CloudFileItem>>(emptyList())
  private val _activityFlow = MutableStateFlow<List<ActivityEvent>>(emptyList())
  private val _sharesFlow = MutableStateFlow<List<ShareLinkRecord>>(emptyList())
  private val _sessionsFlow = MutableStateFlow<List<DeviceSessionRecord>>(emptyList())

  init {
    loadFromDisk()
  }

  override fun observeUserProfile(userId: String): Flow<UserProfile?> = _profileFlow.asStateFlow()

  override fun observeFiles(userId: String): Flow<List<CloudFileItem>> = _filesFlow.asStateFlow()

  override fun observeActivity(userId: String): Flow<List<ActivityEvent>> = _activityFlow.asStateFlow()

  override fun observeShares(userId: String): Flow<List<ShareLinkRecord>> = _sharesFlow.asStateFlow()

  override fun observeSessions(userId: String): Flow<List<DeviceSessionRecord>> = _sessionsFlow.asStateFlow()

  override suspend fun ensureUserProfile(
    userId: String,
    displayName: String,
    email: String,
    photoUrl: String?,
    preferredLanguage: String,
    appearanceMode: String
  ) {
    if (_profileFlow.value == null) {
      val now = Timestamp(Date())
      _profileFlow.value =
        UserProfile(
          userId = userId,
          displayName = displayName.ifBlank { "Guest User" },
          email = email.ifBlank { "local-device" },
          photoUrl = null,
          planTier = "free",
          quotaBytes = UserProfile.DEFAULT_FREE_QUOTA_BYTES,
          preferredLanguage = preferredLanguage,
          appearanceMode = appearanceMode,
          createdAt = now,
          updatedAt = now
        )
      saveToDisk()
    }
  }

  override suspend fun updateUserPreferences(
    userId: String,
    preferredLanguage: String?,
    appearanceMode: String?
  ) {
    val current = _profileFlow.value ?: return
    _profileFlow.value =
      current.copy(
        preferredLanguage = preferredLanguage ?: current.preferredLanguage,
        appearanceMode = appearanceMode ?: current.appearanceMode,
        updatedAt = Timestamp(Date())
      )
    saveToDisk()
  }

  override suspend fun registerFile(
    userId: String,
    name: String,
    mimeType: String,
    sizeBytes: Long,
    folderPath: String,
    localUri: String?
  ): String =
    registerFileWithMeta(
      userId = userId,
      name = name,
      mimeType = mimeType,
      sizeBytes = sizeBytes,
      folderPath = folderPath,
      localUri = localUri,
      sha256 = null,
      isHidden = false
    )

  override suspend fun registerFileWithMeta(
    userId: String,
    name: String,
    mimeType: String,
    sizeBytes: Long,
    folderPath: String,
    localUri: String?,
    sha256: String?,
    isHidden: Boolean
  ): String {
    val id = UUID.randomUUID().toString()
    val now = Timestamp(Date())
    val item =
      CloudFileItem(
        id = id,
        userId = userId,
        name = name.take(255).ifBlank { "file" },
        mimeType = mimeType.take(120).ifBlank { "application/octet-stream" },
        category = FileCategory.detect(mimeType, name).key,
        sizeBytes = sizeBytes.coerceAtLeast(0L),
        folderPath = folderPath.ifBlank { "/" },
        localUri = localUri,
        sha256 = sha256,
        isHidden = isHidden,
        isFavorite = false,
        isTrashed = false,
        createdAt = now,
        updatedAt = now
      )
    _filesFlow.value = listOf(item) + _filesFlow.value
    appendActivity(userId, "upload", item.name, "$sizeBytes B")
    saveToDisk()
    return id
  }

  override suspend fun createFolder(
    userId: String,
    folderName: String,
    parentPath: String
  ): String {
    val id = UUID.randomUUID().toString()
    val now = Timestamp(Date())
    val cleanName = folderName.trim().take(255).ifBlank { "New Folder" }
    val folder =
      CloudFileItem(
        id = id,
        userId = userId,
        name = cleanName,
        mimeType = CloudFileItem.FOLDER_MIME_TYPE,
        category = FileCategory.OTHER.key,
        sizeBytes = 0L,
        folderPath = parentPath.ifBlank { "/" },
        isHidden = false,
        isFavorite = false,
        isTrashed = false,
        createdAt = now,
        updatedAt = now
      )
    _filesFlow.value = listOf(folder) + _filesFlow.value
    appendActivity(userId, "folder", cleanName, parentPath)
    saveToDisk()
    return id
  }

  override suspend fun toggleFavorite(userId: String, file: CloudFileItem) {
    _filesFlow.value =
      _filesFlow.value.map {
        if (it.id == file.id) it.copy(isFavorite = !it.isFavorite, updatedAt = Timestamp(Date())) else it
      }
    saveToDisk()
  }

  override suspend fun toggleHidden(userId: String, file: CloudFileItem) {
    _filesFlow.value =
      _filesFlow.value.map {
        if (it.id == file.id) it.copy(isHidden = !it.isHidden, updatedAt = Timestamp(Date())) else it
      }
    saveToDisk()
  }

  override suspend fun renameFile(userId: String, file: CloudFileItem, newName: String) {
    val clean = newName.trim().take(255)
    if (clean.isBlank()) return
    _filesFlow.value =
      _filesFlow.value.map {
        if (it.id == file.id) it.copy(name = clean, updatedAt = Timestamp(Date())) else it
      }
    appendActivity(userId, "rename", clean, file.name)
    saveToDisk()
  }

  override suspend fun moveFileToFolder(userId: String, file: CloudFileItem, targetFolderPath: String) {
    val cleanPath = targetFolderPath.ifBlank { "/" }
    _filesFlow.value =
      _filesFlow.value.map {
        if (it.id == file.id) it.copy(folderPath = cleanPath, updatedAt = Timestamp(Date())) else it
      }
    saveToDisk()
  }

  override suspend fun setTrashed(userId: String, file: CloudFileItem, trashed: Boolean) {
    _filesFlow.value =
      _filesFlow.value.map {
        if (it.id == file.id) it.copy(isTrashed = trashed, updatedAt = Timestamp(Date())) else it
      }
    appendActivity(userId, if (trashed) "trash" else "restore", file.name, file.category)
    saveToDisk()
  }

  override suspend fun deletePermanently(userId: String, fileId: String) {
    _filesFlow.value = _filesFlow.value.filterNot { it.id == fileId }
    saveToDisk()
  }

  override suspend fun createShareLink(userId: String, record: ShareLinkRecord): String {
    val shareId = record.shareId.ifBlank { UUID.randomUUID().toString() }
    val token = record.token.ifBlank { UUID.randomUUID().toString().replace("-", "") }
    val saved = record.copy(shareId = shareId, token = token, userId = userId)
    _sharesFlow.value = listOf(saved) + _sharesFlow.value
    appendActivity(userId, "share", saved.fileName, token.take(12))
    saveToDisk()
    return token
  }

  override suspend fun revokeShareLink(userId: String, share: ShareLinkRecord) {
    _sharesFlow.value =
      _sharesFlow.value.map { if (it.shareId == share.shareId) it.copy(isRevoked = true) else it }
    saveToDisk()
  }

  override suspend fun lookupShareByToken(token: String): ShareLinkRecord? =
    _sharesFlow.value.firstOrNull { it.token == token.trim() }

  override suspend fun recordDeviceSession(userId: String, sessionId: String, deviceName: String, mode: String) {
    val record = DeviceSessionRecord(sessionId, deviceName, mode, System.currentTimeMillis())
    _sessionsFlow.value = (listOf(record) + _sessionsFlow.value.filterNot { it.id == sessionId }).take(10)
    saveToDisk()
  }

  override suspend fun logCustomActivity(userId: String, eventType: String, title: String, detail: String) {
    appendActivity(userId, eventType, title, detail)
    saveToDisk()
  }

  override suspend fun deleteAllUserData(userId: String) {
    _filesFlow.value = emptyList()
    _activityFlow.value = emptyList()
    _sharesFlow.value = emptyList()
    _sessionsFlow.value = emptyList()
    _profileFlow.value = null
    withContext(Dispatchers.IO) { storeFile.delete() }
  }

  private fun appendActivity(userId: String, type: String, title: String, detail: String) {
    val evt =
      ActivityEvent(
        id = UUID.randomUUID().toString(),
        userId = userId,
        eventType = type,
        title = title,
        detail = detail,
        createdAt = Timestamp(Date())
      )
    _activityFlow.value = (listOf(evt) + _activityFlow.value).take(30)
  }

  private fun loadFromDisk() {
    if (!storeFile.exists()) return
    runCatching {
      val root = JSONObject(storeFile.readText())
      root.optJSONObject("profile")?.let { p ->
        _profileFlow.value =
          UserProfile(
            userId = p.optString("userId", "guest_local"),
            displayName = p.optString("displayName", "Guest User"),
            email = p.optString("email", "local-device"),
            planTier = "free",
            quotaBytes = UserProfile.DEFAULT_FREE_QUOTA_BYTES,
            preferredLanguage = p.optString("preferredLanguage", "bn"),
            appearanceMode = p.optString("appearanceMode", "light"),
            createdAt = Timestamp(Date(p.optLong("createdAtMs", System.currentTimeMillis())))
          )
      }
      val filesArr = root.optJSONArray("files") ?: JSONArray()
      _filesFlow.value =
        buildList {
          for (i in 0 until filesArr.length()) {
            val f = filesArr.getJSONObject(i)
            add(
              CloudFileItem(
                id = f.getString("id"),
                userId = f.optString("userId", "guest_local"),
                name = f.getString("name"),
                mimeType = f.optString("mimeType", "application/octet-stream"),
                category = f.optString("category", "other"),
                sizeBytes = f.optLong("sizeBytes", 0L),
                folderPath = f.optString("folderPath", "/"),
                localUri = f.optString("localUri").takeIf { it.isNotBlank() },
                sha256 = f.optString("sha256").takeIf { it.isNotBlank() },
                isHidden = f.optBoolean("isHidden", false),
                isFavorite = f.optBoolean("isFavorite", false),
                isTrashed = f.optBoolean("isTrashed", false),
                createdAt = Timestamp(Date(f.optLong("createdAtMs", System.currentTimeMillis())))
              )
            )
          }
        }
      val actArr = root.optJSONArray("activity") ?: JSONArray()
      _activityFlow.value =
        buildList {
          for (i in 0 until actArr.length()) {
            val a = actArr.getJSONObject(i)
            add(
              ActivityEvent(
                id = a.getString("id"),
                userId = a.optString("userId", "guest_local"),
                eventType = a.optString("eventType", "upload"),
                title = a.getString("title"),
                detail = a.optString("detail", ""),
                createdAt = Timestamp(Date(a.optLong("createdAtMs", System.currentTimeMillis())))
              )
            )
          }
        }
      val sharesArr = root.optJSONArray("shares") ?: JSONArray()
      _sharesFlow.value =
        buildList {
          for (i in 0 until sharesArr.length()) {
            val s = sharesArr.getJSONObject(i)
            add(
              ShareLinkRecord(
                shareId = s.getString("shareId"),
                token = s.getString("token"),
                userId = s.optString("userId", "guest_local"),
                fileId = s.optString("fileId"),
                fileName = s.optString("fileName"),
                mimeType = s.optString("mimeType", "application/octet-stream"),
                sizeBytes = s.optLong("sizeBytes", 0L),
                category = s.optString("category", "other"),
                allowDownload = s.optBoolean("allowDownload", true),
                hasPassword = s.optBoolean("hasPassword", false),
                passwordSalt = s.optString("passwordSalt").takeIf { it.isNotBlank() },
                passwordHash = s.optString("passwordHash").takeIf { it.isNotBlank() },
                expiresAtMs = s.optLong("expiresAtMs", 0L),
                isRevoked = s.optBoolean("isRevoked", false),
                createdAtMs = s.optLong("createdAtMs", 0L)
              )
            )
          }
        }
      val sessArr = root.optJSONArray("sessions") ?: JSONArray()
      _sessionsFlow.value =
        buildList {
          for (i in 0 until sessArr.length()) {
            val se = sessArr.getJSONObject(i)
            add(
              DeviceSessionRecord(
                id = se.getString("id"),
                deviceName = se.optString("deviceName", "Device"),
                mode = se.optString("mode", "Local Guest"),
                lastSeenMs = se.optLong("lastSeenMs", 0L)
              )
            )
          }
        }
    }
  }

  private suspend fun saveToDisk() {
    withContext(Dispatchers.IO) {
      runCatching {
        val root = JSONObject()
        _profileFlow.value?.let { p ->
          root.put(
            "profile",
            JSONObject().apply {
              put("userId", p.userId)
              put("displayName", p.displayName)
              put("email", p.email)
              put("preferredLanguage", p.preferredLanguage)
              put("appearanceMode", p.appearanceMode)
              put("createdAtMs", p.createdAt?.toDate()?.time ?: System.currentTimeMillis())
            }
          )
        }
        val filesArr = JSONArray()
        _filesFlow.value.forEach { f ->
          filesArr.put(
            JSONObject().apply {
              put("id", f.id)
              put("userId", f.userId)
              put("name", f.name)
              put("mimeType", f.mimeType)
              put("category", f.category)
              put("sizeBytes", f.sizeBytes)
              put("folderPath", f.folderPath)
              if (!f.localUri.isNullOrBlank()) put("localUri", f.localUri)
              if (!f.sha256.isNullOrBlank()) put("sha256", f.sha256)
              put("isHidden", f.isHidden)
              put("isFavorite", f.isFavorite)
              put("isTrashed", f.isTrashed)
              put("createdAtMs", f.createdAt?.toDate()?.time ?: System.currentTimeMillis())
            }
          )
        }
        root.put("files", filesArr)

        val actArr = JSONArray()
        _activityFlow.value.forEach { a ->
          actArr.put(
            JSONObject().apply {
              put("id", a.id)
              put("userId", a.userId)
              put("eventType", a.eventType)
              put("title", a.title)
              put("detail", a.detail)
              put("createdAtMs", a.createdAt?.toDate()?.time ?: System.currentTimeMillis())
            }
          )
        }
        root.put("activity", actArr)

        val sharesArr = JSONArray()
        _sharesFlow.value.forEach { s ->
          sharesArr.put(
            JSONObject().apply {
              put("shareId", s.shareId)
              put("token", s.token)
              put("userId", s.userId)
              put("fileId", s.fileId)
              put("fileName", s.fileName)
              put("mimeType", s.mimeType)
              put("sizeBytes", s.sizeBytes)
              put("category", s.category)
              put("allowDownload", s.allowDownload)
              put("hasPassword", s.hasPassword)
              if (!s.passwordSalt.isNullOrBlank()) put("passwordSalt", s.passwordSalt)
              if (!s.passwordHash.isNullOrBlank()) put("passwordHash", s.passwordHash)
              put("expiresAtMs", s.expiresAtMs)
              put("isRevoked", s.isRevoked)
              put("createdAtMs", s.createdAtMs)
            }
          )
        }
        root.put("shares", sharesArr)

        val sessArr = JSONArray()
        _sessionsFlow.value.forEach { se ->
          sessArr.put(
            JSONObject().apply {
              put("id", se.id)
              put("deviceName", se.deviceName)
              put("mode", se.mode)
              put("lastSeenMs", se.lastSeenMs)
            }
          )
        }
        root.put("sessions", sessArr)
        storeFile.writeText(root.toString())
      }
    }
  }
}

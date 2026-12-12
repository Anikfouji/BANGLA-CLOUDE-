package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.ActivityEvent
import com.example.data.model.CloudFileItem
import com.example.data.model.DeviceSessionRecord
import com.example.data.model.FileCategory
import com.example.data.model.ShareLinkRecord
import com.example.data.model.UserProfile
import com.example.data.repository.StorageWorkspaceRepository
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CloudStorageRepository(private val db: FirebaseFirestore) : StorageWorkspaceRepository {

  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  override fun observeUserProfile(userId: String): Flow<UserProfile?> {
    val docRef = db.collection("users").document(userId)
    return docRef
      .snapshots()
      .map { snapshot ->
        if (snapshot.exists()) {
          snapshot.toObject(
            UserProfile::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
          )
        } else {
          null
        }
      }
      .catch { error ->
        handleFlowException(error, OperationType.GET, docRef.path)
        throw error
      }
  }

  override fun observeFiles(userId: String): Flow<List<CloudFileItem>> {
    val colRef = db.collection("users").document(userId).collection("files")
    return colRef
      .snapshots()
      .map { snapshot ->
        snapshot
          .toObjects(
            CloudFileItem::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
          )
          .sortedByDescending { it.createdAt?.seconds ?: 0L }
      }
      .catch { error ->
        handleFlowException(error, OperationType.LIST, colRef.path)
        throw error
      }
  }

  override fun observeActivity(userId: String): Flow<List<ActivityEvent>> {
    val colRef =
      db.collection("users")
        .document(userId)
        .collection("activity")
        .orderBy("createdAt", Query.Direction.DESCENDING)
        .limit(30)
    return colRef
      .snapshots()
      .map { snapshot ->
        snapshot.toObjects(
          ActivityEvent::class.java,
          DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
        )
      }
      .catch { error ->
        handleFlowException(error, OperationType.LIST, "users/$userId/activity")
        throw error
      }
  }

  override fun observeShares(userId: String): Flow<List<ShareLinkRecord>> {
    val colRef = db.collection("users").document(userId).collection("shares")
    return colRef
      .snapshots()
      .map { snapshot ->
        snapshot.toObjects(ShareLinkRecord::class.java).sortedByDescending { it.createdAtMs }
      }
      .catch { error ->
        handleFlowException(error, OperationType.LIST, colRef.path)
        throw error
      }
  }

  override fun observeSessions(userId: String): Flow<List<DeviceSessionRecord>> {
    val colRef = db.collection("users").document(userId).collection("sessions")
    return colRef
      .snapshots()
      .map { snapshot ->
        snapshot.documents.mapNotNull { doc ->
          DeviceSessionRecord(
            id = doc.getString("id") ?: doc.id,
            deviceName = doc.getString("deviceName") ?: "Device",
            mode = doc.getString("mode") ?: "Google Sync",
            lastSeenMs = doc.getLong("lastSeenMs") ?: 0L
          )
        }.sortedByDescending { it.lastSeenMs }
      }
      .catch { error ->
        handleFlowException(error, OperationType.LIST, colRef.path)
        throw error
      }
  }

  override suspend fun ensureUserProfile(
    userId: String,
    displayName: String,
    email: String,
    photoUrl: String?,
    preferredLanguage: String,
    appearanceMode: String
  ) {
    val docRef = db.collection("users").document(userId)
    try {
      val existing = docRef.get().await()
      val safeName = displayName.ifBlank { email.substringBefore("@").ifBlank { "Lifemate User" } }.take(100)
      val safeEmail = email.ifBlank { "user@lifemate.local" }.take(160)
      if (!existing.exists()) {
        val payload =
          buildMap<String, Any> {
            put("userId", userId)
            put("displayName", safeName)
            put("email", safeEmail)
            if (!photoUrl.isNullOrBlank()) {
              put("photoUrl", photoUrl.take(500))
            }
            put("planTier", "free")
            put("quotaBytes", UserProfile.DEFAULT_FREE_QUOTA_BYTES)
            put("preferredLanguage", preferredLanguage)
            put("appearanceMode", appearanceMode)
            put("createdAt", FieldValue.serverTimestamp())
            put("updatedAt", FieldValue.serverTimestamp())
          }
        docRef.set(payload).await()
        logActivityInternal(userId, "auth", safeName, "LIFEMATE CLOUD")
      } else {
        val updates =
          buildMap<String, Any> {
            put("displayName", safeName)
            put("email", safeEmail)
            if (!photoUrl.isNullOrBlank()) {
              put("photoUrl", photoUrl.take(500))
            }
            put("updatedAt", FieldValue.serverTimestamp())
          }
        docRef.update(updates).await()
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docRef.path)
      throw e
    }
  }

  override suspend fun updateUserPreferences(
    userId: String,
    preferredLanguage: String?,
    appearanceMode: String?
  ) {
    val docRef = db.collection("users").document(userId)
    val updates = buildMap<String, Any> {
      if (preferredLanguage != null) put("preferredLanguage", preferredLanguage)
      if (appearanceMode != null) put("appearanceMode", appearanceMode)
      put("updatedAt", FieldValue.serverTimestamp())
    }
    try {
      docRef.update(updates).await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docRef.path)
      throw e
    }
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
    val fileId = UUID.randomUUID().toString()
    val docRef = db.collection("users").document(userId).collection("files").document(fileId)
    val category = FileCategory.detect(mimeType, name)
    val payload =
      buildMap<String, Any> {
        put("userId", userId)
        put("name", name.take(255).ifBlank { "file" })
        put("mimeType", mimeType.take(120).ifBlank { "application/octet-stream" })
        put("category", category.key)
        put("sizeBytes", sizeBytes.coerceAtLeast(0L))
        put("folderPath", folderPath.take(200).ifBlank { "/" })
        if (!localUri.isNullOrBlank()) put("localUri", localUri.take(1000))
        if (!sha256.isNullOrBlank()) put("sha256", sha256.take(128))
        put("isHidden", isHidden)
        put("isFavorite", false)
        put("isTrashed", false)
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
      }
    try {
      docRef.set(payload).await()
      logActivityInternal(userId, "upload", name.take(160), "$sizeBytes B")
      return fileId
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docRef.path)
      throw e
    }
  }

  override suspend fun createFolder(
    userId: String,
    folderName: String,
    parentPath: String
  ): String {
    val fileId = UUID.randomUUID().toString()
    val docRef = db.collection("users").document(userId).collection("files").document(fileId)
    val cleanName = folderName.trim().take(255).ifBlank { "New Folder" }
    val payload =
      mapOf(
        "userId" to userId,
        "name" to cleanName,
        "mimeType" to CloudFileItem.FOLDER_MIME_TYPE,
        "category" to FileCategory.OTHER.key,
        "sizeBytes" to 0L,
        "folderPath" to parentPath.take(200).ifBlank { "/" },
        "isHidden" to false,
        "isFavorite" to false,
        "isTrashed" to false,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
      )
    try {
      docRef.set(payload).await()
      logActivityInternal(userId, "folder", cleanName, parentPath)
      return fileId
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docRef.path)
      throw e
    }
  }

  override suspend fun toggleFavorite(userId: String, file: CloudFileItem) {
    require(file.id.isNotBlank()) { "File ID cannot be blank" }
    val docRef = db.collection("users").document(userId).collection("files").document(file.id)
    try {
      docRef
        .update(mapOf("isFavorite" to !file.isFavorite, "updatedAt" to FieldValue.serverTimestamp()))
        .await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docRef.path)
      throw e
    }
  }

  override suspend fun toggleHidden(userId: String, file: CloudFileItem) {
    require(file.id.isNotBlank()) { "File ID cannot be blank" }
    val docRef = db.collection("users").document(userId).collection("files").document(file.id)
    try {
      docRef
        .update(mapOf("isHidden" to !file.isHidden, "updatedAt" to FieldValue.serverTimestamp()))
        .await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docRef.path)
      throw e
    }
  }

  override suspend fun renameFile(userId: String, file: CloudFileItem, newName: String) {
    require(file.id.isNotBlank()) { "File ID cannot be blank" }
    val cleanName = newName.trim().take(255)
    require(cleanName.isNotBlank()) { "File name cannot be blank" }
    val docRef = db.collection("users").document(userId).collection("files").document(file.id)
    try {
      docRef
        .update(mapOf("name" to cleanName, "updatedAt" to FieldValue.serverTimestamp()))
        .await()
      logActivityInternal(userId, "rename", cleanName, file.name.take(160))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docRef.path)
      throw e
    }
  }

  override suspend fun moveFileToFolder(userId: String, file: CloudFileItem, targetFolderPath: String) {
    require(file.id.isNotBlank()) { "File ID cannot be blank" }
    val cleanPath = targetFolderPath.take(200).ifBlank { "/" }
    val docRef = db.collection("users").document(userId).collection("files").document(file.id)
    try {
      docRef
        .update(mapOf("folderPath" to cleanPath, "updatedAt" to FieldValue.serverTimestamp()))
        .await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docRef.path)
      throw e
    }
  }

  override suspend fun setTrashed(userId: String, file: CloudFileItem, trashed: Boolean) {
    require(file.id.isNotBlank()) { "File ID cannot be blank" }
    val docRef = db.collection("users").document(userId).collection("files").document(file.id)
    try {
      docRef
        .update(mapOf("isTrashed" to trashed, "updatedAt" to FieldValue.serverTimestamp()))
        .await()
      logActivityInternal(userId, if (trashed) "trash" else "restore", file.name.take(160), file.fileCategory.key)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docRef.path)
      throw e
    }
  }

  override suspend fun deletePermanently(userId: String, fileId: String) {
    require(fileId.isNotBlank()) { "File ID cannot be blank" }
    val docRef = db.collection("users").document(userId).collection("files").document(fileId)
    try {
      docRef.delete().await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docRef.path)
      throw e
    }
  }

  override suspend fun createShareLink(userId: String, record: ShareLinkRecord): String {
    val shareId = record.shareId.ifBlank { UUID.randomUUID().toString() }
    val token = record.token.ifBlank { UUID.randomUUID().toString().replace("-", "") }
    val payload =
      buildMap<String, Any> {
        put("shareId", shareId)
        put("token", token)
        put("userId", userId)
        put("fileId", record.fileId.ifBlank { shareId })
        put("fileName", record.fileName.take(255).ifBlank { "shared_file" })
        put("mimeType", record.mimeType.take(120).ifBlank { "application/octet-stream" })
        put("sizeBytes", record.sizeBytes.coerceAtLeast(0L))
        put("category", record.category)
        put("allowDownload", record.allowDownload)
        put("hasPassword", record.hasPassword)
        if (!record.passwordSalt.isNullOrBlank()) put("passwordSalt", record.passwordSalt)
        if (!record.passwordHash.isNullOrBlank()) put("passwordHash", record.passwordHash)
        put("expiresAtMs", record.expiresAtMs)
        put("isRevoked", false)
        put("createdAtMs", record.createdAtMs.takeIf { it > 0L } ?: System.currentTimeMillis())
      }
    val userShareRef = db.collection("users").document(userId).collection("shares").document(shareId)
    val tokenRef = db.collection("shared_links").document(token)
    try {
      db.batch().apply {
        set(userShareRef, payload)
        set(tokenRef, payload)
      }.commit().await()
      logActivityInternal(userId, "share", record.fileName.take(160), "Share link created")
      return token
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, userShareRef.path)
      throw e
    }
  }

  override suspend fun revokeShareLink(userId: String, share: ShareLinkRecord) {
    val shareId = share.shareId
    val token = share.token
    if (shareId.isBlank()) return
    try {
      val shareRef = db.collection("users").document(userId).collection("shares").document(shareId)
      db.batch().apply {
        update(shareRef, "isRevoked", true)
        if (token.isNotBlank()) {
          update(db.collection("shared_links").document(token), "isRevoked", true)
        }
      }.commit().await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "users/$userId/shares/$shareId")
      throw e
    }
  }

  override suspend fun lookupShareByToken(token: String): ShareLinkRecord? {
    val cleanToken = token.trim()
    if (!cleanToken.matches(Regex("^[a-zA-Z0-9_-]{8,128}$"))) return null
    val docRef = db.collection("shared_links").document(cleanToken)
    return try {
      val snap = docRef.get(Source.SERVER).await()
      if (snap.exists()) snap.toObject(ShareLinkRecord::class.java) else null
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.GET, docRef.path)
      null
    }
  }

  override suspend fun recordDeviceSession(userId: String, sessionId: String, deviceName: String, mode: String) {
    val docRef = db.collection("users").document(userId).collection("sessions").document(sessionId)
    val payload =
      mapOf(
        "id" to sessionId,
        "deviceName" to deviceName.take(80).ifBlank { "Device" },
        "mode" to mode.take(40),
        "lastSeenMs" to System.currentTimeMillis()
      )
    runCatching { docRef.set(payload).await() }
      .onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.WRITE, docRef.path)
      }
  }

  override suspend fun logCustomActivity(userId: String, eventType: String, title: String, detail: String) {
    logActivityInternal(userId, eventType, title, detail)
  }

  override suspend fun deleteAllUserData(userId: String) {
    try {
      val files = db.collection("users").document(userId).collection("files").get().await()
      files.documents.forEach { runCatching { it.reference.delete().await() } }
      val shares = db.collection("users").document(userId).collection("shares").get().await()
      shares.documents.forEach { doc ->
        val token = doc.getString("token")
        if (!token.isNullOrBlank()) {
          runCatching { db.collection("shared_links").document(token).delete().await() }
        }
        runCatching { doc.reference.delete().await() }
      }
      val sessions = db.collection("users").document(userId).collection("sessions").get().await()
      sessions.documents.forEach { runCatching { it.reference.delete().await() } }
      db.collection("users").document(userId).delete().await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, "users/$userId")
      throw e
    }
  }

  private suspend fun logActivityInternal(
    userId: String,
    eventType: String,
    title: String,
    detail: String
  ) {
    val eventId = UUID.randomUUID().toString()
    val docRef = db.collection("users").document(userId).collection("activity").document(eventId)
    val payload =
      mapOf(
        "userId" to userId,
        "eventType" to eventType,
        "title" to title.take(160).ifBlank { eventType },
        "detail" to detail.take(300),
        "createdAt" to FieldValue.serverTimestamp()
      )
    runCatching { docRef.set(payload).await() }
      .onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.CREATE, docRef.path)
      }
  }

  private fun handleFlowException(error: Throwable, op: OperationType, path: String) {
    val firestoreError =
      generateSequence(error) { it.cause }
        .filterIsInstance<com.google.firebase.firestore.FirebaseFirestoreException>()
        .firstOrNull()
    if (firestoreError == null && error is CancellationException) throw error
    val toLog = firestoreError ?: (error as? Exception) ?: error
    handleFirestoreError(toLog, op, path)
  }
}

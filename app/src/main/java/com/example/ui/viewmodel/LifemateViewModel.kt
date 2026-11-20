package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.LocalFileVaultEngine
import com.example.data.model.ActivityEvent
import com.example.data.model.CloudFileItem
import com.example.data.model.DeviceSessionRecord
import com.example.data.model.FileCategory
import com.example.data.model.NearbyPeer
import com.example.data.model.PrivateVaultEntry
import com.example.data.model.ShareLinkRecord
import com.example.data.model.StorageStats
import com.example.data.model.TransferJob
import com.example.data.model.UserProfile
import com.example.data.preferences.AppPreferences
import com.example.data.preferences.AppPreferencesStore
import com.example.data.preferences.AppearanceMode
import com.example.data.preferences.FileSortOrder
import com.example.data.repository.StorageWorkspaceRepository
import com.example.localization.AppLanguage
import com.example.security.VaultCryptoManager
import com.example.share.FastShareManager
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import java.io.File
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

sealed interface DashboardUiState {
  data object Loading : DashboardUiState

  data class Ready(
    val profile: UserProfile?,
    val stats: StorageStats,
    val activeFiles: List<CloudFileItem>,
    val quickAccessFiles: List<CloudFileItem>,
    val recentFiles: List<CloudFileItem>,
    val recentUploads: List<CloudFileItem>,
    val trashedFiles: List<CloudFileItem>,
    val activityEvents: List<ActivityEvent>,
    val shares: List<ShareLinkRecord>,
    val sessions: List<DeviceSessionRecord>
  ) : DashboardUiState

  data class Error(val message: String) : DashboardUiState
}

enum class BannerFeedback {
  NONE,
  UPLOAD_SUCCESS,
  FOLDER_IMPORTED,
  QUOTA_EXCEEDED,
  FOLDER_CREATED,
  NOTE_SAVED,
  ZIP_CREATED,
  ZIP_EXTRACTED,
  PASTED_SUCCESS,
  EXPORTED_SUCCESS,
  MOVED_TO_VAULT,
  CACHE_CLEARED,
  BACKUP_EXPORTED,
  BACKUP_RESTORED,
  LINK_COPIED,
  GENERIC_ERROR
}

data class ClipboardState(
  val items: List<CloudFileItem> = emptyList(),
  val isCut: Boolean = false
)

class LifemateViewModel(
  appContext: Context,
  private val repository: StorageWorkspaceRepository,
  private val preferencesStore: AppPreferencesStore,
  val vaultEngine: LocalFileVaultEngine,
  private val currentUserId: String,
  private val isGuestMode: Boolean
) : ViewModel() {

  private val context = appContext.applicationContext

  val fastShareManager: FastShareManager =
    FastShareManager(context = context, vaultEngine = vaultEngine) { name, mime, size, path ->
      viewModelScope.launch {
        runCatching {
          repository.registerFileWithMeta(
            userId = currentUserId,
            name = name,
            mimeType = mime,
            sizeBytes = size,
            folderPath = "/",
            localUri = path,
            sha256 = VaultCryptoManager.computeSha256(File(path)),
            isHidden = false
          )
        }
      }
    }

  private val _selectedCategoryFilter = MutableStateFlow<FileCategory?>(null)
  val selectedCategoryFilter: StateFlow<FileCategory?> = _selectedCategoryFilter.asStateFlow()

  private val _searchQuery = MutableStateFlow("")
  val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

  private val _currentFolderPath = MutableStateFlow("/")
  val currentFolderPath: StateFlow<String> = _currentFolderPath.asStateFlow()

  private val _selectedFileIds = MutableStateFlow<Set<String>>(emptySet())
  val selectedFileIds: StateFlow<Set<String>> = _selectedFileIds.asStateFlow()

  private val _clipboard = MutableStateFlow(ClipboardState())
  val clipboard: StateFlow<ClipboardState> = _clipboard.asStateFlow()

  private val _privateVaultEntries = MutableStateFlow<List<PrivateVaultEntry>>(emptyList())
  val privateVaultEntries: StateFlow<List<PrivateVaultEntry>> = _privateVaultEntries.asStateFlow()

  private val _cacheSizeBytes = MutableStateFlow(0L)
  val cacheSizeBytes: StateFlow<Long> = _cacheSizeBytes.asStateFlow()

  private val _bannerFeedback = MutableStateFlow(BannerFeedback.NONE)
  val bannerFeedback: StateFlow<BannerFeedback> = _bannerFeedback.asStateFlow()

  private val _isBusy = MutableStateFlow(false)
  val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

  val preferences: StateFlow<AppPreferences> =
    preferencesStore.preferencesFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000L),
      initialValue = AppPreferences()
    )

  val transfers: StateFlow<List<TransferJob>> = fastShareManager.transfers
  val nearbyPeers: StateFlow<List<NearbyPeer>> = fastShareManager.nearbyPeers
  val isScanningPeers: StateFlow<Boolean> = fastShareManager.isScanning
  val receiverPairingUri: StateFlow<String?> = fastShareManager.receiverPairingUri
  val receiverPort: StateFlow<Int?> = fastShareManager.receiverPort

  val dashboardState: StateFlow<DashboardUiState> =
    combine(
        repository.observeUserProfile(currentUserId),
        repository.observeFiles(currentUserId),
        repository.observeActivity(currentUserId),
        repository.observeShares(currentUserId),
        repository.observeSessions(currentUserId)
      ) { profile, files, activity, shares, sessions ->
        val telemetry = vaultEngine.readDeviceStorageTelemetry()
        val totalCapacity =
          if (telemetry.totalBytes > 0L) telemetry.totalBytes
          else (profile?.quotaBytes ?: UserProfile.DEFAULT_FREE_QUOTA_BYTES)
        val freeBytes = if (telemetry.totalBytes > 0L) telemetry.availableBytes else -1L
        val stats = StorageStats.compute(files, totalCapacity, freeBytes)
        val active = files.filter { !it.isTrashed }
        val quickAccess = active.filter { it.isFavorite || it.isFolder }.take(10)
        val recent = active.filter { !it.isFolder && !it.isHidden }.take(6)
        val recentUploads = active.filter { !it.isFolder }.take(8)
        val trashed = files.filter { it.isTrashed }
        DashboardUiState.Ready(
          profile = profile,
          stats = stats,
          activeFiles = active,
          quickAccessFiles = quickAccess,
          recentFiles = recent,
          recentUploads = recentUploads,
          trashedFiles = trashed,
          activityEvents = activity,
          shares = shares,
          sessions = sessions
        ) as DashboardUiState
      }
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing workspace", rootError)
        emit(DashboardUiState.Error(rootError.message ?: "Failed to load workspace"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = DashboardUiState.Loading
      )

  fun initializeUserWorkspace(
    displayName: String,
    email: String,
    photoUrl: String?,
    prefs: AppPreferences
  ) {
    viewModelScope.launch {
      runCatching {
        repository.ensureUserProfile(
          userId = currentUserId,
          displayName = displayName,
          email = email,
          photoUrl = photoUrl,
          preferredLanguage = prefs.language.code,
          appearanceMode = prefs.appearanceMode.key
        )
        repository.recordDeviceSession(
          userId = currentUserId,
          sessionId = "device_${prefs.deviceName.hashCode().toString().replace("-", "")}",
          deviceName = prefs.deviceName,
          mode = if (isGuestMode) "Local Device" else "Google Sync"
        )
      }.onFailure { error ->
        if (error is CancellationException) throw error
        Log.w(TAG, "Failed to initialize profile", error)
      }
      refreshPrivateVault()
      refreshCacheSize()
    }
  }

  fun setLanguage(language: AppLanguage) {
    viewModelScope.launch {
      preferencesStore.setLanguage(language)
      runCatching { repository.updateUserPreferences(currentUserId, preferredLanguage = language.code) }
    }
  }

  fun setAppearanceMode(mode: AppearanceMode) {
    viewModelScope.launch {
      preferencesStore.setAppearanceMode(mode)
      runCatching { repository.updateUserPreferences(currentUserId, appearanceMode = mode.key) }
    }
  }

  fun setCategoryFilter(category: FileCategory?) {
    _selectedCategoryFilter.value = category
  }

  fun setSearchQuery(query: String) {
    _searchQuery.value = query
  }

  fun openFolder(folderPath: String) {
    _currentFolderPath.value = folderPath.ifBlank { "/" }
    _selectedFileIds.value = emptySet()
  }

  fun navigateUpFolder() {
    val cur = _currentFolderPath.value
    if (cur == "/") return
    val parent = cur.trimEnd('/').substringBeforeLast('/', "").ifBlank { "/" }
    _currentFolderPath.value = parent
    _selectedFileIds.value = emptySet()
  }

  fun toggleFileSelection(fileId: String) {
    val cur = _selectedFileIds.value.toMutableSet()
    if (!cur.add(fileId)) cur.remove(fileId)
    _selectedFileIds.value = cur
  }

  fun clearSelection() {
    _selectedFileIds.value = emptySet()
  }

  fun copySelectedToClipboard(files: List<CloudFileItem>) {
    val picked = files.filter { it.id in _selectedFileIds.value && !it.isFolder }
    if (picked.isNotEmpty()) {
      _clipboard.value = ClipboardState(picked, isCut = false)
      _selectedFileIds.value = emptySet()
    }
  }

  fun cutSelectedToClipboard(files: List<CloudFileItem>) {
    val picked = files.filter { it.id in _selectedFileIds.value }
    if (picked.isNotEmpty()) {
      _clipboard.value = ClipboardState(picked, isCut = true)
      _selectedFileIds.value = emptySet()
    }
  }

  fun pasteClipboardHere() {
    val clip = _clipboard.value
    if (clip.items.isEmpty()) return
    val targetFolder = _currentFolderPath.value
    viewModelScope.launch {
      _isBusy.value = true
      runCatching {
        clip.items.forEach { item ->
          if (clip.isCut) {
            repository.moveFileToFolder(currentUserId, item, targetFolder)
          } else if (!item.isFolder && !item.localUri.isNullOrBlank()) {
            val copied = vaultEngine.copyLocalFile(item.localUri, item.name)
            if (copied != null) {
              repository.registerFileWithMeta(
                userId = currentUserId,
                name = copied.name,
                mimeType = copied.mimeType,
                sizeBytes = copied.sizeBytes,
                folderPath = targetFolder,
                localUri = copied.localFilePath,
                sha256 = copied.sha256,
                isHidden = item.isHidden
              )
            }
          }
        }
        _clipboard.value = ClipboardState()
      }.onSuccess {
        _bannerFeedback.value = BannerFeedback.PASTED_SUCCESS
      }.onFailure {
        _bannerFeedback.value = BannerFeedback.GENERIC_ERROR
      }
      _isBusy.value = false
    }
  }

  fun importPickedUris(uris: List<Uri>) {
    if (uris.isEmpty()) return
    val targetFolder = _currentFolderPath.value
    viewModelScope.launch {
      _isBusy.value = true
      val telemetry = vaultEngine.readDeviceStorageTelemetry()
      var uploadedAny = false
      var quotaFail = false
      for (uri in uris) {
        val imported = vaultEngine.importUriToWorkspace(uri) ?: continue
        if (telemetry.totalBytes > 0L && imported.sizeBytes > telemetry.availableBytes) {
          vaultEngine.deleteBackingFile(imported.localFilePath)
          quotaFail = true
          continue
        }
        runCatching {
          repository.registerFileWithMeta(
            userId = currentUserId,
            name = imported.name,
            mimeType = imported.mimeType,
            sizeBytes = imported.sizeBytes,
            folderPath = targetFolder,
            localUri = imported.localFilePath,
            sha256 = imported.sha256,
            isHidden = false
          )
          uploadedAny = true
        }
      }
      _isBusy.value = false
      _bannerFeedback.value =
        when {
          quotaFail -> BannerFeedback.QUOTA_EXCEEDED
          uploadedAny -> BannerFeedback.UPLOAD_SUCCESS
          else -> BannerFeedback.GENERIC_ERROR
        }
    }
  }

  fun importFolderTree(treeUri: Uri) {
    val parent = _currentFolderPath.value
    viewModelScope.launch {
      _isBusy.value = true
      val imported = vaultEngine.importFolderTree(treeUri)
      if (imported.isEmpty()) {
        _bannerFeedback.value = BannerFeedback.GENERIC_ERROR
        _isBusy.value = false
        return@launch
      }
      val folderName = treeUri.lastPathSegment?.substringAfterLast(':')?.substringAfterLast('/')?.ifBlank { "Imported" } ?: "Imported"
      runCatching {
        repository.createFolder(currentUserId, folderName, parent)
        val childPath = if (parent == "/") "/$folderName" else "${parent.trimEnd('/')}/$folderName"
        imported.forEach { file ->
          repository.registerFileWithMeta(
            userId = currentUserId,
            name = file.name,
            mimeType = file.mimeType,
            sizeBytes = file.sizeBytes,
            folderPath = childPath,
            localUri = file.localFilePath,
            sha256 = file.sha256,
            isHidden = false
          )
        }
      }.onSuccess {
        _bannerFeedback.value = BannerFeedback.FOLDER_IMPORTED
      }.onFailure {
        _bannerFeedback.value = BannerFeedback.GENERIC_ERROR
      }
      _isBusy.value = false
    }
  }

  fun createFolder(folderName: String) {
    if (folderName.isBlank()) return
    val parent = _currentFolderPath.value
    viewModelScope.launch {
      _isBusy.value = true
      runCatching { repository.createFolder(currentUserId, folderName, parent) }
        .onSuccess { _bannerFeedback.value = BannerFeedback.FOLDER_CREATED }
        .onFailure { _bannerFeedback.value = BannerFeedback.GENERIC_ERROR }
      _isBusy.value = false
    }
  }

  fun createTextNote(title: String, body: String) {
    val folder = _currentFolderPath.value
    viewModelScope.launch {
      _isBusy.value = true
      runCatching {
        val created = vaultEngine.createNoteFile(title, body)
        repository.registerFileWithMeta(
          userId = currentUserId,
          name = created.name,
          mimeType = created.mimeType,
          sizeBytes = created.sizeBytes,
          folderPath = folder,
          localUri = created.localFilePath,
          sha256 = created.sha256,
          isHidden = false
        )
        repository.logCustomActivity(currentUserId, "note", created.name, "${created.sizeBytes} B")
      }.onSuccess {
        _bannerFeedback.value = BannerFeedback.NOTE_SAVED
      }.onFailure {
        _bannerFeedback.value = BannerFeedback.GENERIC_ERROR
      }
      _isBusy.value = false
    }
  }

  fun compressSelectedToZip(files: List<CloudFileItem>, archiveName: String) {
    val targets = files.filter { it.id in _selectedFileIds.value && !it.isFolder }
    if (targets.isEmpty()) return
    val folder = _currentFolderPath.value
    viewModelScope.launch {
      _isBusy.value = true
      val zipped = vaultEngine.compressFilesToZip(targets, archiveName)
      if (zipped != null) {
        runCatching {
          repository.registerFileWithMeta(
            userId = currentUserId,
            name = zipped.name,
            mimeType = zipped.mimeType,
            sizeBytes = zipped.sizeBytes,
            folderPath = folder,
            localUri = zipped.localFilePath,
            sha256 = zipped.sha256,
            isHidden = false
          )
          repository.logCustomActivity(currentUserId, "archive", zipped.name, "${targets.size} files")
        }
        _selectedFileIds.value = emptySet()
        _bannerFeedback.value = BannerFeedback.ZIP_CREATED
      } else {
        _bannerFeedback.value = BannerFeedback.GENERIC_ERROR
      }
      _isBusy.value = false
    }
  }

  fun extractZipFile(file: CloudFileItem) {
    val path = file.localUri ?: return
    val folder = _currentFolderPath.value
    viewModelScope.launch {
      _isBusy.value = true
      val items = vaultEngine.extractZipArchive(path)
      if (items.isNotEmpty()) {
        items.forEach { res ->
          runCatching {
            repository.registerFileWithMeta(
              userId = currentUserId,
              name = res.name,
              mimeType = res.mimeType,
              sizeBytes = res.sizeBytes,
              folderPath = folder,
              localUri = res.localFilePath,
              sha256 = res.sha256,
              isHidden = false
            )
          }
        }
        _bannerFeedback.value = BannerFeedback.ZIP_EXTRACTED
      } else {
        _bannerFeedback.value = BannerFeedback.GENERIC_ERROR
      }
      _isBusy.value = false
    }
  }

  fun exportOfflineCopy(file: CloudFileItem, destinationUri: Uri) {
    val src = file.localUri ?: return
    viewModelScope.launch {
      val ok = vaultEngine.exportToDestinationUri(src, destinationUri)
      _bannerFeedback.value = if (ok) BannerFeedback.EXPORTED_SUCCESS else BannerFeedback.GENERIC_ERROR
    }
  }

  fun toggleFavorite(file: CloudFileItem) {
    viewModelScope.launch {
      runCatching { repository.toggleFavorite(currentUserId, file) }
        .onFailure { _bannerFeedback.value = BannerFeedback.GENERIC_ERROR }
    }
  }

  fun toggleHidden(file: CloudFileItem) {
    viewModelScope.launch {
      runCatching { repository.toggleHidden(currentUserId, file) }
        .onFailure { _bannerFeedback.value = BannerFeedback.GENERIC_ERROR }
    }
  }

  fun renameFile(file: CloudFileItem, newName: String) {
    if (newName.isBlank()) return
    viewModelScope.launch {
      runCatching { repository.renameFile(currentUserId, file, newName) }
        .onFailure { _bannerFeedback.value = BannerFeedback.GENERIC_ERROR }
    }
  }

  fun moveToTrash(file: CloudFileItem) {
    viewModelScope.launch {
      runCatching { repository.setTrashed(currentUserId, file, trashed = true) }
        .onFailure { _bannerFeedback.value = BannerFeedback.GENERIC_ERROR }
    }
  }

  fun restoreFromTrash(file: CloudFileItem) {
    viewModelScope.launch {
      runCatching { repository.setTrashed(currentUserId, file, trashed = false) }
        .onFailure { _bannerFeedback.value = BannerFeedback.GENERIC_ERROR }
    }
  }

  fun deletePermanently(file: CloudFileItem) {
    viewModelScope.launch {
      runCatching {
        repository.deletePermanently(currentUserId, file.id)
        vaultEngine.deleteBackingFile(file.localUri)
      }.onFailure { _bannerFeedback.value = BannerFeedback.GENERIC_ERROR }
    }
  }

  fun moveToPrivateVault(file: CloudFileItem) {
    viewModelScope.launch {
      _isBusy.value = true
      val entry = vaultEngine.encryptFileToPrivateVault(file)
      if (entry != null) {
        runCatching {
          repository.deletePermanently(currentUserId, file.id)
          vaultEngine.deleteBackingFile(file.localUri)
          repository.logCustomActivity(currentUserId, "vault", file.name, "AES-256-GCM")
        }
        refreshPrivateVault()
        _bannerFeedback.value = BannerFeedback.MOVED_TO_VAULT
      } else {
        _bannerFeedback.value = BannerFeedback.GENERIC_ERROR
      }
      _isBusy.value = false
    }
  }

  fun refreshPrivateVault() {
    viewModelScope.launch {
      _privateVaultEntries.value = vaultEngine.listPrivateVaultEntries()
    }
  }

  fun deletePrivateVaultEntry(entry: PrivateVaultEntry) {
    viewModelScope.launch {
      vaultEngine.deletePrivateVaultEntry(entry)
      refreshPrivateVault()
    }
  }

  suspend fun createCloudShareLink(
    file: CloudFileItem,
    expiryMillisFromNow: Long?,
    password: String?,
    allowDownload: Boolean
  ): String? {
    val cleanPassword = password?.trim().orEmpty()
    val hasPwd = cleanPassword.isNotEmpty()
    val salt = if (hasPwd) VaultCryptoManager.generateSaltBase64() else null
    val hash = if (hasPwd && salt != null) VaultCryptoManager.hashSecret(cleanPassword, salt) else null
    val expiresAt = if (expiryMillisFromNow != null && expiryMillisFromNow > 0L) System.currentTimeMillis() + expiryMillisFromNow else 0L
    val record =
      ShareLinkRecord(
        shareId = UUID.randomUUID().toString(),
        token = UUID.randomUUID().toString().replace("-", ""),
        userId = currentUserId,
        fileId = file.id,
        fileName = file.name,
        mimeType = file.mimeType,
        sizeBytes = file.sizeBytes,
        category = file.category,
        allowDownload = allowDownload,
        hasPassword = hasPwd,
        passwordSalt = salt,
        passwordHash = hash,
        expiresAtMs = expiresAt,
        isRevoked = false,
        createdAtMs = System.currentTimeMillis()
      )
    return runCatching { repository.createShareLink(currentUserId, record) }.getOrNull()
  }

  fun revokeShare(share: ShareLinkRecord) {
    viewModelScope.launch { runCatching { repository.revokeShareLink(currentUserId, share) } }
  }

  suspend fun lookupShareLink(token: String): ShareLinkRecord? =
    repository.lookupShareByToken(token)

  fun sendFilesFastShare(peer: NearbyPeer, files: List<CloudFileItem>) {
    val sendable =
      files.mapNotNull { f ->
        val path = f.localUri ?: return@mapNotNull null
        Triple(f.name, f.mimeType, path)
      }
    if (sendable.isNotEmpty()) {
      fastShareManager.sendFilesToPeer(peer, sendable)
    }
  }

  fun refreshCacheSize() {
    viewModelScope.launch { _cacheSizeBytes.value = vaultEngine.computeCacheSizeBytes() }
  }

  fun clearCache() {
    viewModelScope.launch {
      vaultEngine.clearAppCache()
      refreshCacheSize()
      _bannerFeedback.value = BannerFeedback.CACHE_CLEARED
    }
  }

  fun exportWorkspaceBackup(destinationUri: Uri) {
    val ready = dashboardState.value as? DashboardUiState.Ready ?: return
    viewModelScope.launch {
      val ok =
        withContext(Dispatchers.IO) {
          runCatching {
            val root = JSONObject()
            root.put("app", "LIFEMATE CLOUD")
            root.put("exportedAtMs", System.currentTimeMillis())
            val arr = JSONArray()
            ready.activeFiles.forEach { f ->
              arr.put(
                JSONObject().apply {
                  put("name", f.name)
                  put("mimeType", f.mimeType)
                  put("sizeBytes", f.sizeBytes)
                  put("folderPath", f.folderPath)
                  put("localUri", f.localUri.orEmpty())
                  put("sha256", f.sha256.orEmpty())
                  put("isHidden", f.isHidden)
                }
              )
            }
            root.put("files", arr)
            context.contentResolver.openOutputStream(destinationUri)?.use { out ->
              out.write(root.toString(2).toByteArray(Charsets.UTF_8))
              true
            } ?: false
          }.getOrDefault(false)
        }
      _bannerFeedback.value = if (ok) BannerFeedback.BACKUP_EXPORTED else BannerFeedback.GENERIC_ERROR
    }
  }

  fun restoreWorkspaceBackup(sourceUri: Uri) {
    viewModelScope.launch {
      val importedCount =
        withContext(Dispatchers.IO) {
          runCatching {
            val jsonText = context.contentResolver.openInputStream(sourceUri)?.bufferedReader()?.readText() ?: return@runCatching 0
            val root = JSONObject(jsonText)
            val arr = root.optJSONArray("files") ?: return@runCatching 0
            var count = 0
            for (i in 0 until arr.length()) {
              val o = arr.getJSONObject(i)
              val localPath = o.optString("localUri")
              val name = o.optString("name")
              val mime = o.optString("mimeType", "application/octet-stream")
              val size = o.optLong("sizeBytes", 0L)
              val folder = o.optString("folderPath", "/")
              if (mime == CloudFileItem.FOLDER_MIME_TYPE) {
                repository.createFolder(currentUserId, name, folder)
                count++
              } else {
                repository.registerFileWithMeta(
                  userId = currentUserId,
                  name = name,
                  mimeType = mime,
                  sizeBytes = size,
                  folderPath = folder,
                  localUri = localPath.takeIf { it.isNotBlank() && File(it).exists() },
                  sha256 = o.optString("sha256").takeIf { it.isNotBlank() },
                  isHidden = o.optBoolean("isHidden", false)
                )
                count++
              }
            }
            count
          }.getOrDefault(0)
        }
      _bannerFeedback.value = if (importedCount > 0) BannerFeedback.BACKUP_RESTORED else BannerFeedback.GENERIC_ERROR
    }
  }

  fun deleteAccountAndData(onDeleted: () -> Unit) {
    viewModelScope.launch {
      _isBusy.value = true
      runCatching {
        repository.deleteAllUserData(currentUserId)
        vaultEngine.workspaceDir.deleteRecursively()
        vaultEngine.workspaceDir.mkdirs()
        if (!isGuestMode) {
          Firebase.auth.currentUser?.delete()?.await()
        }
        preferencesStore.clearAllPreferencesPreserveOnboarding()
      }.onSuccess {
        _isBusy.value = false
        onDeleted()
      }.onFailure { err ->
        _isBusy.value = false
        Log.w(TAG, "Account deletion partial/failed", err)
        _bannerFeedback.value = BannerFeedback.GENERIC_ERROR
      }
    }
  }

  fun notifyBanner(feedback: BannerFeedback) {
    _bannerFeedback.value = feedback
  }

  fun clearBanner() {
    _bannerFeedback.value = BannerFeedback.NONE
  }

  override fun onCleared() {
    super.onCleared()
    fastShareManager.stopDiscovery()
    fastShareManager.stopReceiver()
  }

  private companion object {
    const val TAG = "LifemateVM"
  }
}

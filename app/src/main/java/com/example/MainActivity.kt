package com.example

import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.firebase.CloudStorageRepository
import com.example.data.local.LocalFileVaultEngine
import com.example.data.local.LocalGuestStorageRepository
import com.example.data.model.CloudFileItem
import com.example.data.model.NearbyPeer
import com.example.data.model.StorageStats
import com.example.data.preferences.AppPreferences
import com.example.data.preferences.AppPreferencesStore
import com.example.data.preferences.FileSortOrder
import com.example.localization.LocalStrings
import com.example.localization.stringsFor
import com.example.share.QrCodeUtils
import com.example.share.ScannedQrPayload
import com.example.ui.screens.AnimatedSplashScreen
import com.example.ui.screens.AppLockScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CreateNoteDialog
import com.example.ui.screens.DuplicateFinderScreen
import com.example.ui.screens.FastShareAndLinksScreen
import com.example.ui.screens.FileDetailDialog
import com.example.ui.screens.FilesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InAppFileViewerDialog
import com.example.ui.screens.LanguageOnboardingScreen
import com.example.ui.screens.LargeFilesScreen
import com.example.ui.screens.LifemateBottomBar
import com.example.ui.screens.MoreFeaturesSheet
import com.example.ui.screens.NavRoutes
import com.example.ui.screens.NewFolderDialog
import com.example.ui.screens.NotificationsSheet
import com.example.ui.screens.PlusHubActionSheet
import com.example.ui.screens.PrivateVaultScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.QrPairSendDialog
import com.example.ui.screens.QrScannerDialog
import com.example.ui.screens.RecycleBinScreen
import com.example.ui.screens.ScannedShareLinkDialog
import com.example.ui.screens.StorageReportDialog
import com.example.ui.theme.LifemateCloudTheme
import com.example.ui.theme.LocalNeumorphicPalette
import com.example.ui.viewmodel.BannerFeedback
import com.example.ui.viewmodel.DashboardUiState
import com.example.ui.viewmodel.LifemateViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import java.io.File
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent { LifemateAppRoot() }
  }
}

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
  val listener = FirebaseAuth.AuthStateListener { auth -> trySend(auth.currentUser) }
  addAuthStateListener(listener)
  awaitClose { removeAuthStateListener(listener) }
}

@Composable
fun LifemateAppRoot() {
  val context = LocalContext.current
  val preferencesStore = remember(context) { AppPreferencesStore(context.applicationContext) }
  val prefs by preferencesStore.preferencesFlow.collectAsStateWithLifecycle(initialValue = AppPreferences())
  val scope = rememberCoroutineScope()

  val auth = Firebase.auth
  val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

  var showSplash by remember { mutableStateOf(true) }
  var draftOnboardingLang by remember(prefs.language) { mutableStateOf(prefs.language) }
  var isAppUnlocked by remember { mutableStateOf(false) }

  val activeLanguage = if (!prefs.hasCompletedLanguageOnboarding) draftOnboardingLang else prefs.language
  val strings = remember(activeLanguage) { stringsFor(activeLanguage) }

  CompositionLocalProvider(LocalStrings provides strings) {
    LifemateCloudTheme(
      appearanceMode = prefs.appearanceMode,
      fontScaleMultiplier = prefs.fontScaleMultiplier
    ) {
      when {
        showSplash -> {
          AnimatedSplashScreen(onFinished = { showSplash = false })
        }
        !prefs.hasCompletedLanguageOnboarding -> {
          LanguageOnboardingScreen(
            selectedLanguage = draftOnboardingLang,
            onSelectLanguage = { lang -> draftOnboardingLang = lang },
            onConfirmLanguage = { lang ->
              scope.launch { preferencesStore.completeLanguageOnboarding(lang) }
            }
          )
        }
        prefs.isPinLockEnabled && !isAppUnlocked -> {
          AppLockScreen(
            pinSalt = prefs.pinSalt,
            pinHash = prefs.pinHash,
            biometricEnabled = prefs.biometricEnabled,
            onUnlocked = { isAppUnlocked = true }
          )
        }
        currentUser != null -> {
          val user = currentUser!!
          key(user.uid) {
            LifemateWorkspace(
              user = user,
              isGuestMode = false,
              preferencesStore = preferencesStore,
              initialPrefs = prefs,
              onExitGuestMode = {}
            )
          }
        }
        prefs.isGuestMode -> {
          key("guest_local") {
            LifemateWorkspace(
              user = null,
              isGuestMode = true,
              preferencesStore = preferencesStore,
              initialPrefs = prefs,
              onExitGuestMode = { scope.launch { preferencesStore.setGuestMode(false) } }
            )
          }
        }
        else -> {
          AuthScreen(
            currentLanguage = prefs.language,
            onLanguageSelected = { lang -> scope.launch { preferencesStore.setLanguage(lang) } },
            onAuthSuccess = { scope.launch { preferencesStore.setGuestMode(false) } },
            onContinueAsGuest = { scope.launch { preferencesStore.setGuestMode(true) } }
          )
        }
      }
    }
  }
}

@Composable
private fun LifemateWorkspace(
  user: FirebaseUser?,
  isGuestMode: Boolean,
  preferencesStore: AppPreferencesStore,
  initialPrefs: AppPreferences,
  onExitGuestMode: () -> Unit
) {
  val context = LocalContext.current
  val appContext = context.applicationContext
  val vaultEngine = remember(appContext) { LocalFileVaultEngine(appContext) }
  val workspaceKey = user?.uid ?: "guest_local"

  val viewModel: LifemateViewModel =
    viewModel(
      key = workspaceKey,
      factory =
        viewModelFactory {
          initializer {
            val app = checkNotNull(this[APPLICATION_KEY])
            val repo =
              if (user != null) {
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                CloudStorageRepository(db)
              } else {
                LocalGuestStorageRepository(app.applicationContext)
              }
            LifemateViewModel(
              appContext = app.applicationContext,
              repository = repo,
              preferencesStore = preferencesStore,
              vaultEngine = vaultEngine,
              currentUserId = workspaceKey,
              isGuestMode = isGuestMode
            )
          }
        }
    )

  LaunchedEffect(workspaceKey) {
    viewModel.initializeUserWorkspace(
      displayName = user?.displayName.orEmpty(),
      email = user?.email.orEmpty(),
      photoUrl = user?.photoUrl?.toString(),
      prefs = initialPrefs
    )
  }

  val uiState by viewModel.dashboardState.collectAsStateWithLifecycle()
  val prefs by viewModel.preferences.collectAsStateWithLifecycle()
  val selectedCategory by viewModel.selectedCategoryFilter.collectAsStateWithLifecycle()
  val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
  val currentFolderPath by viewModel.currentFolderPath.collectAsStateWithLifecycle()
  val selectedFileIds by viewModel.selectedFileIds.collectAsStateWithLifecycle()
  val clipboard by viewModel.clipboard.collectAsStateWithLifecycle()
  val privateVaultEntries by viewModel.privateVaultEntries.collectAsStateWithLifecycle()
  val cacheSizeBytes by viewModel.cacheSizeBytes.collectAsStateWithLifecycle()
  val banner by viewModel.bannerFeedback.collectAsStateWithLifecycle()
  val transfers by viewModel.transfers.collectAsStateWithLifecycle()
  val nearbyPeers by viewModel.nearbyPeers.collectAsStateWithLifecycle()
  val isScanningPeers by viewModel.isScanningPeers.collectAsStateWithLifecycle()
  val receiverPairingUri by viewModel.receiverPairingUri.collectAsStateWithLifecycle()
  val receiverPort by viewModel.receiverPort.collectAsStateWithLifecycle()

  val palette = LocalNeumorphicPalette.current
  val strings = LocalStrings.current
  val scope = rememberCoroutineScope()
  val navController = rememberNavController()
  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = backStackEntry?.destination?.route ?: NavRoutes.HOME
  val snackbarHostState = remember { SnackbarHostState() }

  var showPlusHubSheet by remember { mutableStateOf(false) }
  var showNotificationsSheet by remember { mutableStateOf(false) }
  var showMoreSheet by remember { mutableStateOf(false) }
  var showNewFolderDialog by remember { mutableStateOf(false) }
  var showCreateNoteDialog by remember { mutableStateOf(false) }
  var showQrScanner by remember { mutableStateOf(false) }
  var showAnalyticsDialog by remember { mutableStateOf(false) }

  var inspectedFile by remember { mutableStateOf<CloudFileItem?>(null) }
  var previewFile by remember { mutableStateOf<CloudFileItem?>(null) }
  var tempDecryptedPreviewFile by remember { mutableStateOf<File?>(null) }
  var pendingExportFile by remember { mutableStateOf<CloudFileItem?>(null) }
  var qrMatchedPeer by remember { mutableStateOf<NearbyPeer?>(null) }
  var qrShareToken by remember { mutableStateOf<String?>(null) }

  val exportFileLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { destUri ->
      val target = pendingExportFile
      pendingExportFile = null
      if (destUri != null && target != null) {
        viewModel.exportOfflineCopy(target, destUri)
      }
    }

  LaunchedEffect(banner) {
    val msg =
      when (banner) {
        BannerFeedback.NONE -> null
        BannerFeedback.UPLOAD_SUCCESS -> strings.uploadSuccessMsg
        BannerFeedback.FOLDER_IMPORTED -> strings.folderImportedMsg
        BannerFeedback.QUOTA_EXCEEDED -> strings.quotaExceededMsg
        BannerFeedback.FOLDER_CREATED -> strings.folderCreatedMsg
        BannerFeedback.NOTE_SAVED -> strings.noteSavedMsg
        BannerFeedback.ZIP_CREATED -> strings.zipCreatedMsg
        BannerFeedback.ZIP_EXTRACTED -> strings.zipExtractedMsg
        BannerFeedback.PASTED_SUCCESS -> strings.pastedSuccessMsg
        BannerFeedback.EXPORTED_SUCCESS -> strings.exportedSuccessMsg
        BannerFeedback.MOVED_TO_VAULT -> strings.movedToVaultMsg
        BannerFeedback.CACHE_CLEARED -> strings.cacheClearedMsg
        BannerFeedback.BACKUP_EXPORTED -> strings.backupExportedMsg
        BannerFeedback.BACKUP_RESTORED -> strings.backupRestoredMsg
        BannerFeedback.LINK_COPIED -> strings.linkCopiedMsg
        BannerFeedback.GENERIC_ERROR -> strings.errorGeneric
      }
    if (msg != null) {
      snackbarHostState.showSnackbar(msg)
      viewModel.clearBanner()
    }
  }

  val secondaryRoutes =
    setOf(NavRoutes.RECYCLE_BIN, NavRoutes.PRIVATE_VAULT, NavRoutes.DUPLICATES, NavRoutes.LARGE_FILES)

  Scaffold(
    containerColor = palette.background,
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    bottomBar = {
      if (currentRoute !in secondaryRoutes) {
        LifemateBottomBar(
          currentRoute = currentRoute,
          onNavigateHome = {
            navController.navigate(NavRoutes.HOME) {
              popUpTo(NavRoutes.HOME) { inclusive = true }
              launchSingleTop = true
            }
          },
          onNavigateFiles = {
            navController.navigate(NavRoutes.FILES) {
              popUpTo(NavRoutes.HOME)
              launchSingleTop = true
            }
          },
          onOpenUpload = { showPlusHubSheet = true },
          onNavigateShare = {
            navController.navigate(NavRoutes.SHARE) {
              popUpTo(NavRoutes.HOME)
              launchSingleTop = true
            }
          },
          onNavigateProfile = {
            navController.navigate(NavRoutes.PROFILE) {
              popUpTo(NavRoutes.HOME)
              launchSingleTop = true
            }
          }
        )
      }
    }
  ) { _ ->
    Box(modifier = Modifier.fillMaxSize().background(palette.background).statusBarsPadding()) {
      val ready = uiState as? DashboardUiState.Ready
      val activeFiles = ready?.activeFiles.orEmpty()

      NavHost(navController = navController, startDestination = NavRoutes.HOME) {
        composable(NavRoutes.HOME) {
          HomeScreen(
            uiState = uiState,
            language = prefs.language,
            searchQuery = searchQuery,
            activeTransfers = transfers,
            hasUnreadActivity = ready?.activityEvents?.isNotEmpty() == true && prefs.notificationsEnabled,
            onSearchQueryChange = viewModel::setSearchQuery,
            onOpenSearchInFiles = {
              navController.navigate(NavRoutes.FILES) {
                popUpTo(NavRoutes.HOME)
                launchSingleTop = true
              }
            },
            onOpenNotifications = { showNotificationsSheet = true },
            onOpenProfile = {
              navController.navigate(NavRoutes.PROFILE) {
                popUpTo(NavRoutes.HOME)
                launchSingleTop = true
              }
            },
            onOpenUpload = { showPlusHubSheet = true },
            onOpenCategory = { cat ->
              viewModel.setCategoryFilter(cat)
              navController.navigate(NavRoutes.FILES) {
                popUpTo(NavRoutes.HOME)
                launchSingleTop = true
              }
            },
            onOpenMore = { showMoreSheet = true },
            onOpenFastShare = {
              navController.navigate(NavRoutes.SHARE) {
                popUpTo(NavRoutes.HOME)
                launchSingleTop = true
              }
            },
            onToggleFavorite = viewModel::toggleFavorite,
            onSelectFile = { file ->
              if (file.isFolder) {
                val targetPath =
                  if (file.folderPath == "/") "/${file.name}"
                  else "${file.folderPath.trimEnd('/')}/${file.name}"
                viewModel.openFolder(targetPath)
                viewModel.setCategoryFilter(null)
                navController.navigate(NavRoutes.FILES) {
                  popUpTo(NavRoutes.HOME)
                  launchSingleTop = true
                }
              } else {
                inspectedFile = file
              }
            },
            onRetry = {
              viewModel.initializeUserWorkspace(
                displayName = user?.displayName.orEmpty(),
                email = user?.email.orEmpty(),
                photoUrl = user?.photoUrl?.toString(),
                prefs = prefs
              )
            }
          )
        }

        composable(NavRoutes.FILES) {
          FilesScreen(
            files = activeFiles,
            selectedCategory = selectedCategory,
            searchQuery = searchQuery,
            currentFolderPath = currentFolderPath,
            isGridView = prefs.defaultGridView,
            sortOrder = prefs.sortOrder,
            showHiddenFiles = prefs.showHiddenFiles,
            selectedFileIds = selectedFileIds,
            clipboard = clipboard,
            language = prefs.language,
            onSelectCategory = viewModel::setCategoryFilter,
            onSearchChange = viewModel::setSearchQuery,
            onNavigateUp = viewModel::navigateUpFolder,
            onOpenFolder = { folder ->
              val nextPath =
                if (folder.folderPath == "/") "/${folder.name}"
                else "${folder.folderPath.trimEnd('/')}/${folder.name}"
              viewModel.openFolder(nextPath)
            },
            onToggleGridView = {
              scope.launch { preferencesStore.setDefaultGridView(!prefs.defaultGridView) }
            },
            onCycleSortOrder = {
              val nextOrder =
                when (prefs.sortOrder) {
                  FileSortOrder.DATE_DESC -> FileSortOrder.NAME_ASC
                  FileSortOrder.NAME_ASC -> FileSortOrder.SIZE_DESC
                  FileSortOrder.SIZE_DESC -> FileSortOrder.DATE_DESC
                }
              scope.launch { preferencesStore.setSortOrder(nextOrder) }
            },
            onToggleSelect = viewModel::toggleFileSelection,
            onClearSelection = viewModel::clearSelection,
            onCopySelected = { viewModel.copySelectedToClipboard(activeFiles) },
            onCutSelected = { viewModel.cutSelectedToClipboard(activeFiles) },
            onPasteHere = viewModel::pasteClipboardHere,
            onCompressSelected = { zipName -> viewModel.compressSelectedToZip(activeFiles, zipName) },
            onNewFolderClick = { showNewFolderDialog = true },
            onOpenRecycleBin = { navController.navigate(NavRoutes.RECYCLE_BIN) },
            onOpenUpload = { showPlusHubSheet = true },
            onToggleFavorite = viewModel::toggleFavorite,
            onPreviewFile = { previewFile = it },
            onInspectFile = { inspectedFile = it }
          )
        }

        composable(NavRoutes.SHARE) {
          FastShareAndLinksScreen(
            deviceName = prefs.deviceName,
            activeFiles = activeFiles,
            transfers = transfers,
            nearbyPeers = nearbyPeers,
            isScanningPeers = isScanningPeers,
            receiverPairingUri = receiverPairingUri,
            receiverPort = receiverPort,
            myShares = ready?.shares.orEmpty(),
            language = prefs.language,
            onStartDiscovery = { viewModel.fastShareManager.startDiscovery() },
            onStopDiscovery = { viewModel.fastShareManager.stopDiscovery() },
            onStartReceiver = { viewModel.fastShareManager.startReceiver(prefs.deviceName) },
            onStopReceiver = { viewModel.fastShareManager.stopReceiver() },
            onSendFilesToPeer = viewModel::sendFilesFastShare,
            onPauseTransfer = viewModel.fastShareManager::pauseTransfer,
            onResumeTransfer = viewModel.fastShareManager::resumeTransfer,
            onRetryTransfer = viewModel.fastShareManager::retryTransfer,
            onCancelTransfer = viewModel.fastShareManager::cancelTransfer,
            onOpenQrScanner = { showQrScanner = true },
            onCreateCloudShare = viewModel::createCloudShareLink,
            onRevokeShare = viewModel::revokeShare,
            onLookupShareToken = viewModel::lookupShareLink,
            onCopySuccess = { viewModel.notifyBanner(BannerFeedback.LINK_COPIED) }
          )
        }

        composable(NavRoutes.PROFILE) {
          val offlineCount = activeFiles.count { !it.isFolder && !it.localUri.isNullOrBlank() }
          ProfileSettingsScreen(
            profile = ready?.profile,
            stats = ready?.stats ?: StorageStats(),
            sessions = ready?.sessions.orEmpty(),
            offlineBackedCount = offlineCount,
            cacheSizeBytes = cacheSizeBytes,
            isGuestMode = isGuestMode,
            preferences = prefs,
            onLanguageChange = viewModel::setLanguage,
            onAppearanceChange = viewModel::setAppearanceMode,
            onUpdateDeviceName = { name -> scope.launch { preferencesStore.setDeviceName(name) } },
            onUpdateCustomEndpoint = { ep -> scope.launch { preferencesStore.setCustomCloudEndpoint(ep) } },
            onSetAutoBackup = { enabled -> scope.launch { preferencesStore.setAutoBackupEnabled(enabled) } },
            onSetWifiOnly = { enabled -> scope.launch { preferencesStore.setWifiOnlyBackup(enabled) } },
            onSetNotifications = { enabled -> scope.launch { preferencesStore.setNotificationsEnabled(enabled) } },
            onSetDefaultGrid = { enabled -> scope.launch { preferencesStore.setDefaultGridView(enabled) } },
            onSetShowHidden = { enabled -> scope.launch { preferencesStore.setShowHiddenFiles(enabled) } },
            onSetFontScale = { scale -> scope.launch { preferencesStore.setFontScaleMultiplier(scale) } },
            onSavePin = { hash, salt -> scope.launch { preferencesStore.setPinCredentials(hash, salt) } },
            onDisablePin = { scope.launch { preferencesStore.setPinCredentials(null, null) } },
            onSetBiometric = { enabled -> scope.launch { preferencesStore.setBiometricEnabled(enabled) } },
            onClearCache = viewModel::clearCache,
            onExportBackupUri = viewModel::exportWorkspaceBackup,
            onRestoreBackupUri = viewModel::restoreWorkspaceBackup,
            onOpenPrivateVault = { navController.navigate(NavRoutes.PRIVATE_VAULT) },
            onOpenFilesTab = {
              navController.navigate(NavRoutes.FILES) {
                popUpTo(NavRoutes.HOME)
                launchSingleTop = true
              }
            },
            onDeleteAccount = {
              viewModel.deleteAccountAndData { onExitGuestMode() }
            },
            onExitGuestMode = onExitGuestMode,
            onSignedOut = {}
          )
        }

        composable(NavRoutes.RECYCLE_BIN) {
          RecycleBinScreen(
            trashedFiles = ready?.trashedFiles.orEmpty(),
            language = prefs.language,
            onBack = { navController.popBackStack() },
            onRestore = viewModel::restoreFromTrash,
            onDeleteForever = viewModel::deletePermanently
          )
        }

        composable(NavRoutes.PRIVATE_VAULT) {
          PrivateVaultScreen(
            entries = privateVaultEntries,
            language = prefs.language,
            onBack = { navController.popBackStack() },
            onPreviewVaultEntry = { entry ->
              scope.launch {
                val decrypted = vaultEngine.decryptPrivateVaultToTemp(entry)
                if (decrypted != null) {
                  tempDecryptedPreviewFile = decrypted
                  previewFile =
                    CloudFileItem(
                      id = entry.id,
                      name = entry.originalName,
                      mimeType = entry.mimeType,
                      sizeBytes = entry.originalSizeBytes,
                      localUri = decrypted.absolutePath
                    )
                } else {
                  viewModel.notifyBanner(BannerFeedback.GENERIC_ERROR)
                }
              }
            },
            onDeleteEntry = viewModel::deletePrivateVaultEntry
          )
        }

        composable(NavRoutes.DUPLICATES) {
          DuplicateFinderScreen(
            files = activeFiles,
            language = prefs.language,
            onBack = { navController.popBackStack() },
            onMoveToTrash = viewModel::moveToTrash
          )
        }

        composable(NavRoutes.LARGE_FILES) {
          LargeFilesScreen(
            files = activeFiles,
            language = prefs.language,
            onBack = { navController.popBackStack() },
            onSelectFile = { previewFile = it }
          )
        }
      }
    }
  }

  if (showPlusHubSheet) {
    PlusHubActionSheet(
      onDismiss = { showPlusHubSheet = false },
      onPickUris = viewModel::importPickedUris,
      onPickFolderTree = viewModel::importFolderTree,
      onOpenNewFolder = { showNewFolderDialog = true },
      onOpenQrScanner = { showQrScanner = true },
      onOpenFastShare = {
        navController.navigate(NavRoutes.SHARE) {
          popUpTo(NavRoutes.HOME)
          launchSingleTop = true
        }
      },
      onOpenCreateNote = { showCreateNoteDialog = true }
    )
  }

  if (showNotificationsSheet) {
    NotificationsSheet(
      events = (uiState as? DashboardUiState.Ready)?.activityEvents.orEmpty(),
      onDismiss = { showNotificationsSheet = false }
    )
  }

  if (showMoreSheet) {
    MoreFeaturesSheet(
      onDismiss = { showMoreSheet = false },
      onOpenRecycleBin = { navController.navigate(NavRoutes.RECYCLE_BIN) },
      onOpenPrivateVault = { navController.navigate(NavRoutes.PRIVATE_VAULT) },
      onOpenDuplicates = { navController.navigate(NavRoutes.DUPLICATES) },
      onOpenLargeFiles = { navController.navigate(NavRoutes.LARGE_FILES) },
      onOpenAnalyticsReport = { showAnalyticsDialog = true }
    )
  }

  if (showNewFolderDialog) {
    NewFolderDialog(onDismiss = { showNewFolderDialog = false }, onCreate = viewModel::createFolder)
  }

  if (showCreateNoteDialog) {
    CreateNoteDialog(onDismiss = { showCreateNoteDialog = false }, onSaveNote = viewModel::createTextNote)
  }

  if (showAnalyticsDialog) {
    StorageReportDialog(
      stats = (uiState as? DashboardUiState.Ready)?.stats ?: StorageStats(),
      language = prefs.language,
      onDismiss = { showAnalyticsDialog = false }
    )
  }

  inspectedFile?.let { file ->
    FileDetailDialog(
      file = file,
      language = prefs.language,
      onDismiss = { inspectedFile = null },
      onOpenPreview = { previewFile = it },
      onExportOffline = { target ->
        pendingExportFile = target
        exportFileLauncher.launch(target.name)
      },
      onToggleFavorite = viewModel::toggleFavorite,
      onToggleHidden = viewModel::toggleHidden,
      onMoveToVault = viewModel::moveToPrivateVault,
      onExtractZip = viewModel::extractZipFile,
      onRename = viewModel::renameFile,
      onMoveToTrash = viewModel::moveToTrash
    )
  }

  previewFile?.let { file ->
    InAppFileViewerDialog(
      file = file,
      vaultEngine = vaultEngine,
      language = prefs.language,
      onExportOffline = { target ->
        pendingExportFile = target
        exportFileLauncher.launch(target.name)
      },
      onDismiss = {
        previewFile = null
        if (pendingExportFile == null) {
          tempDecryptedPreviewFile?.delete()
          tempDecryptedPreviewFile = null
        }
      }
    )
  }

  if (showQrScanner) {
    QrScannerDialog(
      onQrScanned = { raw ->
        showQrScanner = false
        when (val parsed = QrCodeUtils.parseQrPayload(raw)) {
          is ScannedQrPayload.FastSharePair -> {
            qrMatchedPeer = NearbyPeer("QR-${parsed.token}", parsed.deviceName, parsed.host, parsed.port)
          }
          is ScannedQrPayload.ShareLink -> {
            qrShareToken = parsed.token
          }
          is ScannedQrPayload.RawText -> {
            viewModel.setSearchQuery(parsed.text)
            navController.navigate(NavRoutes.FILES) {
              popUpTo(NavRoutes.HOME)
              launchSingleTop = true
            }
          }
        }
      },
      onDismiss = { showQrScanner = false }
    )
  }

  qrMatchedPeer?.let { peer ->
    val sendable = ((uiState as? DashboardUiState.Ready)?.activeFiles.orEmpty()).filter { !it.isFolder && !it.localUri.isNullOrBlank() }
    QrPairSendDialog(
      peerName = peer.deviceName,
      sendableFiles = sendable,
      onSendSelected = { chosen ->
        viewModel.sendFilesFastShare(peer, chosen)
        navController.navigate(NavRoutes.SHARE) {
          popUpTo(NavRoutes.HOME)
          launchSingleTop = true
        }
      },
      onDismiss = { qrMatchedPeer = null }
    )
  }

  qrShareToken?.let { token ->
    ScannedShareLinkDialog(
      token = token,
      language = prefs.language,
      onLookup = viewModel::lookupShareLink,
      onDismiss = { qrShareToken = null }
    )
  }
}

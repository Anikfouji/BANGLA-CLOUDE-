package com.example.localization

import androidx.compose.runtime.staticCompositionLocalOf
import java.util.Locale

interface AppStrings {
  // Identity & Splash & Onboarding
  val appName: String
  val tagline: String
  val createdByCredit: String
  val welcomeHeadline: String
  val welcomeSubtitle: String
  val onboardingWelcomeTitle: String
  val onboardingWelcomeSubtitle: String
  val onboardingSelectLangPrompt: String
  val continueAction: String

  // Auth & Guest
  val signInWithGoogle: String
  val signingIn: String
  val signInCancelled: String
  val signInSecurityNote: String
  val continueWithoutSignIn: String
  val guestModeBadge: String
  val guestModeSyncTitle: String
  val guestModeSyncDesc: String
  val exitGuestMode: String

  // Bottom Navigation
  val navHome: String
  val navFiles: String
  val navUpload: String
  val navShare: String
  val navProfile: String

  // Storage & Categories
  val storageOverview: String
  val freePlanBadge: String
  val premiumPlanBadge: String
  val usedLabel: String
  val availableLabel: String
  val totalLabel: String
  val vaultUsedLabel: String
  val deviceTotalLabel: String
  val ofTotalFormat: String
  val backupSynced: String
  val shortcutUpload: String
  val shortcutPhotos: String
  val shortcutVideos: String
  val shortcutDocuments: String
  val shortcutAudio: String
  val shortcutApk: String
  val shortcutArchive: String
  val shortcutMore: String
  val otherCategoryLabel: String
  val analyticsBreakdownTitle: String

  // Home Sections
  val quickAccessTitle: String
  val quickAccessEmpty: String
  val recentUploadsTitle: String
  val recentFilesTitle: String
  val recentFilesEmptyTitle: String
  val recentFilesEmptySubtitle: String
  val activeTransfersTitle: String
  val uploadFirstFile: String
  val seeAll: String
  val itemsCountSuffix: String

  // Central '+' Hub (6 Actions)
  val plusHubTitle: String
  val plusHubSubtitle: String
  val actionUploadFile: String
  val actionUploadFileDesc: String
  val actionUploadFolder: String
  val actionUploadFolderDesc: String
  val actionCreateFolder: String
  val actionCreateFolderDesc: String
  val actionScanQr: String
  val actionScanQrDesc: String
  val actionShareFile: String
  val actionShareFileDesc: String
  val actionCreateNote: String
  val actionCreateNoteDesc: String

  // File Manager & Operations
  val allFilesFilter: String
  val searchFilesPlaceholder: String
  val newFolder: String
  val folderNameLabel: String
  val noteTitleLabel: String
  val noteBodyLabel: String
  val saveNoteAction: String
  val createAction: String
  val cancelAction: String
  val renameAction: String
  val favoriteAction: String
  val unfavoriteAction: String
  val moveToTrashAction: String
  val restoreAction: String
  val deleteForeverAction: String
  val recycleBinTitle: String
  val recycleBinEmpty: String
  val openPreviewAction: String
  val exportOfflineAction: String
  val copyAction: String
  val cutAction: String
  val pasteHereAction: String
  val moveToFolderAction: String
  val compressZipAction: String
  val extractZipAction: String
  val moveToVaultAction: String
  val toggleHiddenAction: String
  val hiddenFolderTag: String
  val selectedCountSuffix: String
  val clearSelectionAction: String
  val sortByDate: String
  val sortByName: String
  val sortBySize: String
  val gridViewLabel: String
  val listViewLabel: String
  val toolsDuplicatesTitle: String
  val toolsLargeFilesTitle: String
  val noDuplicatesFound: String
  val noLargeFilesFound: String
  val rootFolderLabel: String
  val currentFolderLabel: String

  // Upload Pickers & Feedback
  val uploadSheetTitle: String
  val uploadSheetSubtitle: String
  val pickPhotosVideos: String
  val pickPhotosVideosDesc: String
  val pickDocumentsAudio: String
  val pickDocumentsAudioDesc: String
  val uploadSuccessMsg: String
  val folderImportedMsg: String
  val quotaExceededMsg: String
  val folderCreatedMsg: String
  val noteSavedMsg: String
  val zipCreatedMsg: String
  val zipExtractedMsg: String
  val pastedSuccessMsg: String
  val exportedSuccessMsg: String
  val movedToVaultMsg: String

  // Fast Share & Smart QR Sharing
  val shareTitle: String
  val fastShareTitle: String
  val fastShareSubtitle: String
  val sendFilesAction: String
  val receiveFilesAction: String
  val scanQrAction: String
  val sharedByMe: String
  val sharedWithMe: String
  val transferHistoryTitle: String
  val nearbyDevicesTitle: String
  val scanningPeersLabel: String
  val noPeersFoundLabel: String
  val waitingForSenderLabel: String
  val receiverReadyPortLabel: String
  val stopReceiverAction: String
  val showMyQrAction: String
  val connectViaQrHint: String
  val transferSpeedLabel: String
  val etaLabel: String
  val pauseAction: String
  val resumeAction: String
  val retryTransferAction: String
  val transferCompletedStatus: String
  val transferFailedStatus: String
  val transferPausedStatus: String
  val transferInProgressStatus: String
  val generateShareQrAction: String
  val copyLinkAction: String
  val linkCopiedMsg: String
  val expiryLabel: String
  val expiry1Hour: String
  val expiry24Hours: String
  val expiry7Days: String
  val expiryNever: String
  val sharePasswordHint: String
  val allowDownloadLabel: String
  val revokeLinkAction: String
  val shareRevokedStatus: String
  val enterShareCodePrompt: String
  val openSharedItemAction: String
  val wrongPasswordMsg: String
  val linkExpiredOrRevokedMsg: String
  val cameraPermissionTitle: String
  val cameraPermissionBody: String
  val grantCameraPermission: String

  // Media & Document Viewers
  val viewerUnsupportedMsg: String
  val pdfPageFormat: String
  val apkPackageLabel: String
  val apkVersionLabel: String
  val apkInfoNotice: String

  // Security, Vault, App Lock
  val appLockTitle: String
  val enterPinPrompt: String
  val setupPinTitle: String
  val confirmPinTitle: String
  val pinMismatchError: String
  val wrongPinError: String
  val useBiometricAction: String
  val disablePinAction: String
  val privateVaultTitle: String
  val privateVaultSubtitle: String
  val privateVaultEmpty: String
  val decryptExportAction: String
  val unlockWithPinOrBio: String

  // Notifications & Profile & 23 Settings
  val notificationsTitle: String
  val notificationsEmpty: String
  val profileTitle: String
  val accountIdLabel: String
  val memberSinceLabel: String
  val storagePlanLabel: String
  val settingsTitle: String
  val languageSectionTitle: String
  val appearanceSectionTitle: String
  val appearanceLight: String
  val appearanceDark: String
  val appearanceSystem: String
  val securitySectionTitle: String
  val googleAccountProtected: String
  val signOutAction: String
  val signOutConfirmTitle: String
  val signOutConfirmBody: String
  val aboutAppTitle: String
  val aboutAppBody: String
  val moreFeaturesTitle: String
  val moreFeaturesSubtitle: String
  val featureVault: String
  val featureBackup: String
  val featureAnalytics: String
  val featureRecycleBin: String
  val featureDuplicates: String
  val featureLargeFiles: String

  // 23 Settings Specific Labels
  val settingAccountInfo: String
  val settingCloudStorage: String
  val settingCustomEndpointHint: String
  val settingBackupSync: String
  val settingAutoBackupToggle: String
  val settingWifiOnlyToggle: String
  val settingFastShareDeviceName: String
  val settingFileManagerPrefs: String
  val settingDefaultGridToggle: String
  val settingShowHiddenToggle: String
  val settingPinLock: String
  val settingBiometricLock: String
  val settingNotificationsToggle: String
  val settingCacheManagement: String
  val clearCacheAction: String
  val cacheClearedMsg: String
  val settingStorageReports: String
  val settingConnectedDevices: String
  val settingOfflineAccess: String
  val settingDataUsage: String
  val settingBackupRestore: String
  val exportBackupAction: String
  val restoreBackupAction: String
  val backupExportedMsg: String
  val backupRestoredMsg: String
  val settingAccessibility: String
  val textSizeScaleLabel: String
  val settingHelpSupport: String
  val helpSupportBody: String
  val settingTerms: String
  val termsBody: String
  val settingPrivacyPolicy: String
  val privacyPolicyBody: String
  val settingAppVersion: String
  val settingAboutDeveloper: String
  val aboutDeveloperBody: String
  val settingDeleteAccount: String
  val deleteAccountConfirmTitle: String
  val deleteAccountConfirmBody: String
  val deleteAccountAction: String

  // General
  val loadingLabel: String
  val retryAction: String
  val errorGeneric: String
  val fileSizeLabel: String
  val fileTypeLabel: String
  val fileDateLabel: String
  val fileDetailsTitle: String
  val closeAction: String
  val confirmAction: String
  val saveAction: String
  val enabledLabel: String
  val disabledLabel: String
}

val LocalStrings = staticCompositionLocalOf { bengaliStrings() }

fun stringsFor(language: AppLanguage): AppStrings =
  when (language) {
    AppLanguage.BENGALI -> bengaliStrings()
    AppLanguage.ENGLISH -> englishStrings()
    AppLanguage.HINDI -> hindiStrings()
  }

fun formatBytes(bytes: Long, language: AppLanguage): String {
  val safeBytes = bytes.coerceAtLeast(0L)
  val kb = 1024.0
  val mb = kb * 1024.0
  val gb = mb * 1024.0
  val locale =
    when (language) {
      AppLanguage.BENGALI -> Locale.forLanguageTag("bn-BD")
      AppLanguage.HINDI -> Locale.forLanguageTag("hi-IN")
      AppLanguage.ENGLISH -> Locale.US
    }
  return when {
    safeBytes >= gb -> String.format(locale, "%.2f GB", safeBytes / gb)
    safeBytes >= mb -> String.format(locale, "%.1f MB", safeBytes / mb)
    safeBytes >= kb -> String.format(locale, "%.0f KB", safeBytes / kb)
    else -> "$safeBytes B"
  }
}

fun formatSpeed(bytesPerSec: Long, language: AppLanguage): String {
  if (bytesPerSec <= 0L) return "0 KB/s"
  return "${formatBytes(bytesPerSec, language)}/s"
}

fun formatEta(seconds: Long): String {
  if (seconds <= 0L) return "—"
  val mins = seconds / 60
  val secs = seconds % 60
  return if (mins > 0) "${mins}m ${secs}s" else "${secs}s"
}

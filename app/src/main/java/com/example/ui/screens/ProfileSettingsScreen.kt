package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.EnhancedEncryption
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.fragment.app.FragmentActivity
import coil.compose.AsyncImage
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOutFromLifemate
import com.example.data.model.DeviceSessionRecord
import com.example.data.model.StorageStats
import com.example.data.model.UserProfile
import com.example.data.preferences.AppPreferences
import com.example.data.preferences.AppearanceMode
import com.example.localization.AppLanguage
import com.example.localization.LocalStrings
import com.example.localization.formatBytes
import com.example.ui.theme.LocalNeumorphicPalette
import com.example.ui.theme.NeumorphicCard
import com.example.ui.theme.NeumorphicPrimaryButton
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusCoral
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusViolet
import com.example.ui.theme.neumorphicInset
import com.example.ui.theme.neumorphicRaised
import java.text.DateFormat
import java.util.Date

private enum class ActiveSettingsDialog {
  NONE,
  ACCOUNT_INFO,
  CLOUD_STORAGE,
  FAST_SHARE_NAME,
  STORAGE_REPORT,
  CONNECTED_DEVICES,
  PIN_SETUP,
  HELP_SUPPORT,
  TERMS,
  PRIVACY_POLICY,
  ABOUT_DEVELOPER,
  SIGN_OUT,
  DELETE_ACCOUNT
}

@Composable
fun ProfileSettingsScreen(
  profile: UserProfile?,
  stats: StorageStats,
  sessions: List<DeviceSessionRecord>,
  offlineBackedCount: Int,
  cacheSizeBytes: Long,
  isGuestMode: Boolean,
  preferences: AppPreferences,
  onLanguageChange: (AppLanguage) -> Unit,
  onAppearanceChange: (AppearanceMode) -> Unit,
  onUpdateDeviceName: (String) -> Unit,
  onUpdateCustomEndpoint: (String) -> Unit,
  onSetAutoBackup: (Boolean) -> Unit,
  onSetWifiOnly: (Boolean) -> Unit,
  onSetNotifications: (Boolean) -> Unit,
  onSetDefaultGrid: (Boolean) -> Unit,
  onSetShowHidden: (Boolean) -> Unit,
  onSetFontScale: (Float) -> Unit,
  onSavePin: (hash: String, salt: String) -> Unit,
  onDisablePin: () -> Unit,
  onSetBiometric: (Boolean) -> Unit,
  onClearCache: () -> Unit,
  onExportBackupUri: (Uri) -> Unit,
  onRestoreBackupUri: (Uri) -> Unit,
  onOpenPrivateVault: () -> Unit,
  onOpenFilesTab: () -> Unit,
  onDeleteAccount: () -> Unit,
  onExitGuestMode: () -> Unit,
  onSignedOut: () -> Unit
) {
  val palette = LocalNeumorphicPalette.current
  val strings = LocalStrings.current
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  var activeDialog by remember { mutableStateOf(ActiveSettingsDialog.NONE) }

  val exportBackupLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
      if (uri != null) onExportBackupUri(uri)
    }
  val restoreBackupLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) onRestoreBackupUri(uri)
    }

  Box(modifier = Modifier.fillMaxSize().background(palette.background), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 680.dp).fillMaxSize(),
      contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 112.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
      item {
        Text(strings.profileTitle, style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
      }

      // Account Identity Card
      item {
        AccountIdentityCard(
          profile = profile,
          stats = stats,
          isGuestMode = isGuestMode,
          currentLanguage = preferences.language,
          onGoogleSignIn = { onError ->
            onGoogleSignInClicked(
              context = context,
              credentialManager = credentialManager,
              onAuthSuccess = {},
              onAuthError = onError,
              scope = scope,
              onAuthCancelled = { onError(strings.signInCancelled) }
            )
          }
        )
      }

      item {
        Text(strings.settingsTitle, style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
      }

      // Language & Theme & Accessibility
      item {
        NeumorphicCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
          Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            SectionRowHeader(Icons.Rounded.Language, strings.languageSectionTitle)
            LanguageSegmentedRow(currentLanguage = preferences.language, onLanguageChange = onLanguageChange)

            SectionRowHeader(Icons.Rounded.LightMode, strings.appearanceSectionTitle)
            AppearanceSegmentedRow(currentAppearance = preferences.appearanceMode, onAppearanceChange = onAppearanceChange)

            SectionRowHeader(Icons.Rounded.FormatSize, strings.settingAccessibility)
            FontScaleSelectorRow(currentScale = preferences.fontScaleMultiplier, onSelectScale = onSetFontScale)

            SettingsToggleRow(
              icon = Icons.Rounded.Notifications,
              iconTint = palette.primaryBlue,
              title = strings.settingNotificationsToggle,
              checked = preferences.notificationsEnabled,
              onCheckedChange = onSetNotifications
            )
          }
        }
      }

      // Storage, Cloud, Backup, File Manager & Cache
      item {
        NeumorphicCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SettingsActionRow(Icons.Rounded.AccountCircle, palette.primaryBlue, strings.settingAccountInfo, onClick = { activeDialog = ActiveSettingsDialog.ACCOUNT_INFO })
            SettingsActionRow(Icons.Rounded.CloudQueue, palette.primaryBlue, strings.settingCloudStorage, subtitle = preferences.customCloudEndpoint.ifBlank { strings.freePlanBadge }, onClick = { activeDialog = ActiveSettingsDialog.CLOUD_STORAGE })
            SettingsToggleRow(Icons.Rounded.Sync, StatusEmerald, strings.settingAutoBackupToggle, preferences.autoBackupEnabled, onSetAutoBackup)
            SettingsToggleRow(Icons.Rounded.Wifi, palette.skyAccent, "${strings.settingDataUsage} (${strings.settingWifiOnlyToggle})", preferences.wifiOnlyBackup, onSetWifiOnly)
            SettingsActionRow(Icons.Rounded.Backup, StatusEmerald, strings.exportBackupAction, onClick = { exportBackupLauncher.launch("lifemate_backup_${System.currentTimeMillis() / 1000}.json") })
            SettingsActionRow(Icons.Rounded.FolderCopy, palette.primaryBlue, strings.restoreBackupAction, onClick = { restoreBackupLauncher.launch(arrayOf("application/json", "*/*")) })
            SettingsActionRow(Icons.Rounded.Share, StatusAmber, strings.settingFastShareDeviceName, subtitle = preferences.deviceName, onClick = { activeDialog = ActiveSettingsDialog.FAST_SHARE_NAME })
            SettingsToggleRow(Icons.Rounded.GridView, palette.primaryBlue, strings.settingDefaultGridToggle, preferences.defaultGridView, onSetDefaultGrid)
            SettingsToggleRow(Icons.Rounded.VisibilityOff, StatusAmber, strings.settingShowHiddenToggle, preferences.showHiddenFiles, onSetShowHidden)
            SettingsActionRow(Icons.Rounded.Analytics, StatusViolet, strings.settingStorageReports, onClick = { activeDialog = ActiveSettingsDialog.STORAGE_REPORT })
            SettingsActionRow(Icons.Rounded.OfflinePin, StatusEmerald, strings.settingOfflineAccess, subtitle = "$offlineBackedCount ${strings.itemsCountSuffix}", onClick = onOpenFilesTab)
            SettingsActionRow(Icons.Rounded.CleaningServices, StatusCoral, strings.settingCacheManagement, subtitle = formatBytes(cacheSizeBytes, preferences.language), onClick = onClearCache)
          }
        }
      }

      // Security, Private Vault & Connected Devices
      item {
        NeumorphicCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(strings.securitySectionTitle, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
            SettingsActionRow(Icons.Rounded.EnhancedEncryption, StatusViolet, strings.privateVaultTitle, subtitle = strings.privateVaultSubtitle, onClick = onOpenPrivateVault, modifier = Modifier.testTag("settings_private_vault"))
            SettingsActionRow(Icons.Rounded.Lock, palette.primaryBlue, strings.settingPinLock, subtitle = if (preferences.isPinLockEnabled) strings.enabledLabel else strings.disabledLabel, onClick = { activeDialog = ActiveSettingsDialog.PIN_SETUP }, modifier = Modifier.testTag("settings_pin_lock"))
            SettingsToggleRow(
              icon = Icons.Rounded.Fingerprint,
              iconTint = StatusEmerald,
              title = strings.settingBiometricLock,
              checked = preferences.biometricEnabled,
              onCheckedChange = { enable ->
                if (!enable) {
                  onSetBiometric(false)
                } else if (!preferences.isPinLockEnabled) {
                  activeDialog = ActiveSettingsDialog.PIN_SETUP
                } else {
                  val activity = context as? FragmentActivity
                  if (activity != null) {
                    launchBiometricPrompt(
                      activity = activity,
                      title = strings.settingBiometricLock,
                      subtitle = strings.unlockWithPinOrBio,
                      cancelLabel = strings.cancelAction,
                      onSuccess = { onSetBiometric(true) },
                      onError = {}
                    )
                  } else {
                    onSetBiometric(true)
                  }
                }
              }
            )
            SettingsActionRow(Icons.Rounded.Devices, palette.primaryBlue, strings.settingConnectedDevices, subtitle = "${sessions.size.coerceAtLeast(1)} ${strings.itemsCountSuffix}", onClick = { activeDialog = ActiveSettingsDialog.CONNECTED_DEVICES })
          }
        }
      }

      // Support, Legal, Developer & Account Actions
      item {
        NeumorphicCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SettingsActionRow(Icons.AutoMirrored.Rounded.HelpOutline, palette.primaryBlue, strings.settingHelpSupport, onClick = { activeDialog = ActiveSettingsDialog.HELP_SUPPORT })
            SettingsActionRow(Icons.Rounded.Gavel, palette.primaryBlue, strings.settingTerms, onClick = { activeDialog = ActiveSettingsDialog.TERMS })
            SettingsActionRow(Icons.Rounded.Policy, palette.primaryBlue, strings.settingPrivacyPolicy, onClick = { activeDialog = ActiveSettingsDialog.PRIVACY_POLICY })
            SettingsActionRow(Icons.Rounded.SystemUpdate, StatusEmerald, strings.settingAppVersion, subtitle = "v2.0.0", onClick = { activeDialog = ActiveSettingsDialog.ABOUT_DEVELOPER })
            SettingsActionRow(Icons.Rounded.PersonOutline, StatusViolet, strings.settingAboutDeveloper, subtitle = "Anik Das", onClick = { activeDialog = ActiveSettingsDialog.ABOUT_DEVELOPER })

            SettingsActionRow(
              icon = Icons.AutoMirrored.Rounded.Logout,
              iconTint = StatusCoral,
              title = if (isGuestMode) strings.exitGuestMode else strings.signOutAction,
              titleColor = StatusCoral,
              modifier = Modifier.testTag("sign_out_button"),
              onClick = {
                if (isGuestMode) onExitGuestMode() else activeDialog = ActiveSettingsDialog.SIGN_OUT
              }
            )
            SettingsActionRow(
              icon = Icons.Rounded.DeleteForever,
              iconTint = StatusCoral,
              title = strings.settingDeleteAccount,
              titleColor = StatusCoral,
              onClick = { activeDialog = ActiveSettingsDialog.DELETE_ACCOUNT }
            )
          }
        }
      }
    }
  }

  when (activeDialog) {
    ActiveSettingsDialog.NONE -> Unit
    ActiveSettingsDialog.ACCOUNT_INFO ->
      AccountInfoDialog(profile, isGuestMode, stats, preferences.language) { activeDialog = ActiveSettingsDialog.NONE }
    ActiveSettingsDialog.CLOUD_STORAGE ->
      CloudStorageEndpointDialog(stats, preferences.language, preferences.customCloudEndpoint, onUpdateCustomEndpoint) { activeDialog = ActiveSettingsDialog.NONE }
    ActiveSettingsDialog.FAST_SHARE_NAME ->
      FastShareDeviceNameDialog(preferences.deviceName, onUpdateDeviceName) { activeDialog = ActiveSettingsDialog.NONE }
    ActiveSettingsDialog.STORAGE_REPORT ->
      StorageReportDialog(stats, preferences.language) { activeDialog = ActiveSettingsDialog.NONE }
    ActiveSettingsDialog.CONNECTED_DEVICES ->
      ConnectedDevicesDialog(sessions, preferences.deviceName) { activeDialog = ActiveSettingsDialog.NONE }
    ActiveSettingsDialog.PIN_SETUP ->
      PinSetupDialog(preferences.isPinLockEnabled, onDismiss = { activeDialog = ActiveSettingsDialog.NONE }, onSavePin = onSavePin, onDisablePin = onDisablePin)
    ActiveSettingsDialog.HELP_SUPPORT ->
      InfoMessageDialog(strings.settingHelpSupport, strings.helpSupportBody) { activeDialog = ActiveSettingsDialog.NONE }
    ActiveSettingsDialog.TERMS ->
      InfoMessageDialog(strings.settingTerms, strings.termsBody) { activeDialog = ActiveSettingsDialog.NONE }
    ActiveSettingsDialog.PRIVACY_POLICY ->
      InfoMessageDialog(strings.settingPrivacyPolicy, strings.privacyPolicyBody) { activeDialog = ActiveSettingsDialog.NONE }
    ActiveSettingsDialog.ABOUT_DEVELOPER ->
      InfoMessageDialog(strings.settingAboutDeveloper, strings.aboutDeveloperBody) { activeDialog = ActiveSettingsDialog.NONE }
    ActiveSettingsDialog.DELETE_ACCOUNT ->
      DeleteAccountConfirmDialog(onConfirmDelete = onDeleteAccount) { activeDialog = ActiveSettingsDialog.NONE }
    ActiveSettingsDialog.SIGN_OUT -> {
      AlertDialog(
        onDismissRequest = { activeDialog = ActiveSettingsDialog.NONE },
        containerColor = palette.surface,
        title = { Text(strings.signOutConfirmTitle, color = palette.textPrimary) },
        text = { Text(strings.signOutConfirmBody, color = palette.textSecondary) },
        confirmButton = {
          TextButton(
            onClick = {
              activeDialog = ActiveSettingsDialog.NONE
              signOutFromLifemate(credentialManager, scope, onSignOutComplete = onSignedOut)
            }
          ) { Text(strings.signOutAction, color = StatusCoral, fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
          TextButton(onClick = { activeDialog = ActiveSettingsDialog.NONE }) { Text(strings.cancelAction, color = palette.textSecondary) }
        }
      )
    }
  }
}

@Composable
private fun AccountIdentityCard(
  profile: UserProfile?,
  stats: StorageStats,
  isGuestMode: Boolean,
  currentLanguage: AppLanguage,
  onGoogleSignIn: (onError: (String) -> Unit) -> Unit
) {
  val palette = LocalNeumorphicPalette.current
  val strings = LocalStrings.current

  NeumorphicCard(modifier = Modifier.fillMaxWidth(), contentPadding = 20.dp) {
    Column(modifier = Modifier.fillMaxWidth()) {
      val accountKey = profile?.userId?.takeIf { it.isNotBlank() } ?: "guest"
      val artContext = LocalContext.current
      val artPrefs = remember(artContext) { artContext.getSharedPreferences("profile_art", 0) }
      var avatarChoice by remember(accountKey) { mutableStateOf(artPrefs.getInt("$accountKey.avatar", -1)) }
      AnimatedProfileCover(accountKey)
      Spacer(modifier = Modifier.height(14.dp))
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier = Modifier.size(64.dp).neumorphicRaised(palette = palette, cornerRadius = 32.dp, elevation = 6.dp).clip(CircleShape).padding(3.dp),
          contentAlignment = Alignment.Center
        ) {
          val photoUrl = profile?.photoUrl
          if (avatarChoice < 0 && !photoUrl.isNullOrBlank()) {
            AsyncImage(model = photoUrl, contentDescription = strings.profileTitle, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().clip(CircleShape))
          } else {
            Box(modifier = Modifier.fillMaxSize().clip(CircleShape).background(palette.primaryGradient), contentAlignment = Alignment.Center) {
              CloudCartoonAvatar(Modifier.fillMaxSize(), avatarChoice.coerceIn(0,3))
            }
          }
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(profile?.displayName?.ifBlank { "LIFEMATE User" } ?: "LIFEMATE User", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
          Text(profile?.email.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
          Spacer(modifier = Modifier.height(6.dp))
          Box(modifier = Modifier.neumorphicInset(palette = palette, cornerRadius = 12.dp).padding(horizontal = 10.dp, vertical = 4.dp)) {
            Text(if (isGuestMode) strings.guestModeBadge else strings.freePlanBadge, style = MaterialTheme.typography.labelSmall, color = palette.primaryBlue)
          }
        }
      }

      Row(modifier = Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
        (0..3).forEach { choice ->
          Box(Modifier.size(44.dp).clip(CircleShape).clickable {
            avatarChoice = choice
            artPrefs.edit().putInt("$accountKey.avatar", choice).apply()
          }) { CloudCartoonAvatar(Modifier.fillMaxSize(), choice) }
        }
      }
      TextButton(onClick = { avatarChoice = -1; artPrefs.edit().remove("$accountKey.avatar").apply() }) { Text("Use account photo") }

      if (isGuestMode) {
        Spacer(modifier = Modifier.height(14.dp))
        var busy by remember { mutableStateOf(false) }
        var err by remember { mutableStateOf<String?>(null) }
        Column(modifier = Modifier.fillMaxWidth().neumorphicInset(palette = palette, cornerRadius = 16.dp).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(strings.guestModeSyncTitle, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
          Text(strings.guestModeSyncDesc, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
          NeumorphicPrimaryButton(
            enabled = !busy,
            onClick = {
              err = null
              busy = true
              onGoogleSignIn { msg -> busy = false; err = msg }
            }
          ) {
            Text(if (busy) strings.signingIn else strings.signInWithGoogle, color = Color.White)
          }
          if (err != null) Text(err!!, style = MaterialTheme.typography.labelSmall, color = StatusCoral)
        }
      }

      Spacer(modifier = Modifier.height(14.dp))
      val createdDate = profile?.createdAt?.toDate()?.let { DateFormat.getDateInstance(DateFormat.MEDIUM).format(it) } ?: DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date())
      Column(modifier = Modifier.fillMaxWidth().neumorphicInset(palette = palette, cornerRadius = 16.dp).padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ProfileDetailRow(strings.memberSinceLabel, createdDate)
        ProfileDetailRow(strings.usedLabel, "${formatBytes(stats.usedBytes, currentLanguage)} / ${formatBytes(stats.totalQuotaBytes, currentLanguage)}")
      }
    }
  }
}

@Composable
private fun SectionRowHeader(icon: ImageVector, title: String) {
  val palette = LocalNeumorphicPalette.current
  Row(verticalAlignment = Alignment.CenterVertically) {
    Icon(icon, contentDescription = null, tint = palette.primaryBlue, modifier = Modifier.size(18.dp))
    Spacer(modifier = Modifier.width(8.dp))
    Text(title, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
  }
}

@Composable
private fun LanguageSegmentedRow(currentLanguage: AppLanguage, onLanguageChange: (AppLanguage) -> Unit) {
  val palette = LocalNeumorphicPalette.current
  Row(modifier = Modifier.fillMaxWidth().neumorphicInset(palette = palette, cornerRadius = 18.dp).padding(5.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
    AppLanguage.entries.forEach { lang ->
      val selected = lang == currentLanguage
      Box(
        modifier = Modifier.weight(1f).testTag("settings_lang_${lang.code}").clip(RoundedCornerShape(14.dp))
          .then(if (selected) Modifier.neumorphicRaised(palette = palette, cornerRadius = 14.dp, elevation = 4.dp, blurRadius = 8.dp) else Modifier)
          .clickable { onLanguageChange(lang) }.padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
      ) {
        Text(lang.nativeName, style = MaterialTheme.typography.labelLarge, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, color = if (selected) palette.primaryBlue else palette.textSecondary)
      }
    }
  }
}

@Composable
private fun AppearanceSegmentedRow(currentAppearance: AppearanceMode, onAppearanceChange: (AppearanceMode) -> Unit) {
  val palette = LocalNeumorphicPalette.current
  val strings = LocalStrings.current
  val options = listOf(Triple(AppearanceMode.LIGHT, strings.appearanceLight, Icons.Rounded.LightMode), Triple(AppearanceMode.DARK, strings.appearanceDark, Icons.Rounded.DarkMode), Triple(AppearanceMode.SYSTEM, strings.appearanceSystem, Icons.Rounded.BrightnessAuto))
  Row(modifier = Modifier.fillMaxWidth().neumorphicInset(palette = palette, cornerRadius = 18.dp).padding(5.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
    options.forEach { (mode, label, icon) ->
      val selected = mode == currentAppearance
      Row(
        modifier = Modifier.weight(1f).testTag("appearance_${mode.key}_button").clip(RoundedCornerShape(14.dp))
          .then(if (selected) Modifier.neumorphicRaised(palette = palette, cornerRadius = 14.dp, elevation = 4.dp, blurRadius = 8.dp) else Modifier)
          .clickable { onAppearanceChange(mode) }.padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Icon(icon, contentDescription = label, tint = if (selected) palette.primaryBlue else palette.textSecondary, modifier = Modifier.size(15.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, color = if (selected) palette.primaryBlue else palette.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
      }
    }
  }
}

@Composable
private fun FontScaleSelectorRow(currentScale: Float, onSelectScale: (Float) -> Unit) {
  val palette = LocalNeumorphicPalette.current
  val scales = listOf(0.9f to "S", 1.0f to "M", 1.15f to "L", 1.3f to "XL")
  Row(modifier = Modifier.fillMaxWidth().neumorphicInset(palette = palette, cornerRadius = 16.dp).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
    scales.forEach { (value, label) ->
      val selected = kotlin.math.abs(currentScale - value) < 0.04f
      Box(
        modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
          .then(if (selected) Modifier.neumorphicRaised(palette = palette, cornerRadius = 12.dp, elevation = 3.dp, blurRadius = 6.dp) else Modifier)
          .clickable { onSelectScale(value) }.padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
      ) {
        Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = if (selected) palette.primaryBlue else palette.textSecondary)
      }
    }
  }
}

@Composable
private fun ProfileDetailRow(label: String, value: String) {
  val palette = LocalNeumorphicPalette.current
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    Text(label, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
    Text(value, style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
  }
}

@Composable
private fun SettingsActionRow(
  icon: ImageVector,
  iconTint: Color,
  title: String,
  subtitle: String? = null,
  titleColor: Color? = null,
  modifier: Modifier = Modifier,
  onClick: () -> Unit
) {
  val palette = LocalNeumorphicPalette.current
  Row(
    modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(horizontal = 6.dp, vertical = 9.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Box(modifier = Modifier.size(36.dp).neumorphicInset(palette = palette, cornerRadius = 11.dp), contentAlignment = Alignment.Center) {
      Icon(icon, contentDescription = title, tint = iconTint, modifier = Modifier.size(18.dp))
    }
    Spacer(modifier = Modifier.width(12.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(title, style = MaterialTheme.typography.titleSmall, color = titleColor ?: palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
      if (!subtitle.isNullOrBlank()) {
        Text(subtitle, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
      }
    }
  }
}

@Composable
private fun SettingsToggleRow(
  icon: ImageVector,
  iconTint: Color,
  title: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit
) {
  val palette = LocalNeumorphicPalette.current
  Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
    Box(modifier = Modifier.size(36.dp).neumorphicInset(palette = palette, cornerRadius = 11.dp), contentAlignment = Alignment.Center) {
      Icon(icon, contentDescription = title, tint = iconTint, modifier = Modifier.size(18.dp))
    }
    Spacer(modifier = Modifier.width(12.dp))
    Text(title, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = palette.primaryBlue)
    )
  }
}

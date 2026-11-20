package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.DriveFolderUpload
import androidx.compose.material.icons.rounded.EnhancedEncryption
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ActivityEvent
import com.example.data.model.CloudFileItem
import com.example.data.model.FileCategory
import com.example.localization.AppLanguage
import com.example.localization.LocalStrings
import com.example.localization.formatBytes
import com.example.ui.theme.BrandBlueDeep
import com.example.ui.theme.BrandBlueLight
import com.example.ui.theme.LocalNeumorphicPalette
import com.example.ui.theme.NeumorphicBadgeIcon
import com.example.ui.theme.NeumorphicCard
import com.example.ui.theme.NeumorphicIconButton
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusCoral
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusViolet
import com.example.ui.theme.neumorphicInset
import com.example.ui.theme.neumorphicRaised
import java.text.DateFormat

@Composable
fun LifemateBottomBar(
  currentRoute: String,
  onNavigateHome: () -> Unit,
  onNavigateFiles: () -> Unit,
  onOpenUpload: () -> Unit,
  onNavigateShare: () -> Unit,
  onNavigateProfile: () -> Unit
) {
  val palette = LocalNeumorphicPalette.current
  val strings = LocalStrings.current

  Box(
    modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp),
    contentAlignment = Alignment.BottomCenter
  ) {
    Row(
      modifier =
        Modifier.widthIn(max = 620.dp)
          .fillMaxWidth()
          .height(68.dp)
          .neumorphicRaised(palette = palette, cornerRadius = 26.dp, elevation = 8.dp, blurRadius = 16.dp)
          .padding(horizontal = 8.dp),
      horizontalArrangement = Arrangement.SpaceAround,
      verticalAlignment = Alignment.CenterVertically
    ) {
      BottomNavItem(Icons.Rounded.Home, strings.navHome, currentRoute == NavRoutes.HOME, onNavigateHome, Modifier.weight(1f).testTag("nav_home"))
      BottomNavItem(Icons.Rounded.Folder, strings.navFiles, currentRoute == NavRoutes.FILES, onNavigateFiles, Modifier.weight(1f).testTag("nav_files"))
      Spacer(modifier = Modifier.width(64.dp))
      BottomNavItem(Icons.Rounded.Share, strings.navShare, currentRoute == NavRoutes.SHARE, onNavigateShare, Modifier.weight(1f).testTag("nav_share"))
      BottomNavItem(Icons.Rounded.Person, strings.navProfile, currentRoute == NavRoutes.PROFILE, onNavigateProfile, Modifier.weight(1f).testTag("nav_profile"))
    }

    Box(
      modifier =
        Modifier.offset(y = (-22).dp)
          .size(60.dp)
          .testTag("nav_upload_fab")
          .neumorphicRaised(palette = palette, cornerRadius = 30.dp, elevation = 8.dp, blurRadius = 14.dp, surfaceColor = palette.primaryBlue)
          .background(brush = palette.primaryGradient, shape = CircleShape)
          .clip(CircleShape)
          .clickable(onClick = onOpenUpload),
      contentAlignment = Alignment.Center
    ) {
      Icon(Icons.Rounded.Add, contentDescription = strings.navUpload, tint = Color.White, modifier = Modifier.size(30.dp))
    }
  }
}

@Composable
private fun BottomNavItem(
  icon: ImageVector,
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val palette = LocalNeumorphicPalette.current
  Column(
    modifier = modifier.clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(vertical = 6.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center
  ) {
    Icon(icon, contentDescription = label, tint = if (selected) palette.primaryBlue else palette.textSecondary, modifier = Modifier.size(22.dp))
    Spacer(modifier = Modifier.height(2.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
      color = if (selected) palette.primaryBlue else palette.textSecondary,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlusHubActionSheet(
  onDismiss: () -> Unit,
  onPickUris: (List<Uri>) -> Unit,
  onPickFolderTree: (Uri) -> Unit,
  onOpenNewFolder: () -> Unit,
  onOpenQrScanner: () -> Unit,
  onOpenFastShare: () -> Unit,
  onOpenCreateNote: () -> Unit
) {
  val palette = LocalNeumorphicPalette.current
  val strings = LocalStrings.current
  var showUploadSubPicker by remember { mutableStateOf(false) }

  val photoLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(maxItems = 15)) { uris ->
      if (uris.isNotEmpty()) {
        onPickUris(uris)
        onDismiss()
      }
    }

  val documentLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
      if (uris.isNotEmpty()) {
        onPickUris(uris)
        onDismiss()
      }
    }

  val folderTreeLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { treeUri ->
      if (treeUri != null) {
        onPickFolderTree(treeUri)
        onDismiss()
      }
    }

  ModalBottomSheet(onDismissRequest = onDismiss, containerColor = palette.surface) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      if (!showUploadSubPicker) {
        Text(strings.plusHubTitle, style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
        Text(strings.plusHubSubtitle, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)

        HubActionTile(
          icon = Icons.Rounded.CloudUpload,
          title = strings.actionUploadFile,
          subtitle = strings.actionUploadFileDesc,
          gradient = listOf(BrandBlueLight, BrandBlueDeep),
          onClick = { showUploadSubPicker = true }
        )
        HubActionTile(
          icon = Icons.Rounded.DriveFolderUpload,
          title = strings.actionUploadFolder,
          subtitle = strings.actionUploadFolderDesc,
          gradient = listOf(Color(0xFF38BDF8), Color(0xFF0284C7)),
          onClick = { folderTreeLauncher.launch(null) }
        )
        HubActionTile(
          icon = Icons.Rounded.CreateNewFolder,
          title = strings.actionCreateFolder,
          subtitle = strings.actionCreateFolderDesc,
          gradient = listOf(StatusEmerald, Color(0xFF047857)),
          onClick = { onDismiss(); onOpenNewFolder() }
        )
        HubActionTile(
          icon = Icons.Rounded.QrCodeScanner,
          title = strings.actionScanQr,
          subtitle = strings.actionScanQrDesc,
          gradient = listOf(StatusViolet, Color(0xFF4338CA)),
          onClick = { onDismiss(); onOpenQrScanner() }
        )
        HubActionTile(
          icon = Icons.Rounded.Share,
          title = strings.actionShareFile,
          subtitle = strings.actionShareFileDesc,
          gradient = listOf(StatusAmber, Color(0xFFD97706)),
          onClick = { onDismiss(); onOpenFastShare() }
        )
        HubActionTile(
          icon = Icons.AutoMirrored.Rounded.NoteAdd,
          title = strings.actionCreateNote,
          subtitle = strings.actionCreateNoteDesc,
          gradient = listOf(Color(0xFFFB923C), Color(0xFFEA580C)),
          onClick = { onDismiss(); onOpenCreateNote() }
        )
      } else {
        Text(strings.uploadSheetTitle, style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
        Text(strings.uploadSheetSubtitle, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
        HubActionTile(
          icon = Icons.Rounded.PhotoLibrary,
          title = strings.pickPhotosVideos,
          subtitle = strings.pickPhotosVideosDesc,
          gradient = listOf(Color(0xFF38BDF8), Color(0xFF0284C7)),
          onClick = { photoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) }
        )
        HubActionTile(
          icon = Icons.Rounded.Description,
          title = strings.pickDocumentsAudio,
          subtitle = strings.pickDocumentsAudioDesc,
          gradient = listOf(StatusEmerald, Color(0xFF047857)),
          onClick = { documentLauncher.launch(arrayOf("*/*")) }
        )
      }
    }
  }
}

@Composable
private fun HubActionTile(
  icon: ImageVector,
  title: String,
  subtitle: String,
  gradient: List<Color>,
  onClick: () -> Unit
) {
  val palette = LocalNeumorphicPalette.current
  NeumorphicCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp, contentPadding = 12.dp, onClick = onClick) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      NeumorphicBadgeIcon(icon = icon, contentDescription = title, gradientColors = gradient, containerSize = 40.dp, iconSize = 20.dp)
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
        Text(subtitle, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsSheet(events: List<ActivityEvent>, onDismiss: () -> Unit) {
  val palette = LocalNeumorphicPalette.current
  val strings = LocalStrings.current

  ModalBottomSheet(onDismissRequest = onDismiss, containerColor = palette.surface) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Text(strings.notificationsTitle, style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
      if (events.isEmpty()) {
        Text(strings.notificationsEmpty, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary, modifier = Modifier.padding(vertical = 16.dp))
      } else {
        LazyColumn(modifier = Modifier.fillMaxWidth().height(320.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          items(events, key = { it.id }) { event ->
            Row(
              modifier = Modifier.fillMaxWidth().neumorphicInset(palette = palette, cornerRadius = 16.dp).padding(14.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(Icons.Rounded.Notifications, contentDescription = null, tint = palette.primaryBlue, modifier = Modifier.size(20.dp))
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(event.title, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (event.detail.isNotBlank()) {
                  Text(event.detail, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                }
              }
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoreFeaturesSheet(
  onDismiss: () -> Unit,
  onOpenRecycleBin: () -> Unit,
  onOpenPrivateVault: () -> Unit,
  onOpenDuplicates: () -> Unit,
  onOpenLargeFiles: () -> Unit,
  onOpenAnalyticsReport: () -> Unit
) {
  val palette = LocalNeumorphicPalette.current
  val strings = LocalStrings.current

  ModalBottomSheet(onDismissRequest = onDismiss, containerColor = palette.surface) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Text(strings.moreFeaturesTitle, style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
      Text(strings.moreFeaturesSubtitle, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)

      HubActionTile(Icons.Rounded.Lock, strings.featureVault, strings.privateVaultSubtitle, listOf(StatusViolet, Color(0xFF4338CA))) {
        onDismiss(); onOpenPrivateVault()
      }
      HubActionTile(Icons.Rounded.ContentCopy, strings.featureDuplicates, strings.toolsDuplicatesTitle, listOf(BrandBlueLight, BrandBlueDeep)) {
        onDismiss(); onOpenDuplicates()
      }
      HubActionTile(Icons.Rounded.Storage, strings.featureLargeFiles, strings.toolsLargeFilesTitle, listOf(StatusAmber, Color(0xFFD97706))) {
        onDismiss(); onOpenLargeFiles()
      }
      HubActionTile(Icons.Rounded.Analytics, strings.featureAnalytics, strings.analyticsBreakdownTitle, listOf(StatusEmerald, Color(0xFF047857))) {
        onDismiss(); onOpenAnalyticsReport()
      }
      HubActionTile(Icons.Rounded.DeleteOutline, strings.featureRecycleBin, strings.recycleBinTitle, listOf(StatusCoral, Color(0xFFB91C1C))) {
        onDismiss(); onOpenRecycleBin()
      }
    }
  }
}

@Composable
fun RecycleBinScreen(
  trashedFiles: List<CloudFileItem>,
  language: AppLanguage,
  onBack: () -> Unit,
  onRestore: (CloudFileItem) -> Unit,
  onDeleteForever: (CloudFileItem) -> Unit
) {
  val palette = LocalNeumorphicPalette.current
  val strings = LocalStrings.current

  Box(modifier = Modifier.fillMaxSize().background(palette.background), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 680.dp).fillMaxSize(),
      contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 112.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      item {
        Row(verticalAlignment = Alignment.CenterVertically) {
          NeumorphicIconButton(Icons.AutoMirrored.Rounded.ArrowBack, strings.closeAction, onBack)
          Spacer(modifier = Modifier.width(14.dp))
          Text(strings.recycleBinTitle, style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
        }
      }
      if (trashedFiles.isEmpty()) {
        item {
          NeumorphicCard(modifier = Modifier.fillMaxWidth()) {
            Text(strings.recycleBinEmpty, style = MaterialTheme.typography.bodyLarge, color = palette.textSecondary)
          }
        }
      } else {
        items(trashedFiles, key = { it.id }) { file ->
          NeumorphicCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
              categoryBadge(file)
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(file.name, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(formatBytes(file.sizeBytes, language), style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
              }
              IconButton(onClick = { onRestore(file) }) {
                Icon(Icons.Rounded.RestoreFromTrash, contentDescription = strings.restoreAction, tint = StatusEmerald)
              }
              IconButton(onClick = { onDeleteForever(file) }) {
                Icon(Icons.Rounded.DeleteForever, contentDescription = strings.deleteForeverAction, tint = StatusCoral)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun FileDetailDialog(
  file: CloudFileItem,
  language: AppLanguage,
  onDismiss: () -> Unit,
  onOpenPreview: (CloudFileItem) -> Unit,
  onExportOffline: (CloudFileItem) -> Unit,
  onToggleFavorite: (CloudFileItem) -> Unit,
  onToggleHidden: (CloudFileItem) -> Unit,
  onMoveToVault: (CloudFileItem) -> Unit,
  onExtractZip: (CloudFileItem) -> Unit,
  onRename: (CloudFileItem, String) -> Unit,
  onMoveToTrash: (CloudFileItem) -> Unit
) {
  val palette = LocalNeumorphicPalette.current
  val strings = LocalStrings.current
  var showRename by remember { mutableStateOf(false) }
  var draftName by remember(file.id) { mutableStateOf(file.name) }

  if (showRename) {
    AlertDialog(
      onDismissRequest = { showRename = false },
      containerColor = palette.surface,
      title = { Text(strings.renameAction, color = palette.textPrimary) },
      text = { OutlinedTextField(value = draftName, onValueChange = { draftName = it }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
      confirmButton = {
        TextButton(onClick = { if (draftName.isNotBlank()) { onRename(file, draftName); showRename = false; onDismiss() } }) {
          Text(strings.confirmAction, color = palette.primaryBlue)
        }
      },
      dismissButton = { TextButton(onClick = { showRename = false }) { Text(strings.cancelAction, color = palette.textSecondary) } }
    )
    return
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = palette.surface,
    title = { Text(file.name, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("${strings.fileSizeLabel}: ${formatBytes(file.sizeBytes, language)}", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
        Text("${strings.fileTypeLabel}: ${file.mimeType}", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
        file.createdAt?.toDate()?.let { date ->
          Text("${strings.fileDateLabel}: ${DateFormat.getDateTimeInstance().format(date)}", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
          if (!file.isFolder) {
            IconButton(onClick = { onDismiss(); onOpenPreview(file) }) {
              Icon(Icons.Rounded.OpenInNew, contentDescription = strings.openPreviewAction, tint = palette.primaryBlue)
            }
            IconButton(onClick = { onDismiss(); onExportOffline(file) }) {
              Icon(Icons.Rounded.Download, contentDescription = strings.exportOfflineAction, tint = StatusEmerald)
            }
            IconButton(onClick = { onDismiss(); onMoveToVault(file) }) {
              Icon(Icons.Rounded.EnhancedEncryption, contentDescription = strings.moveToVaultAction, tint = StatusViolet)
            }
          }
          IconButton(onClick = { onToggleFavorite(file); onDismiss() }) {
            Icon(Icons.Rounded.Star, contentDescription = strings.favoriteAction, tint = if (file.isFavorite) StatusAmber else palette.textSecondary)
          }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
          IconButton(onClick = { onToggleHidden(file); onDismiss() }) {
            Icon(Icons.Rounded.VisibilityOff, contentDescription = strings.toggleHiddenAction, tint = if (file.isHidden) palette.primaryBlue else palette.textSecondary)
          }
          if (file.fileCategory == FileCategory.ARCHIVE && file.name.endsWith(".zip", ignoreCase = true)) {
            IconButton(onClick = { onExtractZip(file); onDismiss() }) {
              Icon(Icons.Rounded.FolderZip, contentDescription = strings.extractZipAction, tint = StatusAmber)
            }
          }
          IconButton(onClick = { showRename = true }) {
            Icon(Icons.Rounded.DriveFileRenameOutline, contentDescription = strings.renameAction, tint = palette.primaryBlue)
          }
          IconButton(onClick = { onMoveToTrash(file); onDismiss() }) {
            Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.moveToTrashAction, tint = StatusCoral)
          }
        }
      }
    },
    confirmButton = { TextButton(onClick = onDismiss) { Text(strings.closeAction, color = palette.primaryBlue) } }
  )
}

@Composable
fun NewFolderDialog(onDismiss: () -> Unit, onCreate: (String) -> Unit) {
  val palette = LocalNeumorphicPalette.current
  val strings = LocalStrings.current
  var folderName by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = palette.surface,
    title = { Text(strings.newFolder, color = palette.textPrimary) },
    text = { OutlinedTextField(value = folderName, onValueChange = { folderName = it }, label = { Text(strings.folderNameLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
    confirmButton = { TextButton(onClick = { if (folderName.isNotBlank()) { onCreate(folderName); onDismiss() } }) { Text(strings.createAction, color = palette.primaryBlue) } },
    dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancelAction, color = palette.textSecondary) } }
  )
}

@Composable
fun CreateNoteDialog(onDismiss: () -> Unit, onSaveNote: (title: String, body: String) -> Unit) {
  val palette = LocalNeumorphicPalette.current
  val strings = LocalStrings.current
  var title by remember { mutableStateOf("") }
  var body by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = palette.surface,
    title = { Text(strings.actionCreateNote, color = palette.textPrimary) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(strings.noteTitleLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text(strings.noteBodyLabel) }, minLines = 4, maxLines = 8, modifier = Modifier.fillMaxWidth())
      }
    },
    confirmButton = {
      TextButton(enabled = title.isNotBlank() || body.isNotBlank(), onClick = { onSaveNote(title, body); onDismiss() }) {
        Text(strings.saveNoteAction, color = palette.primaryBlue)
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancelAction, color = palette.textSecondary) } }
  )
}

object NavRoutes {
  const val HOME = "home"
  const val FILES = "files"
  const val SHARE = "share"
  const val PROFILE = "profile"
  const val RECYCLE_BIN = "recycle_bin"
  const val PRIVATE_VAULT = "private_vault"
  const val DUPLICATES = "duplicates"
  const val LARGE_FILES = "large_files"
}

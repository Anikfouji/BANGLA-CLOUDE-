package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.DeviceSessionRecord
import com.example.data.model.StorageStats
import com.example.data.model.UserProfile
import com.example.localization.AppLanguage
import com.example.localization.LocalStrings
import com.example.localization.formatBytes
import com.example.ui.theme.LocalNeumorphicPalette
import com.example.ui.theme.StatusCoral
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.neumorphicInset
import java.text.DateFormat

@Composable
fun AccountInfoDialog(
  profile: UserProfile?,
  isGuestMode: Boolean,
  stats: StorageStats,
  language: AppLanguage,
  onDismiss: () -> Unit
) {
  val palette = LocalNeumorphicPalette.current
  val strings = LocalStrings.current

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = palette.surface,
    title = { Text(strings.settingAccountInfo, color = palette.textPrimary) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        InfoKeyValRow(
          label = strings.profileTitle,
          value = profile?.displayName?.ifBlank { "LIFEMATE User" } ?: "LIFEMATE User"
        )
        InfoKeyValRow(label = "Email", value = profile?.email?.ifBlank { "—" } ?: "—")
        InfoKeyValRow(
          label = strings.accountIdLabel,
          value = profile?.userId?.take(18) ?: "—"
        )
        InfoKeyValRow(
          label = strings.storagePlanLabel,
          value = if (isGuestMode) strings.guestModeBadge else strings.freePlanBadge
        )
        InfoKeyValRow(
          label = strings.vaultUsedLabel,
          value = formatBytes(stats.usedBytes, language)
        )
        InfoKeyValRow(
          label = strings.availableLabel,
          value = formatBytes(stats.availableBytes, language)
        )
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text(strings.closeAction, color = palette.primaryBlue) }
    }
  )
}

@Composable
fun CloudStorageEndpointDialog(
  stats: StorageStats,
  language: AppLanguage,
  currentEndpoint: String,
  onSaveEndpoint: (String) -> Unit,
  onDismiss: () -> Unit
) {
  val palette = LocalNeumorphicPalette.current
  val strings = LocalStrings.current
  var endpointInput by remember(currentEndpoint) { mutableStateOf(currentEndpoint) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = palette.surface,
    title = { Text(strings.settingCloudStorage, color = palette.textPrimary) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        InfoKeyValRow(strings.vaultUsedLabel, formatBytes(stats.usedBytes, language))
        InfoKeyValRow(strings.availableLabel, formatBytes(stats.availableBytes, language))
        InfoKeyValRow(strings.deviceTotalLabel, formatBytes(stats.totalQuotaBytes, language))
        Spacer(modifier = Modifier.height(4.dp))
        OutlinedTextField(
          value = endpointInput,
          onValueChange = { endpointInput = it },
          label = { Text(strings.settingCustomEndpointHint) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
      }
    },
    confirmButton = {
      TextButton(
        onClick = {
          onSaveEndpoint(endpointInput)
          onDismiss()
        }
      ) { Text(strings.saveAction, color = palette.primaryBlue) }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(strings.cancelAction, color = palette.textSecondary) }
    }
  )
}

@Composable
fun FastShareDeviceNameDialog(
  currentName: String,
  onSaveName: (String) -> Unit,
  onDismiss: () -> Unit
) {
  val palette = LocalNeumorphicPalette.current
  val strings = LocalStrings.current
  var draft by remember(currentName) { mutableStateOf(currentName) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = palette.surface,
    title = { Text(strings.settingFastShareDeviceName, color = palette.textPrimary) },
    text = {
      OutlinedTextField(
        value = draft,
        onValueChange = { if (it.length <= 40) draft = it },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
      )
    },
    confirmButton = {
      TextButton(
        onClick = {
          if (draft.isNotBlank()) onSaveName(draft)
          onDismiss()
        }
      ) { Text(strings.saveAction, color = palette.primaryBlue) }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(strings.cancelAction, color = palette.textSecondary) }
    }
  )
}

@Composable
fun StorageReportDialog(
  stats: StorageStats,
  language: AppLanguage,
  onDismiss: () -> Unit
) {
  val palette = LocalNeumorphicPalette.current
  val strings = LocalStrings.current

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = palette.surface,
    title = { Text(strings.settingStorageReports, color = palette.textPrimary) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        InfoKeyValRow(strings.shortcutPhotos, "${stats.photosCount} • ${formatBytes(stats.photosBytes, language)}")
        InfoKeyValRow(strings.shortcutVideos, "${stats.videosCount} • ${formatBytes(stats.videosBytes, language)}")
        InfoKeyValRow(strings.shortcutDocuments, "${stats.documentsCount} • ${formatBytes(stats.documentsBytes, language)}")
        InfoKeyValRow(strings.shortcutAudio, "${stats.audioCount} • ${formatBytes(stats.audioBytes, language)}")
        InfoKeyValRow(strings.shortcutApk, "${stats.apkCount} • ${formatBytes(stats.apkBytes, language)}")
        InfoKeyValRow(strings.shortcutArchive, "${stats.archiveCount} • ${formatBytes(stats.archiveBytes, language)}")
        InfoKeyValRow(strings.otherCategoryLabel, "${stats.otherCount} • ${formatBytes(stats.otherBytes, language)}")
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text(strings.closeAction, color = palette.primaryBlue) }
    }
  )
}

@Composable
fun ConnectedDevicesDialog(
  sessions: List<DeviceSessionRecord>,
  currentDeviceName: String,
  onDismiss: () -> Unit
) {
  val palette = LocalNeumorphicPalette.current
  val strings = LocalStrings.current

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = palette.surface,
    title = { Text(strings.settingConnectedDevices, color = palette.textPrimary) },
    text = {
      if (sessions.isEmpty()) {
        Text(currentDeviceName, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
      } else {
        LazyColumn(modifier = Modifier.height(220.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          items(sessions, key = { it.id }) { session ->
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .neumorphicInset(palette = palette, cornerRadius = 12.dp)
                  .padding(10.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = session.deviceName,
                  style = MaterialTheme.typography.titleSmall,
                  color = palette.textPrimary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                val dateLabel =
                  if (session.lastSeenMs > 0L) {
                    DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                      .format(java.util.Date(session.lastSeenMs))
                  } else {
                    ""
                  }
                Text(
                  text = "${session.mode} $dateLabel".trim(),
                  style = MaterialTheme.typography.labelSmall,
                  color = StatusEmerald
                )
              }
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text(strings.closeAction, color = palette.primaryBlue) }
    }
  )
}

@Composable
fun DeleteAccountConfirmDialog(
  onConfirmDelete: () -> Unit,
  onDismiss: () -> Unit
) {
  val palette = LocalNeumorphicPalette.current
  val strings = LocalStrings.current

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = palette.surface,
    title = { Text(strings.deleteAccountConfirmTitle, color = StatusCoral) },
    text = { Text(strings.deleteAccountConfirmBody, color = palette.textSecondary) },
    confirmButton = {
      TextButton(
        onClick = {
          onDismiss()
          onConfirmDelete()
        }
      ) {
        Text(strings.deleteAccountAction, color = StatusCoral, fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(strings.cancelAction, color = palette.textSecondary) }
    }
  )
}

@Composable
fun InfoMessageDialog(
  title: String,
  body: String,
  onDismiss: () -> Unit
) {
  val palette = LocalNeumorphicPalette.current
  val strings = LocalStrings.current

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = palette.surface,
    title = { Text(title, color = palette.textPrimary) },
    text = { Text(body, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary) },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text(strings.closeAction, color = palette.primaryBlue) }
    }
  )
}

@Composable
private fun InfoKeyValRow(label: String, value: String) {
  val palette = LocalNeumorphicPalette.current
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Text(label, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
    Spacer(modifier = Modifier.width(8.dp))
    Text(
      text = value,
      style = MaterialTheme.typography.labelMedium,
      color = palette.textPrimary,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis
    )
  }
}

package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CloudFileItem
import com.example.data.model.NearbyPeer
import com.example.data.model.ShareLinkRecord
import com.example.data.model.TransferJob
import com.example.data.model.TransferStatus
import com.example.localization.AppLanguage
import com.example.localization.LocalStrings
import com.example.localization.formatBytes
import com.example.localization.formatEta
import com.example.localization.formatSpeed
import com.example.security.VaultCryptoManager
import com.example.share.QrCodeUtils
import com.example.ui.theme.BrandBlueDeep
import com.example.ui.theme.BrandBlueLight
import com.example.ui.theme.LocalNeumorphicPalette
import com.example.ui.theme.NeumorphicBadgeIcon
import com.example.ui.theme.NeumorphicCard
import com.example.ui.theme.NeumorphicIconButton
import com.example.ui.theme.NeumorphicPrimaryButton
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusCoral
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.neumorphicInset
import com.example.ui.theme.neumorphicRaised
import kotlinx.coroutines.launch

@Composable
fun FastShareAndLinksScreen(
  deviceName: String,
  activeFiles: List<CloudFileItem>,
  transfers: List<TransferJob>,
  nearbyPeers: List<NearbyPeer>,
  isScanningPeers: Boolean,
  receiverPairingUri: String?,
  receiverPort: Int?,
  myShares: List<ShareLinkRecord>,
  language: AppLanguage,
  onStartDiscovery: () -> Unit,
  onStopDiscovery: () -> Unit,
  onStartReceiver: () -> Unit,
  onStopReceiver: () -> Unit,
  onSendFilesToPeer: (NearbyPeer, List<CloudFileItem>) -> Unit,
  onPauseTransfer: (String) -> Unit,
  onResumeTransfer: (String) -> Unit,
  onRetryTransfer: (String) -> Unit,
  onCancelTransfer: (String) -> Unit,
  onOpenQrScanner: () -> Unit,
  onCreateCloudShare: suspend (CloudFileItem, Long?, String?, Boolean) -> String?,
  onRevokeShare: (ShareLinkRecord) -> Unit,
  onLookupShareToken: suspend (String) -> ShareLinkRecord?,
  onCopySuccess: () -> Unit
) {
  val palette = LocalNeumorphicPalette.current
  val strings = LocalStrings.current
  val clipboard = LocalClipboardManager.current
  val scope = rememberCoroutineScope()

  var selectedTab by remember { mutableIntStateOf(0) } // 0 = FAST SHARE, 1 = Smart Links, 2 = Open Code
  var peerToSendTo by remember { mutableStateOf<NearbyPeer?>(null) }
  var showCreateLinkPicker by remember { mutableStateOf(false) }
  var createdTokenQr by remember { mutableStateOf<String?>(null) }
  var lookupTokenInput by remember { mutableStateOf("") }
  var lookupPasswordInput by remember { mutableStateOf("") }
  var lookupResult by remember { mutableStateOf<ShareLinkRecord?>(null) }
  var lookupError by remember { mutableStateOf<String?>(null) }
  var unlockedShare by remember { mutableStateOf<ShareLinkRecord?>(null) }

  val sendableFiles = remember(activeFiles) { activeFiles.filter { !it.isFolder && !it.localUri.isNullOrBlank() } }

  Box(modifier = Modifier.fillMaxSize().background(palette.background), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 680.dp).fillMaxSize(),
      contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 112.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
      item {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Column(modifier = Modifier.weight(1f)) {
            Text(strings.fastShareTitle, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = palette.textPrimary)
            Text(strings.fastShareSubtitle, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
          }
          NeumorphicIconButton(
            icon = Icons.Rounded.QrCodeScanner,
            contentDescription = strings.scanQrAction,
            tint = palette.primaryBlue,
            onClick = onOpenQrScanner,
            modifier = Modifier.testTag("fastshare_scan_qr_button")
          )
        }
      }

      // 3-Tab Switcher
      item {
        Row(
          modifier = Modifier.fillMaxWidth().neumorphicInset(palette = palette, cornerRadius = 18.dp).padding(5.dp),
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          listOf(strings.fastShareTitle, strings.sharedByMe, strings.sharedWithMe).forEachIndexed { idx, label ->
            val active = selectedTab == idx
            Box(
              modifier =
                Modifier.weight(1f)
                  .clip(RoundedCornerShape(14.dp))
                  .then(
                    if (active) Modifier.neumorphicRaised(palette = palette, cornerRadius = 14.dp, elevation = 4.dp, blurRadius = 8.dp)
                    else Modifier
                  )
                  .clickable { selectedTab = idx }
                  .padding(vertical = 10.dp, horizontal = 6.dp),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                color = if (active) palette.primaryBlue else palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }
        }
      }

      when (selectedTab) {
        0 -> {
          // Send / Receive Controls
          item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
              NeumorphicCard(
                modifier = Modifier.weight(1f).testTag("fastshare_send_card"),
                onClick = { if (isScanningPeers) onStopDiscovery() else onStartDiscovery() }
              ) {
                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  NeumorphicBadgeIcon(Icons.Rounded.Send, strings.sendFilesAction, listOf(BrandBlueLight, BrandBlueDeep))
                  Text(strings.sendFilesAction, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                  Text(
                    if (isScanningPeers) strings.scanningPeersLabel else strings.nearbyDevicesTitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }
              }

              NeumorphicCard(
                modifier = Modifier.weight(1f).testTag("fastshare_receive_card"),
                onClick = { if (receiverPort != null) onStopReceiver() else onStartReceiver() }
              ) {
                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  NeumorphicBadgeIcon(
                    Icons.Rounded.WifiTethering,
                    strings.receiveFilesAction,
                    if (receiverPort != null) listOf(StatusEmerald, Color(0xFF047857)) else listOf(Color(0xFF38BDF8), Color(0xFF0284C7))
                  )
                  Text(strings.receiveFilesAction, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                  Text(
                    if (receiverPort != null) "${strings.receiverReadyPortLabel} :$receiverPort" else deviceName,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (receiverPort != null) StatusEmerald else palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }
              }
            }
          }

          // Receiver Pairing QR Card
          if (receiverPairingUri != null) {
            item {
              val qrBitmap = remember(receiverPairingUri) { QrCodeUtils.generateQrBitmap(receiverPairingUri, 420) }
              NeumorphicCard(modifier = Modifier.fillMaxWidth(), contentPadding = 18.dp) {
                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  Text(strings.showMyQrAction, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                  if (qrBitmap != null) {
                    Box(modifier = Modifier.size(190.dp).clip(RoundedCornerShape(16.dp)).background(Color.White).padding(8.dp)) {
                      Image(bitmap = qrBitmap, contentDescription = strings.showMyQrAction, modifier = Modifier.fillMaxSize())
                    }
                  }
                  Text(strings.connectViaQrHint, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                  TextButton(onClick = onStopReceiver) { Text(strings.stopReceiverAction, color = StatusCoral) }
                }
              }
            }
          }

          // Nearby Peers List
          item {
            Text(strings.nearbyDevicesTitle, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
          }
          if (nearbyPeers.isEmpty()) {
            item {
              NeumorphicCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                Text(strings.noPeersFoundLabel, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
              }
            }
          } else {
            items(nearbyPeers, key = { "${it.host}:${it.port}" }) { peer ->
              NeumorphicCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp, onClick = { peerToSendTo = peer }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  NeumorphicBadgeIcon(Icons.Rounded.Devices, peer.deviceName, listOf(StatusEmerald, Color(0xFF047857)))
                  Spacer(modifier = Modifier.width(12.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(peer.deviceName, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                    Text("${peer.host}:${peer.port}", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                  }
                  Text(strings.sendFilesAction, style = MaterialTheme.typography.labelLarge, color = palette.primaryBlue)
                }
              }
            }
          }

          // Transfer Queue & History
          item {
            Text(strings.transferHistoryTitle, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
          }
          if (transfers.isNotEmpty()) {
            items(transfers, key = { it.id }) { job ->
              TransferJobCard(
                job = job,
                language = language,
                onPause = { onPauseTransfer(job.id) },
                onResume = { onResumeTransfer(job.id) },
                onRetry = { onRetryTransfer(job.id) },
                onCancel = { onCancelTransfer(job.id) }
              )
            }
          }
        }

        1 -> {
          item {
            NeumorphicPrimaryButton(
              modifier = Modifier.testTag("create_share_link_button"),
              enabled = activeFiles.any { !it.isFolder },
              onClick = { showCreateLinkPicker = true }
            ) {
              Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text(strings.generateShareQrAction, color = Color.White)
            }
          }

          if (myShares.isNotEmpty()) {
            items(myShares, key = { it.shareId }) { share ->
              NeumorphicCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    NeumorphicBadgeIcon(Icons.Rounded.Link, share.fileName, listOf(BrandBlueLight, BrandBlueDeep))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                      Text(share.fileName, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                      Text(
                        text =
                          when {
                            share.isRevoked -> strings.shareRevokedStatus
                            share.isExpired() -> strings.linkExpiredOrRevokedMsg
                            else -> "${formatBytes(share.sizeBytes, language)} • ${share.token.take(10)}…"
                          },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (share.isRevoked || share.isExpired()) StatusCoral else StatusEmerald
                      )
                    }
                    IconButton(
                      onClick = {
                        clipboard.setText(AnnotatedString(share.token))
                        onCopySuccess()
                      }
                    ) {
                      Icon(Icons.Rounded.ContentCopy, contentDescription = strings.copyLinkAction, tint = palette.primaryBlue)
                    }
                    if (!share.isRevoked) {
                      IconButton(onClick = { onRevokeShare(share) }) {
                        Icon(Icons.Rounded.Block, contentDescription = strings.revokeLinkAction, tint = StatusCoral)
                      }
                    }
                  }
                }
              }
            }
          }
        }

        2 -> {
          item {
            NeumorphicCard(modifier = Modifier.fillMaxWidth(), contentPadding = 18.dp) {
              Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(strings.enterShareCodePrompt, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                OutlinedTextField(
                  value = lookupTokenInput,
                  onValueChange = { lookupTokenInput = it },
                  singleLine = true,
                  modifier = Modifier.fillMaxWidth()
                )
                if (lookupResult?.hasPassword == true && unlockedShare == null) {
                  OutlinedTextField(
                    value = lookupPasswordInput,
                    onValueChange = { lookupPasswordInput = it },
                    label = { Text(strings.sharePasswordHint) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                  )
                }
                if (lookupError != null) {
                  Text(lookupError!!, style = MaterialTheme.typography.labelMedium, color = StatusCoral)
                }
                NeumorphicPrimaryButton(
                  enabled = lookupTokenInput.isNotBlank(),
                  onClick = {
                    lookupError = null
                    scope.launch {
                      val res = lookupResult ?: onLookupShareToken(lookupTokenInput.trim())
                      if (res == null || res.isRevoked || res.isExpired()) {
                        lookupError = strings.linkExpiredOrRevokedMsg
                        lookupResult = null
                        unlockedShare = null
                      } else if (res.hasPassword) {
                        lookupResult = res
                        if (lookupPasswordInput.isNotBlank()) {
                          val ok = VaultCryptoManager.verifySecret(lookupPasswordInput, res.passwordSalt, res.passwordHash)
                          if (ok) unlockedShare = res else lookupError = strings.wrongPasswordMsg
                        }
                      } else {
                        lookupResult = res
                        unlockedShare = res
                      }
                    }
                  }
                ) {
                  Text(strings.openSharedItemAction, color = Color.White)
                }

                unlockedShare?.let { share ->
                  Box(modifier = Modifier.fillMaxWidth().neumorphicInset(palette = palette, cornerRadius = 16.dp).padding(14.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                      Text(share.fileName, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                      Text("${formatBytes(share.sizeBytes, language)} • ${share.mimeType}", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                      Text(
                        if (share.allowDownload) strings.allowDownloadLabel else strings.viewerUnsupportedMsg,
                        style = MaterialTheme.typography.labelSmall,
                        color = StatusEmerald
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  // Pick Multiple Files to Send to Selected Peer
  peerToSendTo?.let { peer ->
    val chosenIds = remember { mutableStateListOf<String>() }
    AlertDialog(
      onDismissRequest = { peerToSendTo = null },
      containerColor = palette.surface,
      title = { Text("${strings.sendFilesAction} → ${peer.deviceName}", color = palette.textPrimary) },
      text = {
        LazyColumn(modifier = Modifier.height(260.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          items(sendableFiles, key = { it.id }) { file ->
            val checked = file.id in chosenIds
            Row(
              modifier = Modifier.fillMaxWidth().clickable { if (checked) chosenIds.remove(file.id) else chosenIds.add(file.id) },
              verticalAlignment = Alignment.CenterVertically
            ) {
              Checkbox(checked = checked, onCheckedChange = { if (checked) chosenIds.remove(file.id) else chosenIds.add(file.id) })
              Text(file.name, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
          }
        }
      },
      confirmButton = {
        TextButton(
          enabled = chosenIds.isNotEmpty(),
          onClick = {
            val targets = sendableFiles.filter { it.id in chosenIds }
            onSendFilesToPeer(peer, targets)
            peerToSendTo = null
          }
        ) { Text(strings.sendFilesAction, color = palette.primaryBlue) }
      },
      dismissButton = {
        TextButton(onClick = { peerToSendTo = null }) { Text(strings.cancelAction, color = palette.textSecondary) }
      }
    )
  }

  if (showCreateLinkPicker) {
    CreateCloudShareDialog(
      files = activeFiles.filter { !it.isFolder },
      onDismiss = { showCreateLinkPicker = false },
      onCreate = { file, expiryMs, password, allowDl ->
        scope.launch {
          val token = onCreateCloudShare(file, expiryMs, password, allowDl)
          showCreateLinkPicker = false
          if (token != null) createdTokenQr = token
        }
      }
    )
  }

  createdTokenQr?.let { token ->
    val qrBitmap = remember(token) { QrCodeUtils.generateQrBitmap("lifemate://share?token=$token", 420) }
    AlertDialog(
      onDismissRequest = { createdTokenQr = null },
      containerColor = palette.surface,
      title = { Text(strings.generateShareQrAction, color = palette.textPrimary) },
      text = {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
          if (qrBitmap != null) {
            Box(modifier = Modifier.size(200.dp).clip(RoundedCornerShape(16.dp)).background(Color.White).padding(8.dp)) {
              Image(bitmap = qrBitmap, contentDescription = token, modifier = Modifier.fillMaxSize())
            }
          }
          Text(token, style = MaterialTheme.typography.labelMedium, color = palette.primaryBlue)
        }
      },
      confirmButton = {
        TextButton(
          onClick = {
            clipboard.setText(AnnotatedString(token))
            onCopySuccess()
            createdTokenQr = null
          }
        ) { Text(strings.copyLinkAction, color = palette.primaryBlue) }
      },
      dismissButton = {
        TextButton(onClick = { createdTokenQr = null }) { Text(strings.closeAction, color = palette.textSecondary) }
      }
    )
  }
}

@Composable
private fun TransferJobCard(
  job: TransferJob,
  language: AppLanguage,
  onPause: () -> Unit,
  onResume: () -> Unit,
  onRetry: () -> Unit,
  onCancel: () -> Unit
) {
  val palette = LocalNeumorphicPalette.current
  val strings = LocalStrings.current

  NeumorphicCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
          Text(job.fileName, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
          Text(
            text = "${job.peerName} • ${formatBytes(job.transferredBytes, language)} / ${formatBytes(job.totalBytes, language)}",
            style = MaterialTheme.typography.labelSmall,
            color = palette.textSecondary
          )
        }
        Text(
          text =
            when (job.status) {
              TransferStatus.COMPLETED -> strings.transferCompletedStatus
              TransferStatus.FAILED -> strings.transferFailedStatus
              TransferStatus.PAUSED -> strings.transferPausedStatus
              TransferStatus.CANCELLED -> strings.cancelAction
              TransferStatus.IN_PROGRESS, TransferStatus.QUEUED -> "${job.progressPercent}%"
            },
          style = MaterialTheme.typography.labelLarge,
          color =
            when (job.status) {
              TransferStatus.COMPLETED -> StatusEmerald
              TransferStatus.FAILED, TransferStatus.CANCELLED -> StatusCoral
              TransferStatus.PAUSED -> StatusAmber
              else -> palette.primaryBlue
            }
        )
      }

      if (job.status == TransferStatus.IN_PROGRESS || job.status == TransferStatus.PAUSED) {
        LinearProgressIndicator(
          progress = { job.progressFraction },
          modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
          color = palette.primaryBlue,
          trackColor = palette.insetSurface
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = "${strings.transferSpeedLabel}: ${formatSpeed(job.speedBytesPerSec, language)} • ${strings.etaLabel}: ${formatEta(job.etaSeconds)}",
            style = MaterialTheme.typography.labelSmall,
            color = palette.textSecondary
          )
          Row {
            if (job.status == TransferStatus.IN_PROGRESS) {
              IconButton(onClick = onPause) { Icon(Icons.Rounded.Pause, contentDescription = strings.pauseAction, tint = palette.primaryBlue) }
            } else {
              IconButton(onClick = onResume) { Icon(Icons.Rounded.PlayArrow, contentDescription = strings.resumeAction, tint = StatusEmerald) }
            }
            IconButton(onClick = onCancel) { Icon(Icons.Rounded.Cancel, contentDescription = strings.cancelAction, tint = StatusCoral) }
          }
        }
      } else if (job.status == TransferStatus.FAILED || job.status == TransferStatus.CANCELLED) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
          TextButton(onClick = onRetry) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(strings.retryTransferAction)
          }
        }
      }
    }
  }
}

@Composable
private fun CreateCloudShareDialog(
  files: List<CloudFileItem>,
  onDismiss: () -> Unit,
  onCreate: (CloudFileItem, Long?, String?, Boolean) -> Unit
) {
  val palette = LocalNeumorphicPalette.current
  val strings = LocalStrings.current
  var selectedFile by remember { mutableStateOf(files.firstOrNull()) }
  var password by remember { mutableStateOf("") }
  var allowDownload by remember { mutableStateOf(true) }
  var expiryOption by remember { mutableIntStateOf(1) } // 0=1h, 1=24h, 2=7d, 3=never

  val expiryChoices =
    listOf(
      strings.expiry1Hour to 3_600_000L,
      strings.expiry24Hours to 86_400_000L,
      strings.expiry7Days to 604_800_000L,
      strings.expiryNever to 0L
    )

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = palette.surface,
    title = { Text(strings.generateShareQrAction, color = palette.textPrimary) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        selectedFile?.let { sf ->
          Text(sf.name, style = MaterialTheme.typography.titleSmall, color = palette.primaryBlue, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          expiryChoices.forEachIndexed { idx, (label, _) ->
            Box(
              modifier =
                Modifier.clip(RoundedCornerShape(10.dp))
                  .background(if (expiryOption == idx) palette.primaryBlue else palette.insetSurface)
                  .clickable { expiryOption = idx }
                  .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
              Text(label, style = MaterialTheme.typography.labelSmall, color = if (expiryOption == idx) Color.White else palette.textSecondary)
            }
          }
        }
        OutlinedTextField(
          value = password,
          onValueChange = { password = it },
          label = { Text(strings.sharePasswordHint) },
          visualTransformation = PasswordVisualTransformation(),
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
          Checkbox(checked = allowDownload, onCheckedChange = { allowDownload = it })
          Text(strings.allowDownloadLabel, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
        }
      }
    },
    confirmButton = {
      TextButton(
        enabled = selectedFile != null,
        onClick = { selectedFile?.let { onCreate(it, expiryChoices[expiryOption].second, password, allowDownload) } }
      ) { Text(strings.createAction, color = palette.primaryBlue) }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(strings.cancelAction, color = palette.textSecondary) }
    }
  )
}

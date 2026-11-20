package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.localization.LocalStrings
import com.example.ui.theme.BrandBlueDeep
import com.example.ui.theme.BrandBlueLight
import com.example.ui.theme.LocalNeumorphicPalette
import com.example.ui.theme.NeumorphicBadgeIcon
import com.example.ui.theme.NeumorphicCard
import com.example.ui.theme.NeumorphicIconButton
import com.example.ui.theme.NeumorphicPrimaryButton
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors

@OptIn(ExperimentalGetImage::class)
@Composable
fun QrScannerDialog(
  onQrScanned: (String) -> Unit,
  onDismiss: () -> Unit
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val palette = LocalNeumorphicPalette.current
  val strings = LocalStrings.current

  var hasPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    )
  }
  val permissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      hasPermission = granted
    }

  var manualCode by remember { mutableStateOf("") }
  var detectedOnce by remember { mutableStateOf(false) }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Column(
      modifier =
        Modifier.fillMaxSize()
          .background(palette.background)
          .systemBarsPadding()
          .padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        NeumorphicIconButton(
          icon = Icons.AutoMirrored.Rounded.ArrowBack,
          contentDescription = strings.closeAction,
          onClick = onDismiss
        )
        Spacer(modifier = Modifier.width(14.dp))
        Text(
          text = strings.scanQrAction,
          style = MaterialTheme.typography.headlineSmall,
          color = palette.textPrimary
        )
      }

      if (hasPermission) {
        val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
        val scanner = remember { BarcodeScanning.getClient() }
        DisposableEffect(Unit) {
          onDispose {
            analysisExecutor.shutdown()
            runCatching { scanner.close() }
          }
        }

        NeumorphicCard(modifier = Modifier.weight(1f).fillMaxWidth(), contentPadding = 10.dp) {
          AndroidView(
            factory = { ctx ->
              val previewView = PreviewView(ctx)
              val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
              cameraProviderFuture.addListener(
                {
                  runCatching {
                    val cameraProvider = cameraProviderFuture.get()
                    val preview =
                      Preview.Builder().build().also {
                        it.setSurfaceProvider(previewView.surfaceProvider)
                      }
                    val imageAnalysis =
                      ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                        .also { analysis ->
                          analysis.setAnalyzer(analysisExecutor) { imageProxy ->
                            val mediaImage = imageProxy.image
                            if (mediaImage != null && !detectedOnce) {
                              val image =
                                InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
                              scanner.process(image)
                                .addOnSuccessListener { barcodes ->
                                  val raw = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }?.rawValue
                                  if (raw != null && !detectedOnce) {
                                    detectedOnce = true
                                    onQrScanned(raw)
                                  }
                                }
                                .addOnCompleteListener { imageProxy.close() }
                            } else {
                              imageProxy.close()
                            }
                          }
                        }
                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(
                      lifecycleOwner,
                      CameraSelector.DEFAULT_BACK_CAMERA,
                      preview,
                      imageAnalysis
                    )
                  }
                },
                ContextCompat.getMainExecutor(ctx)
              )
              previewView
            },
            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp))
          )
        }
      } else {
        NeumorphicCard(modifier = Modifier.fillMaxWidth(), contentPadding = 22.dp) {
          Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            NeumorphicBadgeIcon(
              icon = Icons.Rounded.QrCodeScanner,
              contentDescription = strings.cameraPermissionTitle,
              gradientColors = listOf(BrandBlueLight, BrandBlueDeep),
              containerSize = 58.dp,
              iconSize = 28.dp
            )
            Text(strings.cameraPermissionTitle, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            Text(strings.cameraPermissionBody, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
            NeumorphicPrimaryButton(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) {
              Text(strings.grantCameraPermission, color = Color.White)
            }
          }
        }
      }

      NeumorphicCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(strings.enterShareCodePrompt, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
          OutlinedTextField(
            value = manualCode,
            onValueChange = { manualCode = it },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )
          NeumorphicPrimaryButton(
            enabled = manualCode.isNotBlank(),
            onClick = { onQrScanned(manualCode.trim()) }
          ) {
            Text(strings.openSharedItemAction, color = Color.White)
          }
        }
      }
    }
  }
}

@Composable
fun QrPairSendDialog(
  peerName: String,
  sendableFiles: List<com.example.data.model.CloudFileItem>,
  onSendSelected: (List<com.example.data.model.CloudFileItem>) -> Unit,
  onDismiss: () -> Unit
) {
  val palette = LocalNeumorphicPalette.current
  val strings = LocalStrings.current
  val selectedIds = remember { androidx.compose.runtime.mutableStateListOf<String>() }

  androidx.compose.material3.AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = palette.surface,
    title = { Text("${strings.sendFilesAction} → $peerName", color = palette.textPrimary) },
    text = {
      if (sendableFiles.isEmpty()) {
        Text(strings.recentFilesEmptyTitle, color = palette.textSecondary)
      } else {
        androidx.compose.foundation.lazy.LazyColumn(
          modifier = Modifier.height(240.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          items(sendableFiles.size) { index ->
            val file = sendableFiles[index]
            val checked = file.id in selectedIds
            Row(
              modifier =
                Modifier.fillMaxWidth().let { mod ->
                  mod
                },
              verticalAlignment = Alignment.CenterVertically
            ) {
              androidx.compose.material3.Checkbox(
                checked = checked,
                onCheckedChange = { if (it) selectedIds.add(file.id) else selectedIds.remove(file.id) }
              )
              Text(
                text = file.name,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textPrimary,
                maxLines = 1
              )
            }
          }
        }
      }
    },
    confirmButton = {
      androidx.compose.material3.TextButton(
        enabled = selectedIds.isNotEmpty(),
        onClick = {
          onSendSelected(sendableFiles.filter { it.id in selectedIds })
          onDismiss()
        }
      ) { Text(strings.sendFilesAction, color = palette.primaryBlue) }
    },
    dismissButton = {
      androidx.compose.material3.TextButton(onClick = onDismiss) {
        Text(strings.cancelAction, color = palette.textSecondary)
      }
    }
  )
}

@Composable
fun ScannedShareLinkDialog(
  token: String,
  language: com.example.localization.AppLanguage,
  onLookup: suspend (String) -> com.example.data.model.ShareLinkRecord?,
  onDismiss: () -> Unit
) {
  val palette = LocalNeumorphicPalette.current
  val strings = LocalStrings.current
  var record by remember { mutableStateOf<com.example.data.model.ShareLinkRecord?>(null) }
  var loading by remember { mutableStateOf(true) }
  var unlocked by remember { mutableStateOf(false) }
  var password by remember { mutableStateOf("") }
  var errorText by remember { mutableStateOf<String?>(null) }

  androidx.compose.runtime.LaunchedEffect(token) {
    loading = true
    val res = onLookup(token)
    record = res
    if (res == null || res.isRevoked || res.isExpired()) {
      errorText = strings.linkExpiredOrRevokedMsg
    } else if (!res.hasPassword) {
      unlocked = true
    }
    loading = false
  }

  androidx.compose.material3.AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = palette.surface,
    title = { Text(strings.openSharedItemAction, color = palette.textPrimary) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        val current = record
        when {
          loading -> Text(strings.loadingLabel, color = palette.textSecondary)
          errorText != null && current == null -> Text(errorText!!, color = com.example.ui.theme.StatusCoral)
          current != null && !unlocked -> {
            OutlinedTextField(
              value = password,
              onValueChange = { password = it },
              label = { Text(strings.sharePasswordHint) },
              visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
              singleLine = true,
              modifier = Modifier.fillMaxWidth()
            )
            if (errorText != null) {
              Text(errorText!!, color = com.example.ui.theme.StatusCoral)
            }
          }
          current != null && unlocked -> {
            Text(current.fileName, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
            Text(
              "${com.example.localization.formatBytes(current.sizeBytes, language)} • ${current.mimeType}",
              style = MaterialTheme.typography.bodySmall,
              color = palette.textSecondary
            )
          }
        }
      }
    },
    confirmButton = {
      val current = record
      if (current != null && !unlocked) {
        androidx.compose.material3.TextButton(
          onClick = {
            if (com.example.security.VaultCryptoManager.verifySecret(password, current.passwordSalt, current.passwordHash)) {
              errorText = null
              unlocked = true
            } else {
              errorText = strings.wrongPasswordMsg
            }
          }
        ) { Text(strings.confirmAction, color = palette.primaryBlue) }
      } else {
        androidx.compose.material3.TextButton(onClick = onDismiss) {
          Text(strings.closeAction, color = palette.primaryBlue)
        }
      }
    },
    dismissButton = {
      androidx.compose.material3.TextButton(onClick = onDismiss) {
        Text(strings.closeAction, color = palette.textSecondary)
      }
    }
  )
}


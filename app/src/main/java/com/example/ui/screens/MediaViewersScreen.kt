package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.annotation.OptIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.data.local.LocalFileVaultEngine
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
import com.example.ui.theme.NeumorphicPrimaryButton
import com.example.ui.theme.neumorphicInset
import java.io.File
import kotlinx.coroutines.delay

@Composable
fun InAppFileViewerDialog(
  file: CloudFileItem,
  vaultEngine: LocalFileVaultEngine,
  language: AppLanguage,
  onExportOffline: (CloudFileItem) -> Unit,
  onDismiss: () -> Unit
) {
  val palette = LocalNeumorphicPalette.current
  val strings = LocalStrings.current

  val resolvedFile = remember(file.localUri) { vaultEngine.resolveReadableFile(file.localUri) }
  val mediaUri: Uri? =
    remember(file.localUri, resolvedFile) {
      when {
        resolvedFile != null -> Uri.fromFile(resolvedFile)
        !file.localUri.isNullOrBlank() -> runCatching { Uri.parse(file.localUri) }.getOrNull()
        else -> null
      }
    }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Column(
      modifier =
        Modifier.fillMaxSize()
          .background(palette.background)
          .systemBarsPadding()
          .padding(16.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        NeumorphicIconButton(
          icon = Icons.AutoMirrored.Rounded.ArrowBack,
          contentDescription = strings.closeAction,
          onClick = onDismiss
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
          text = file.name,
          style = MaterialTheme.typography.titleMedium,
          color = palette.textPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(12.dp))
        NeumorphicIconButton(
          icon = Icons.Rounded.Download,
          contentDescription = strings.exportOfflineAction,
          tint = palette.primaryBlue,
          onClick = { onExportOffline(file) }
        )
      }

      Spacer(modifier = Modifier.height(16.dp))

      Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
        val ext = file.name.substringAfterLast('.', "").lowercase()
        val isPdf = file.mimeType.equals("application/pdf", ignoreCase = true) || ext == "pdf"
        val isText =
          file.mimeType.startsWith("text/") || ext in setOf("txt", "md", "json", "csv", "log", "xml")

        when {
          mediaUri == null -> {
            UnsupportedPreviewCard(file, language, onExportOffline)
          }
          file.fileCategory == FileCategory.PHOTO -> {
            ZoomableImageViewer(mediaUri = mediaUri, contentDescription = file.name)
          }
          file.fileCategory == FileCategory.VIDEO -> {
            VideoPlayerViewer(mediaUri = mediaUri)
          }
          file.fileCategory == FileCategory.AUDIO -> {
            AudioPlayerViewer(mediaUri = mediaUri, fileName = file.name, sizeBytes = file.sizeBytes, language = language)
          }
          isPdf && resolvedFile != null -> {
            PdfDocumentViewer(pdfFile = resolvedFile)
          }
          isText && resolvedFile != null -> {
            TextFileViewer(textFile = resolvedFile)
          }
          file.fileCategory == FileCategory.APK -> {
            ApkInfoViewer(file = file, vaultEngine = vaultEngine, language = language, onExportOffline = onExportOffline)
          }
          else -> {
            UnsupportedPreviewCard(file, language, onExportOffline)
          }
        }
      }
    }
  }
}

@Composable
private fun ZoomableImageViewer(mediaUri: Uri, contentDescription: String) {
  var scale by remember { mutableFloatStateOf(1f) }
  var offsetX by remember { mutableFloatStateOf(0f) }
  var offsetY by remember { mutableFloatStateOf(0f) }

  NeumorphicCard(
    modifier = Modifier.fillMaxSize(),
    cornerRadius = 24.dp,
    contentPadding = 12.dp
  ) {
    Box(
      modifier =
        Modifier.fillMaxSize()
          .clip(RoundedCornerShape(18.dp))
          .pointerInput(Unit) {
            detectTransformGestures { _, pan, zoom, _ ->
              scale = (scale * zoom).coerceIn(1f, 4.5f)
              if (scale > 1f) {
                offsetX += pan.x
                offsetY += pan.y
              } else {
                offsetX = 0f
                offsetY = 0f
              }
            }
          },
      contentAlignment = Alignment.Center
    ) {
      AsyncImage(
        model = mediaUri,
        contentDescription = contentDescription,
        contentScale = ContentScale.Fit,
        modifier =
          Modifier.fillMaxSize().graphicsLayer(
            scaleX = scale,
            scaleY = scale,
            translationX = offsetX,
            translationY = offsetY
          )
      )
    }
  }
}

@OptIn(UnstableApi::class)
@Composable
private fun VideoPlayerViewer(mediaUri: Uri) {
  val context = LocalContext.current
  val exoPlayer = remember(mediaUri) {
    ExoPlayer.Builder(context).build().apply {
      setMediaItem(MediaItem.fromUri(mediaUri))
      prepare()
      playWhenReady = true
    }
  }

  DisposableEffect(exoPlayer) {
    onDispose { exoPlayer.release() }
  }

  NeumorphicCard(modifier = Modifier.fillMaxSize(), cornerRadius = 24.dp, contentPadding = 8.dp) {
    AndroidView(
      factory = { ctx ->
        PlayerView(ctx).apply {
          player = exoPlayer
          useController = true
        }
      },
      modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp))
    )
  }
}

@Composable
private fun AudioPlayerViewer(
  mediaUri: Uri,
  fileName: String,
  sizeBytes: Long,
  language: AppLanguage
) {
  val context = LocalContext.current
  val palette = LocalNeumorphicPalette.current
  val exoPlayer = remember(mediaUri) {
    ExoPlayer.Builder(context).build().apply {
      setMediaItem(MediaItem.fromUri(mediaUri))
      prepare()
    }
  }
  var isPlaying by remember { mutableStateOf(false) }
  var positionMs by remember { mutableLongStateOf(0L) }
  var durationMs by remember { mutableLongStateOf(1L) }

  DisposableEffect(exoPlayer) {
    onDispose { exoPlayer.release() }
  }

  LaunchedEffect(exoPlayer) {
    while (true) {
      isPlaying = exoPlayer.isPlaying
      positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
      durationMs = exoPlayer.duration.coerceAtLeast(1L)
      delay(250)
    }
  }

  NeumorphicCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp), contentPadding = 24.dp) {
    Column(
      modifier = Modifier.fillMaxWidth(),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
      NeumorphicBadgeIcon(
        icon = Icons.Rounded.AudioFile,
        contentDescription = fileName,
        gradientColors = listOf(Color(0xFFFBBF24), Color(0xFFD97706)),
        containerSize = 84.dp,
        iconSize = 40.dp
      )
      Text(
        text = fileName,
        style = MaterialTheme.typography.titleMedium,
        color = palette.textPrimary,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
      )
      Text(
        text = formatBytes(sizeBytes, language),
        style = MaterialTheme.typography.labelMedium,
        color = palette.textSecondary
      )

      Slider(
        value = (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f),
        onValueChange = { fraction -> exoPlayer.seekTo((fraction * durationMs).toLong()) },
        modifier = Modifier.fillMaxWidth()
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Text(formatMillis(positionMs), style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
        Text(formatMillis(durationMs), style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
      }

      NeumorphicIconButton(
        icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
        contentDescription = if (isPlaying) "Pause" else "Play",
        size = 64.dp,
        tint = palette.primaryBlue,
        onClick = {
          if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
          isPlaying = exoPlayer.isPlaying
        }
      )
    }
  }
}

@Composable
private fun PdfDocumentViewer(pdfFile: File) {
  val palette = LocalNeumorphicPalette.current
  val strings = LocalStrings.current
  var pageIndex by remember(pdfFile) { mutableIntStateOf(0) }
  var pageCount by remember(pdfFile) { mutableIntStateOf(0) }
  var renderedBitmap by remember(pdfFile) { mutableStateOf<Bitmap?>(null) }

  DisposableEffect(pdfFile, pageIndex) {
    var pfd: ParcelFileDescriptor? = null
    var renderer: PdfRenderer? = null
    runCatching {
      pfd = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY)
      renderer = PdfRenderer(pfd!!)
      pageCount = renderer!!.pageCount
      if (pageCount > 0) {
        val safeIdx = pageIndex.coerceIn(0, pageCount - 1)
        renderer!!.openPage(safeIdx).use { page ->
          val width = (page.width * 2).coerceIn(400, 1600)
          val height = (page.height * 2).coerceIn(400, 2400)
          val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
          bmp.eraseColor(android.graphics.Color.WHITE)
          page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
          renderedBitmap = bmp
        }
      }
    }
    onDispose {
      runCatching { renderer?.close() }
      runCatching { pfd?.close() }
    }
  }

  Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    NeumorphicCard(modifier = Modifier.weight(1f).fillMaxWidth(), contentPadding = 10.dp) {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val bmp = renderedBitmap
        if (bmp != null) {
          Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = pdfFile.name,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
          )
        } else {
          Text(strings.viewerUnsupportedMsg, color = palette.textSecondary)
        }
      }
    }
    if (pageCount > 0) {
      Row(
        modifier = Modifier.fillMaxWidth().neumorphicInset(palette = palette, cornerRadius = 18.dp).padding(10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        NeumorphicIconButton(
          icon = Icons.Rounded.ChevronLeft,
          contentDescription = "Previous",
          onClick = { if (pageIndex > 0) pageIndex-- }
        )
        Text(
          text = String.format(strings.pdfPageFormat, pageIndex + 1, pageCount),
          style = MaterialTheme.typography.titleSmall,
          color = palette.textPrimary
        )
        NeumorphicIconButton(
          icon = Icons.Rounded.ChevronRight,
          contentDescription = "Next",
          onClick = { if (pageIndex < pageCount - 1) pageIndex++ }
        )
      }
    }
  }
}

@Composable
private fun TextFileViewer(textFile: File) {
  val palette = LocalNeumorphicPalette.current
  val textContent = remember(textFile) {
    runCatching {
      textFile.bufferedReader().use { reader ->
        val buf = CharArray(64 * 1024)
        val count = reader.read(buf)
        if (count > 0) String(buf, 0, count) else ""
      }
    }.getOrDefault("")
  }

  NeumorphicCard(modifier = Modifier.fillMaxSize(), contentPadding = 18.dp) {
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
      Text(
        text = textContent.ifEmpty { " " },
        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
        color = palette.textPrimary
      )
    }
  }
}

@Composable
private fun ApkInfoViewer(
  file: CloudFileItem,
  vaultEngine: LocalFileVaultEngine,
  language: AppLanguage,
  onExportOffline: (CloudFileItem) -> Unit
) {
  val palette = LocalNeumorphicPalette.current
  val strings = LocalStrings.current
  val meta = remember(file.localUri) { vaultEngine.readApkMetadata(file.localUri) }

  NeumorphicCard(modifier = Modifier.fillMaxWidth(), contentPadding = 24.dp) {
    Column(
      modifier = Modifier.fillMaxWidth(),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      NeumorphicBadgeIcon(
        icon = Icons.Rounded.Android,
        contentDescription = file.name,
        gradientColors = listOf(Color(0xFF10B981), Color(0xFF047857)),
        containerSize = 70.dp,
        iconSize = 36.dp
      )
      Text(
        text = meta?.appLabel ?: file.name,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = palette.textPrimary
      )
      if (meta != null) {
        Text(
          text = "${strings.apkPackageLabel}: ${meta.packageName}",
          style = MaterialTheme.typography.bodyMedium,
          color = palette.textSecondary
        )
        Text(
          text = "${strings.apkVersionLabel}: ${meta.versionName} (${meta.versionCode})",
          style = MaterialTheme.typography.bodyMedium,
          color = palette.primaryBlue
        )
      }
      Text(
        text = "${strings.fileSizeLabel}: ${formatBytes(file.sizeBytes, language)}",
        style = MaterialTheme.typography.labelLarge,
        color = palette.textPrimary
      )
      Text(
        text = strings.apkInfoNotice,
        style = MaterialTheme.typography.bodySmall,
        color = palette.textSecondary
      )
      NeumorphicPrimaryButton(onClick = { onExportOffline(file) }) {
        Text(strings.exportOfflineAction, color = Color.White)
      }
    }
  }
}

@Composable
private fun UnsupportedPreviewCard(
  file: CloudFileItem,
  language: AppLanguage,
  onExportOffline: (CloudFileItem) -> Unit
) {
  val palette = LocalNeumorphicPalette.current
  val strings = LocalStrings.current
  NeumorphicCard(modifier = Modifier.fillMaxWidth(), contentPadding = 24.dp) {
    Column(
      modifier = Modifier.fillMaxWidth(),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      NeumorphicBadgeIcon(
        icon = Icons.Rounded.InsertDriveFile,
        contentDescription = file.name,
        gradientColors = listOf(BrandBlueLight, BrandBlueDeep),
        containerSize = 68.dp,
        iconSize = 34.dp
      )
      Text(file.name, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
      Text(
        "${formatBytes(file.sizeBytes, language)} • ${file.mimeType}",
        style = MaterialTheme.typography.labelMedium,
        color = palette.textSecondary
      )
      Text(strings.viewerUnsupportedMsg, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
      if (!file.localUri.isNullOrBlank()) {
        NeumorphicPrimaryButton(onClick = { onExportOffline(file) }) {
          Text(strings.exportOfflineAction, color = Color.White)
        }
      }
    }
  }
}

private fun formatMillis(ms: Long): String {
  val totalSec = (ms / 1000L).coerceAtLeast(0L)
  val m = totalSec / 60
  val s = totalSec % 60
  return "%02d:%02d".format(m, s)
}

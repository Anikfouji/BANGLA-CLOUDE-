package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.CloudFileItem
import com.example.data.model.FileCategory
import com.example.data.model.StorageStats
import com.example.data.model.TransferJob
import com.example.data.model.TransferStatus
import com.example.localization.AppLanguage
import com.example.localization.LocalStrings
import com.example.localization.formatBytes
import com.example.localization.formatSpeed
import com.example.ui.theme.BrandBlueDeep
import com.example.ui.theme.BrandBlueLight
import com.example.ui.theme.BrandSkyAccent
import com.example.ui.theme.LocalNeumorphicPalette
import com.example.ui.theme.NeumorphicBadgeIcon
import com.example.ui.theme.NeumorphicCard
import com.example.ui.theme.NeumorphicIconButton
import com.example.ui.theme.NeumorphicPrimaryButton
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusCoral
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusViolet
import com.example.ui.theme.neumorphicInset
import com.example.ui.theme.neumorphicRaised
import com.example.ui.viewmodel.DashboardUiState

@Composable
fun HomeScreen(
  uiState: DashboardUiState,
  language: AppLanguage,
  searchQuery: String,
  activeTransfers: List<TransferJob>,
  hasUnreadActivity: Boolean,
  onSearchQueryChange: (String) -> Unit,
  onOpenSearchInFiles: () -> Unit,
  onOpenNotifications: () -> Unit,
  onOpenProfile: () -> Unit,
  onOpenUpload: () -> Unit,
  onOpenCategory: (FileCategory?) -> Unit,
  onOpenMore: () -> Unit,
  onOpenFastShare: () -> Unit,
  onToggleFavorite: (CloudFileItem) -> Unit,
  onSelectFile: (CloudFileItem) -> Unit,
  onRetry: () -> Unit
) {
  val palette = LocalNeumorphicPalette.current
  val strings = LocalStrings.current

  Box(
    modifier = Modifier.fillMaxSize().background(palette.background),
    contentAlignment = Alignment.TopCenter
  ) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 680.dp).fillMaxSize(),
      contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 112.dp),
      verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
      // 1. Top Header
      item {
        val photoUrl = (uiState as? DashboardUiState.Ready)?.profile?.photoUrl
        val displayName = (uiState as? DashboardUiState.Ready)?.profile?.displayName.orEmpty()
        HomeTopHeader(
          photoUrl = photoUrl,
          displayName = displayName,
          hasUnread = hasUnreadActivity,
          onOpenNotifications = onOpenNotifications,
          onOpenProfile = onOpenProfile
        )
      }

      // 2. Quick Search Bar
      item {
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .neumorphicInset(palette = palette, cornerRadius = 18.dp)
              .padding(horizontal = 16.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = strings.searchFilesPlaceholder,
            tint = palette.primaryBlue,
            modifier = Modifier.size(20.dp)
          )
          Spacer(modifier = Modifier.width(10.dp))
          Box(modifier = Modifier.weight(1f)) {
            if (searchQuery.isEmpty()) {
              Text(
                text = strings.searchFilesPlaceholder,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
              )
            }
            BasicTextField(
              value = searchQuery,
              onValueChange = onSearchQueryChange,
              singleLine = true,
              textStyle = MaterialTheme.typography.bodyMedium.copy(color = palette.textPrimary),
              cursorBrush = SolidColor(palette.primaryBlue),
              modifier = Modifier.fillMaxWidth().testTag("home_search_input")
            )
          }
          if (searchQuery.isNotBlank()) {
            Text(
              text = strings.seeAll,
              style = MaterialTheme.typography.labelMedium,
              color = palette.primaryBlue,
              fontWeight = FontWeight.Bold,
              modifier =
                Modifier.clip(RoundedCornerShape(10.dp))
                  .clickable(onClick = onOpenSearchInFiles)
                  .padding(horizontal = 8.dp, vertical = 4.dp)
            )
          }
        }
      }

      when (uiState) {
        is DashboardUiState.Loading -> {
          item {
            NeumorphicCard(modifier = Modifier.fillMaxWidth()) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
              ) {
                Text(strings.loadingLabel, style = MaterialTheme.typography.titleMedium, color = palette.textSecondary)
              }
            }
          }
        }
        is DashboardUiState.Error -> {
          item {
            NeumorphicCard(modifier = Modifier.fillMaxWidth()) {
              Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(uiState.message, style = MaterialTheme.typography.bodyMedium, color = StatusCoral)
                Spacer(modifier = Modifier.height(12.dp))
                NeumorphicPrimaryButton(onClick = onRetry) { Text(strings.retryAction, color = Color.White) }
              }
            }
          }
        }
        is DashboardUiState.Ready -> {
          // 3. Storage Analytics Overview Card (Real StatFs + Vault breakdown)
          item {
            StorageOverviewCard(
              stats = uiState.stats,
              planTier = uiState.profile?.planTier ?: "free",
              language = language
            )
          }

          // 4. Active Fast Share Transfers Banner (when running or paused)
          val runningTransfers =
            activeTransfers.filter {
              it.status == TransferStatus.IN_PROGRESS || it.status == TransferStatus.QUEUED || it.status == TransferStatus.PAUSED
            }
          if (runningTransfers.isNotEmpty()) {
            item {
              ActiveTransfersDashboardCard(
                transfers = runningTransfers,
                language = language,
                onClick = onOpenFastShare
              )
            }
          }

          // 5. Category & Action Grid (Upload, Photos, Videos, Docs, Audio, APK, ZIP/RAR, More)
          item {
            ShortcutGrid(
              stats = uiState.stats,
              onUploadClick = onOpenUpload,
              onPhotosClick = { onOpenCategory(FileCategory.PHOTO) },
              onVideosClick = { onOpenCategory(FileCategory.VIDEO) },
              onDocumentsClick = { onOpenCategory(FileCategory.DOCUMENT) },
              onAudioClick = { onOpenCategory(FileCategory.AUDIO) },
              onApkClick = { onOpenCategory(FileCategory.APK) },
              onArchiveClick = { onOpenCategory(FileCategory.ARCHIVE) },
              onMoreClick = onOpenMore
            )
          }

          // 6. Favorite Files / Quick Access Section
          item {
            QuickAccessSection(
              files = uiState.quickAccessFiles,
              language = language,
              onSeeAll = { onOpenCategory(null) },
              onSelectFile = onSelectFile
            )
          }

          // 7. Recent Files & Uploads Section
          item {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = strings.recentUploadsTitle,
                style = MaterialTheme.typography.titleMedium,
                color = palette.textPrimary
              )
              if (uiState.recentUploads.isNotEmpty()) {
                Text(
                  text = strings.seeAll,
                  style = MaterialTheme.typography.labelMedium,
                  color = palette.primaryBlue,
                  modifier =
                    Modifier.clip(RoundedCornerShape(10.dp))
                      .clickable { onOpenCategory(null) }
                      .padding(horizontal = 8.dp, vertical = 4.dp)
                )
              }
            }
          }

          val visibleRecent =
            if (searchQuery.isBlank()) uiState.recentUploads
            else uiState.activeFiles.filter { it.name.contains(searchQuery.trim(), ignoreCase = true) }.take(8)

          if (visibleRecent.isEmpty()) {
            item {
              NeumorphicCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalAlignment = Alignment.CenterHorizontally
                ) {
                  Box(
                    modifier = Modifier.size(56.dp).neumorphicInset(palette = palette, cornerRadius = 18.dp),
                    contentAlignment = Alignment.Center
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.CloudUpload,
                      contentDescription = null,
                      tint = palette.primaryBlue,
                      modifier = Modifier.size(26.dp)
                    )
                  }
                  Spacer(modifier = Modifier.height(12.dp))
                  Text(
                    text = strings.recentFilesEmptyTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.textPrimary
                  )
                  Spacer(modifier = Modifier.height(4.dp))
                  Text(
                    text = strings.recentFilesEmptySubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                  )
                  Spacer(modifier = Modifier.height(16.dp))
                  NeumorphicPrimaryButton(onClick = onOpenUpload) {
                    Icon(
                      imageVector = Icons.Rounded.CloudUpload,
                      contentDescription = null,
                      tint = Color.White,
                      modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.uploadFirstFile, style = MaterialTheme.typography.labelLarge, color = Color.White)
                  }
                }
              }
            }
          } else {
            items(visibleRecent, key = { it.id }) { file ->
              FileRowCard(
                file = file,
                language = language,
                onClick = { onSelectFile(file) },
                onToggleFavorite = { onToggleFavorite(file) }
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun HomeTopHeader(
  photoUrl: String?,
  displayName: String,
  hasUnread: Boolean,
  onOpenNotifications: () -> Unit,
  onOpenProfile: () -> Unit
) {
  val palette = LocalNeumorphicPalette.current
  val strings = LocalStrings.current

  Row(
    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
      Box(
        modifier =
          Modifier.size(46.dp)
            .neumorphicRaised(palette = palette, cornerRadius = 15.dp, elevation = 5.dp, blurRadius = 10.dp)
            .padding(4.dp)
      ) {
        Image(
          painter = painterResource(id = R.drawable.lifemate_cloud_icon_1794763013310),
          contentDescription = strings.appName,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(11.dp))
        )
      }
      Spacer(modifier = Modifier.width(12.dp))
      Column {
        Text(
          text = strings.appName,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = palette.textPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = strings.tagline,
          style = MaterialTheme.typography.labelSmall,
          color = palette.primaryBlue,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
      NeumorphicIconButton(
        icon = Icons.Rounded.NotificationsNone,
        contentDescription = strings.notificationsTitle,
        onClick = onOpenNotifications,
        showBadge = hasUnread,
        modifier = Modifier.testTag("notification_bell_button")
      )

      Box(
        modifier =
          Modifier.testTag("profile_avatar_button")
            .size(48.dp)
            .neumorphicRaised(palette = palette, cornerRadius = 24.dp, elevation = 5.dp, blurRadius = 10.dp)
            .clip(CircleShape)
            .clickable(onClick = onOpenProfile)
            .padding(3.dp),
        contentAlignment = Alignment.Center
      ) {
        if (!photoUrl.isNullOrBlank()) {
          AsyncImage(
            model = photoUrl,
            contentDescription = strings.profileTitle,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().clip(CircleShape)
          )
        } else {
          Box(
            modifier = Modifier.fillMaxSize().clip(CircleShape).background(palette.primaryGradient),
            contentAlignment = Alignment.Center
          ) {
            val initial = displayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "L"
            Text(initial, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color.White)
          }
        }
      }
    }
  }
}

@Composable
private fun StorageOverviewCard(
  stats: StorageStats,
  planTier: String,
  language: AppLanguage
) {
  val palette = LocalNeumorphicPalette.current
  val strings = LocalStrings.current
  val animatedFraction by animateFloatAsState(
    targetValue = stats.usageFraction.coerceAtLeast(if (stats.totalQuotaBytes > 0) 0.02f else 0f),
    animationSpec = tween(durationMillis = 700),
    label = "storageArc"
  )

  NeumorphicCard(
    modifier = Modifier.fillMaxWidth().testTag("storage_overview_card"),
    cornerRadius = 28.dp,
    contentPadding = 20.dp
  ) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(strings.storageOverview, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
        Box(
          modifier =
            Modifier.neumorphicInset(palette = palette, cornerRadius = 14.dp)
              .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
          Text(
            text = if (planTier == "premium") strings.premiumPlanBadge else strings.freePlanBadge,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = palette.primaryBlue
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp)
      ) {
        Box(
          modifier =
            Modifier.size(124.dp)
              .neumorphicInset(palette = palette, cornerRadius = 62.dp, depth = 5.dp),
          contentAlignment = Alignment.Center
        ) {
          val trackColor = palette.darkShadow.copy(alpha = if (palette.isDark) 0.35f else 0.45f)
          Canvas(modifier = Modifier.size(100.dp)) {
            val strokePx = 11.dp.toPx()
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            val topLeft = Offset(strokePx / 2f, strokePx / 2f)
            drawArc(
              color = trackColor,
              startAngle = -90f,
              sweepAngle = 360f,
              useCenter = false,
              topLeft = topLeft,
              size = arcSize,
              style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            if (animatedFraction > 0f) {
              drawArc(
                brush = Brush.sweepGradient(listOf(BrandSkyAccent, BrandBlueLight, BrandBlueDeep, BrandSkyAccent)),
                startAngle = -90f,
                sweepAngle = 360f * animatedFraction,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
              )
            }
          }
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = "${stats.usagePercent}%",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              color = palette.textPrimary
            )
            Text(
              text = "${stats.totalActiveCount} ${strings.itemsCountSuffix}",
              style = MaterialTheme.typography.labelSmall,
              color = palette.textSecondary
            )
          }
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(9.dp)) {
          StorageStatRow(dotColor = BrandBlueLight, label = strings.vaultUsedLabel, value = formatBytes(stats.usedBytes, language))
          StorageStatRow(dotColor = StatusEmerald, label = strings.availableLabel, value = formatBytes(stats.availableBytes, language))
          StorageStatRow(dotColor = palette.textSecondary, label = strings.deviceTotalLabel, value = formatBytes(stats.totalQuotaBytes, language))
        }
      }

      // Real Category Proportion Bar
      StorageCategoryBreakdownBar(stats = stats)
    }
  }
}

@Composable
private fun StorageCategoryBreakdownBar(stats: StorageStats) {
  val palette = LocalNeumorphicPalette.current
  val segments =
    listOf(
      stats.photosBytes to Color(0xFF38BDF8),
      stats.videosBytes to StatusViolet,
      stats.documentsBytes to StatusEmerald,
      stats.audioBytes to StatusAmber,
      stats.apkBytes to Color(0xFF14B8A6),
      stats.archiveBytes to Color(0xFFF97316),
      stats.otherBytes to BrandBlueLight
    ).filter { it.first > 0L }

  if (segments.isEmpty()) return
  val total = segments.sumOf { it.first }.coerceAtLeast(1L)

  Row(
    modifier =
      Modifier.fillMaxWidth()
        .height(10.dp)
        .clip(RoundedCornerShape(5.dp))
        .background(palette.insetSurface)
  ) {
    segments.forEach { (bytes, color) ->
      val weight = (bytes.toFloat() / total.toFloat()).coerceAtLeast(0.03f)
      Box(modifier = Modifier.weight(weight).height(10.dp).background(color))
    }
  }
}

@Composable
private fun ActiveTransfersDashboardCard(
  transfers: List<TransferJob>,
  language: AppLanguage,
  onClick: () -> Unit
) {
  val palette = LocalNeumorphicPalette.current
  val strings = LocalStrings.current
  val latest = transfers.first()

  NeumorphicCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp, onClick = onClick) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = palette.primaryBlue, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(strings.activeTransfersTitle, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
        }
        Text(
          text = "${latest.progressPercent}% • ${formatSpeed(latest.speedBytesPerSec, language)}",
          style = MaterialTheme.typography.labelMedium,
          color = palette.primaryBlue
        )
      }
      Text(latest.fileName, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
      LinearProgressIndicator(
        progress = { latest.progressFraction },
        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
        color = palette.primaryBlue,
        trackColor = palette.insetSurface
      )
    }
  }
}

@Composable
private fun StorageStatRow(dotColor: Color, label: String, value: String) {
  val palette = LocalNeumorphicPalette.current
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(dotColor))
      Spacer(modifier = Modifier.width(8.dp))
      Text(label, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
    }
    Text(value, style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
  }
}

@Composable
private fun ShortcutGrid(
  stats: StorageStats,
  onUploadClick: () -> Unit,
  onPhotosClick: () -> Unit,
  onVideosClick: () -> Unit,
  onDocumentsClick: () -> Unit,
  onAudioClick: () -> Unit,
  onApkClick: () -> Unit,
  onArchiveClick: () -> Unit,
  onMoreClick: () -> Unit
) {
  val strings = LocalStrings.current

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
      ShortcutTile(Modifier.weight(1f).testTag("shortcut_upload"), strings.shortcutUpload, "+", Icons.Rounded.CloudUpload, listOf(BrandBlueLight, BrandBlueDeep), onUploadClick)
      ShortcutTile(Modifier.weight(1f).testTag("shortcut_photos"), strings.shortcutPhotos, "${stats.photosCount}", Icons.Rounded.Image, listOf(Color(0xFF38BDF8), Color(0xFF0284C7)), onPhotosClick)
      ShortcutTile(Modifier.weight(1f).testTag("shortcut_videos"), strings.shortcutVideos, "${stats.videosCount}", Icons.Rounded.VideoLibrary, listOf(Color(0xFF818CF8), Color(0xFF4F46E5)), onVideosClick)
      ShortcutTile(Modifier.weight(1f).testTag("shortcut_documents"), strings.shortcutDocuments, "${stats.documentsCount}", Icons.Rounded.Description, listOf(Color(0xFF34D399), Color(0xFF059669)), onDocumentsClick)
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
      ShortcutTile(Modifier.weight(1f).testTag("shortcut_audio"), strings.shortcutAudio, "${stats.audioCount}", Icons.Rounded.AudioFile, listOf(Color(0xFFFBBF24), Color(0xFFD97706)), onAudioClick)
      ShortcutTile(Modifier.weight(1f).testTag("shortcut_apk"), strings.shortcutApk, "${stats.apkCount}", Icons.Rounded.Android, listOf(Color(0xFF2DD4BF), Color(0xFF0D9488)), onApkClick)
      ShortcutTile(Modifier.weight(1f).testTag("shortcut_archive"), strings.shortcutArchive, "${stats.archiveCount}", Icons.Rounded.FolderZip, listOf(Color(0xFFFB923C), Color(0xFFEA580C)), onArchiveClick)
      ShortcutTile(Modifier.weight(1f).testTag("shortcut_more"), strings.shortcutMore, "•••", Icons.Rounded.Apps, listOf(Color(0xFF60A5FA), Color(0xFF2563EB)), onMoreClick)
    }
  }
}

@Composable
private fun ShortcutTile(
  modifier: Modifier = Modifier,
  title: String,
  subtitle: String,
  icon: ImageVector,
  gradient: List<Color>,
  onClick: () -> Unit
) {
  val palette = LocalNeumorphicPalette.current
  NeumorphicCard(
    modifier = modifier,
    cornerRadius = 20.dp,
    elevation = 5.dp,
    blurRadius = 10.dp,
    contentPadding = 10.dp,
    onClick = onClick
  ) {
    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
      NeumorphicBadgeIcon(icon = icon, contentDescription = title, gradientColors = gradient, containerSize = 40.dp, iconSize = 20.dp)
      Spacer(modifier = Modifier.height(8.dp))
      Text(title, style = MaterialTheme.typography.labelMedium, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
      Spacer(modifier = Modifier.height(2.dp))
      Text(subtitle, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, maxLines = 1)
    }
  }
}

@Composable
private fun QuickAccessSection(
  files: List<CloudFileItem>,
  language: AppLanguage,
  onSeeAll: () -> Unit,
  onSelectFile: (CloudFileItem) -> Unit
) {
  val palette = LocalNeumorphicPalette.current
  val strings = LocalStrings.current

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(strings.quickAccessTitle, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
      if (files.isNotEmpty()) {
        Text(
          text = strings.seeAll,
          style = MaterialTheme.typography.labelMedium,
          color = palette.primaryBlue,
          modifier =
            Modifier.clip(RoundedCornerShape(10.dp))
              .clickable(onClick = onSeeAll)
              .padding(horizontal = 8.dp, vertical = 4.dp)
        )
      }
    }

    if (files.isEmpty()) {
      NeumorphicCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier = Modifier.size(40.dp).neumorphicInset(palette = palette, cornerRadius = 12.dp),
            contentAlignment = Alignment.Center
          ) {
            Icon(Icons.Rounded.Star, contentDescription = null, tint = StatusAmber, modifier = Modifier.size(20.dp))
          }
          Spacer(modifier = Modifier.width(12.dp))
          Text(strings.quickAccessEmpty, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
        }
      }
    } else {
      LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        items(files, key = { it.id }) { file ->
          NeumorphicCard(
            modifier = Modifier.width(152.dp),
            cornerRadius = 20.dp,
            contentPadding = 14.dp,
            onClick = { onSelectFile(file) }
          ) {
            Column {
              categoryBadge(file)
              Spacer(modifier = Modifier.height(10.dp))
              Text(file.name, style = MaterialTheme.typography.labelLarge, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = if (file.isFolder) strings.newFolder else formatBytes(file.sizeBytes, language),
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary,
                maxLines = 1
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun FileRowCard(
  file: CloudFileItem,
  language: AppLanguage,
  isSelected: Boolean = false,
  selectionMode: Boolean = false,
  onClick: () -> Unit,
  onToggleFavorite: () -> Unit,
  onToggleSelect: (() -> Unit)? = null
) {
  val palette = LocalNeumorphicPalette.current
  val strings = LocalStrings.current

  NeumorphicCard(
    modifier = Modifier.fillMaxWidth(),
    cornerRadius = 20.dp,
    elevation = if (isSelected) 2.dp else 5.dp,
    blurRadius = 10.dp,
    contentPadding = 14.dp,
    onClick = if (selectionMode && onToggleSelect != null) onToggleSelect else onClick
  ) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
      categoryBadge(file)
      Spacer(modifier = Modifier.width(14.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(file.name, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text =
            if (file.isFolder) file.folderPath
            else "${formatBytes(file.sizeBytes, language)} • ${file.fileCategory.key.uppercase()}" + if (file.isHidden) " • ${strings.hiddenFolderTag}" else "",
          style = MaterialTheme.typography.labelSmall,
          color = if (isSelected) palette.primaryBlue else palette.textSecondary,
          maxLines = 1
        )
      }
      if (onToggleSelect != null && selectionMode) {
        Text(
          text = if (isSelected) "✓" else "○",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = if (isSelected) palette.primaryBlue else palette.textSecondary,
          modifier = Modifier.padding(horizontal = 8.dp)
        )
      } else {
        IconButton(onClick = onToggleFavorite) {
          Icon(
            imageVector = if (file.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
            contentDescription = if (file.isFavorite) strings.unfavoriteAction else strings.favoriteAction,
            tint = if (file.isFavorite) StatusAmber else palette.textSecondary
          )
        }
      }
    }
  }
}

@Composable
fun categoryBadge(file: CloudFileItem) {
  if (file.isFolder) {
    NeumorphicBadgeIcon(Icons.Rounded.Folder, null, listOf(BrandBlueLight, BrandBlueDeep), containerSize = 42.dp, iconSize = 20.dp)
    return
  }
  val (icon, gradient) =
    when (file.fileCategory) {
      FileCategory.PHOTO -> Icons.Rounded.Image to listOf(Color(0xFF38BDF8), Color(0xFF0284C7))
      FileCategory.VIDEO -> Icons.Rounded.VideoLibrary to listOf(StatusViolet, Color(0xFF4338CA))
      FileCategory.DOCUMENT -> Icons.Rounded.Description to listOf(StatusEmerald, Color(0xFF047857))
      FileCategory.AUDIO -> Icons.Rounded.AudioFile to listOf(StatusAmber, Color(0xFFD97706))
      FileCategory.APK -> Icons.Rounded.Android to listOf(Color(0xFF2DD4BF), Color(0xFF0D9488))
      FileCategory.ARCHIVE -> Icons.Rounded.FolderZip to listOf(Color(0xFFFB923C), Color(0xFFEA580C))
      FileCategory.OTHER -> Icons.Rounded.InsertDriveFile to listOf(BrandBlueLight, BrandBlueDeep)
    }
  NeumorphicBadgeIcon(icon = icon, contentDescription = null, gradientColors = gradient, containerSize = 42.dp, iconSize = 20.dp)
}

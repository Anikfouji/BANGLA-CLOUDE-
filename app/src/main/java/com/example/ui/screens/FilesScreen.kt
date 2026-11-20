package com.example.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CloudFileItem
import com.example.data.model.FileCategory
import com.example.data.preferences.FileSortOrder
import com.example.localization.AppLanguage
import com.example.localization.LocalStrings
import com.example.localization.formatBytes
import com.example.ui.theme.LocalNeumorphicPalette
import com.example.ui.theme.NeumorphicCard
import com.example.ui.theme.NeumorphicIconButton
import com.example.ui.theme.NeumorphicPrimaryButton
import com.example.ui.theme.StatusCoral
import com.example.ui.theme.neumorphicInset
import com.example.ui.theme.neumorphicRaised
import com.example.ui.viewmodel.ClipboardState

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FilesScreen(
  files: List<CloudFileItem>,
  selectedCategory: FileCategory?,
  searchQuery: String,
  currentFolderPath: String,
  isGridView: Boolean,
  sortOrder: FileSortOrder,
  showHiddenFiles: Boolean,
  selectedFileIds: Set<String>,
  clipboard: ClipboardState,
  language: AppLanguage,
  onSelectCategory: (FileCategory?) -> Unit,
  onSearchChange: (String) -> Unit,
  onNavigateUp: () -> Unit,
  onOpenFolder: (CloudFileItem) -> Unit,
  onToggleGridView: () -> Unit,
  onCycleSortOrder: () -> Unit,
  onToggleSelect: (String) -> Unit,
  onClearSelection: () -> Unit,
  onCopySelected: () -> Unit,
  onCutSelected: () -> Unit,
  onPasteHere: () -> Unit,
  onCompressSelected: (String) -> Unit,
  onNewFolderClick: () -> Unit,
  onOpenRecycleBin: () -> Unit,
  onOpenUpload: () -> Unit,
  onToggleFavorite: (CloudFileItem) -> Unit,
  onPreviewFile: (CloudFileItem) -> Unit,
  onInspectFile: (CloudFileItem) -> Unit
) {
  val palette = LocalNeumorphicPalette.current
  val strings = LocalStrings.current
  val selectionMode = selectedFileIds.isNotEmpty()
  var showZipDialog by remember { mutableStateOf(false) }

  val displayedFiles =
    remember(files, selectedCategory, searchQuery, currentFolderPath, sortOrder, showHiddenFiles) {
      val base =
        files.filter { item ->
          val hiddenAllowed = showHiddenFiles || !item.isHidden
          val matchesFolder =
            selectedCategory != null || searchQuery.isNotBlank() || item.folderPath == currentFolderPath
          val matchesCategory =
            selectedCategory == null || (!item.isFolder && item.fileCategory == selectedCategory)
          val matchesSearch =
            searchQuery.isBlank() || item.name.contains(searchQuery.trim(), ignoreCase = true)
          hiddenAllowed && matchesFolder && matchesCategory && matchesSearch
        }
      when (sortOrder) {
        FileSortOrder.NAME_ASC -> base.sortedWith(compareByDescending<CloudFileItem> { it.isFolder }.thenBy { it.name.lowercase() })
        FileSortOrder.SIZE_DESC -> base.sortedWith(compareByDescending<CloudFileItem> { it.isFolder }.thenByDescending { it.sizeBytes })
        FileSortOrder.DATE_DESC -> base.sortedWith(compareByDescending<CloudFileItem> { it.isFolder }.thenByDescending { it.createdAt?.seconds ?: 0L })
      }
    }

  Box(modifier = Modifier.fillMaxSize().background(palette.background), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 680.dp).fillMaxSize(),
      contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 112.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            if (currentFolderPath != "/" && selectedCategory == null && searchQuery.isBlank()) {
              NeumorphicIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = strings.rootFolderLabel,
                onClick = onNavigateUp
              )
              Spacer(modifier = Modifier.width(10.dp))
            }
            Column {
              Text(
                text = if (currentFolderPath == "/") strings.navFiles else currentFolderPath.substringAfterLast('/'),
                style = MaterialTheme.typography.headlineSmall,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              if (currentFolderPath != "/") {
                Text(currentFolderPath, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
              }
            }
          }

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NeumorphicIconButton(
              icon = if (isGridView) Icons.Rounded.ViewList else Icons.Rounded.GridView,
              contentDescription = if (isGridView) strings.listViewLabel else strings.gridViewLabel,
              onClick = onToggleGridView
            )
            NeumorphicIconButton(
              icon = Icons.Rounded.CreateNewFolder,
              contentDescription = strings.newFolder,
              onClick = onNewFolderClick,
              modifier = Modifier.testTag("new_folder_button")
            )
            NeumorphicIconButton(
              icon = Icons.Rounded.DeleteOutline,
              contentDescription = strings.recycleBinTitle,
              onClick = onOpenRecycleBin,
              modifier = Modifier.testTag("recycle_bin_button")
            )
          }
        }
      }

      // Search & Sort Row
      item {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
          Row(
            modifier = Modifier.weight(1f).neumorphicInset(palette = palette, cornerRadius = 18.dp).padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Box(modifier = Modifier.weight(1f)) {
              if (searchQuery.isEmpty()) {
                Text(strings.searchFilesPlaceholder, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
              }
              BasicTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = palette.textPrimary),
                cursorBrush = SolidColor(palette.primaryBlue),
                modifier = Modifier.fillMaxWidth().testTag("files_search_input")
              )
            }
          }
          NeumorphicIconButton(
            icon = Icons.Rounded.Sort,
            contentDescription = strings.sortByDate,
            onClick = onCycleSortOrder
          )
          NeumorphicIconButton(
            icon = Icons.Rounded.Checklist,
            contentDescription = strings.selectedCountSuffix,
            tint = if (selectionMode) palette.primaryBlue else palette.textPrimary,
            onClick = {
              if (selectionMode) onClearSelection()
              else displayedFiles.firstOrNull()?.let { onToggleSelect(it.id) }
            }
          )
        }
      }

      // Multi-select or Clipboard Action Strip
      if (selectionMode || clipboard.items.isNotEmpty()) {
        item {
          NeumorphicCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp, contentPadding = 12.dp) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              if (selectionMode) {
                Text(
                  text = "${selectedFileIds.size} ${strings.selectedCountSuffix}",
                  style = MaterialTheme.typography.labelLarge,
                  color = palette.primaryBlue
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                  IconButton(onClick = onCopySelected) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = strings.copyAction, tint = palette.primaryBlue)
                  }
                  IconButton(onClick = onCutSelected) {
                    Icon(Icons.Rounded.ContentCut, contentDescription = strings.cutAction, tint = palette.primaryBlue)
                  }
                  IconButton(onClick = { showZipDialog = true }) {
                    Icon(Icons.Rounded.FolderZip, contentDescription = strings.compressZipAction, tint = palette.primaryBlue)
                  }
                  IconButton(onClick = onClearSelection) {
                    Icon(Icons.Rounded.Close, contentDescription = strings.clearSelectionAction, tint = StatusCoral)
                  }
                }
              } else {
                Text(
                  text = "${clipboard.items.size} ${strings.selectedCountSuffix}",
                  style = MaterialTheme.typography.labelLarge,
                  color = palette.textPrimary
                )
                Row(
                  modifier =
                    Modifier.clip(RoundedCornerShape(12.dp))
                      .background(palette.primaryBlue)
                      .clickable(onClick = onPasteHere)
                      .padding(horizontal = 14.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Icon(Icons.Rounded.ContentPaste, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(strings.pasteHereAction, style = MaterialTheme.typography.labelMedium, color = Color.White)
                }
              }
            }
          }
        }
      }

      // Category Filter Pills (including APK & ZIP/RAR)
      item {
        val categories =
          listOf(
            null to strings.allFilesFilter,
            FileCategory.PHOTO to strings.shortcutPhotos,
            FileCategory.VIDEO to strings.shortcutVideos,
            FileCategory.DOCUMENT to strings.shortcutDocuments,
            FileCategory.AUDIO to strings.shortcutAudio,
            FileCategory.APK to strings.shortcutApk,
            FileCategory.ARCHIVE to strings.shortcutArchive
          )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(categories) { (category, label) ->
            val selected = selectedCategory == category
            Box(
              modifier =
                Modifier.clip(RoundedCornerShape(16.dp))
                  .then(
                    if (selected) Modifier.neumorphicRaised(palette = palette, cornerRadius = 16.dp, elevation = 4.dp, blurRadius = 8.dp)
                    else Modifier.neumorphicInset(palette = palette, cornerRadius = 16.dp)
                  )
                  .clickable { onSelectCategory(category) }
                  .padding(horizontal = 14.dp, vertical = 9.dp)
            ) {
              Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) palette.primaryBlue else palette.textSecondary
              )
            }
          }
        }
      }

      if (displayedFiles.isEmpty()) {
        item {
          NeumorphicCard(modifier = Modifier.fillMaxWidth()) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
              horizontalAlignment = Alignment.CenterHorizontally
            ) {
              Box(
                modifier = Modifier.size(58.dp).neumorphicInset(palette = palette, cornerRadius = 18.dp),
                contentAlignment = Alignment.Center
              ) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = palette.primaryBlue, modifier = Modifier.size(28.dp))
              }
              Spacer(modifier = Modifier.height(12.dp))
              Text(strings.recentFilesEmptyTitle, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
              Spacer(modifier = Modifier.height(6.dp))
              Text(strings.recentFilesEmptySubtitle, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary, textAlign = TextAlign.Center)
              Spacer(modifier = Modifier.height(16.dp))
              NeumorphicPrimaryButton(onClick = onOpenUpload) { Text(strings.uploadFirstFile, color = Color.White) }
            }
          }
        }
      } else if (isGridView) {
        val rows = displayedFiles.chunked(2)
        items(rows) { rowItems ->
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            rowItems.forEach { file ->
              val isSel = file.id in selectedFileIds
              NeumorphicCard(
                modifier =
                  Modifier.weight(1f).combinedClickable(
                    onClick = {
                      when {
                        selectionMode -> onToggleSelect(file.id)
                        file.isFolder -> onOpenFolder(file)
                        else -> onPreviewFile(file)
                      }
                    },
                    onLongClick = { onToggleSelect(file.id) }
                  ),
                cornerRadius = 20.dp,
                contentPadding = 12.dp
              ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    categoryBadge(file)
                    IconButton(onClick = { onInspectFile(file) }) {
                      Icon(Icons.Rounded.MoreVert, contentDescription = strings.fileDetailsTitle, tint = palette.textSecondary)
                    }
                  }
                  Text(
                    text = file.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isSel) palette.primaryBlue else palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                  Text(
                    text = if (file.isFolder) strings.newFolder else formatBytes(file.sizeBytes, language),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                  )
                }
              }
            }
            if (rowItems.size == 1) Spacer(modifier = Modifier.weight(1f))
          }
        }
      } else {
        items(displayedFiles, key = { it.id }) { file ->
          val isSel = file.id in selectedFileIds
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .combinedClickable(
                  onClick = {
                    when {
                      selectionMode -> onToggleSelect(file.id)
                      file.isFolder -> onOpenFolder(file)
                      else -> onPreviewFile(file)
                    }
                  },
                  onLongClick = { onToggleSelect(file.id) }
                ),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Box(modifier = Modifier.weight(1f)) {
              FileRowCard(
                file = file,
                language = language,
                isSelected = isSel,
                selectionMode = selectionMode,
                onClick = {
                  if (selectionMode) onToggleSelect(file.id)
                  else if (file.isFolder) onOpenFolder(file)
                  else onPreviewFile(file)
                },
                onToggleFavorite = { onToggleFavorite(file) },
                onToggleSelect = { onToggleSelect(file.id) }
              )
            }
            Spacer(modifier = Modifier.width(4.dp))
            IconButton(onClick = { onInspectFile(file) }) {
              Icon(Icons.Rounded.MoreVert, contentDescription = strings.fileDetailsTitle, tint = palette.textSecondary)
            }
          }
        }
      }
    }
  }

  if (showZipDialog) {
    var zipName by remember { mutableStateOf("Lifemate_Archive_${System.currentTimeMillis() % 10000}") }
    AlertDialog(
      onDismissRequest = { showZipDialog = false },
      containerColor = palette.surface,
      title = { Text(strings.compressZipAction, color = palette.textPrimary) },
      text = {
        OutlinedTextField(
          value = zipName,
          onValueChange = { zipName = it },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            showZipDialog = false
            onCompressSelected(zipName)
          }
        ) { Text(strings.createAction, color = palette.primaryBlue) }
      },
      dismissButton = {
        TextButton(onClick = { showZipDialog = false }) { Text(strings.cancelAction, color = palette.textSecondary) }
      }
    )
  }
}

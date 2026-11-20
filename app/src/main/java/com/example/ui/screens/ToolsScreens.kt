package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CloudFileItem
import com.example.localization.AppLanguage
import com.example.localization.LocalStrings
import com.example.localization.formatBytes
import com.example.ui.theme.LocalNeumorphicPalette
import com.example.ui.theme.NeumorphicCard
import com.example.ui.theme.NeumorphicIconButton
import com.example.ui.theme.StatusCoral

@Composable
fun DuplicateFinderScreen(
  files: List<CloudFileItem>,
  language: AppLanguage,
  onBack: () -> Unit,
  onMoveToTrash: (CloudFileItem) -> Unit
) {
  val palette = LocalNeumorphicPalette.current
  val strings = LocalStrings.current

  val duplicateGroups =
    remember(files) {
      files
        .filter { !it.isFolder && !it.isTrashed && it.sizeBytes > 0L }
        .groupBy { file ->
          val hash = file.sha256
          if (!hash.isNullOrBlank()) "sha:$hash" else "meta:${file.name.lowercase()}:${file.sizeBytes}"
        }
        .filterValues { it.size > 1 }
        .values
        .toList()
    }

  Box(modifier = Modifier.fillMaxSize().background(palette.background), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 680.dp).fillMaxSize(),
      contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 112.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      item {
        Row(verticalAlignment = Alignment.CenterVertically) {
          NeumorphicIconButton(Icons.AutoMirrored.Rounded.ArrowBack, strings.closeAction, onBack)
          Spacer(modifier = Modifier.width(12.dp))
          Text(strings.toolsDuplicatesTitle, style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
        }
      }
      if (duplicateGroups.isEmpty()) {
        item {
          NeumorphicCard(modifier = Modifier.fillMaxWidth()) {
            Text(strings.noDuplicatesFound, style = MaterialTheme.typography.bodyLarge, color = palette.textSecondary)
          }
        }
      } else {
        duplicateGroups.forEach { group ->
          items(group, key = { it.id }) { file ->
            NeumorphicCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
              Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                categoryBadge(file)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(file.name, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  Text("${formatBytes(file.sizeBytes, language)} • ${file.folderPath}", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                }
                IconButton(onClick = { onMoveToTrash(file) }) {
                  Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.moveToTrashAction, tint = StatusCoral)
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun LargeFilesScreen(
  files: List<CloudFileItem>,
  language: AppLanguage,
  onBack: () -> Unit,
  onSelectFile: (CloudFileItem) -> Unit
) {
  val palette = LocalNeumorphicPalette.current
  val strings = LocalStrings.current

  val largeFiles =
    remember(files) {
      files.filter { !it.isFolder && !it.isTrashed && it.sizeBytes >= 1_048_576L }
        .sortedByDescending { it.sizeBytes }
    }

  Box(modifier = Modifier.fillMaxSize().background(palette.background), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 680.dp).fillMaxSize(),
      contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 112.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      item {
        Row(verticalAlignment = Alignment.CenterVertically) {
          NeumorphicIconButton(Icons.AutoMirrored.Rounded.ArrowBack, strings.closeAction, onBack)
          Spacer(modifier = Modifier.width(12.dp))
          Text(strings.toolsLargeFilesTitle, style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
        }
      }
      if (largeFiles.isEmpty()) {
        item {
          NeumorphicCard(modifier = Modifier.fillMaxWidth()) {
            Text(strings.noLargeFilesFound, style = MaterialTheme.typography.bodyLarge, color = palette.textSecondary)
          }
        }
      } else {
        items(largeFiles, key = { it.id }) { file ->
          NeumorphicCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp, onClick = { onSelectFile(file) }) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
              categoryBadge(file)
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(file.name, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${formatBytes(file.sizeBytes, language)} • ${file.folderPath}", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
              }
            }
          }
        }
      }
    }
  }
}

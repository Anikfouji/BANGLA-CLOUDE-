package com.example.data.local

import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.StatFs
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import com.example.data.model.CloudFileItem
import com.example.data.model.FileCategory
import com.example.data.model.PrivateVaultEntry
import com.example.security.VaultCryptoManager
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class DeviceStorageTelemetry(
  val totalBytes: Long,
  val availableBytes: Long,
  val usedBytes: Long
)

data class ImportedFileResult(
  val name: String,
  val mimeType: String,
  val sizeBytes: Long,
  val localFilePath: String,
  val sha256: String
)

data class ApkPackageMetadata(
  val appLabel: String,
  val packageName: String,
  val versionName: String,
  val versionCode: Long
)

class LocalFileVaultEngine(private val context: Context) {
  private val appContext = context.applicationContext
  private val rootVaultDir = File(appContext.filesDir, "lifemate_vault")
  val workspaceDir = File(rootVaultDir, "workspace").apply { mkdirs() }
  private val privateVaultDir = File(rootVaultDir, "private_vault").apply { mkdirs() }
  private val privateIndexFile = File(privateVaultDir, "vault_index.json")
  val receivedDir = File(appContext.filesDir, "fastshare_received").apply { mkdirs() }

  fun readDeviceStorageTelemetry(): DeviceStorageTelemetry {
    return runCatching {
      val stat = StatFs(appContext.filesDir.absolutePath)
      val total = stat.totalBytes.coerceAtLeast(0L)
      val available = stat.availableBytes.coerceAtLeast(0L)
      val used = (total - available).coerceAtLeast(0L)
      DeviceStorageTelemetry(totalBytes = total, availableBytes = available, usedBytes = used)
    }.getOrDefault(DeviceStorageTelemetry(0L, 0L, 0L))
  }

  suspend fun importUriToWorkspace(uri: Uri): ImportedFileResult? =
    withContext(Dispatchers.IO) {
      val (rawName, mimeType) = queryUriNameAndMime(uri)
      val safeName = sanitizeFilename(rawName)
      val destFile = File(workspaceDir, "${UUID.randomUUID()}_$safeName")
      val copied =
        runCatching {
          appContext.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(destFile).use { output -> input.copyTo(output, bufferSize = 16 * 1024) }
            true
          } ?: false
        }.getOrDefault(false)
      if (!copied || !destFile.exists()) {
        destFile.delete()
        return@withContext null
      }
      val realSize = destFile.length()
      val hash = runCatching { VaultCryptoManager.computeSha256(destFile) }.getOrDefault("")
      ImportedFileResult(
        name = safeName,
        mimeType = mimeType,
        sizeBytes = realSize,
        localFilePath = destFile.absolutePath,
        sha256 = hash
      )
    }

  suspend fun importFolderTree(treeUri: Uri): List<ImportedFileResult> =
    withContext(Dispatchers.IO) {
      val results = mutableListOf<ImportedFileResult>()
      runCatching {
        val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, treeDocId)
        val projection =
          arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE
          )
        appContext.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
          val idIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
          val nameIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
          val mimeIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)
          while (cursor.moveToNext() && results.size < 40) {
            val docId = cursor.getString(idIdx)
            val mime = cursor.getString(mimeIdx) ?: "application/octet-stream"
            if (mime != DocumentsContract.Document.MIME_TYPE_DIR) {
              val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
              importUriToWorkspace(docUri)?.let { imported ->
                val displayName = cursor.getString(nameIdx)
                results +=
                  if (!displayName.isNullOrBlank()) imported.copy(name = sanitizeFilename(displayName))
                  else imported
              }
            }
          }
        }
      }
      results
    }

  suspend fun createNoteFile(title: String, content: String): ImportedFileResult =
    withContext(Dispatchers.IO) {
      val cleanBase = sanitizeFilename(title.trim().ifBlank { "Note_${System.currentTimeMillis()}" })
      val fileName =
        if (cleanBase.endsWith(".txt", ignoreCase = true) || cleanBase.endsWith(".md", ignoreCase = true)) {
          cleanBase
        } else {
          "$cleanBase.txt"
        }
      val dest = File(workspaceDir, "${UUID.randomUUID()}_$fileName")
      dest.writeText(content, Charsets.UTF_8)
      val hash = runCatching { VaultCryptoManager.computeSha256(dest) }.getOrDefault("")
      ImportedFileResult(
        name = fileName,
        mimeType = "text/plain",
        sizeBytes = dest.length(),
        localFilePath = dest.absolutePath,
        sha256 = hash
      )
    }

  suspend fun copyLocalFile(sourcePath: String, displayName: String): ImportedFileResult? =
    withContext(Dispatchers.IO) {
      val source = resolveReadableFile(sourcePath) ?: return@withContext null
      val safeName = sanitizeFilename(displayName)
      val dest = File(workspaceDir, "${UUID.randomUUID()}_$safeName")
      source.copyTo(dest, overwrite = true)
      val hash = runCatching { VaultCryptoManager.computeSha256(dest) }.getOrDefault("")
      ImportedFileResult(
        name = safeName,
        mimeType = guessMimeFromExtension(safeName),
        sizeBytes = dest.length(),
        localFilePath = dest.absolutePath,
        sha256 = hash
      )
    }

  suspend fun compressFilesToZip(files: List<CloudFileItem>, archiveName: String): ImportedFileResult? =
    withContext(Dispatchers.IO) {
      val safeZipName =
        sanitizeFilename(archiveName.ifBlank { "lifemate_archive" }).let {
          if (it.endsWith(".zip", ignoreCase = true)) it else "$it.zip"
        }
      val destZip = File(workspaceDir, "${UUID.randomUUID()}_$safeZipName")
      var addedEntries = 0
      ZipOutputStream(FileOutputStream(destZip)).use { zos ->
        val usedNames = mutableSetOf<String>()
        files.forEach { item ->
          val src = item.localUri?.let { resolveReadableFile(it) }
          if (src != null && src.exists() && src.isFile) {
            var entryName = sanitizeFilename(item.name)
            while (!usedNames.add(entryName)) {
              entryName = "${UUID.randomUUID().toString().take(4)}_$entryName"
            }
            zos.putNextEntry(ZipEntry(entryName))
            FileInputStream(src).use { fis -> fis.copyTo(zos, bufferSize = 16 * 1024) }
            zos.closeEntry()
            addedEntries++
          }
        }
      }
      if (addedEntries == 0) {
        destZip.delete()
        return@withContext null
      }
      val hash = runCatching { VaultCryptoManager.computeSha256(destZip) }.getOrDefault("")
      ImportedFileResult(
        name = safeZipName,
        mimeType = "application/zip",
        sizeBytes = destZip.length(),
        localFilePath = destZip.absolutePath,
        sha256 = hash
      )
    }

  suspend fun extractZipArchive(zipPath: String): List<ImportedFileResult> =
    withContext(Dispatchers.IO) {
      val zipFile = resolveReadableFile(zipPath) ?: return@withContext emptyList()
      val extracted = mutableListOf<ImportedFileResult>()
      val workspaceCanonical = workspaceDir.canonicalPath
      ZipInputStream(FileInputStream(zipFile)).use { zis ->
        var entry = zis.nextEntry
        while (entry != null && extracted.size < 40) {
          if (!entry.isDirectory) {
            val baseName = sanitizeFilename(File(entry.name).name)
            val outFile = File(workspaceDir, "${UUID.randomUUID()}_$baseName")
            if (outFile.canonicalPath.startsWith(workspaceCanonical)) {
              FileOutputStream(outFile).use { fos -> zis.copyTo(fos, bufferSize = 16 * 1024) }
              val hash = runCatching { VaultCryptoManager.computeSha256(outFile) }.getOrDefault("")
              extracted +=
                ImportedFileResult(
                  name = baseName,
                  mimeType = guessMimeFromExtension(baseName),
                  sizeBytes = outFile.length(),
                  localFilePath = outFile.absolutePath,
                  sha256 = hash
                )
            }
          }
          zis.closeEntry()
          entry = zis.nextEntry
        }
      }
      extracted
    }

  suspend fun exportToDestinationUri(localUriOrPath: String, destinationUri: Uri): Boolean =
    withContext(Dispatchers.IO) {
      runCatching {
        val streamProvider = openInputStreamForPathOrUri(localUriOrPath) ?: return@runCatching false
        streamProvider.use { input ->
          appContext.contentResolver.openOutputStream(destinationUri)?.use { output ->
            input.copyTo(output, bufferSize = 16 * 1024)
            true
          } ?: false
        }
      }.getOrDefault(false)
    }

  fun openInputStreamForPathOrUri(localUriOrPath: String) =
    resolveReadableFile(localUriOrPath)?.let { FileInputStream(it) }
      ?: runCatching { appContext.contentResolver.openInputStream(Uri.parse(localUriOrPath)) }.getOrNull()

  fun resolveReadableFile(localUriOrPath: String?): File? {
    if (localUriOrPath.isNullOrBlank()) return null
    val direct = File(localUriOrPath)
    if (direct.exists() && direct.isFile) return direct
    val parsed = runCatching { Uri.parse(localUriOrPath) }.getOrNull()
    if (parsed?.scheme == "file" && !parsed.path.isNullOrBlank()) {
      val f = File(parsed.path!!)
      if (f.exists() && f.isFile) return f
    }
    return null
  }

  fun deleteBackingFile(localUriOrPath: String?) {
    val file = resolveReadableFile(localUriOrPath) ?: return
    if (file.absolutePath.startsWith(rootVaultDir.absolutePath) || file.absolutePath.startsWith(receivedDir.absolutePath)) {
      file.delete()
    }
  }

  suspend fun computeCacheSizeBytes(): Long =
    withContext(Dispatchers.IO) {
      directorySize(appContext.cacheDir) + directorySize(appContext.codeCacheDir)
    }

  suspend fun clearAppCache(): Long =
    withContext(Dispatchers.IO) {
      val before = directorySize(appContext.cacheDir)
      appContext.cacheDir.listFiles()?.forEach { child ->
        if (child.name != "lifemate_vault") child.deleteRecursively()
      }
      before
    }

  suspend fun listPrivateVaultEntries(): List<PrivateVaultEntry> =
    withContext(Dispatchers.IO) { loadPrivateVaultIndex() }

  suspend fun encryptFileToPrivateVault(file: CloudFileItem): PrivateVaultEntry? =
    withContext(Dispatchers.IO) {
      val source = resolveReadableFile(file.localUri) ?: return@withContext null
      val id = UUID.randomUUID().toString()
      val encName = "$id.vault"
      val destEnc = File(privateVaultDir, encName)
      runCatching { VaultCryptoManager.encryptFile(source, destEnc) }.getOrElse {
        destEnc.delete()
        return@withContext null
      }
      val entry =
        PrivateVaultEntry(
          id = id,
          originalName = file.name,
          mimeType = file.mimeType,
          category = FileCategory.detect(file.mimeType, file.name).key,
          originalSizeBytes = source.length(),
          encryptedFileName = encName,
          addedAtMs = System.currentTimeMillis()
        )
      val current = loadPrivateVaultIndex().toMutableList()
      current.add(0, entry)
      savePrivateVaultIndex(current)
      entry
    }

  suspend fun decryptPrivateVaultToTemp(entry: PrivateVaultEntry): File? =
    withContext(Dispatchers.IO) {
      val encFile = File(privateVaultDir, entry.encryptedFileName)
      if (!encFile.exists()) return@withContext null
      val outFile = File(appContext.cacheDir, "vault_preview_${entry.id}_${sanitizeFilename(entry.originalName)}")
      runCatching {
        VaultCryptoManager.decryptFile(encFile, outFile)
        outFile
      }.getOrElse {
        outFile.delete()
        null
      }
    }

  suspend fun deletePrivateVaultEntry(entry: PrivateVaultEntry) =
    withContext(Dispatchers.IO) {
      File(privateVaultDir, entry.encryptedFileName).delete()
      val updated = loadPrivateVaultIndex().filterNot { it.id == entry.id }
      savePrivateVaultIndex(updated)
    }

  fun readApkMetadata(localPath: String?): ApkPackageMetadata? {
    val file = resolveReadableFile(localPath) ?: return null
    return runCatching {
      val pm = appContext.packageManager
      val info =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          pm.getPackageArchiveInfo(file.absolutePath, PackageManager.PackageInfoFlags.of(0L))
        } else {
          @Suppress("DEPRECATION")
          pm.getPackageArchiveInfo(file.absolutePath, 0)
        } ?: return null
      val label =
        info.applicationInfo?.let { appInfo ->
          appInfo.sourceDir = file.absolutePath
          appInfo.publicSourceDir = file.absolutePath
          pm.getApplicationLabel(appInfo).toString()
        } ?: file.name
      val versionCode =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.longVersionCode
        else @Suppress("DEPRECATION") info.versionCode.toLong()
      ApkPackageMetadata(
        appLabel = label,
        packageName = info.packageName ?: "unknown.package",
        versionName = info.versionName ?: "1.0",
        versionCode = versionCode
      )
    }.getOrNull()
  }

  private fun queryUriNameAndMime(uri: Uri): Pair<String, String> {
    val resolver = appContext.contentResolver
    val mime = resolver.getType(uri) ?: "application/octet-stream"
    var displayName = uri.lastPathSegment ?: "file"
    resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
      if (cursor.moveToFirst()) {
        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (idx >= 0) cursor.getString(idx)?.let { displayName = it }
      }
    }
    return displayName to mime
  }

  private fun directorySize(dir: File?): Long {
    if (dir == null || !dir.exists()) return 0L
    var total = 0L
    dir.walkTopDown().forEach { if (it.isFile) total += it.length() }
    return total
  }

  private fun loadPrivateVaultIndex(): List<PrivateVaultEntry> {
    if (!privateIndexFile.exists()) return emptyList()
    return runCatching {
      val arr = JSONArray(privateIndexFile.readText())
      buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.getJSONObject(i)
          add(
            PrivateVaultEntry(
              id = obj.getString("id"),
              originalName = obj.getString("originalName"),
              mimeType = obj.optString("mimeType", "application/octet-stream"),
              category = obj.optString("category", "other"),
              originalSizeBytes = obj.optLong("originalSizeBytes", 0L),
              encryptedFileName = obj.getString("encryptedFileName"),
              addedAtMs = obj.optLong("addedAtMs", 0L)
            )
          )
        }
      }
    }.getOrDefault(emptyList())
  }

  private fun savePrivateVaultIndex(entries: List<PrivateVaultEntry>) {
    val arr = JSONArray()
    entries.forEach { e ->
      arr.put(
        JSONObject().apply {
          put("id", e.id)
          put("originalName", e.originalName)
          put("mimeType", e.mimeType)
          put("category", e.category)
          put("originalSizeBytes", e.originalSizeBytes)
          put("encryptedFileName", e.encryptedFileName)
          put("addedAtMs", e.addedAtMs)
        }
      )
    }
    privateIndexFile.writeText(arr.toString())
  }

  companion object {
    fun sanitizeFilename(name: String): String =
      name.replace(Regex("[\\\\/:*?\"<>|]"), "_").trim().ifBlank { "file" }.take(180)

    fun guessMimeFromExtension(name: String): String =
      when (name.substringAfterLast('.', "").lowercase()) {
        "jpg", "jpeg" -> "image/jpeg"
        "png" -> "image/png"
        "webp" -> "image/webp"
        "gif" -> "image/gif"
        "mp4" -> "video/mp4"
        "mkv" -> "video/x-matroska"
        "mp3" -> "audio/mpeg"
        "wav" -> "audio/wav"
        "m4a" -> "audio/mp4"
        "pdf" -> "application/pdf"
        "txt", "md", "log", "csv" -> "text/plain"
        "json" -> "application/json"
        "zip" -> "application/zip"
        "rar" -> "application/vnd.rar"
        "apk" -> "application/vnd.android.package-archive"
        else -> "application/octet-stream"
      }
  }
}

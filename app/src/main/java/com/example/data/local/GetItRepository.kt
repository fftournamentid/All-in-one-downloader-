package com.example.data.local

import android.content.Context
import android.os.Environment
import android.os.StatFs
import com.example.data.model.BrowserHistoryEntity
import com.example.data.model.DownloadItemEntity
import com.example.data.model.ShortcutEntity
import com.example.data.model.StorageInfo
import com.example.data.model.StorageLocation
import com.example.data.model.UserSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File

class GetItRepository(
    private val context: Context,
    private val db: GetItDatabase,
    val settingsStore: SettingsDataStore
) {
    private val downloadDao = db.downloadDao()
    private val shortcutDao = db.shortcutDao()
    private val historyDao = db.browserHistoryDao()

    val activeDownloads: Flow<List<DownloadItemEntity>> = downloadDao.observeActiveDownloads()
    val finishedDownloads: Flow<List<DownloadItemEntity>> = downloadDao.observeFinishedDownloads()
    val privateDownloads: Flow<List<DownloadItemEntity>> = downloadDao.observePrivateDownloads()
    val shortcuts: Flow<List<ShortcutEntity>> = shortcutDao.observeAll()
    val browserHistory: Flow<List<BrowserHistoryEntity>> = historyDao.observeRecent()
    val settings: Flow<UserSettings> = settingsStore.settingsFlow

    suspend fun ensureDefaultShortcuts() {
        if (shortcutDao.count() == 0) {
            shortcutDao.insertAll(GetItDatabase.defaultShortcuts)
        }
    }

    suspend fun addShortcut(title: String, url: String, colorHex: Long) {
        val cleanUrl = if (url.startsWith("http://") || url.startsWith("https://")) url else "https://$url"
        val badge = title.trim().take(2).uppercase().ifEmpty { "W" }
        shortcutDao.insert(
            ShortcutEntity(
                title = title.trim(),
                url = cleanUrl,
                colorHex = colorHex,
                badgeText = badge,
                isDefault = false
            )
        )
    }

    suspend fun removeShortcut(id: Long) = shortcutDao.deleteById(id)

    suspend fun recordBrowserVisit(title: String, url: String) {
        if (url.startsWith("http")) {
            historyDao.insert(BrowserHistoryEntity(title = title.ifBlank { url }, url = url))
        }
    }

    suspend fun deleteBrowserHistoryItem(id: Long) = historyDao.deleteById(id)

    suspend fun clearBrowserHistory() = historyDao.clearAll()

    suspend fun clearHistorySince(sinceTimestamp: Long) = withContext(Dispatchers.IO) {
        historyDao.deleteSince(sinceTimestamp)
        downloadDao.clearPublicHistorySince(sinceTimestamp)
    }

    suspend fun insertDownload(item: DownloadItemEntity): Long = downloadDao.insert(item)

    suspend fun getDownloadById(id: Long): DownloadItemEntity? = downloadDao.getById(id)

    suspend fun updateDownload(item: DownloadItemEntity) = downloadDao.update(item)

    suspend fun updateDownloadStatus(id: Long, status: String, errorMessage: String? = null) =
        downloadDao.updateStatus(id, status, errorMessage)

    suspend fun updateDownloadProgress(
        id: Long,
        downloaded: Long,
        total: Long,
        speed: Long,
        status: String
    ) = downloadDao.updateProgress(id, downloaded, total, speed, status)

    suspend fun getPendingOrActiveDownloads(): List<DownloadItemEntity> =
        downloadDao.getPendingOrActive()

    fun getPublicDownloadDir(location: StorageLocation): File {
        val externalDirs = context.getExternalFilesDirs(Environment.DIRECTORY_DOWNLOADS)
        val baseDir = if (location == StorageLocation.SD_CARD && externalDirs.size > 1 && externalDirs[1] != null) {
            externalDirs[1]!!
        } else {
            externalDirs.firstOrNull() ?: File(context.filesDir, "downloads")
        }
        val dir = File(baseDir, "GetIt")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun getPrivateVaultDir(): File {
        val dir = File(context.filesDir, "private_vault")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun createUniqueFile(directory: File, rawFileName: String): File {
        val sanitized = sanitizeFileName(rawFileName)
        var candidate = File(directory, sanitized)
        if (!candidate.exists()) return candidate
        val dotIndex = sanitized.lastIndexOf('.')
        val base = if (dotIndex > 0) sanitized.substring(0, dotIndex) else sanitized
        val ext = if (dotIndex > 0) sanitized.substring(dotIndex) else ""
        var counter = 1
        while (candidate.exists()) {
            candidate = File(directory, "${base}_($counter)$ext")
            counter++
        }
        return candidate
    }

    suspend fun renameDownload(item: DownloadItemEntity, newNameRaw: String): Boolean =
        withContext(Dispatchers.IO) {
            val clean = sanitizeFileName(newNameRaw)
            if (clean.isBlank()) return@withContext false
            val oldFile = File(item.filePath)
            val parent = oldFile.parentFile ?: return@withContext false
            val newFile = File(parent, clean)
            if (newFile.absolutePath == oldFile.absolutePath) return@withContext true
            val renamed = if (oldFile.exists()) oldFile.renameTo(newFile) else true
            if (renamed) {
                downloadDao.updateNameAndPath(item.id, clean, newFile.absolutePath)
            }
            renamed
        }

    suspend fun togglePrivateFolder(
        item: DownloadItemEntity,
        moveToPrivate: Boolean,
        storageLocation: StorageLocation
    ): Boolean = withContext(Dispatchers.IO) {
        val source = File(item.filePath)
        val targetDir = if (moveToPrivate) getPrivateVaultDir() else getPublicDownloadDir(storageLocation)
        val target = createUniqueFile(targetDir, item.fileName)
        val moved = if (source.exists()) {
            try {
                if (source.renameTo(target)) {
                    true
                } else {
                    source.copyTo(target, overwrite = true)
                    source.delete()
                    true
                }
            } catch (_: Exception) {
                false
            }
        } else {
            true
        }
        if (moved) {
            downloadDao.updatePrivacyAndPath(item.id, moveToPrivate, target.absolutePath)
        }
        moved
    }

    suspend fun deleteDownload(item: DownloadItemEntity, deleteFileFromDisk: Boolean = true) =
        withContext(Dispatchers.IO) {
            if (deleteFileFromDisk && item.filePath.isNotBlank()) {
                runCatching { File(item.filePath).delete() }
            }
            downloadDao.deleteById(item.id)
        }

    suspend fun clearPublicFinishedHistory() = withContext(Dispatchers.IO) {
        downloadDao.clearPublicHistory()
    }

    suspend fun readStorageInfo(location: StorageLocation): StorageInfo = withContext(Dispatchers.IO) {
        val dir = getPublicDownloadDir(location)
        val stat = StatFs(dir.absolutePath)
        val freeBytes = stat.availableBytes
        val totalBytes = stat.totalBytes
        val usedByApp = (dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }) +
            (getPrivateVaultDir().walkTopDown().filter { it.isFile }.sumOf { it.length() })
        val externalDirs = context.getExternalFilesDirs(Environment.DIRECTORY_DOWNLOADS)
        val hasSdCard = externalDirs.size > 1 && externalDirs[1] != null
        StorageInfo(
            freeBytes = freeBytes,
            totalBytes = totalBytes,
            appDownloadsBytes = usedByApp,
            hasSdCard = hasSdCard
        )
    }

    companion object {
        fun sanitizeFileName(raw: String): String {
            val cleaned = raw
                .substringAfterLast('/')
                .substringBefore('?')
                .substringBefore('#')
                .replace(Regex("[\\\\/:*?\"<>|]"), "_")
                .trim()
                .trimStart('.')
            return cleaned.ifBlank { "download_${System.currentTimeMillis()}" }.take(120)
        }
    }
}

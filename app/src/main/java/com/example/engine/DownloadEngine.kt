package com.example.engine

import com.example.data.local.GetItRepository
import com.example.data.model.DownloadItemEntity
import com.example.data.model.DownloadStatus
import com.example.data.model.MediaCategory
import com.example.data.model.StorageLocation
import com.example.data.model.UserSettings
import com.example.util.FormatUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class DownloadEngine(
    private val repository: GetItRepository,
    private val networkMonitor: NetworkMonitor,
    private val notificationHelper: DownloadNotificationHelper
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val runningJobs = ConcurrentHashMap<Long, Job>()
    @Volatile
    private var currentSettings: UserSettings = UserSettings()

    private val _completedEvents = MutableSharedFlow<DownloadItemEntity>(extraBufferCapacity = 8)
    val completedEvents: SharedFlow<DownloadItemEntity> = _completedEvents.asSharedFlow()

    companion object {
        private const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
    }

    fun updateSettings(settings: UserSettings) {
        currentSettings = settings
        reconcileQueue()
    }

    fun onNetworkChanged(status: NetworkStatus) {
        if (currentSettings.wifiOnly && !status.isWifiConnected) {
            pauseAllForWifi()
        } else if (status.isOnline) {
            reconcileQueue()
        }
    }

    suspend fun enqueueDownload(
        url: String,
        fileName: String,
        mimeType: String,
        category: MediaCategory,
        totalBytes: Long,
        storageOverride: StorageLocation? = null
    ): Long {
        val location = storageOverride ?: currentSettings.storageLocation
        val dir = repository.getPublicDownloadDir(location)
        val file = repository.createUniqueFile(dir, fileName)
        val network = networkMonitor.readCurrentStatus()
        val initialStatus = if (currentSettings.wifiOnly && !network.isWifiConnected) {
            DownloadStatus.WAITING_WIFI
        } else {
            DownloadStatus.QUEUED
        }
        val entity = DownloadItemEntity(
            url = url,
            fileName = file.name,
            mimeType = mimeType,
            category = category.name,
            filePath = file.absolutePath,
            totalBytes = totalBytes,
            downloadedBytes = 0L,
            status = initialStatus.name,
            createdAt = System.currentTimeMillis()
        )
        val id = repository.insertDownload(entity)
        reconcileQueue()
        return id
    }

    fun pauseDownload(id: Long) {
        runningJobs.remove(id)?.cancel()
        scope.launch {
            repository.updateDownloadStatus(id, DownloadStatus.PAUSED.name)
            notificationHelper.cancel(id)
            reconcileQueue()
        }
    }

    fun resumeDownload(id: Long) {
        scope.launch {
            val network = networkMonitor.readCurrentStatus()
            val nextStatus = if (currentSettings.wifiOnly && !network.isWifiConnected) {
                DownloadStatus.WAITING_WIFI.name
            } else {
                DownloadStatus.QUEUED.name
            }
            repository.updateDownloadStatus(id, nextStatus, null)
            reconcileQueue()
        }
    }

    fun cancelDownload(id: Long) {
        runningJobs.remove(id)?.cancel()
        scope.launch {
            val item = repository.getDownloadById(id)
            if (item != null) {
                repository.deleteDownload(item, deleteFileFromDisk = true)
            }
            notificationHelper.cancel(id)
            reconcileQueue()
        }
    }

    private fun pauseAllForWifi() {
        val activeIds = runningJobs.keys.toList()
        activeIds.forEach { id ->
            runningJobs.remove(id)?.cancel()
            notificationHelper.cancel(id)
        }
        scope.launch {
            val pending = repository.getPendingOrActiveDownloads()
            pending.forEach { item ->
                if (item.downloadStatus == DownloadStatus.DOWNLOADING || item.downloadStatus == DownloadStatus.QUEUED) {
                    repository.updateDownloadStatus(item.id, DownloadStatus.WAITING_WIFI.name)
                }
            }
        }
    }

    fun reconcileQueue() {
        scope.launch {
            val network = networkMonitor.readCurrentStatus()
            val pending = repository.getPendingOrActiveDownloads()

            if (currentSettings.wifiOnly && !network.isWifiConnected) {
                pending.forEach { item ->
                    if (item.downloadStatus == DownloadStatus.QUEUED || item.downloadStatus == DownloadStatus.DOWNLOADING) {
                        runningJobs.remove(item.id)?.cancel()
                        repository.updateDownloadStatus(item.id, DownloadStatus.WAITING_WIFI.name)
                    }
                }
                return@launch
            }

            if (!network.isOnline) return@launch

            val maxSlots = currentSettings.maxSimultaneousDownloads.coerceIn(1, 5)
            pending.filter { it.downloadStatus == DownloadStatus.WAITING_WIFI }.forEach { item ->
                repository.updateDownloadStatus(item.id, DownloadStatus.QUEUED.name)
            }

            val updatedPending = repository.getPendingOrActiveDownloads()
            for (item in updatedPending) {
                if (runningJobs.size >= maxSlots) break
                if (runningJobs.containsKey(item.id)) continue
                if (item.downloadStatus == DownloadStatus.QUEUED || item.downloadStatus == DownloadStatus.DOWNLOADING) {
                    startDownloadJob(item)
                }
            }
        }
    }

    private fun startDownloadJob(item: DownloadItemEntity) {
        val job = scope.launch {
            val targetFile = File(item.filePath)
            targetFile.parentFile?.mkdirs()

            try {
                var existingBytes = if (targetFile.exists()) targetFile.length() else 0L
                val requestBuilder = Request.Builder()
                    .url(item.url)
                    .header("User-Agent", USER_AGENT)

                if (existingBytes > 0L) {
                    requestBuilder.header("Range", "bytes=$existingBytes-")
                }

                repository.updateDownloadProgress(
                    id = item.id,
                    downloaded = existingBytes,
                    total = item.totalBytes,
                    speed = 0L,
                    status = DownloadStatus.DOWNLOADING.name
                )

                client.newCall(requestBuilder.build()).execute().use { response ->
                    if (!response.isSuccessful && response.code != 206) {
                        throw IOException("HTTP ${response.code}")
                    }

                    val body = response.body ?: throw IOException("Empty server response")
                    val isPartial = response.code == 206
                    if (!isPartial) {
                        existingBytes = 0L
                    }

                    val contentLength = body.contentLength()
                    val totalBytes = when {
                        isPartial && contentLength > 0L -> existingBytes + contentLength
                        contentLength > 0L -> contentLength
                        else -> item.totalBytes
                    }

                    val bufferSize = if (currentSettings.speedBoostEnabled) 65536 else 16384
                    val buffer = ByteArray(bufferSize)
                    var downloaded = existingBytes
                    var lastReportTime = System.currentTimeMillis()
                    var bytesSinceLastReport = 0L

                    body.byteStream().use { input ->
                        FileOutputStream(targetFile, isPartial).use { output ->
                            while (true) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                downloaded += read
                                bytesSinceLastReport += read

                                val now = System.currentTimeMillis()
                                val elapsed = now - lastReportTime
                                if (elapsed >= 350L) {
                                    val speed = (bytesSinceLastReport * 1000L) / elapsed.coerceAtLeast(1L)
                                    repository.updateDownloadProgress(
                                        id = item.id,
                                        downloaded = downloaded,
                                        total = totalBytes,
                                        speed = speed,
                                        status = DownloadStatus.DOWNLOADING.name
                                    )
                                    val pct = if (totalBytes > 0L) ((downloaded * 100L) / totalBytes).toInt() else -1
                                    val detail = if (totalBytes > 0L) {
                                        "$pct% • ${FormatUtils.formatSpeed(speed)}"
                                    } else {
                                        "${FormatUtils.formatBytes(downloaded)} • ${FormatUtils.formatSpeed(speed)}"
                                    }
                                    notificationHelper.showProgress(
                                        downloadId = item.id,
                                        fileName = item.fileName,
                                        progressPercent = pct,
                                        detailText = detail,
                                        enabledInSettings = currentSettings.notificationsEnabled
                                    )
                                    lastReportTime = now
                                    bytesSinceLastReport = 0L
                                }
                            }
                            output.flush()
                        }
                    }

                    val finalSize = targetFile.length().coerceAtLeast(downloaded)
                    val completedItem = item.copy(
                        totalBytes = finalSize,
                        downloadedBytes = finalSize,
                        status = DownloadStatus.COMPLETED.name,
                        speedBytesPerSec = 0L,
                        errorMessage = null,
                        completedAt = System.currentTimeMillis()
                    )
                    repository.updateDownload(completedItem)
                    notificationHelper.showCompleted(
                        downloadId = item.id,
                        fileName = item.fileName,
                        enabledInSettings = currentSettings.notificationsEnabled
                    )
                    _completedEvents.tryEmit(completedItem)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val reason = e.message ?: "Download interrupted"
                repository.updateDownloadStatus(item.id, DownloadStatus.FAILED.name, reason)
                notificationHelper.showFailed(
                    downloadId = item.id,
                    fileName = item.fileName,
                    reason = reason,
                    enabledInSettings = currentSettings.notificationsEnabled
                )
            } finally {
                runningJobs.remove(item.id)
                reconcileQueue()
            }
        }
        runningJobs[item.id] = job
    }
}

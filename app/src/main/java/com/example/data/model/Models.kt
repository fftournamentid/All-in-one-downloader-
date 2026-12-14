package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class AppTab(val label: String) {
    BROWSER("Browser"),
    PROGRESS("Progress"),
    FINISHED("Finished")
}

enum class HistoryClearRange(val label: String, val subtitle: String, val durationMillis: Long?) {
    ONE_DAY("1 day", "Delete history from the last 24 hours", 24L * 60L * 60L * 1000L),
    SEVEN_DAYS("7 days", "Delete history from the last 7 days", 7L * 24L * 60L * 60L * 1000L),
    THIRTY_DAYS("Last 30 days", "Delete history from the last 30 days", 30L * 24L * 60L * 60L * 1000L),
    PERMANENT("Permanent", "Delete all history from the beginning", null)
}

enum class DownloadStatus {
    QUEUED,
    WAITING_WIFI,
    DOWNLOADING,
    PAUSED,
    COMPLETED,
    FAILED,
    CANCELLED
}

enum class MediaCategory(val label: String) {
    ALL("All"),
    VIDEOS("Videos"),
    MUSIC("Music"),
    IMAGES("Images"),
    DOCUMENTS("Documents")
}

enum class ThemeMode(val label: String) {
    LIGHT("Light"),
    DARK("Dark"),
    SYSTEM("System")
}

enum class SearchEngine(val label: String, val searchUrlTemplate: String) {
    GOOGLE("Google", "https://www.google.com/search?q=%s"),
    DUCKDUCKGO("DuckDuckGo", "https://duckduckgo.com/?q=%s"),
    BING("Bing", "https://www.bing.com/search?q=%s"),
    BRAVE("Brave", "https://search.brave.com/search?q=%s")
}

enum class SortOption(val label: String) {
    DATE_DESC("Newest first"),
    NAME_ASC("Name (A–Z)"),
    SIZE_DESC("Largest first")
}

enum class StorageLocation(val label: String, val description: String) {
    INTERNAL("Internal storage", "App Downloads folder on device"),
    SD_CARD("SD card / External", "Removable external storage if available")
}

@Entity(tableName = "downloads")
data class DownloadItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val url: String,
    val fileName: String,
    val mimeType: String,
    val category: String, // VIDEOS, MUSIC, IMAGES, DOCUMENTS
    val filePath: String,
    val totalBytes: Long = -1L,
    val downloadedBytes: Long = 0L,
    val status: String = DownloadStatus.QUEUED.name,
    val speedBytesPerSec: Long = 0L,
    val errorMessage: String? = null,
    val isPrivate: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long = 0L
) {
    val downloadStatus: DownloadStatus
        get() = runCatching { DownloadStatus.valueOf(status) }.getOrDefault(DownloadStatus.FAILED)

    val mediaCategory: MediaCategory
        get() = runCatching { MediaCategory.valueOf(category) }.getOrDefault(MediaCategory.DOCUMENTS)

    val progressFraction: Float
        get() = when {
            downloadStatus == DownloadStatus.COMPLETED -> 1f
            totalBytes > 0L -> (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
            else -> 0f
        }

    val etaSeconds: Long
        get() = if (totalBytes > downloadedBytes && speedBytesPerSec > 0L) {
            (totalBytes - downloadedBytes) / speedBytesPerSec
        } else {
            -1L
        }
}

@Entity(tableName = "shortcuts")
data class ShortcutEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val url: String,
    val colorHex: Long,
    val badgeText: String,
    val isDefault: Boolean = false
)

@Entity(tableName = "browser_history")
data class BrowserHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val url: String,
    val visitedAt: Long = System.currentTimeMillis()
)

data class DetectedMediaFile(
    val url: String,
    val fileName: String,
    val mimeType: String,
    val category: MediaCategory,
    val sizeBytes: Long = -1L
)

data class BrowserTabState(
    val id: String,
    val title: String = "New Tab",
    val url: String = "",
    val isInBrowser: Boolean = false,
    val isLoading: Boolean = false,
    val loadProgress: Int = 0,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val detectedFiles: List<DetectedMediaFile> = emptyList()
)

data class UserSettings(
    val storageLocation: StorageLocation = StorageLocation.INTERNAL,
    val wifiOnly: Boolean = false,
    val maxSimultaneousDownloads: Int = 3,
    val speedBoostEnabled: Boolean = true,
    val askSaveLocation: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val language: String = "English",
    val searchEngine: SearchEngine = SearchEngine.GOOGLE,
    val notificationsEnabled: Boolean = true,
    val onboardingCompleted: Boolean = false,
    val vaultPinHash: String = "",
    val biometricEnabled: Boolean = false,
    val adsRemoved: Boolean = false
) {
    val hasVaultPin: Boolean get() = vaultPinHash.isNotEmpty()
}

data class StorageInfo(
    val freeBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val appDownloadsBytes: Long = 0L,
    val hasSdCard: Boolean = false
)

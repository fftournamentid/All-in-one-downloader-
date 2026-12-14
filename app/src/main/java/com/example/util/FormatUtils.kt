package com.example.util

import android.net.Uri
import android.webkit.MimeTypeMap
import com.example.data.model.MediaCategory
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ln
import kotlin.math.pow

object FormatUtils {
    fun formatBytes(bytes: Long): String {
        if (bytes < 0L) return "Unknown size"
        if (bytes < 1024L) return "$bytes B"
        val exp = (ln(bytes.toDouble()) / ln(1024.0)).toInt().coerceAtMost(4)
        val unit = listOf("B", "KB", "MB", "GB", "TB")[exp]
        val value = bytes / 1024.0.pow(exp.toDouble())
        return if (exp >= 2) String.format(Locale.US, "%.1f %s", value, unit)
        else String.format(Locale.US, "%.0f %s", value, unit)
    }

    fun formatSpeed(bytesPerSec: Long): String {
        if (bytesPerSec <= 0L) return "0 KB/s"
        return "${formatBytes(bytesPerSec)}/s"
    }

    fun formatEta(seconds: Long): String {
        if (seconds < 0L) return "Calculating…"
        if (seconds < 60L) return "${seconds}s left"
        val mins = seconds / 60L
        val secs = seconds % 60L
        if (mins < 60L) return "${mins}m ${secs}s left"
        val hrs = mins / 60L
        val remMins = mins % 60L
        return "${hrs}h ${remMins}m left"
    }

    fun formatDuration(millis: Long): String {
        if (millis <= 0L) return "00:00"
        val totalSec = millis / 1000L
        val hrs = totalSec / 3600L
        val mins = (totalSec % 3600L) / 60L
        val secs = totalSec % 60L
        return if (hrs > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hrs, mins, secs)
        } else {
            String.format(Locale.US, "%02d:%02d", mins, secs)
        }
    }

    fun formatDate(timestamp: Long): String {
        if (timestamp <= 0L) return ""
        return SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(timestamp))
    }
}

object UrlPolicyValidator {
    private val blockedHosts = setOf(
        "youtube.com",
        "www.youtube.com",
        "m.youtube.com",
        "music.youtube.com",
        "youtu.be",
        "youtube-nocookie.com",
        "www.youtube-nocookie.com",
        "googlevideo.com",
        "ytimg.com",
        "i.ytimg.com",
        "youtubei.googleapis.com"
    )

    private val blockedExecutableExts = setOf("apk", "dex", "jar", "so", "xapk", "apks")

    private val videoExts = setOf("mp4", "m4v", "webm", "mov", "mkv", "avi", "3gp")
    private val audioExts = setOf("mp3", "m4a", "wav", "ogg", "flac", "aac", "opus")
    private val imageExts = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic")
    private val docExts = setOf("pdf", "zip", "rar", "7z", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "csv", "epub", "json")

    val allDirectExtensions: Set<String> = videoExts + audioExts + imageExts + docExts

    fun isBlockedSite(url: String): Boolean {
        val trimmed = url.trim()
        val lower = trimmed.lowercase(Locale.US)
        val host = runCatching { Uri.parse(trimmed).host?.lowercase(Locale.US) }.getOrNull()
        if (host != null && blockedHosts.any { blocked -> host == blocked || host.endsWith(".$blocked") }) {
            return true
        }
        return lower.contains("youtube.com") || lower.contains("youtu.be/") || lower.endsWith("youtu.be")
    }

    fun isYouTubeUrlOrSearch(url: String, pageTitle: String = ""): Boolean {
        val lowerUrl = url.trim().lowercase(Locale.US)
        val lowerTitle = pageTitle.trim().lowercase(Locale.US)
        if (isBlockedSite(url)) return true
        if (lowerUrl.contains("youtube") || lowerUrl.contains("youtu.be") ||
            lowerUrl.contains("googlevideo") || lowerUrl.contains("ytimg")
        ) {
            return true
        }
        if (lowerTitle.contains("youtube") || lowerTitle.contains("youtu.be")) {
            return true
        }
        val queryParam = runCatching {
            val uri = Uri.parse(url.trim())
            listOf("q", "query", "p", "search_query", "text")
                .mapNotNull { key -> uri.getQueryParameter(key) }
                .joinToString(" ")
                .lowercase(Locale.US)
        }.getOrDefault("")
        return queryParam.contains("youtube") || queryParam.contains("youtu.be")
    }

    fun isValidHttpUrl(url: String): Boolean {
        val trimmed = url.trim()
        if (!trimmed.startsWith("http://", ignoreCase = true) && !trimmed.startsWith("https://", ignoreCase = true)) {
            return false
        }
        val uri = runCatching { Uri.parse(trimmed) }.getOrNull() ?: return false
        return !uri.host.isNullOrBlank() && uri.host!!.contains(".")
    }

    fun getExtension(urlOrFileName: String): String {
        val clean = urlOrFileName.substringBefore('?').substringBefore('#').substringAfterLast('/')
        return clean.substringAfterLast('.', "").lowercase(Locale.US)
    }

    fun isBlockedExecutable(urlOrFileName: String, mimeType: String = ""): Boolean {
        val ext = getExtension(urlOrFileName)
        if (ext in blockedExecutableExts) return true
        val lowerMime = mimeType.lowercase(Locale.US)
        return lowerMime.contains("android.package-archive") ||
            lowerMime.contains("java-archive") ||
            lowerMime.contains("x-executable")
    }

    fun isDirectFileUrl(url: String): Boolean {
        val ext = getExtension(url)
        return ext.isNotEmpty() && ext in allDirectExtensions
    }

    fun inferMimeType(fileName: String, headerMime: String? = null): String {
        val cleanedHeader = headerMime?.substringBefore(';')?.trim()?.lowercase(Locale.US)
        if (!cleanedHeader.isNullOrBlank() && cleanedHeader != "application/octet-stream" && !cleanedHeader.startsWith("text/html")) {
            return cleanedHeader
        }
        val ext = getExtension(fileName)
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: when (ext) {
            in videoExts -> "video/mp4"
            in audioExts -> "audio/mpeg"
            in imageExts -> "image/jpeg"
            "pdf" -> "application/pdf"
            "zip" -> "application/zip"
            else -> "application/octet-stream"
        }
    }

    fun inferCategory(mimeType: String, fileName: String): MediaCategory {
        val lowerMime = mimeType.lowercase(Locale.US)
        val ext = getExtension(fileName)
        return when {
            lowerMime.startsWith("video/") || ext in videoExts -> MediaCategory.VIDEOS
            lowerMime.startsWith("audio/") || ext in audioExts -> MediaCategory.MUSIC
            lowerMime.startsWith("image/") || ext in imageExts -> MediaCategory.IMAGES
            else -> MediaCategory.DOCUMENTS
        }
    }

    fun extractFirstUrl(text: String?): String? {
        if (text.isNullOrBlank()) return null
        val match = Regex("https?://[^\\s\"'<>]+", RegexOption.IGNORE_CASE).find(text)
        return match?.value?.trimEnd('.', ',', ')', ']', ';')
    }
}

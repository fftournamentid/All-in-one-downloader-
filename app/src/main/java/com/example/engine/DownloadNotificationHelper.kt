package com.example.engine

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

class DownloadNotificationHelper(private val context: Context) {

    companion object {
        const val CHANNEL_ID = "getit_downloads_channel"
        private const val CHANNEL_NAME = "Downloads"
    }

    init {
        createChannel()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows progress and completion alerts for GetIt downloads"
                setShowBadge(false)
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    private fun canNotify(enabledInSettings: Boolean): Boolean {
        if (!enabledInSettings) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }
        return true
    }

    private fun contentPendingIntent(): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun showProgress(
        downloadId: Long,
        fileName: String,
        progressPercent: Int,
        detailText: String,
        enabledInSettings: Boolean
    ) {
        if (!canNotify(enabledInSettings)) return
        val indeterminate = progressPercent < 0
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(fileName)
            .setContentText(detailText)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .setProgress(100, progressPercent.coerceIn(0, 100), indeterminate)
            .setContentIntent(contentPendingIntent())
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(downloadId.toInt(), notification)
        }
    }

    fun showCompleted(downloadId: Long, fileName: String, enabledInSettings: Boolean) {
        if (!canNotify(enabledInSettings)) return
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Download complete")
            .setContentText(fileName)
            .setAutoCancel(true)
            .setOngoing(false)
            .setContentIntent(contentPendingIntent())
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(downloadId.toInt(), notification)
        }
    }

    fun showFailed(downloadId: Long, fileName: String, reason: String, enabledInSettings: Boolean) {
        if (!canNotify(enabledInSettings)) return
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Download paused / failed")
            .setContentText("$fileName — $reason")
            .setAutoCancel(true)
            .setOngoing(false)
            .setContentIntent(contentPendingIntent())
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(downloadId.toInt(), notification)
        }
    }

    fun cancel(downloadId: Long) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(downloadId.toInt())
        }
    }
}

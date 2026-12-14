package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import com.example.data.model.BrowserHistoryEntity
import com.example.data.model.DownloadItemEntity
import com.example.data.model.ShortcutEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DownloadDao {
    @Query("SELECT * FROM downloads WHERE status NOT IN ('COMPLETED', 'CANCELLED') ORDER BY createdAt DESC")
    fun observeActiveDownloads(): Flow<List<DownloadItemEntity>>

    @Query("SELECT * FROM downloads WHERE status = 'COMPLETED' AND isPrivate = 0 ORDER BY completedAt DESC")
    fun observeFinishedDownloads(): Flow<List<DownloadItemEntity>>

    @Query("SELECT * FROM downloads WHERE status = 'COMPLETED' AND isPrivate = 1 ORDER BY completedAt DESC")
    fun observePrivateDownloads(): Flow<List<DownloadItemEntity>>

    @Query("SELECT * FROM downloads WHERE id = :id")
    suspend fun getById(id: Long): DownloadItemEntity?

    @Query("SELECT * FROM downloads WHERE status IN ('QUEUED', 'WAITING_WIFI', 'DOWNLOADING') ORDER BY createdAt ASC")
    suspend fun getPendingOrActive(): List<DownloadItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: DownloadItemEntity): Long

    @Update
    suspend fun update(item: DownloadItemEntity)

    @Query("UPDATE downloads SET status = :status, speedBytesPerSec = 0, errorMessage = :errorMessage WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String, errorMessage: String? = null)

    @Query("UPDATE downloads SET downloadedBytes = :downloaded, totalBytes = :total, speedBytesPerSec = :speed, status = :status WHERE id = :id")
    suspend fun updateProgress(id: Long, downloaded: Long, total: Long, speed: Long, status: String)

    @Query("UPDATE downloads SET fileName = :newName, filePath = :newPath WHERE id = :id")
    suspend fun updateNameAndPath(id: Long, newName: String, newPath: String)

    @Query("UPDATE downloads SET isPrivate = :isPrivate, filePath = :newPath WHERE id = :id")
    suspend fun updatePrivacyAndPath(id: Long, isPrivate: Boolean, newPath: String)

    @Query("DELETE FROM downloads WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM downloads WHERE status = 'COMPLETED' AND isPrivate = 0")
    suspend fun clearPublicHistory()

    @Query("DELETE FROM downloads WHERE status = 'COMPLETED' AND isPrivate = 0 AND completedAt >= :sinceTimestamp")
    suspend fun clearPublicHistorySince(sinceTimestamp: Long)
}

@Dao
interface ShortcutDao {
    @Query("SELECT * FROM shortcuts ORDER BY id ASC")
    fun observeAll(): Flow<List<ShortcutEntity>>

    @Query("SELECT COUNT(*) FROM shortcuts")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(shortcut: ShortcutEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(shortcuts: List<ShortcutEntity>)

    @Query("DELETE FROM shortcuts WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface BrowserHistoryDao {
    @Query("SELECT * FROM browser_history ORDER BY visitedAt DESC LIMIT 200")
    fun observeRecent(): Flow<List<BrowserHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: BrowserHistoryEntity)

    @Query("DELETE FROM browser_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM browser_history WHERE visitedAt >= :sinceTimestamp")
    suspend fun deleteSince(sinceTimestamp: Long)

    @Query("DELETE FROM browser_history")
    suspend fun clearAll()
}

@Database(
    entities = [
        DownloadItemEntity::class,
        ShortcutEntity::class,
        BrowserHistoryEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class GetItDatabase : RoomDatabase() {
    abstract fun downloadDao(): DownloadDao
    abstract fun shortcutDao(): ShortcutDao
    abstract fun browserHistoryDao(): BrowserHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: GetItDatabase? = null

        fun getInstance(context: Context): GetItDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GetItDatabase::class.java,
                    "getit_database.db"
                ).build().also { INSTANCE = it }
            }
        }

        val defaultShortcuts: List<ShortcutEntity> = listOf(
            ShortcutEntity(title = "Facebook", url = "https://m.facebook.com", colorHex = 0xFF1877F2, badgeText = "f", isDefault = true),
            ShortcutEntity(title = "Instagram", url = "https://www.instagram.com", colorHex = 0xFFE4405F, badgeText = "IG", isDefault = true),
            ShortcutEntity(title = "Vimeo", url = "https://vimeo.com", colorHex = 0xFF1AB7EA, badgeText = "V", isDefault = true),
            ShortcutEntity(title = "Dailymotion", url = "https://www.dailymotion.com", colorHex = 0xFF0066DC, badgeText = "dm", isDefault = true),
            ShortcutEntity(title = "TikTok", url = "https://www.tiktok.com", colorHex = 0xFF1C1C1C, badgeText = "TT", isDefault = true),
            ShortcutEntity(title = "Twitter", url = "https://x.com", colorHex = 0xFF1DA1F2, badgeText = "X", isDefault = true),
            ShortcutEntity(title = "WhatsApp", url = "https://web.whatsapp.com", colorHex = 0xFF25D366, badgeText = "WA", isDefault = true),
            ShortcutEntity(title = "Ringtones", url = "https://pixabay.com/sound-effects/", colorHex = 0xFFE23744, badgeText = "♪", isDefault = true)
        )
    }
}

package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val seriesId: String,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "watch_progress")
data class WatchProgressEntity(
    @PrimaryKey val episodeId: String,
    val seriesId: String,
    val positionMs: Long,
    val durationMs: Long,
    val selectedAudioCode: String,
    val selectedSubtitleCode: String?,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "custom_cms_records")
data class CustomCmsRecordEntity(
    @PrimaryKey val id: String,
    val recordType: String, // "SERIES", "EPISODE", "OVERRIDE"
    val jsonPayload: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Dao
interface FavoritesDao {
    @Query("SELECT * FROM favorites ORDER BY addedAt DESC")
    fun observeFavorites(): Flow<List<FavoriteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE seriesId = :seriesId")
    suspend fun deleteFavorite(seriesId: String)
}

@Dao
interface WatchProgressDao {
    @Query("SELECT * FROM watch_progress ORDER BY updatedAt DESC")
    fun observeAllProgress(): Flow<List<WatchProgressEntity>>

    @Query("SELECT * FROM watch_progress WHERE episodeId = :episodeId LIMIT 1")
    suspend fun getProgress(episodeId: String): WatchProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgress(progress: WatchProgressEntity)

    @Query("DELETE FROM watch_progress WHERE episodeId = :episodeId")
    suspend fun deleteProgress(episodeId: String)

    @Query("DELETE FROM watch_progress")
    suspend fun clearAllProgress()
}

@Dao
interface CustomCmsDao {
    @Query("SELECT * FROM custom_cms_records ORDER BY updatedAt DESC")
    fun observeRecords(): Flow<List<CustomCmsRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecord(record: CustomCmsRecordEntity)

    @Query("DELETE FROM custom_cms_records WHERE id = :id")
    suspend fun deleteRecord(id: String)

    @Query("DELETE FROM custom_cms_records")
    suspend fun clearAllRecords()
}

@Database(
    entities = [
        FavoriteEntity::class,
        WatchProgressEntity::class,
        CustomCmsRecordEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class ToonWorldDatabase : RoomDatabase() {
    abstract fun favoritesDao(): FavoritesDao
    abstract fun watchProgressDao(): WatchProgressDao
    abstract fun customCmsDao(): CustomCmsDao

    companion object {
        @Volatile
        private var INSTANCE: ToonWorldDatabase? = null

        fun getInstance(context: Context): ToonWorldDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ToonWorldDatabase::class.java,
                    "toon_world.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

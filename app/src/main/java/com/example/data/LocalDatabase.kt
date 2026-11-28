package com.example.data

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

@Entity(tableName = "game_progress")
data class GameProgressEntity(
    @PrimaryKey val id: Int = 1,
    val highestUnlockedChapter: Int = 1,
    val currentChapter: Int = 1,
    val totalDeaths: Long = 0L,
    val completedChaptersCsv: String = "",
    val endingUnlocked: Boolean = false
)

@Entity(tableName = "chapter_stats")
data class ChapterStatEntity(
    @PrimaryKey val chapterNumber: Int,
    val completed: Boolean = false,
    val bestTimeMs: Long = 0L,
    val deaths: Long = 0L,
    val shardCollected: Boolean = false,
    val whisperHeard: String? = null
)

@Dao
interface ProgressDao {
    @Query("SELECT * FROM game_progress WHERE id = 1")
    fun observeProgress(): Flow<GameProgressEntity?>

    @Query("SELECT * FROM game_progress WHERE id = 1")
    suspend fun getProgressOnce(): GameProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgress(entity: GameProgressEntity)

    @Query("SELECT * FROM chapter_stats ORDER BY chapterNumber ASC")
    fun observeChapterStats(): Flow<List<ChapterStatEntity>>

    @Query("SELECT * FROM chapter_stats WHERE chapterNumber = :chapter")
    suspend fun getChapterStatOnce(chapter: Int): ChapterStatEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChapterStat(entity: ChapterStatEntity)

    @Query("DELETE FROM chapter_stats")
    suspend fun clearChapterStats()

    @Query("DELETE FROM game_progress")
    suspend fun clearProgress()
}

@Database(
    entities = [GameProgressEntity::class, ChapterStatEntity::class],
    version = 2,
    exportSchema = false
)
abstract class AshveilDatabase : RoomDatabase() {
    abstract fun progressDao(): ProgressDao

    companion object {
        @Volatile
        private var INSTANCE: AshveilDatabase? = null

        fun getInstance(context: Context): AshveilDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AshveilDatabase::class.java,
                    "ashveil_offline.db"
                ).fallbackToDestructiveMigration(true).build().also { INSTANCE = it }
            }
        }
    }
}

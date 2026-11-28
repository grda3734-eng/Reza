package com.example.data

import android.content.Context
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class ProgressRepository(private val dao: ProgressDao) {

    constructor(context: Context) : this(AshveilDatabase.getInstance(context).progressDao())

    fun observeProgress(): Flow<GameProgress> =
        combine(
            dao.observeProgress(),
            dao.observeChapterStats()
        ) { entity, stats ->
            val shardCount = stats.count { it.shardCollected }
            if (entity == null) {
                GameProgress(totalShardsCollected = shardCount)
            } else {
                val completedList = entity.completedChaptersCsv
                    .split(",")
                    .mapNotNull { it.trim().toLongOrNull() }
                    .distinct()
                    .sorted()
                GameProgress(
                    highestUnlockedChapter = entity.highestUnlockedChapter.toLong().coerceIn(1L, 20L),
                    currentChapter = entity.currentChapter.toLong().coerceIn(1L, 20L),
                    totalDeaths = entity.totalDeaths.coerceAtLeast(0L),
                    completedChapters = completedList,
                    endingUnlocked = entity.endingUnlocked,
                    totalShardsCollected = shardCount
                )
            }
        }

    fun observeChapterStats(): Flow<Map<Int, ChapterStat>> =
        dao.observeChapterStats().map { list ->
            list.associate { entity ->
                entity.chapterNumber to ChapterStat(
                    chapterNumber = entity.chapterNumber.toLong(),
                    completed = entity.completed,
                    bestTimeMs = entity.bestTimeMs,
                    deaths = entity.deaths,
                    shardCollected = entity.shardCollected,
                    whisperHeard = entity.whisperHeard
                )
            }
        }

    suspend fun ensureProgressInitialized() {
        if (dao.getProgressOnce() == null) {
            dao.upsertProgress(GameProgressEntity())
        }
    }

    suspend fun recordChapterDeath(chapterNumber: Int) {
        val safeChapter = chapterNumber.coerceIn(1, 20)
        val current = dao.getProgressOnce() ?: GameProgressEntity()
        dao.upsertProgress(
            current.copy(
                currentChapter = safeChapter,
                totalDeaths = current.totalDeaths + 1L
            )
        )
        val stat = dao.getChapterStatOnce(safeChapter) ?: ChapterStatEntity(chapterNumber = safeChapter)
        dao.upsertChapterStat(
            stat.copy(deaths = stat.deaths + 1L)
        )
    }

    suspend fun recordMemoryShardCollected(chapterNumber: Int) {
        val safeChapter = chapterNumber.coerceIn(1, 20)
        val stat = dao.getChapterStatOnce(safeChapter) ?: ChapterStatEntity(chapterNumber = safeChapter)
        if (!stat.shardCollected) {
            dao.upsertChapterStat(stat.copy(shardCollected = true))
        }
    }

    suspend fun recordChapterCompleted(
        chapterNumber: Int,
        clearTimeMs: Long,
        chapterDeaths: Int,
        whisperHeard: String?
    ) {
        val safeChapter = chapterNumber.coerceIn(1, 20)
        val nextChapter = (safeChapter + 1).coerceAtMost(20)
        val current = dao.getProgressOnce() ?: GameProgressEntity()
        val existingCompleted = current.completedChaptersCsv
            .split(",")
            .mapNotNull { it.trim().toIntOrNull() }
        val updatedCompleted = (existingCompleted + safeChapter).distinct().sorted()
        val updatedHighest = maxOf(current.highestUnlockedChapter, nextChapter).coerceIn(1, 20)

        dao.upsertProgress(
            current.copy(
                highestUnlockedChapter = updatedHighest,
                currentChapter = nextChapter,
                completedChaptersCsv = updatedCompleted.joinToString(","),
                endingUnlocked = current.endingUnlocked || safeChapter == 20
            )
        )

        val existingStat = dao.getChapterStatOnce(safeChapter) ?: ChapterStatEntity(chapterNumber = safeChapter)
        val clampedTime = clearTimeMs.coerceAtLeast(100L)
        val newBest = if (existingStat.bestTimeMs <= 0L) clampedTime else minOf(existingStat.bestTimeMs, clampedTime)
        dao.upsertChapterStat(
            existingStat.copy(
                completed = true,
                bestTimeMs = newBest,
                deaths = maxOf(existingStat.deaths, chapterDeaths.toLong()),
                whisperHeard = whisperHeard ?: existingStat.whisperHeard
            )
        )
    }

    suspend fun setCurrentChapter(chapterNumber: Int) {
        val safeChapter = chapterNumber.coerceIn(1, 20)
        val current = dao.getProgressOnce() ?: GameProgressEntity()
        dao.upsertProgress(current.copy(currentChapter = safeChapter))
    }

    suspend fun resetAllProgress() {
        dao.clearChapterStats()
        dao.clearProgress()
        dao.upsertProgress(GameProgressEntity())
    }
}

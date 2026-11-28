package com.example.data

data class GameProgress(
    val highestUnlockedChapter: Long = 1L,
    val currentChapter: Long = 1L,
    val totalDeaths: Long = 0L,
    val completedChapters: List<Long> = emptyList(),
    val endingUnlocked: Boolean = false,
    val totalShardsCollected: Int = 0
)

data class ChapterStat(
    val chapterNumber: Long = 1L,
    val completed: Boolean = false,
    val bestTimeMs: Long = 0L,
    val deaths: Long = 0L,
    val shardCollected: Boolean = false,
    val whisperHeard: String? = null
)

enum class GraphicsQuality(
    val label: String,
    val mistLayers: Int,
    val particleCount: Int,
    val enableGrain: Boolean,
    val enableBlur: Boolean
) {
    LOW("Low", 1, 14, false, false),
    MEDIUM("Medium", 2, 28, true, false),
    HIGH("High", 3, 45, true, true),
    ULTRA("Ultra", 4, 72, true, true);

    companion object {
        fun fromName(raw: String?): GraphicsQuality =
            entries.firstOrNull { it.name == raw } ?: HIGH
    }
}

data class GameSettings(
    val masterVolume: Float = 0.85f,
    val ambienceVolume: Float = 0.80f,
    val sfxVolume: Float = 0.90f,
    val voiceVolume: Float = 0.95f,
    val graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH,
    val targetFps: Int = 60,
    val showFpsCounter: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val controlScale: Float = 1.0f,
    val controlOpacity: Float = 0.72f
)

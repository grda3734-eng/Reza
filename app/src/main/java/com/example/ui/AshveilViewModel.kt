package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.HapticManager
import com.example.audio.HorrorAudioEngine
import com.example.audio.SfxType
import com.example.audio.VoiceNarrationManager
import com.example.data.ChapterStat
import com.example.data.GameProgress
import com.example.data.GameSettings
import com.example.data.ProgressRepository
import com.example.data.SettingsRepository
import com.example.game.LevelCatalog
import com.example.game.MemoryShardDef
import com.example.game.MoonKind
import com.example.story.CrowOracleService
import com.example.story.OracleState
import com.example.story.StoryScript
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface ProgressUiState {
    data object Loading : ProgressUiState
    data class Success(val progress: GameProgress) : ProgressUiState
    data class Error(val message: String) : ProgressUiState
}

class AshveilViewModel(
    private val progressRepository: ProgressRepository,
    private val settingsRepository: SettingsRepository,
    val audioEngine: HorrorAudioEngine,
    val voiceManager: VoiceNarrationManager,
    val hapticManager: HapticManager,
    private val crowOracleService: CrowOracleService = CrowOracleService()
) : ViewModel() {

    val settings: StateFlow<GameSettings> = settingsRepository.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = GameSettings()
        )

    val progressState: StateFlow<ProgressUiState> = progressRepository.observeProgress()
        .map<GameProgress, ProgressUiState> { ProgressUiState.Success(it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = ProgressUiState.Loading
        )

    val chapterStats: StateFlow<Map<Int, ChapterStat>> = progressRepository.observeChapterStats()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyMap()
        )

    private val _oracleState = MutableStateFlow<OracleState>(OracleState.Idle)
    val oracleState: StateFlow<OracleState> = _oracleState.asStateFlow()

    init {
        viewModelScope.launch {
            progressRepository.ensureProgressInitialized()
        }
        viewModelScope.launch {
            settings.collect { s ->
                audioEngine.masterVolume = s.masterVolume
                audioEngine.ambienceVolume = s.ambienceVolume
                audioEngine.sfxVolume = s.sfxVolume
                voiceManager.voiceVolume = s.voiceVolume
                hapticManager.enabled = s.hapticsEnabled
            }
        }
    }

    fun updateSettings(transform: (GameSettings) -> GameSettings) {
        viewModelScope.launch {
            settingsRepository.updateSettings(transform)
        }
    }

    fun selectChapter(chapterNumber: Int) {
        viewModelScope.launch {
            progressRepository.setCurrentChapter(chapterNumber)
        }
    }

    fun onPlayerDied(chapterNumber: Int) {
        viewModelScope.launch {
            progressRepository.recordChapterDeath(chapterNumber)
        }
    }

    fun onChapterCompleted(chapterNumber: Int, clearTimeMs: Long, chapterDeaths: Int) {
        val whisper = (oracleState.value as? OracleState.Ready)?.omenText
        viewModelScope.launch {
            progressRepository.recordChapterCompleted(
                chapterNumber = chapterNumber,
                clearTimeMs = clearTimeMs,
                chapterDeaths = chapterDeaths,
                whisperHeard = whisper
            )
        }
    }

    fun resetProgress() {
        viewModelScope.launch {
            progressRepository.resetAllProgress()
            _oracleState.value = OracleState.Idle
        }
    }

    fun fetchCrowOmen(chapterNumber: Int) {
        val totalDeaths = (progressState.value as? ProgressUiState.Success)?.progress?.totalDeaths ?: 0L
        val omen = crowOracleService.requestOfflineOmen(chapterNumber, totalDeaths)
        _oracleState.value = OracleState.Ready(omen)
        audioEngine.playSfx(SfxType.CROW_CAW)
        voiceManager.speak(omen, isCrow = true)
    }

    fun onShardCollected(chapterNumber: Int, shard: MemoryShardDef) {
        viewModelScope.launch {
            progressRepository.recordMemoryShardCollected(chapterNumber)
        }
        voiceManager.speak(shard.memoryLine, isCrow = false)
    }

    fun configureAudioForChapter(chapterNumber: Int) {
        val story = StoryScript.getChapter(chapterNumber)
        val level = LevelCatalog.getLevel(chapterNumber)
        audioEngine.actNumber = story.act.number
        audioEngine.droneBaseHz = story.droneBaseHz
        audioEngine.windLevel = story.windIntensity
        audioEngine.isBloodMoon = level.moonKind == MoonKind.BLOOD_MOON
        audioEngine.dangerLevel = 0f
        audioEngine.isPushingCrate = false
    }
}

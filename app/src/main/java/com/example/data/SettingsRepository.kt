package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "ashveil_settings")

class SettingsRepository(private val context: Context) {
    private object Keys {
        val MASTER_VOL = floatPreferencesKey("master_volume")
        val AMBIENCE_VOL = floatPreferencesKey("ambience_volume")
        val SFX_VOL = floatPreferencesKey("sfx_volume")
        val VOICE_VOL = floatPreferencesKey("voice_volume")
        val GRAPHICS = stringPreferencesKey("graphics_quality")
        val TARGET_FPS = intPreferencesKey("target_fps")
        val SHOW_FPS = booleanPreferencesKey("show_fps_counter")
        val HAPTICS = booleanPreferencesKey("haptics_enabled")
        val CONTROL_SCALE = floatPreferencesKey("control_scale")
        val CONTROL_OPACITY = floatPreferencesKey("control_opacity")
    }

    val settingsFlow: Flow<GameSettings> = context.settingsDataStore.data.map { prefs ->
        GameSettings(
            masterVolume = prefs[Keys.MASTER_VOL] ?: 0.85f,
            ambienceVolume = prefs[Keys.AMBIENCE_VOL] ?: 0.80f,
            sfxVolume = prefs[Keys.SFX_VOL] ?: 0.90f,
            voiceVolume = prefs[Keys.VOICE_VOL] ?: 0.95f,
            graphicsQuality = GraphicsQuality.fromName(prefs[Keys.GRAPHICS]),
            targetFps = prefs[Keys.TARGET_FPS] ?: 60,
            showFpsCounter = prefs[Keys.SHOW_FPS] ?: false,
            hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
            controlScale = (prefs[Keys.CONTROL_SCALE] ?: 1.0f).coerceIn(0.8f, 1.35f),
            controlOpacity = (prefs[Keys.CONTROL_OPACITY] ?: 0.72f).coerceIn(0.35f, 1.0f)
        )
    }

    suspend fun updateSettings(transform: (GameSettings) -> GameSettings) {
        context.settingsDataStore.edit { prefs ->
            val current = GameSettings(
                masterVolume = prefs[Keys.MASTER_VOL] ?: 0.85f,
                ambienceVolume = prefs[Keys.AMBIENCE_VOL] ?: 0.80f,
                sfxVolume = prefs[Keys.SFX_VOL] ?: 0.90f,
                voiceVolume = prefs[Keys.VOICE_VOL] ?: 0.95f,
                graphicsQuality = GraphicsQuality.fromName(prefs[Keys.GRAPHICS]),
                targetFps = prefs[Keys.TARGET_FPS] ?: 60,
                showFpsCounter = prefs[Keys.SHOW_FPS] ?: false,
                hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
                controlScale = (prefs[Keys.CONTROL_SCALE] ?: 1.0f).coerceIn(0.8f, 1.35f),
                controlOpacity = (prefs[Keys.CONTROL_OPACITY] ?: 0.72f).coerceIn(0.35f, 1.0f)
            )
            val updated = transform(current)
            prefs[Keys.MASTER_VOL] = updated.masterVolume.coerceIn(0f, 1f)
            prefs[Keys.AMBIENCE_VOL] = updated.ambienceVolume.coerceIn(0f, 1f)
            prefs[Keys.SFX_VOL] = updated.sfxVolume.coerceIn(0f, 1f)
            prefs[Keys.VOICE_VOL] = updated.voiceVolume.coerceIn(0f, 1f)
            prefs[Keys.GRAPHICS] = updated.graphicsQuality.name
            prefs[Keys.TARGET_FPS] = updated.targetFps
            prefs[Keys.SHOW_FPS] = updated.showFpsCounter
            prefs[Keys.HAPTICS] = updated.hapticsEnabled
            prefs[Keys.CONTROL_SCALE] = updated.controlScale.coerceIn(0.8f, 1.35f)
            prefs[Keys.CONTROL_OPACITY] = updated.controlOpacity.coerceIn(0.35f, 1.0f)
        }
    }
}

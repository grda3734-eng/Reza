package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.SfxType
import com.example.data.GameProgress
import com.example.data.GraphicsQuality
import com.example.ui.theme.AshSurface
import com.example.ui.theme.EyeGlowWhite
import com.example.ui.theme.FogMist
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.PaleAsh
import com.example.ui.theme.RustDanger
import com.example.ui.theme.SlateCard
import com.example.ui.theme.VoidBlack

@Composable
fun SettingsScreen(
    viewModel: AshveilViewModel,
    onBack: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val progressState by viewModel.progressState.collectAsStateWithLifecycle()
    val progress = (progressState as? ProgressUiState.Success)?.progress ?: GameProgress()
    var showResetConfirm by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
            .safeDrawingPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("settings_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = EyeGlowWhite
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "SETTINGS",
                style = MaterialTheme.typography.headlineMedium,
                color = EyeGlowWhite
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            SettingsSectionCard(title = "AUDIO & HORROR SOUNDSCAPE") {
                VolumeSliderRow(
                    label = "Master Volume",
                    value = settings.masterVolume,
                    onChange = { v -> viewModel.updateSettings { it.copy(masterVolume = v) } }
                )
                VolumeSliderRow(
                    label = "Wind, Leaves & Horror Drone",
                    value = settings.ambienceVolume,
                    onChange = { v -> viewModel.updateSettings { it.copy(ambienceVolume = v) } }
                )
                VolumeSliderRow(
                    label = "Footsteps, Traps & Monster Growls",
                    value = settings.sfxVolume,
                    onChange = { v -> viewModel.updateSettings { it.copy(sfxVolume = v) } }
                )
                VolumeSliderRow(
                    label = "English Story Voice (Crow & Narrator)",
                    value = settings.voiceVolume,
                    onChange = { v -> viewModel.updateSettings { it.copy(voiceVolume = v) } }
                )

                Spacer(modifier = Modifier.height(6.dp))
                OutlinedButton(
                    onClick = {
                        viewModel.audioEngine.playSfx(SfxType.CROW_CAW)
                        viewModel.voiceManager.speak(
                            "The fog remembers your footsteps, Reza.",
                            isCrow = true
                        )
                    },
                    border = BorderStroke(1.dp, HairlineBorder),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("test_crow_voice_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = null,
                        tint = EyeGlowWhite
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Test Wise Crow English Voice", color = EyeGlowWhite)
                }
            }

            SettingsSectionCard(title = "GRAPHICS & ATMOSPHERE") {
                Text(
                    text = "Controls parallax mist layers, ash particle density, film grain, and background depth.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = FogMist
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GraphicsQuality.entries.forEach { q ->
                        val selected = settings.graphicsQuality == q
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.updateSettings { it.copy(graphicsQuality = q) } },
                            label = { Text(q.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EyeGlowWhite,
                                selectedLabelColor = VoidBlack,
                                containerColor = SlateCard,
                                labelColor = PaleAsh
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("graphics_${q.name.lowercase()}")
                        )
                    }
                }
            }

            SettingsSectionCard(title = "FRAME RATE (FPS)") {
                Text(
                    text = "Select target frame pacing for Android 10–16 displays.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = FogMist
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(30, 60, 90, 120).forEach { fps ->
                        val selected = settings.targetFps == fps
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.updateSettings { it.copy(targetFps = fps) } },
                            label = { Text("$fps") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EyeGlowWhite,
                                selectedLabelColor = VoidBlack,
                                containerColor = SlateCard,
                                labelColor = PaleAsh
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("fps_$fps")
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Show Live FPS Counter in Game",
                        style = MaterialTheme.typography.bodyLarge,
                        color = PaleAsh
                    )
                    Switch(
                        checked = settings.showFpsCounter,
                        onCheckedChange = { checked ->
                            viewModel.updateSettings { it.copy(showFpsCounter = checked) }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = VoidBlack,
                            checkedTrackColor = EyeGlowWhite,
                            uncheckedThumbColor = FogMist,
                            uncheckedTrackColor = SlateCard
                        ),
                        modifier = Modifier.testTag("toggle_fps_counter")
                    )
                }
            }

            SettingsSectionCard(title = "TOUCH CONTROLS & HAPTICS") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Control Button Size", style = MaterialTheme.typography.bodyMedium, color = PaleAsh)
                        Text("${(settings.controlScale * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = FogMist)
                    }
                    Slider(
                        value = settings.controlScale,
                        valueRange = 0.80f..1.35f,
                        onValueChange = { v -> viewModel.updateSettings { it.copy(controlScale = v) } },
                        colors = SliderDefaults.colors(
                            thumbColor = EyeGlowWhite,
                            activeTrackColor = EyeGlowWhite,
                            inactiveTrackColor = SlateCard
                        ),
                        modifier = Modifier.testTag("slider_control_scale")
                    )
                }

                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Control Button Opacity", style = MaterialTheme.typography.bodyMedium, color = PaleAsh)
                        Text("${(settings.controlOpacity * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = FogMist)
                    }
                    Slider(
                        value = settings.controlOpacity,
                        valueRange = 0.35f..1.0f,
                        onValueChange = { v -> viewModel.updateSettings { it.copy(controlOpacity = v) } },
                        colors = SliderDefaults.colors(
                            thumbColor = EyeGlowWhite,
                            activeTrackColor = EyeGlowWhite,
                            inactiveTrackColor = SlateCard
                        ),
                        modifier = Modifier.testTag("slider_control_opacity")
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Button Preview",
                        style = MaterialTheme.typography.bodyMedium,
                        color = FogMist
                    )
                    val previewSize = (64f * settings.controlScale).dp
                    Box(
                        modifier = Modifier
                            .size(previewSize)
                            .clip(CircleShape)
                            .background(VoidBlack.copy(alpha = settings.controlOpacity * 0.8f))
                            .border(1.5.dp, HairlineBorder.copy(alpha = settings.controlOpacity), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "JUMP",
                            style = MaterialTheme.typography.labelSmall,
                            color = EyeGlowWhite.copy(alpha = settings.controlOpacity)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "Heartbeat & Impact Haptics",
                            style = MaterialTheme.typography.bodyLarge,
                            color = PaleAsh
                        )
                        Text(
                            text = "Pulse vibrations on danger, heavy landings, and memory shards.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = FogMist
                        )
                    }
                    Switch(
                        checked = settings.hapticsEnabled,
                        onCheckedChange = { checked ->
                            viewModel.updateSettings { it.copy(hapticsEnabled = checked) }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = VoidBlack,
                            checkedTrackColor = EyeGlowWhite,
                            uncheckedThumbColor = FogMist,
                            uncheckedTrackColor = SlateCard
                        ),
                        modifier = Modifier.testTag("toggle_haptics")
                    )
                }
            }

            SettingsSectionCard(title = "OFFLINE SAVE DATA") {
                Text(
                    text = "Saved locally • ${progress.completedChapters.size}/20 chapters • ${progress.totalShardsCollected}/20 shards • ${progress.totalDeaths} deaths",
                    style = MaterialTheme.typography.bodyMedium,
                    color = PaleAsh
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = { showResetConfirm = true },
                    border = BorderStroke(1.dp, RustDanger),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = RustDanger),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("reset_progress_button")
                ) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Reset Local Progress")
                }
            }

            SettingsSectionCard(title = "ABOUT US • درباره ما") {
                Text(
                    text = "این بازی توسط رضا زنده دل ساخته شده",
                    style = MaterialTheme.typography.bodyLarge,
                    color = EyeGlowWhite
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Created by Reza Zendedel • Ashveil Offline Edition",
                    style = MaterialTheme.typography.bodyMedium,
                    color = FogMist
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = { showAboutDialog = true },
                    border = BorderStroke(1.dp, HairlineBorder),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("about_us_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = null,
                        tint = EyeGlowWhite
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("درباره ما / About Developer", color = EyeGlowWhite)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = AshSurface,
            title = { Text("Reset Progress?", color = EyeGlowWhite) },
            text = {
                Text(
                    "All 20 chapters and local statistics will be reset back to Chapter 1.",
                    color = PaleAsh
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.resetProgress()
                        showResetConfirm = false
                    }
                ) {
                    Text("RESET", color = RustDanger)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("CANCEL", color = EyeGlowWhite)
                }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            containerColor = AshSurface,
            title = {
                Text("درباره ما • About Us", color = EyeGlowWhite)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "این بازی توسط رضا زنده دل ساخته شده",
                        style = MaterialTheme.typography.bodyLarge,
                        color = EyeGlowWhite
                    )
                    Text(
                        text = "Created by Reza Zendedel.\n20-chapter dark atmospheric horror platformer.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = PaleAsh
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) {
                    Text("OK", color = EyeGlowWhite)
                }
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(AshSurface, RoundedCornerShape(14.dp))
            .border(1.dp, HairlineBorder, RoundedCornerShape(14.dp))
            .padding(16.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = EyeGlowWhite
        )
        Spacer(modifier = Modifier.height(12.dp))
        content()
    }
}

@Composable
private fun VolumeSliderRow(
    label: String,
    value: Float,
    onChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium, color = PaleAsh)
            Text(text = "${(value * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = FogMist)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            colors = SliderDefaults.colors(
                thumbColor = EyeGlowWhite,
                activeTrackColor = EyeGlowWhite,
                inactiveTrackColor = SlateCard
            )
        )
    }
}

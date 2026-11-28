package com.example.ui

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.GameProgress
import com.example.story.OracleState
import com.example.story.StoryScript
import com.example.ui.theme.AshSurface
import com.example.ui.theme.EyeGlowWhite
import com.example.ui.theme.FogMist
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.PaleAsh
import com.example.ui.theme.VoidBlack
import kotlinx.coroutines.delay
import kotlin.math.sin

@Composable
fun HomeScreen(
    viewModel: AshveilViewModel,
    onContinueChapter: (Int) -> Unit,
    onOpenChapters: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val progressState by viewModel.progressState.collectAsStateWithLifecycle()
    val oracleState by viewModel.oracleState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    val progress = (progressState as? ProgressUiState.Success)?.progress ?: GameProgress()
    val activeChapter = progress.currentChapter.toInt().coerceIn(1, 20)
    val chapterInfo = StoryScript.getChapter(activeChapter)

    var timeSec by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        viewModel.audioEngine.start()
        viewModel.audioEngine.droneBaseHz = 52f
        viewModel.audioEngine.windLevel = 0.65f
        viewModel.audioEngine.dangerLevel = 0.06f
        while (true) {
            delay(33L)
            timeSec += 0.033f
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
    ) {
        // Live LIMBO-style animated silhouette cliff & hanging cage scene
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF565D68), Color(0xFF1F2329), VoidBlack),
                    center = Offset(w * 0.45f, h * 0.36f),
                    radius = maxOf(w, h) * 0.78f
                )
            )
            // Pale distant moon with soft halo behind mountains
            val moonCx = w * 0.78f
            val moonCy = h * 0.22f
            val moonR = minOf(w, h) * 0.082f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x55DCE4F0), Color(0x188C96A8), Color.Transparent),
                    center = Offset(moonCx, moonCy),
                    radius = moonR * 3.0f
                ),
                radius = moonR * 3.0f,
                center = Offset(moonCx, moonCy)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFF0F4FA), Color(0xFFBAC4D4)),
                    center = Offset(moonCx - moonR * 0.2f, moonCy - moonR * 0.2f),
                    radius = moonR * 1.2f
                ),
                radius = moonR,
                center = Offset(moonCx, moonCy)
            )
            // Jagged mountain peaks behind the forest hills
            val farMountains = Path().apply {
                moveTo(0f, h)
                lineTo(0f, h * 0.62f)
                lineTo(w * 0.16f, h * 0.44f)
                lineTo(w * 0.31f, h * 0.56f)
                lineTo(w * 0.50f, h * 0.34f)
                lineTo(w * 0.66f, h * 0.52f)
                lineTo(w * 0.84f, h * 0.38f)
                lineTo(w, h * 0.58f)
                lineTo(w, h)
                close()
            }
            drawPath(farMountains, Color(0xFF161920).copy(alpha = 0.66f))
            // Distant misty hills & organic forest trees
            val mistHill = Path().apply {
                moveTo(0f, h)
                lineTo(0f, h * 0.70f)
                cubicTo(w * 0.25f, h * 0.60f, w * 0.55f, h * 0.74f, w, h * 0.64f)
                lineTo(w, h)
                close()
            }
            drawPath(mistHill, Color(0xFF1A1D24).copy(alpha = 0.42f))

            listOf(
                Triple(w * 0.14f, 34f, -12f),
                Triple(w * 0.41f, 22f, 16f),
                Triple(w * 0.78f, 44f, -14f),
                Triple(w * 0.91f, 26f, 10f)
            ).forEachIndexed { idx, (tx, tw, lean) ->
                val treeAlpha = if (idx % 2 == 0) 0.52f else 0.36f
                val treeColor = Color(0xFF161920).copy(alpha = treeAlpha)
                val treePath = Path().apply {
                    moveTo(tx - tw * 1.1f, h)
                    cubicTo(tx - tw * 0.5f, h * 0.72f, tx + lean * 0.4f - tw * 0.35f, h * 0.45f, tx + lean - tw * 0.15f, 0f)
                    lineTo(tx + lean + tw * 0.15f, 0f)
                    cubicTo(tx + lean * 0.4f + tw * 0.38f, h * 0.45f, tx + tw * 0.55f, h * 0.72f, tx + tw * 1.2f, h)
                    close()
                }
                drawPath(treePath, treeColor)
                // Gnarled secondary limb
                drawLine(
                    treeColor,
                    Offset(tx + lean * 0.35f, h * 0.38f),
                    Offset(tx + lean * 0.35f + (if (idx % 2 == 0) 78f else -74f), h * 0.26f),
                    strokeWidth = tw * 0.28f,
                    cap = StrokeCap.Round
                )
            }

            // Gnarled overhanging branch + swaying iron cage with bars
            val sway = sin(timeSec * 1.2f) * 14f
            val branchPath = Path().apply {
                moveTo(0f, h * 0.12f)
                quadraticTo(w * 0.18f, h * 0.18f, w * 0.37f, h * 0.22f)
                lineTo(w * 0.37f, h * 0.235f)
                quadraticTo(w * 0.17f, h * 0.205f, 0f, h * 0.165f)
                close()
            }
            drawPath(branchPath, VoidBlack)
            drawLine(VoidBlack, Offset(w * 0.18f, h * 0.185f), Offset(w * 0.25f, h * 0.11f), strokeWidth = 5f, cap = StrokeCap.Round)
            val ropeAnchorX = w * 0.26f
            val ropeAnchorY = h * 0.20f
            val cageTopY = h * 0.38f
            drawLine(VoidBlack, Offset(ropeAnchorX, ropeAnchorY), Offset(ropeAnchorX + sway, cageTopY), strokeWidth = 3.2f)
            val cx = ropeAnchorX + sway - 24f
            drawRect(VoidBlack, Offset(cx, cageTopY), Size(48f, 56f), style = Stroke(4.5f))
            drawLine(VoidBlack, Offset(cx + 16f, cageTopY), Offset(cx + 16f, cageTopY + 56f), strokeWidth = 2.6f)
            drawLine(VoidBlack, Offset(cx + 32f, cageTopY), Offset(cx + 32f, cageTopY + 56f), strokeWidth = 2.6f)

            // Foreground jagged cliff on right
            val cliff = Path().apply {
                moveTo(w * 0.52f, h)
                lineTo(w * 0.58f, h * 0.68f)
                lineTo(w * 0.72f, h * 0.64f)
                lineTo(w, h * 0.66f)
                lineTo(w, h)
                close()
            }
            drawPath(cliff, VoidBlack)

            // Detailed Reza silhouette standing on cliff looking left into fog
            val rx = w * 0.66f
            val ry = h * 0.65f
            val breath = sin(timeSec * 2.1f) * 1.1f
            // Legs & feet
            drawLine(VoidBlack, Offset(rx - 3f, ry - 22f), Offset(rx - 5f, ry), strokeWidth = 4.6f, cap = StrokeCap.Round)
            drawLine(VoidBlack, Offset(rx + 3f, ry - 22f), Offset(rx + 6f, ry), strokeWidth = 4.6f, cap = StrokeCap.Round)
            // Tapered coat torso
            val coat = Path().apply {
                moveTo(rx - 6.5f, ry - 44f + breath)
                lineTo(rx + 6.5f, ry - 44f + breath)
                lineTo(rx + 9f, ry - 19f)
                lineTo(rx - 9f, ry - 19f)
                close()
            }
            drawPath(coat, VoidBlack)
            // Head + tousled hair tufts facing left (-1)
            val headY = ry - 53f + breath
            val headPath = Path().apply {
                moveTo(rx - 6.5f, headY + 8f)
                cubicTo(rx - 11f, headY + 4f, rx - 11.5f, headY - 4f, rx - 8f, headY - 9f)
                lineTo(rx - 11f, headY - 12f)
                lineTo(rx - 4f, headY - 13f)
                lineTo(rx - 2f, headY - 16f)
                lineTo(rx + 3f, headY - 14f)
                lineTo(rx + 9f, headY - 15.5f)
                lineTo(rx + 8f, headY - 10f)
                lineTo(rx + 12f, headY - 8f)
                lineTo(rx + 9.5f, headY - 3f)
                cubicTo(rx + 10f, headY + 5f, rx + 5f, headY + 9f, rx - 6.5f, headY + 8f)
                close()
            }
            drawPath(headPath, VoidBlack)
            drawOval(EyeGlowWhite, Offset(rx - 8.5f, headY - 2.5f), Size(3.6f, 4.2f))
            drawOval(EyeGlowWhite, Offset(rx - 3.2f, headY - 2.3f), Size(3.4f, 4.0f))

            // Drifting ash particles
            val pCount = settings.graphicsQuality.particleCount
            for (i in 0 until pCount) {
                val px = ((i * 89f + timeSec * (14f + (i % 4) * 5f)) % w)
                val py = ((i * 131f + timeSec * 10f) % h)
                drawCircle(Color.White.copy(alpha = 0.16f), radius = 1.6f, center = Offset(px, py))
            }

            // Vignette
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f)),
                    center = Offset(w * 0.5f, h * 0.45f),
                    radius = maxOf(w, h) * 0.70f
                )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar: status & FPS cap badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "CHAPTER $activeChapter / 20  •  ${progress.totalShardsCollected}/20 SHARDS  •  ${progress.totalDeaths} DEATHS",
                    style = MaterialTheme.typography.labelSmall,
                    color = FogMist
                )
                Text(
                    text = "${settings.graphicsQuality.label.uppercase()} • ${settings.targetFps} FPS",
                    style = MaterialTheme.typography.labelSmall,
                    color = FogMist
                )
            }

            // Title + Crow Oracle Whisper
            Column(
                modifier = Modifier.widthIn(max = 480.dp)
            ) {
                Text(
                    text = "ASHVEIL",
                    style = MaterialTheme.typography.displayLarge,
                    color = EyeGlowWhite
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = chapterInfo.act.title.uppercase(),
                    style = MaterialTheme.typography.labelLarge,
                    color = FogMist
                )
                Spacer(modifier = Modifier.height(16.dp))

                // Wise Crow Omen Box (Firebase AI Logic)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(AshSurface.copy(alpha = 0.78f), RoundedCornerShape(12.dp))
                        .border(1.dp, HairlineBorder, RoundedCornerShape(12.dp))
                        .padding(14.dp)
                ) {
                    val omenText = when (val o = oracleState) {
                        OracleState.Idle -> "\"${chapterInfo.openingWhisper}\""
                        OracleState.Loading -> "The Wise Crow listens to the ash wind..."
                        is OracleState.Ready -> "\"${o.omenText}\""
                        is OracleState.Error -> "\"${chapterInfo.openingWhisper}\""
                    }
                    Column {
                        Text(
                            text = omenText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = PaleAsh
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { viewModel.fetchCrowOmen(activeChapter) },
                            border = androidx.compose.foundation.BorderStroke(1.dp, HairlineBorder),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("ask_crow_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = "Ask the Wise Crow",
                                tint = EyeGlowWhite,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Hear Crow Omen",
                                style = MaterialTheme.typography.labelLarge,
                                color = EyeGlowWhite
                            )
                        }
                    }
                }
            }

            // Main Action Buttons
            Column(
                modifier = Modifier
                    .widthIn(max = 380.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = { onContinueChapter(activeChapter) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EyeGlowWhite,
                        contentColor = VoidBlack
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("play_continue_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (activeChapter == 1 && progress.completedChapters.isEmpty())
                            "BEGIN JOURNEY  •  CH. 1"
                        else
                            "CONTINUE  •  CH. $activeChapter: ${chapterInfo.title.uppercase()}",
                        style = MaterialTheme.typography.labelLarge,
                        textAlign = TextAlign.Center
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenChapters,
                        border = androidx.compose.foundation.BorderStroke(1.dp, HairlineBorder),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("chapters_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = null,
                            tint = PaleAsh,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "20 CHAPTERS",
                            style = MaterialTheme.typography.labelLarge,
                            color = PaleAsh
                        )
                    }

                    OutlinedButton(
                        onClick = onOpenSettings,
                        border = androidx.compose.foundation.BorderStroke(1.dp, HairlineBorder),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = null,
                            tint = PaleAsh,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "SETTINGS",
                            style = MaterialTheme.typography.labelLarge,
                            color = PaleAsh
                        )
                    }
                }
            }
        }
    }
}

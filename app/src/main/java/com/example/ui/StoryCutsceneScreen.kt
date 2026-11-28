package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.audio.SfxType
import com.example.story.StoryScript
import com.example.ui.theme.AshSurface
import com.example.ui.theme.EmberAmber
import com.example.ui.theme.EyeGlowWhite
import com.example.ui.theme.FogMist
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.PaleAsh
import com.example.ui.theme.VoidBlack
import kotlinx.coroutines.delay
import kotlin.math.sin

@Composable
fun StoryCutsceneScreen(
    chapterNumber: Int,
    isEpilogue: Boolean,
    viewModel: AshveilViewModel,
    onFinished: () -> Unit
) {
    val story = remember(chapterNumber) { StoryScript.getChapter(chapterNumber) }
    val slides = remember(chapterNumber, isEpilogue) {
        if (isEpilogue) StoryScript.epilogueSlides else story.cutsceneSlides
    }

    var currentIndex by remember { mutableIntStateOf(0) }
    val slide = slides.getOrNull(currentIndex)

    BackHandler {
        viewModel.voiceManager.stop()
        onFinished()
    }

    DisposableEffect(Unit) {
        viewModel.configureAudioForChapter(chapterNumber)
        viewModel.audioEngine.start()
        onDispose {
            viewModel.voiceManager.stop()
        }
    }

    LaunchedEffect(currentIndex, slides) {
        val activeSlide = slides.getOrNull(currentIndex)
        if (activeSlide == null) {
            onFinished()
            return@LaunchedEffect
        }
        if (activeSlide.isCrowSpeech) {
            viewModel.audioEngine.playSfx(SfxType.CROW_CAW)
        }
        var advanced = false
        val advanceOnce = {
            if (!advanced) {
                advanced = true
                if (currentIndex < slides.lastIndex) {
                    currentIndex++
                } else {
                    onFinished()
                }
            }
        }
        val startedTts = viewModel.voiceManager.speak(
            text = activeSlide.spokenLine,
            isCrow = activeSlide.isCrowSpeech,
            onFinished = { advanceOnce() }
        )
        // Safety fallback timer based on word count if TTS engine is unavailable or silent
        val words = activeSlide.spokenLine.split(" ").size.coerceAtLeast(5)
        val timeoutMs = if (startedTts) (words * 650L + 3500L) else (words * 420L + 1600L)
        delay(timeoutMs)
        advanceOnce()
    }

    val infiniteTransition = rememberInfiniteTransition(label = "ken_burns")
    val zoom by infiniteTransition.animateFloat(
        initialValue = 1.02f,
        targetValue = 1.11f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "zoom"
    )
    val flickerPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "candle_flicker"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
            .clickable {
                if (currentIndex < slides.lastIndex) {
                    viewModel.voiceManager.stop()
                    currentIndex++
                } else {
                    viewModel.voiceManager.stop()
                    onFinished()
                }
            }
    ) {
        if (slide != null) {
            Crossfade(
                targetState = slide.imageRes,
                animationSpec = tween(durationMillis = 750),
                label = "story_slide_fade"
            ) { resId ->
                Image(
                    painter = painterResource(id = resId),
                    contentDescription = "${slide.speaker} illustration",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = zoom
                            scaleY = zoom
                        }
                )
            }
        }

        // Candlelight glow & dark cinematic vignette overlay
        Canvas(modifier = Modifier.fillMaxSize()) {
            val flickerAlpha = 0.08f + 0.05f * sin(flickerPhase)
            if (slide?.isCrowSpeech == true) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(EmberAmber.copy(alpha = flickerAlpha), Color.Transparent),
                        center = Offset(size.width * 0.45f, size.height * 0.42f),
                        radius = size.maxDimension * 0.45f
                    ),
                    radius = size.maxDimension * 0.45f,
                    center = Offset(size.width * 0.45f, size.height * 0.42f)
                )
            }
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.65f),
                        Color.Transparent,
                        Color.Black.copy(alpha = 0.90f)
                    )
                )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar: Chapter header + SKIP button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (isEpilogue) "EPILOGUE" else "CHAPTER ${story.number}",
                        style = MaterialTheme.typography.labelLarge,
                        color = FogMist
                    )
                    Text(
                        text = if (isEpilogue) "Dawn Beyond the Veil" else story.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = EyeGlowWhite
                    )
                }

                OutlinedButton(
                    onClick = {
                        viewModel.voiceManager.stop()
                        onFinished()
                    },
                    border = androidx.compose.foundation.BorderStroke(1.dp, HairlineBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = VoidBlack.copy(alpha = 0.65f),
                        contentColor = EyeGlowWhite
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("skip_cutscene_button")
                ) {
                    Text("SKIP", style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Filled.FastForward,
                        contentDescription = "Skip story"
                    )
                }
            }

            // Bottom synchronized English dialogue card
            if (slide != null) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .align(Alignment.CenterHorizontally)
                        .fillMaxWidth()
                        .background(AshSurface.copy(alpha = 0.84f), RoundedCornerShape(14.dp))
                        .border(1.dp, HairlineBorder, RoundedCornerShape(14.dp))
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = slide.speaker.uppercase(),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (slide.isCrowSpeech) EmberAmber else EyeGlowWhite
                        )
                        Text(
                            text = "${currentIndex + 1} / ${slides.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = FogMist
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = slide.subtitle,
                        style = MaterialTheme.typography.bodyLarge,
                        color = PaleAsh,
                        textAlign = TextAlign.Start
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Tap anywhere to continue",
                            style = MaterialTheme.typography.labelSmall,
                            color = FogMist,
                            modifier = Modifier.alpha(0.8f)
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = FogMist
                        )
                    }
                }
            }
        }
    }
}

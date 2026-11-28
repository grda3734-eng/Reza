package com.example.ui

import android.app.Activity
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.GameEngine
import com.example.game.InputState
import com.example.game.LevelCatalog
import com.example.game.LimboRenderer.renderScene
import com.example.game.MemoryShardDef
import com.example.game.WorldItemKind
import com.example.story.StoryScript
import com.example.ui.theme.AshSurface
import com.example.ui.theme.EmberAmber
import com.example.ui.theme.EyeGlowWhite
import com.example.ui.theme.FogMist
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.PaleAsh
import com.example.ui.theme.VoidBlack
import kotlinx.coroutines.delay

@Composable
fun GameScreen(
    chapterNumber: Int,
    viewModel: AshveilViewModel,
    onExitToHome: () -> Unit,
    onAdvanceToChapter: (nextChapter: Int, playCutscene: Boolean) -> Unit,
    onChapter20Epilogue: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val chapterStats by viewModel.chapterStats.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val level = remember(chapterNumber) { LevelCatalog.getLevel(chapterNumber) }
    val story = remember(chapterNumber) { StoryScript.getChapter(chapterNumber) }
    val initialShardFound = remember(chapterNumber) {
        chapterStats[chapterNumber]?.shardCollected == true
    }
    val engine = remember(chapterNumber) {
        GameEngine(
            level = level,
            audioEngine = viewModel.audioEngine,
            hapticManager = viewModel.hapticManager,
            initialShardCollected = initialShardFound
        )
    }

    var paused by remember { mutableStateOf(false) }
    var satchelOpen by remember { mutableStateOf(false) }
    var chapterCompleted by remember { mutableStateOf(false) }
    var clearTimeMs by remember { mutableLongStateOf(0L) }
    var clearDeaths by remember { mutableIntStateOf(0) }
    var renderTick by remember { mutableLongStateOf(0L) }
    var measuredFps by remember { mutableIntStateOf(settings.targetFps) }
    var canvasSize by remember { mutableStateOf(IntSize(1080, 660)) }
    var showHint by remember(chapterNumber) { mutableStateOf(true) }
    var collectedShardBanner by remember(chapterNumber) { mutableStateOf<MemoryShardDef?>(null) }

    // Multi-touch input states
    var leftHeld by remember { mutableStateOf(false) }
    var rightHeld by remember { mutableStateOf(false) }
    var jumpHeld by remember { mutableStateOf(false) }
    var jumpQueued by remember { mutableStateOf(false) }
    var grabHeld by remember { mutableStateOf(false) }
    var crouchHeld by remember { mutableStateOf(false) }
    var candleToggleQueued by remember { mutableStateOf(false) }
    var flashlightToggleQueued by remember { mutableStateOf(false) }

    BackHandler {
        when {
            chapterCompleted -> onExitToHome()
            satchelOpen -> satchelOpen = false
            else -> paused = !paused
        }
    }

    // Apply preferred refresh rate for Android 11+ (API 30+)
    DisposableEffect(settings.targetFps) {
        val activity = context as? Activity
        if (activity != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val lp = activity.window.attributes
            lp.preferredRefreshRate = settings.targetFps.toFloat()
            activity.window.attributes = lp
        }
        onDispose {
            if (activity != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val lp = activity.window.attributes
                lp.preferredRefreshRate = 0f
                activity.window.attributes = lp
            }
        }
    }

    DisposableEffect(chapterNumber) {
        viewModel.configureAudioForChapter(chapterNumber)
        viewModel.audioEngine.start()
        engine.onDeathCallback = {
            viewModel.onPlayerDied(chapterNumber)
        }
        engine.onShardCollectedCallback = { shard ->
            collectedShardBanner = shard
            viewModel.onShardCollected(chapterNumber, shard)
        }
        engine.onCompletedCallback = { timeMs, deaths ->
            clearTimeMs = timeMs
            clearDeaths = deaths
            chapterCompleted = true
            viewModel.onChapterCompleted(chapterNumber, timeMs, deaths)
        }
        onDispose {
            engine.onDeathCallback = null
            engine.onShardCollectedCallback = null
            engine.onCompletedCallback = null
            viewModel.audioEngine.dangerLevel = 0f
            viewModel.audioEngine.isPushingCrate = false
            viewModel.audioEngine.nearbyMobIntensity = 0f
        }
    }

    LaunchedEffect(chapterNumber) {
        delay(5500L)
        showHint = false
    }

    LaunchedEffect(collectedShardBanner) {
        if (collectedShardBanner != null) {
            delay(4600L)
            collectedShardBanner = null
        }
    }

    // Deterministic physics + FPS-capped game loop
    LaunchedEffect(chapterNumber, paused, satchelOpen, settings.targetFps) {
        var lastNs = System.nanoTime()
        var fpsFrames = 0
        var fpsTimerNs = 0L
        while (true) {
            val targetFps = settings.targetFps.coerceIn(30, 120)
            val frameStepMs = (1000L / targetFps).coerceAtLeast(8L)
            val nowNs = System.nanoTime()
            val dt = ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0.004f, 0.045f)
            lastNs = nowNs

            if (!paused && !satchelOpen) {
                val scale = (canvasSize.height.toFloat() / 660f).coerceIn(0.65f, 2.2f)
                val worldViewW = canvasSize.width.toFloat() / scale
                val worldViewH = canvasSize.height.toFloat() / scale

                val input = InputState(
                    left = leftHeld,
                    right = rightHeld,
                    jumpHeld = jumpHeld,
                    jumpJustPressed = jumpQueued,
                    grabHeld = grabHeld,
                    crouchHeld = crouchHeld,
                    candleTogglePressed = candleToggleQueued,
                    flashlightTogglePressed = flashlightToggleQueued
                )
                jumpQueued = false
                candleToggleQueued = false
                flashlightToggleQueued = false
                engine.step(dt, input, worldViewW, worldViewH)
                renderTick++
            }

            fpsFrames++
            fpsTimerNs += (dt * 1_000_000_000f).toLong()
            if (fpsTimerNs >= 500_000_000L) {
                measuredFps = ((fpsFrames * 1_000_000_000L) / fpsTimerNs).toInt().coerceIn(1, targetFps)
                fpsFrames = 0
                fpsTimerNs = 0L
            }

            delay(frameStepMs)
        }
    }

    val buttonSize = (66f * settings.controlScale).coerceAtLeast(48f).dp
    val secondarySize = (60f * settings.controlScale).coerceAtLeast(48f).dp
    val controlAlpha = settings.controlOpacity.coerceIn(0.35f, 1.0f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
    ) {
        // LIMBO Canvas Viewport
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { canvasSize = it }
        ) {
            // Read renderTick so Canvas redraws strictly on each paced game frame
            @Suppress("UNUSED_VARIABLE")
            val tick = renderTick
            renderScene(engine, level, settings.graphicsQuality)
        }

        // Top HUD (Status bar safe)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .background(VoidBlack.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                    .border(1.dp, HairlineBorder.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "CH. ${level.chapter} — ${level.title.uppercase()}",
                    style = MaterialTheme.typography.labelLarge,
                    color = EyeGlowWhite
                )
                val shardLabel = if (engine.shardCollectedThisRun) "Shard Found" else "Shard Hidden"
                Text(
                    text = "${level.act.title}  •  $shardLabel  •  Deaths: ${engine.chapterDeaths}",
                    style = MaterialTheme.typography.labelSmall,
                    color = FogMist
                )
            }

            // Recompose HUD cleanly with engine state updates
            @Suppress("UNUSED_VARIABLE")
            val hudTick = renderTick
            @Suppress("UNUSED_VARIABLE")
            val satchelVer = engine.satchelVersion

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (settings.showFpsCounter) {
                    Text(
                        text = "$measuredFps FPS",
                        style = MaterialTheme.typography.labelSmall,
                        color = EyeGlowWhite,
                        modifier = Modifier
                            .background(VoidBlack.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                            .border(1.dp, HairlineBorder, RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }

                // Small Satchel Bag button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(22.dp))
                        .background(if (satchelOpen) EyeGlowWhite.copy(alpha = 0.22f) else VoidBlack.copy(alpha = 0.65f))
                        .border(1.dp, if (satchelOpen) EyeGlowWhite else HairlineBorder, RoundedCornerShape(22.dp))
                        .clickable { satchelOpen = !satchelOpen }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("satchel_bag_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Work,
                        contentDescription = "Open Satchel",
                        tint = EyeGlowWhite,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "${engine.satchel.size}/6",
                        style = MaterialTheme.typography.labelMedium,
                        color = EyeGlowWhite
                    )
                }

                IconButton(
                    onClick = {
                        satchelOpen = false
                        paused = !paused
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .background(VoidBlack.copy(alpha = 0.65f), CircleShape)
                        .border(1.dp, HairlineBorder, CircleShape)
                        .testTag("pause_game_button")
                ) {
                    Icon(
                        imageVector = if (paused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                        contentDescription = "Pause game",
                        tint = EyeGlowWhite
                    )
                }
            }
        }

        // Memory Shard Discovered Banner
        AnimatedVisibility(
            visible = collectedShardBanner != null && !paused && !chapterCompleted,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 74.dp, start = 24.dp, end = 24.dp)
        ) {
            collectedShardBanner?.let { shard ->
                Row(
                    modifier = Modifier
                        .widthIn(max = 520.dp)
                        .background(AshSurface.copy(alpha = 0.90f), RoundedCornerShape(12.dp))
                        .border(1.dp, EyeGlowWhite.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = "Memory Shard",
                        tint = EyeGlowWhite,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "MEMORY SHARD  •  ${shard.title.uppercase()}",
                            style = MaterialTheme.typography.labelLarge,
                            color = EyeGlowWhite
                        )
                        Text(
                            text = "\"${shard.memoryLine}\"",
                            style = MaterialTheme.typography.bodyMedium,
                            color = PaleAsh
                        )
                    }
                }
            }
        }

        // Item / Lock Status Banner
        val activeStatus = engine.statusPrompt
        AnimatedVisibility(
            visible = activeStatus != null && collectedShardBanner == null && !paused && !satchelOpen && !chapterCompleted,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 74.dp, start = 24.dp, end = 24.dp)
        ) {
            activeStatus?.let { msg ->
                Box(
                    modifier = Modifier
                        .widthIn(max = 520.dp)
                        .background(AshSurface.copy(alpha = 0.90f), RoundedCornerShape(10.dp))
                        .border(1.dp, EyeGlowWhite.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodyMedium,
                        color = EyeGlowWhite,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // Opening whisper / gameplay hint
        AnimatedVisibility(
            visible = showHint && collectedShardBanner == null && activeStatus == null && !paused && !satchelOpen && !chapterCompleted,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 74.dp, start = 24.dp, end = 24.dp)
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .background(VoidBlack.copy(alpha = 0.72f), RoundedCornerShape(10.dp))
                    .border(1.dp, HairlineBorder.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Text(
                    text = level.hintText ?: story.openingWhisper,
                    style = MaterialTheme.typography.bodyMedium,
                    color = PaleAsh,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Bottom multi-touch arcade controls (navigation bar safe, adaptive for portrait & landscape)
        if (!paused && !satchelOpen && !chapterCompleted) {
            BoxWithConstraints(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 14.dp)
            ) {
                val isCompactWidth = maxWidth < 560.dp
                val maxClusterButton = ((maxWidth - 48.dp) / 4.5f).coerceIn(48.dp, 88.dp)
                val effButtonSize = minOf(buttonSize, maxClusterButton)
                val effSecondarySize = minOf(secondarySize, maxClusterButton).coerceAtLeast(48.dp)
                val gap = if (isCompactWidth) 8.dp else 10.dp

                val leftBtn: @Composable () -> Unit = {
                    HoldTouchButton(
                        label = "LEFT",
                        buttonSize = effButtonSize,
                        controlOpacity = controlAlpha,
                        isPressed = leftHeld,
                        onPressChange = { leftHeld = it },
                        testTag = "control_left"
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Move Left",
                            tint = EyeGlowWhite.copy(alpha = controlAlpha),
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                val rightBtn: @Composable () -> Unit = {
                    HoldTouchButton(
                        label = "RIGHT",
                        buttonSize = effButtonSize,
                        controlOpacity = controlAlpha,
                        isPressed = rightHeld,
                        onPressChange = { rightHeld = it },
                        testTag = "control_right"
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Move Right",
                            tint = EyeGlowWhite.copy(alpha = controlAlpha),
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                val crouchBtn: @Composable () -> Unit = {
                    HoldTouchButton(
                        label = "CROUCH",
                        buttonSize = effSecondarySize,
                        controlOpacity = controlAlpha,
                        isPressed = crouchHeld,
                        onPressChange = { crouchHeld = it },
                        testTag = "control_crouch"
                    ) {
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowDown,
                            contentDescription = "Crouch or Slide",
                            tint = EyeGlowWhite.copy(alpha = controlAlpha),
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                val flashlightBtn: @Composable () -> Unit = {
                    val lightOn = engine.player.flashlightOn
                    val bat = engine.player.flashlightBattery
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .size(effSecondarySize)
                            .clip(CircleShape)
                            .background(
                                if (lightOn) EyeGlowWhite.copy(alpha = 0.28f * controlAlpha)
                                else VoidBlack.copy(alpha = 0.58f * controlAlpha)
                            )
                            .border(
                                width = 1.5.dp,
                                color = if (lightOn) EyeGlowWhite.copy(alpha = controlAlpha)
                                else HairlineBorder.copy(alpha = controlAlpha),
                                shape = CircleShape
                            )
                            .clickable { flashlightToggleQueued = true }
                            .testTag("control_flashlight")
                    ) {
                        Icon(
                            imageVector = if (lightOn) Icons.Filled.FlashlightOn else Icons.Filled.FlashlightOff,
                            contentDescription = if (lightOn) "Turn Flashlight Off" else "Turn Flashlight On",
                            tint = (if (lightOn) EyeGlowWhite else FogMist).copy(alpha = controlAlpha),
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        LinearProgressIndicator(
                            progress = { bat.coerceIn(0f, 1f) },
                            color = EyeGlowWhite.copy(alpha = controlAlpha),
                            trackColor = HairlineBorder.copy(alpha = 0.45f * controlAlpha),
                            modifier = Modifier.width(26.dp).height(3.dp)
                        )
                    }
                }
                val candleBtn: @Composable () -> Unit = {
                    val candleLit = engine.player.candleLit
                    Box(
                        modifier = Modifier
                            .size(effSecondarySize)
                            .clip(CircleShape)
                            .background(
                                if (candleLit) EmberAmber.copy(alpha = 0.28f * controlAlpha)
                                else VoidBlack.copy(alpha = 0.58f * controlAlpha)
                            )
                            .border(
                                width = 1.5.dp,
                                color = if (candleLit) EmberAmber.copy(alpha = controlAlpha)
                                else HairlineBorder.copy(alpha = controlAlpha),
                                shape = CircleShape
                            )
                            .clickable { candleToggleQueued = true }
                            .testTag("control_candle"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocalFireDepartment,
                            contentDescription = if (candleLit) "Extinguish Candle" else "Light Candle",
                            tint = (if (candleLit) EmberAmber else FogMist).copy(alpha = controlAlpha),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                val grabBtn: @Composable () -> Unit = {
                    HoldTouchButton(
                        label = "GRAB",
                        buttonSize = effSecondarySize,
                        controlOpacity = controlAlpha,
                        isPressed = grabHeld,
                        onPressChange = { grabHeld = it },
                        testTag = "control_grab"
                    ) {
                        Text(
                            text = "GRAB",
                            style = MaterialTheme.typography.labelSmall,
                            color = EyeGlowWhite.copy(alpha = controlAlpha)
                        )
                    }
                }
                val jumpBtn: @Composable () -> Unit = {
                    HoldTouchButton(
                        label = "JUMP",
                        buttonSize = effButtonSize,
                        controlOpacity = controlAlpha,
                        isPressed = jumpHeld,
                        onPressChange = { pressed ->
                            if (pressed && !jumpHeld) {
                                jumpQueued = true
                            }
                            jumpHeld = pressed
                        },
                        testTag = "control_jump"
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ArrowUpward,
                            contentDescription = "Jump",
                            tint = EyeGlowWhite.copy(alpha = controlAlpha),
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                if (isCompactWidth) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column(
                            horizontalAlignment = Alignment.Start,
                            verticalArrangement = Arrangement.spacedBy(gap)
                        ) {
                            crouchBtn()
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(gap),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                leftBtn()
                                rightBtn()
                            }
                        }

                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(gap)
                        ) {
                            if (engine.player.hasFlashlight || chapterNumber >= 4) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(gap),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (engine.player.hasFlashlight) flashlightBtn()
                                    if (chapterNumber >= 4) candleBtn()
                                }
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(gap),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                grabBtn()
                                jumpBtn()
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(gap),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            leftBtn()
                            rightBtn()
                            crouchBtn()
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(gap),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            if (engine.player.hasFlashlight) flashlightBtn()
                            if (chapterNumber >= 4) candleBtn()
                            grabBtn()
                            jumpBtn()
                        }
                    }
                }
            }
        }

        // Satchel Bag Inventory Overlay
        if (satchelOpen && !paused && !chapterCompleted) {
            @Suppress("UNUSED_VARIABLE")
            val satchelVer = engine.satchelVersion
            val itemsSnapshot = engine.satchel.toList()
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.80f)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 460.dp)
                        .fillMaxWidth()
                        .padding(20.dp)
                        .background(AshSurface, RoundedCornerShape(16.dp))
                        .border(1.dp, HairlineBorder, RoundedCornerShape(16.dp))
                        .padding(20.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.Work, contentDescription = null, tint = EyeGlowWhite)
                            Text(
                                text = "LEATHER SATCHEL (${itemsSnapshot.size}/6)",
                                style = MaterialTheme.typography.titleMedium,
                                color = EyeGlowWhite
                            )
                        }
                        IconButton(
                            onClick = { satchelOpen = false },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("close_satchel_button")
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Close Satchel", tint = PaleAsh)
                        }
                    }

                    if (itemsSnapshot.isEmpty()) {
                        Text(
                            text = "Your satchel is empty. Search the mist for flashlights, iron keys, and decoy stones.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = FogMist
                        )
                    } else {
                        for (item in itemsSnapshot) {
                            val itemIcon = when (item.kind) {
                                WorldItemKind.FLASHLIGHT -> if (engine.player.flashlightOn) Icons.Filled.FlashlightOn else Icons.Filled.FlashlightOff
                                WorldItemKind.KEY -> Icons.Filled.Key
                                WorldItemKind.DECOY_STONE -> Icons.Filled.Circle
                            }
                            val useLabel = when (item.kind) {
                                WorldItemKind.FLASHLIGHT -> if (engine.player.flashlightOn) "TURN OFF" else "SHINE"
                                WorldItemKind.KEY -> "UNLOCK"
                                WorldItemKind.DECOY_STONE -> "THROW"
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(VoidBlack.copy(alpha = 0.72f), RoundedCornerShape(12.dp))
                                    .border(1.dp, HairlineBorder.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(itemIcon, contentDescription = null, tint = EyeGlowWhite, modifier = Modifier.size(22.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.name, style = MaterialTheme.typography.titleSmall, color = EyeGlowWhite)
                                        Text(item.description, style = MaterialTheme.typography.bodySmall, color = FogMist)
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            engine.useSatchelItem(item.id)
                                            renderTick++
                                            if (item.kind != WorldItemKind.FLASHLIGHT) {
                                                satchelOpen = false
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = EyeGlowWhite, contentColor = VoidBlack),
                                        modifier = Modifier.weight(1f).height(44.dp).testTag("satchel_use_${item.id}")
                                    ) {
                                        Text(useLabel)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            engine.dropSatchelItem(item.id)
                                            renderTick++
                                        },
                                        border = BorderStroke(1.dp, HairlineBorder),
                                        modifier = Modifier.weight(1f).height(44.dp).testTag("satchel_drop_${item.id}")
                                    ) {
                                        Text("DROP", color = PaleAsh)
                                    }
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { satchelOpen = false },
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("RESUME", color = PaleAsh)
                    }
                }
            }
        }

        // Pause Overlay
        if (paused && !chapterCompleted) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.78f)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 360.dp)
                        .fillMaxWidth()
                        .padding(24.dp)
                        .background(AshSurface, RoundedCornerShape(16.dp))
                        .border(1.dp, HairlineBorder, RoundedCornerShape(16.dp))
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("PAUSED", style = MaterialTheme.typography.headlineMedium, color = EyeGlowWhite)
                    Text("Chapter $chapterNumber: ${level.title}", style = MaterialTheme.typography.bodyMedium, color = FogMist)

                    Button(
                        onClick = { paused = false },
                        colors = ButtonDefaults.buttonColors(containerColor = EyeGlowWhite, contentColor = VoidBlack),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("resume_button")
                    ) {
                        Text("RESUME")
                    }
                    OutlinedButton(
                        onClick = {
                            paused = false
                            onAdvanceToChapter(chapterNumber, false)
                        },
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("restart_chapter_button")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, tint = PaleAsh)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("RESTART CHAPTER", color = PaleAsh)
                    }
                    OutlinedButton(
                        onClick = onExitToHome,
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("exit_home_button")
                    ) {
                        Text("RETURN HOME", color = PaleAsh)
                    }
                }
            }
        }

        // Chapter Completed Overlay
        if (chapterCompleted) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.82f)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 390.dp)
                        .fillMaxWidth()
                        .padding(24.dp)
                        .background(AshSurface, RoundedCornerShape(16.dp))
                        .border(1.dp, HairlineBorder, RoundedCornerShape(16.dp))
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = if (chapterNumber == 20) "THE VEIL SHATTERS" else "CHAPTER $chapterNumber CLEARED",
                        style = MaterialTheme.typography.headlineMedium,
                        color = EyeGlowWhite,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Time: ${String.format("%.1fs", clearTimeMs / 1000f)}  •  Deaths: $clearDeaths",
                        style = MaterialTheme.typography.bodyLarge,
                        color = PaleAsh
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = {
                            if (chapterNumber >= 20) {
                                onChapter20Epilogue()
                            } else {
                                val next = chapterNumber + 1
                                val nextStory = StoryScript.getChapter(next)
                                onAdvanceToChapter(next, nextStory.hasCutscene)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EyeGlowWhite, contentColor = VoidBlack),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("next_chapter_button")
                    ) {
                        Text(if (chapterNumber >= 20) "WITNESS EPILOGUE" else "ENTER CHAPTER ${chapterNumber + 1}")
                    }
                    OutlinedButton(
                        onClick = onExitToHome,
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("HOME", color = PaleAsh)
                    }
                }
            }
        }
    }
}

@Composable
private fun HoldTouchButton(
    label: String,
    buttonSize: Dp,
    controlOpacity: Float,
    isPressed: Boolean,
    onPressChange: (Boolean) -> Unit,
    testTag: String,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .size(buttonSize)
            .clip(CircleShape)
            .background(
                if (isPressed) EyeGlowWhite.copy(alpha = 0.28f * controlOpacity)
                else VoidBlack.copy(alpha = 0.58f * controlOpacity)
            )
            .border(
                width = 1.5.dp,
                color = if (isPressed) EyeGlowWhite.copy(alpha = controlOpacity)
                else HairlineBorder.copy(alpha = controlOpacity),
                shape = CircleShape
            )
            .pointerInput(label) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    onPressChange(true)
                    waitForUpOrCancellation()
                    onPressChange(false)
                }
            }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

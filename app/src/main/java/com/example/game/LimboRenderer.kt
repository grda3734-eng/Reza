package com.example.game

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import com.example.data.GraphicsQuality
import com.example.story.StoryAct
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

object LimboRenderer {

    private val pureBlack = Color(0xFF040406)
    private val farSilhouette = Color(0xFF1B1E24)
    private val midSilhouette = Color(0xFF0D0F14)
    private val bloodBright = Color(0xFFA6141A)
    private val bloodDeep = Color(0xFF5C090D)

    fun DrawScope.renderScene(
        engine: GameEngine,
        level: LevelDef,
        quality: GraphicsQuality
    ) {
        val w = size.width
        val h = size.height
        val scale = (h / 660f).coerceIn(0.65f, 2.2f)
        val shakeX = if (engine.shakeTrauma > 0f) sin(engine.timeSec * 65f) * engine.shakeTrauma * 14f else 0f
        val shakeY = if (engine.shakeTrauma > 0f) cos(engine.timeSec * 52f) * engine.shakeTrauma * 10f else 0f

        // 1. Atmospheric sky backdrop (deep Blood Moon crimson glow OR monochrome twilight + storm lightning)
        val skyGlowCenter = when (level.moonKind) {
            MoonKind.NONE -> Offset(w * 0.55f, h * 0.36f)
            else -> Offset(w * 0.72f, h * 0.24f)
        }
        val skyColors = when {
            level.moonKind == MoonKind.BLOOD_MOON -> listOf(
                Color(0xFF591920),
                Color(0xFF281319),
                Color(0xFF0A080B)
            )
            level.act == StoryAct.ACT_I -> listOf(Color(0xFF666D79), Color(0xFF23262D), Color(0xFF090A0D))
            level.act == StoryAct.ACT_II -> listOf(Color(0xFF535D6B), Color(0xFF1F242D), Color(0xFF090A0D))
            level.act == StoryAct.ACT_III -> listOf(Color(0xFF474C55), Color(0xFF1D2026), Color(0xFF08090C))
            else -> listOf(Color(0xFF6E7582), Color(0xFF242730), Color(0xFF090A0D))
        }
        drawRect(
            brush = Brush.radialGradient(
                colors = skyColors,
                center = skyGlowCenter,
                radius = maxOf(w, h) * 0.90f
            )
        )
        if (engine.lightningFlash > 0.02f) {
            drawRect(Color.White.copy(alpha = (engine.lightningFlash * 0.38f).coerceIn(0f, 0.45f)))
            if (engine.lightningFlash > 0.58f) {
                val boltX = w * 0.72f
                val bolt = Path().apply {
                    moveTo(boltX, 0f)
                    lineTo(boltX - 24f, h * 0.16f)
                    lineTo(boltX + 12f, h * 0.18f)
                    lineTo(boltX - 18f, h * 0.38f)
                }
                drawPath(bolt, Color.White.copy(alpha = 0.7f), style = Stroke(3.2f))
            }
        }

        // 1b. Celestial Moon (Crescent, Full Harvest, or Blood Moon with corona & drifting clouds)
        drawCelestialMoon(level.moonKind, engine.cameraX, engine.timeSec, w, h)

        // 2. Multi-layer parallax mountain peaks, gothic spires, sunken ruins & trees
        drawParallaxBackdrop(engine.cameraX, engine.timeSec, level.act, level.moonKind, quality, w, h)

        // 3. God rays (for medium+)
        if (quality.mistLayers >= 2) {
            drawGodRays(engine.cameraX, engine.timeSec, w, h)
        }

        // 4. World-space render
        translate(left = shakeX, top = shakeY) {
            val viewLeft = -engine.cameraX * scale
            val viewTop = -engine.cameraY * scale
            translate(left = viewLeft, top = viewTop) {
                // Background props (gnarled dead trees, hanging cages, shrines, hollow bells)
                for (prop in level.props) {
                    drawProp(prop, engine.timeSec, scale)
                }

                // Checkpoints (glowing pale lanterns)
                level.checkpoints.forEachIndexed { idx, (cx, cy) ->
                    val lit = idx <= engine.activeCheckpointIdx
                    drawCheckpointLantern(cx * scale, (cy + 68f) * scale, lit, engine.timeSec, scale)
                }

                // Exit portal (Hollow Bell arch)
                drawExitPortal(level.goalX * scale, level.goalY * scale, engine.timeSec, scale)

                // Hidden Memory Shard collectible
                val shard = level.shard
                if (shard != null && !engine.shardCollectedThisRun) {
                    drawMemoryShard(shard.x * scale, shard.y * scale, engine.timeSec, scale)
                }

                // Ropes
                for (rope in engine.ropes) {
                    val ax = rope.def.anchorX * scale
                    val ay = rope.def.anchorY * scale
                    val tipX = (rope.def.anchorX + sin(rope.angle) * rope.def.length) * scale
                    val tipY = (rope.def.anchorY + cos(rope.angle) * rope.def.length) * scale
                    drawLine(pureBlack, Offset(ax, ay), Offset(tipX, tipY), strokeWidth = 3.5f * scale, cap = StrokeCap.Round)
                    drawCircle(pureBlack, radius = 5.5f * scale, center = Offset(tipX, tipY))
                }

                // Burnable Vine/Rope Barriers
                for (bRope in engine.burnableRopes) {
                    if (!bRope.burned) {
                        drawBurnableRope(bRope, engine.timeSec, scale)
                    }
                }

                // Pressure plates
                for (plate in level.plates) {
                    val px = plate.x * scale
                    val py = plate.y * scale
                    drawRect(
                        color = Color(0xFF2B2E36),
                        topLeft = Offset(px, py - 5f * scale),
                        size = Size(plate.width * scale, 10f * scale)
                    )
                }

                // Platforms & organic floating islands & gates
                for (plat in engine.platforms) {
                    if (plat.fallen) continue
                    val jitter = if (plat.def.kind == PlatformKind.CRUMBLING && plat.crumbleTimer > 0f) {
                        sin(engine.timeSec * 55f) * 3.2f * scale
                    } else 0f
                    val px = plat.x * scale + jitter
                    val py = plat.y * scale
                    val pw = plat.def.width * scale
                    val ph = plat.def.height * scale

                    when (plat.def.kind) {
                        PlatformKind.GROUND -> {
                            drawGroundPlatform(px, py, pw, ph, plat.def.x.toInt(), engine.timeSec, scale)
                        }
                        PlatformKind.WOOD_BRIDGE -> {
                            drawWoodIsland(px, py, pw, ph, plat.def.x.toInt(), engine.timeSec, scale)
                        }
                        PlatformKind.CRUMBLING -> {
                            drawCrumblingIsland(px, py, pw, ph, plat.def.x.toInt(), plat.crumbleTimer > 0f, engine.timeSec, scale)
                        }
                        PlatformKind.MOVING_RAFT -> {
                            drawMovingRaftIsland(px, py, pw, ph, plat.def.x.toInt(), engine.timeSec, scale)
                        }
                        PlatformKind.GATE_DOOR -> {
                            drawRect(pureBlack, Offset(px, py), Size(pw, ph))
                            drawRect(Color(0xFF343842), Offset(px + 4f * scale, py + 8f * scale), Size(pw - 8f * scale, ph - 16f * scale), style = Stroke(2f * scale))
                        }
                        PlatformKind.LOCKED_DOOR -> {
                            drawLockedDoor(px, py, pw, ph, plat.unlocked, scale)
                        }
                    }
                }

                // Collectible world items (Flashlight, Keys, Decoy Stones)
                for (item in engine.worldItems) {
                    if (!item.collected) {
                        drawWorldItem(item, engine.timeSec, scale)
                    }
                }

                // Thrown decoy stones in flight / resting
                for (stone in engine.thrownStones) {
                    val sx = stone.x * scale
                    val sy = stone.y * scale
                    drawCircle(pureBlack, radius = 4.5f * scale, center = Offset(sx, sy))
                    drawCircle(Color(0xFF8C94A4), radius = 1.6f * scale, center = Offset(sx - 1.2f * scale, sy - 1.2f * scale))
                }

                // Crates
                for (crate in engine.crates) {
                    drawCrate(crate.x * scale, crate.y * scale, crate.def.size * scale, scale)
                }

                // Traps
                for (trap in engine.traps) {
                    drawTrap(trap, engine, scale)
                }

                // Pooling blood puddles on floor beneath wounds
                for (puddle in engine.bloodPuddles) {
                    val pdx = puddle.x * scale
                    val pdy = puddle.y * scale
                    val pdw = puddle.width * scale
                    drawOval(
                        color = bloodBright.copy(alpha = 0.88f),
                        topLeft = Offset(pdx - pdw * 0.5f, pdy - 2.6f * scale),
                        size = Size(pdw, 5.2f * scale)
                    )
                    drawOval(
                        color = bloodDeep.copy(alpha = 0.94f),
                        topLeft = Offset(pdx - pdw * 0.34f, pdy - 1.6f * scale),
                        size = Size(pdw * 0.68f, 3.2f * scale)
                    )
                }

                // Detailed Articulated Mobs
                for (mob in engine.mobs) {
                    drawMob(mob, engine.timeSec, scale)
                }

                // Detailed Articulated Reza (alive OR visceral cause-specific death sequence)
                if (!engine.dead) {
                    drawReza(engine.player, engine.timeSec, scale)
                } else {
                    drawRezaDying(engine, scale)
                }

                // Arterial blood fountains, sparks, bright dust & shadow shards
                for (p in engine.particles) {
                    val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
                    when (p.kind) {
                        ParticleKind.BLOOD, ParticleKind.BLOOD_SPLASH -> {
                            val px = p.x * scale
                            val py = p.y * scale
                            val speed = hypot(p.vx, p.vy).coerceAtLeast(1f)
                            val streakLen = if (p.kind == ParticleKind.BLOOD) {
                                (p.size * (1.2f + (speed / 240f).coerceAtMost(2.4f))) * scale
                            } else {
                                p.size * 1.1f * scale
                            }
                            val dx = (p.vx / speed) * streakLen
                            val dy = (p.vy / speed) * streakLen
                            drawLine(
                                color = bloodBright.copy(alpha = (alpha * 1.15f).coerceIn(0f, 0.96f)),
                                start = Offset(px - dx * 0.5f, py - dy * 0.5f),
                                end = Offset(px + dx * 0.5f, py + dy * 0.5f),
                                strokeWidth = p.size * scale,
                                cap = StrokeCap.Round
                            )
                            drawCircle(
                                color = bloodDeep.copy(alpha = (alpha * 0.85f).coerceIn(0f, 0.9f)),
                                radius = p.size * 0.55f * scale,
                                center = Offset(px + dx * 0.3f, py + dy * 0.3f)
                            )
                        }
                        ParticleKind.EMBER_SPARK -> {
                            drawCircle(
                                color = Color(0xFFFFD89A).copy(alpha = alpha * 0.92f),
                                radius = p.size * scale,
                                center = Offset(p.x * scale, p.y * scale)
                            )
                        }
                        ParticleKind.BRIGHT_DUST -> {
                            drawCircle(
                                color = Color(0xFFE0E5EE).copy(alpha = alpha * 0.78f),
                                radius = p.size * scale,
                                center = Offset(p.x * scale, p.y * scale)
                            )
                        }
                        ParticleKind.DARK_SHARD -> {
                            drawCircle(
                                color = pureBlack.copy(alpha = alpha),
                                radius = p.size * scale,
                                center = Offset(p.x * scale, p.y * scale)
                            )
                        }
                    }
                }
            }
        }

        // 4b. Darkness mask illuminated by Reza's candle & flashlight beam (Ch 4+)
        if (level.darknessAlpha > 0.01f && !engine.dead) {
            val candleWorldX = engine.player.x + engine.player.width * 0.5f + engine.player.facing * 14f
            val candleWorldY = engine.player.y + (if (engine.player.isCrouching) 14f else 28f)
            val screenX = (candleWorldX - engine.cameraX) * scale + shakeX
            val screenY = (candleWorldY - engine.cameraY) * scale + shakeY
            drawDarknessOverlay(
                cx = screenX,
                cy = screenY,
                candleLit = engine.player.candleLit,
                flashlightOn = engine.player.flashlightOn,
                flashlightBattery = engine.player.flashlightBattery,
                facing = engine.player.facing,
                fx = screenX,
                fy = screenY,
                darknessAlpha = level.darknessAlpha,
                lightningFlash = engine.lightningFlash,
                timeSec = engine.timeSec,
                scale = scale
            )
        }

        // 5. Act-tailored dynamic weather (rain streaks & splashes, ash blizzard, leaves, soot)
        drawWeather(engine, level, quality, scale, w, h)

        // 6. Film grain & pure monochrome LIMBO vignette (no red screen tint!)
        if (quality.enableGrain) {
            drawFilmGrain(engine.timeSec, w, h)
        }
        drawVignetteAndDanger(engine.dangerLevel, engine.dead, engine.deathTimer, engine.completed, engine.clearTimer, engine.timeSec, w, h)
    }

    private fun DrawScope.drawCelestialMoon(
        moonKind: MoonKind,
        cameraX: Float,
        timeSec: Float,
        w: Float,
        h: Float
    ) {
        if (moonKind == MoonKind.NONE) return
        val moonX = w * 0.74f - ((cameraX * 0.022f) % (w * 0.35f))
        val moonY = h * 0.21f
        val radius = (min(w, h) * 0.088f).coerceIn(28f, 64f)

        when (moonKind) {
            MoonKind.BLOOD_MOON -> {
                val pulse = 1f + 0.05f * sin(timeSec * 1.4f)
                // Deep crimson atmospheric corona
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0x88B81D27),
                            Color(0x42881018),
                            Color(0x164A080D),
                            Color.Transparent
                        ),
                        center = Offset(moonX, moonY),
                        radius = radius * 3.4f * pulse
                    ),
                    radius = radius * 3.4f * pulse,
                    center = Offset(moonX, moonY)
                )
                // Blood moon body
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFD9363E), Color(0xFFA21A23), Color(0xFF5D0C13)),
                        center = Offset(moonX - radius * 0.22f, moonY - radius * 0.22f),
                        radius = radius * 1.25f
                    ),
                    radius = radius,
                    center = Offset(moonX, moonY)
                )
                // Subtle dark lunar craters
                drawCircle(Color(0x452A0408), radius * 0.24f, Offset(moonX - radius * 0.28f, moonY - radius * 0.14f))
                drawCircle(Color(0x3C2A0408), radius * 0.32f, Offset(moonX + radius * 0.24f, moonY + radius * 0.20f))
                drawCircle(Color(0x302A0408), radius * 0.16f, Offset(moonX + radius * 0.12f, moonY - radius * 0.34f))
                drawCircle(Color(0x70FF7D82), radius, Offset(moonX, moonY), style = Stroke(1.6f))
            }
            MoonKind.FULL_HARVEST -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0x72EEF3FA),
                            Color(0x30B8C3D4),
                            Color.Transparent
                        ),
                        center = Offset(moonX, moonY),
                        radius = radius * 3.0f
                    ),
                    radius = radius * 3.0f,
                    center = Offset(moonX, moonY)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFF3F6FB), Color(0xFFD4DCE8), Color(0xFF9AA5B7)),
                        center = Offset(moonX - radius * 0.2f, moonY - radius * 0.2f),
                        radius = radius * 1.2f
                    ),
                    radius = radius,
                    center = Offset(moonX, moonY)
                )
                drawCircle(Color(0x28566070), radius * 0.26f, Offset(moonX - radius * 0.26f, moonY + radius * 0.12f))
                drawCircle(Color(0x22566070), radius * 0.19f, Offset(moonX + radius * 0.25f, moonY - radius * 0.24f))
            }
            MoonKind.PALE_CRESCENT -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x46DCE3EE), Color(0x169CA6B8), Color.Transparent),
                        center = Offset(moonX, moonY),
                        radius = radius * 2.5f
                    ),
                    radius = radius * 2.5f,
                    center = Offset(moonX, moonY)
                )
                drawIntoCanvas { canvas ->
                    val pad = radius * 1.3f
                    canvas.saveLayer(Rect(moonX - pad, moonY - pad, moonX + pad, moonY + pad), Paint())
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFF2F5FA), Color(0xFFBAC3D2)),
                            center = Offset(moonX - radius * 0.3f, moonY),
                            radius = radius * 1.2f
                        ),
                        radius = radius,
                        center = Offset(moonX, moonY)
                    )
                    drawCircle(
                        color = Color.Black,
                        radius = radius * 0.90f,
                        center = Offset(moonX + radius * 0.36f, moonY - radius * 0.16f),
                        blendMode = BlendMode.DstOut
                    )
                    canvas.restore()
                }
            }
            MoonKind.NONE -> {}
        }

        // Drifting storm cloud ribbons passing across the moon
        for (c in 0 until 2) {
            val drift = ((timeSec * (8f + c * 5f) + c * 140f) % (radius * 5.2f)) - radius * 2.6f
            val cy = moonY + (if (c == 0) -radius * 0.28f else radius * 0.36f)
            val cw = radius * (1.8f + c * 0.5f)
            val cloudAlpha = if (moonKind == MoonKind.BLOOD_MOON) 0.52f else 0.38f
            val cloudColor = if (moonKind == MoonKind.BLOOD_MOON) Color(0xFF1A090D) else Color(0xFF141820)
            drawOval(
                color = cloudColor.copy(alpha = cloudAlpha),
                topLeft = Offset(moonX + drift - cw * 0.5f, cy),
                size = Size(cw, radius * 0.34f)
            )
        }
    }

    private fun DrawScope.drawParallaxBackdrop(
        cameraX: Float,
        timeSec: Float,
        act: StoryAct,
        moonKind: MoonKind,
        quality: GraphicsQuality,
        w: Float,
        h: Float
    ) {
        val farMountainTileW = 640f
        val farTileW = 480f
        val midTileW = 420f
        val mountainShift = -(cameraX * 0.07f) % farMountainTileW
        val farShift = -(cameraX * 0.14f) % farTileW
        val midShift = -(cameraX * 0.30f) % midTileW

        val rimHighlight = when (moonKind) {
            MoonKind.BLOOD_MOON -> Color(0x52C92E38)
            MoonKind.FULL_HARVEST, MoonKind.PALE_CRESCENT -> Color(0x3ABEC8D8)
            MoonKind.NONE -> Color(0x188C94A4)
        }
        val mountainFarColor = when (moonKind) {
            MoonKind.BLOOD_MOON -> Color(0xFF1E1419).copy(alpha = 0.72f)
            else -> Color(0xFF1C2029).copy(alpha = 0.68f)
        }
        val mountainMidColor = when (moonKind) {
            MoonKind.BLOOD_MOON -> Color(0xFF150E13).copy(alpha = 0.80f)
            else -> Color(0xFF14171F).copy(alpha = 0.76f)
        }

        // Far Jagged Alpine Mountain Range (seen in outdoor/open skies + cavernous arches in Act III)
        if (act != StoryAct.ACT_III) {
            val peakPath = Path().apply {
                moveTo(0f, h)
                var mx = mountainShift - farMountainTileW
                lineTo(mx, h * 0.68f)
                while (mx < w + farMountainTileW) {
                    lineTo(mx + farMountainTileW * 0.16f, h * 0.42f)
                    lineTo(mx + farMountainTileW * 0.29f, h * 0.52f)
                    lineTo(mx + farMountainTileW * 0.48f, h * 0.28f)
                    lineTo(mx + farMountainTileW * 0.64f, h * 0.48f)
                    lineTo(mx + farMountainTileW * 0.82f, h * 0.35f)
                    lineTo(mx + farMountainTileW, h * 0.62f)
                    mx += farMountainTileW
                }
                lineTo(w + farMountainTileW, h)
                close()
            }
            drawPath(peakPath, mountainFarColor)

            // Crisp moonlit ridge rim-line along distant peaks
            val ridgeLine = Path().apply {
                var mx = mountainShift - farMountainTileW
                moveTo(mx, h * 0.68f)
                while (mx < w + farMountainTileW) {
                    lineTo(mx + farMountainTileW * 0.16f, h * 0.42f)
                    lineTo(mx + farMountainTileW * 0.29f, h * 0.52f)
                    lineTo(mx + farMountainTileW * 0.48f, h * 0.28f)
                    lineTo(mx + farMountainTileW * 0.64f, h * 0.48f)
                    lineTo(mx + farMountainTileW * 0.82f, h * 0.35f)
                    lineTo(mx + farMountainTileW, h * 0.62f)
                    mx += farMountainTileW
                }
            }
            drawPath(ridgeLine, rimHighlight, style = Stroke(2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }

        // Mid-Far Horizon & Act-specific landmarks
        if (quality.mistLayers >= 1) {
            val secondRangePath = Path().apply {
                moveTo(0f, h)
                var hx = farShift - farTileW
                lineTo(hx, h * 0.72f)
                while (hx < w + farTileW) {
                    when (act) {
                        StoryAct.ACT_II -> {
                            // Jagged gorge cliffs framing drowned marsh
                            lineTo(hx + farTileW * 0.22f, h * 0.54f)
                            lineTo(hx + farTileW * 0.44f, h * 0.68f)
                            lineTo(hx + farTileW * 0.72f, h * 0.50f)
                            lineTo(hx + farTileW, h * 0.70f)
                        }
                        StoryAct.ACT_IV -> {
                            // Steep gothic mountain crags & broken bell-spire peaks
                            lineTo(hx + farTileW * 0.20f, h * 0.46f)
                            lineTo(hx + farTileW * 0.42f, h * 0.62f)
                            lineTo(hx + farTileW * 0.66f, h * 0.39f)
                            lineTo(hx + farTileW, h * 0.64f)
                        }
                        else -> {
                            cubicTo(
                                hx + farTileW * 0.30f, h * 0.56f,
                                hx + farTileW * 0.65f, h * 0.72f,
                                hx + farTileW, h * 0.62f
                            )
                        }
                    }
                    hx += farTileW
                }
                lineTo(w + farTileW, h)
                close()
            }
            drawPath(secondRangePath, mountainMidColor)

            var x = farShift - farTileW
            while (x < w + farTileW) {
                when (act) {
                    StoryAct.ACT_II -> {
                        // Broken stone aqueduct / drowned viaduct piers + gaunt marsh snags
                        drawRect(farSilhouette.copy(alpha = 0.44f), Offset(x + 95f, h * 0.58f), Size(24f, h * 0.42f))
                        drawRect(farSilhouette.copy(alpha = 0.44f), Offset(x + 235f, h * 0.56f), Size(24f, h * 0.44f))
                        drawArc(
                            color = farSilhouette.copy(alpha = 0.44f),
                            startAngle = 180f,
                            sweepAngle = 180f,
                            useCenter = false,
                            topLeft = Offset(x + 107f, h * 0.52f),
                            size = Size(140f, 110f),
                            style = Stroke(14f)
                        )
                        drawOrganicForestTree(
                            baseX = x + 365f, baseY = h * 0.94f, height = h * 0.72f,
                            trunkWidth = 22f, lean = -16f, sway = sin(timeSec * 0.8f + x * 0.02f) * 5f,
                            color = farSilhouette.copy(alpha = 0.40f), withCanopy = false
                        )
                    }
                    StoryAct.ACT_III -> {
                        // Giant geared clockwork silhouettes, teeth & smokestack pillars
                        drawGearSilhouette(x + 165f, h * 0.34f, 102f, 12, timeSec * 0.18f, farSilhouette.copy(alpha = 0.44f))
                        drawGearSilhouette(x + 345f, h * 0.50f, 58f, 9, -timeSec * 0.28f, farSilhouette.copy(alpha = 0.36f))
                        drawRect(farSilhouette.copy(alpha = 0.38f), Offset(x + 410f, h * 0.14f), Size(28f, h * 0.86f))
                    }
                    StoryAct.ACT_IV -> {
                        // Ruined gothic bell-tower silhouette & towering spire pines
                        drawRect(farSilhouette.copy(alpha = 0.44f), Offset(x + 150f, h * 0.32f), Size(46f, h * 0.68f))
                        val roof = Path().apply {
                            moveTo(x + 142f, h * 0.32f)
                            lineTo(x + 173f, h * 0.16f)
                            lineTo(x + 204f, h * 0.32f)
                            close()
                        }
                        drawPath(roof, farSilhouette.copy(alpha = 0.44f))
                        drawOrganicForestTree(
                            baseX = x + 345f, baseY = h * 0.95f, height = h * 0.84f,
                            trunkWidth = 26f, lean = 12f, sway = sin(timeSec * 0.9f + x * 0.01f) * 6f,
                            color = farSilhouette.copy(alpha = 0.42f), withCanopy = false
                        )
                    }
                    StoryAct.ACT_I -> {
                        drawOrganicForestTree(
                            baseX = x + 130f, baseY = h * 0.95f, height = h * 0.92f,
                            trunkWidth = 34f, lean = 14f, sway = sin(timeSec * 0.6f + x * 0.01f) * 5f,
                            color = farSilhouette.copy(alpha = 0.46f), withCanopy = true
                        )
                        drawOrganicForestTree(
                            baseX = x + 325f, baseY = h * 0.95f, height = h * 0.80f,
                            trunkWidth = 24f, lean = -16f, sway = sin(timeSec * 0.8f + x * 0.02f) * 4f,
                            color = farSilhouette.copy(alpha = 0.34f), withCanopy = true
                        )
                    }
                }
                x += farTileW
            }
        }

        // Midground mist sheet for atmospheric separation
        if (quality.mistLayers >= 2) {
            val mistTint = if (moonKind == MoonKind.BLOOD_MOON) Color(0x22C8646C) else Color(0x28BAC2CE)
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, mistTint, Color.Transparent),
                    startY = h * 0.25f,
                    endY = h * 0.88f
                )
            )

            var mx = midShift - midTileW
            while (mx < w + midTileW) {
                val sway = sin(timeSec * 0.9f + mx * 0.013f) * 8f
                when (act) {
                    StoryAct.ACT_III -> {
                        drawLine(midSilhouette.copy(alpha = 0.48f), Offset(mx + 120f, 0f), Offset(mx + 120f + sway * 0.4f, h * 0.56f), strokeWidth = 5f)
                        drawOrganicForestTree(
                            baseX = mx + 290f, baseY = h * 0.96f, height = h * 0.96f,
                            trunkWidth = 28f, lean = 10f, sway = sway,
                            color = midSilhouette.copy(alpha = 0.52f), withCanopy = false
                        )
                    }
                    StoryAct.ACT_II -> {
                        // Swamp deadwood + tall cattail reeds swaying in storm rain
                        drawOrganicForestTree(
                            baseX = mx + 120f, baseY = h * 0.98f, height = h * 0.84f,
                            trunkWidth = 30f, lean = -14f, sway = sway * 1.15f,
                            color = midSilhouette.copy(alpha = 0.54f), withCanopy = false
                        )
                        for (r in 0..4) {
                            val rx = mx + 245f + r * 14f
                            val rh = h * (0.24f + (r % 3) * 0.05f)
                            drawLine(
                                midSilhouette.copy(alpha = 0.58f),
                                Offset(rx, h),
                                Offset(rx + sway * 1.4f, h - rh),
                                strokeWidth = 3.2f,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                    else -> {
                        drawOrganicForestTree(
                            baseX = mx + 100f, baseY = h * 0.98f, height = h * 0.98f,
                            trunkWidth = 38f, lean = -12f, sway = sway,
                            color = midSilhouette.copy(alpha = 0.56f), withCanopy = true
                        )
                        drawOrganicForestTree(
                            baseX = mx + 295f, baseY = h * 0.98f, height = h * 0.76f,
                            trunkWidth = 22f, lean = 20f, sway = sway * 1.2f,
                            color = midSilhouette.copy(alpha = 0.44f), withCanopy = true
                        )
                    }
                }
                mx += midTileW
            }
        }

        // Low rolling mist band (+ dark swamp reflection band in Act II)
        if (quality.mistLayers >= 3) {
            val mistDrift = sin(timeSec * 0.35f) * 35f
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color(0x3CD6DCE5), Color(0x5508090C)),
                    startY = h * 0.52f + mistDrift * 0.2f,
                    endY = h
                )
            )
        }
    }

    private fun DrawScope.drawGearSilhouette(
        cx: Float,
        cy: Float,
        radius: Float,
        teeth: Int,
        angleOffset: Float,
        color: Color
    ) {
        drawCircle(color, radius = radius * 0.78f, center = Offset(cx, cy), style = Stroke(radius * 0.20f))
        drawCircle(color, radius = radius * 0.24f, center = Offset(cx, cy))
        for (i in 0 until teeth) {
            val a = angleOffset + (i.toFloat() / teeth) * (2f * PI.toFloat())
            val x1 = cx + cos(a) * radius * 0.80f
            val y1 = cy + sin(a) * radius * 0.80f
            val x2 = cx + cos(a) * radius * 1.04f
            val y2 = cy + sin(a) * radius * 1.04f
            drawLine(color, Offset(x1, y1), Offset(x2, y2), strokeWidth = radius * 0.16f)
        }
        for (s in 0 until 4) {
            val sa = angleOffset + s * (PI.toFloat() / 2f)
            drawLine(
                color,
                Offset(cx, cy),
                Offset(cx + cos(sa) * radius * 0.76f, cy + sin(sa) * radius * 0.76f),
                strokeWidth = radius * 0.11f
            )
        }
    }

    private fun DrawScope.drawOrganicForestTree(
        baseX: Float,
        baseY: Float,
        height: Float,
        trunkWidth: Float,
        lean: Float,
        sway: Float,
        color: Color,
        withCanopy: Boolean
    ) {
        val topY = baseY - height
        val topX = baseX + lean + sway * 0.45f
        val midY = baseY - height * 0.50f
        val midX = baseX + lean * 0.42f

        // Flared roots tapering organically along curved trunk
        val trunkPath = Path().apply {
            moveTo(baseX - trunkWidth * 1.15f, baseY)
            cubicTo(
                baseX - trunkWidth * 0.55f, baseY - height * 0.14f,
                midX - trunkWidth * 0.45f, midY + height * 0.10f,
                midX - trunkWidth * 0.34f, midY
            )
            cubicTo(
                midX - trunkWidth * 0.28f, midY - height * 0.24f,
                topX - trunkWidth * 0.14f, topY + height * 0.15f,
                topX - trunkWidth * 0.08f, topY
            )
            lineTo(topX + trunkWidth * 0.08f, topY)
            cubicTo(
                topX + trunkWidth * 0.14f, topY + height * 0.15f,
                midX + trunkWidth * 0.30f, midY - height * 0.22f,
                midX + trunkWidth * 0.36f, midY
            )
            cubicTo(
                midX + trunkWidth * 0.48f, midY + height * 0.12f,
                baseX + trunkWidth * 0.60f, baseY - height * 0.14f,
                baseX + trunkWidth * 1.25f, baseY
            )
            close()
        }
        drawPath(trunkPath, color)

        if (withCanopy) {
            // Crooked left bough + secondary twig + hanging moss strand
            val b1Start = Offset(midX - trunkWidth * 0.12f, baseY - height * 0.64f)
            val b1Mid = Offset(midX - trunkWidth * 2.1f + sway * 0.4f, baseY - height * 0.74f)
            val b1End = Offset(midX - trunkWidth * 4.2f + sway, baseY - height * 0.80f)
            val b1Path = Path().apply {
                moveTo(b1Start.x, b1Start.y + trunkWidth * 0.20f)
                quadraticTo(b1Mid.x, b1Mid.y + trunkWidth * 0.08f, b1End.x, b1End.y)
                quadraticTo(b1Mid.x, b1Mid.y - trunkWidth * 0.06f, b1Start.x, b1Start.y - trunkWidth * 0.14f)
                close()
            }
            drawPath(b1Path, color)
            drawLine(color, b1Mid, Offset(b1Mid.x - trunkWidth * 1.3f, b1Mid.y - trunkWidth * 1.9f), strokeWidth = (trunkWidth * 0.14f).coerceAtLeast(2f), cap = StrokeCap.Round)

            // Crooked right bough + forked branch
            val b2Start = Offset(midX + trunkWidth * 0.12f, baseY - height * 0.52f)
            val b2Mid = Offset(midX + trunkWidth * 2.4f + sway * 0.3f, baseY - height * 0.63f)
            val b2End = Offset(midX + trunkWidth * 4.5f + sway * 0.8f, baseY - height * 0.69f)
            val b2Path = Path().apply {
                moveTo(b2Start.x, b2Start.y + trunkWidth * 0.22f)
                quadraticTo(b2Mid.x, b2Mid.y + trunkWidth * 0.08f, b2End.x, b2End.y)
                quadraticTo(b2Mid.x, b2Mid.y - trunkWidth * 0.06f, b2Start.x, b2Start.y - trunkWidth * 0.15f)
                close()
            }
            drawPath(b2Path, color)
            drawLine(color, b2Mid, Offset(b2Mid.x + trunkWidth * 1.1f, b2Mid.y - trunkWidth * 2.1f), strokeWidth = (trunkWidth * 0.13f).coerceAtLeast(2f), cap = StrokeCap.Round)

            // Subtle hanging vine/moss tendrils
            drawLine(
                color = color,
                start = Offset(b1Mid.x - trunkWidth * 0.6f, b1Mid.y),
                end = Offset(b1Mid.x - trunkWidth * 0.6f + sway * 0.9f, b1Mid.y + height * 0.14f),
                strokeWidth = 1.6f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = color,
                start = Offset(b2Mid.x + trunkWidth * 0.4f, b2Mid.y),
                end = Offset(b2Mid.x + trunkWidth * 0.4f + sway * 0.7f, b2Mid.y + height * 0.11f),
                strokeWidth = 1.4f,
                cap = StrokeCap.Round
            )
        }
    }

    private fun DrawScope.drawGodRays(cameraX: Float, timeSec: Float, w: Float, h: Float) {
        val rayShift = -(cameraX * 0.08f) % 500f
        for (i in 0..2) {
            val bx = rayShift + i * 440f + 120f
            val path = Path().apply {
                moveTo(bx, 0f)
                lineTo(bx + 110f, 0f)
                lineTo(bx + 320f, h)
                lineTo(bx + 90f, h)
                close()
            }
            val pulse = 0.08f + 0.03f * sin(timeSec * 0.8f + i)
            drawPath(path, Color.White.copy(alpha = pulse))
        }
    }

    private fun DrawScope.drawProp(prop: PropDef, timeSec: Float, scale: Float) {
        val px = prop.x * scale
        val py = prop.y * scale
        val s = prop.scale * scale
        when (prop.kind) {
            PropKind.DEAD_TREE -> {
                val sway = sin(timeSec * 1.1f + prop.x * 0.01f) * 3.5f * s
                drawOrganicForestTree(
                    baseX = px,
                    baseY = py + 4f * s,
                    height = 250f * s,
                    trunkWidth = 22f * s,
                    lean = -8f * s,
                    sway = sway,
                    color = pureBlack,
                    withCanopy = true
                )
            }
            PropKind.HANGING_CAGE -> {
                val sway = sin(timeSec * 1.4f + prop.x * 0.01f) * 14f * s
                drawLine(pureBlack, Offset(px, 0f), Offset(px + sway, py), strokeWidth = 2.5f * s)
                val cx = px + sway - 24f * s
                drawRect(pureBlack, Offset(cx, py), Size(48f * s, 54f * s), style = Stroke(4f * s))
                drawLine(pureBlack, Offset(cx + 16f * s, py), Offset(cx + 16f * s, py + 54f * s), strokeWidth = 2.5f * s)
                drawLine(pureBlack, Offset(cx + 32f * s, py), Offset(cx + 32f * s, py + 54f * s), strokeWidth = 2.5f * s)
            }
            PropKind.WOOD_TOWER -> {
                drawLine(pureBlack, Offset(px - 36f * s, py), Offset(px - 20f * s, py - 190f * s), strokeWidth = 8f * s)
                drawLine(pureBlack, Offset(px + 36f * s, py), Offset(px + 20f * s, py - 190f * s), strokeWidth = 8f * s)
                // Cross-bracing
                drawLine(pureBlack, Offset(px - 32f * s, py - 25f * s), Offset(px + 26f * s, py - 125f * s), strokeWidth = 4f * s)
                drawLine(pureBlack, Offset(px + 32f * s, py - 25f * s), Offset(px - 26f * s, py - 125f * s), strokeWidth = 4f * s)
                drawRect(pureBlack, Offset(px - 44f * s, py - 130f * s), Size(88f * s, 10f * s))
                drawRect(pureBlack, Offset(px - 34f * s, py - 195f * s), Size(68f * s, 12f * s))
            }
            PropKind.WISE_CROW_SHRINE -> {
                // Gnarled branch + detailed Wise Crow silhouette holding a glowing candle
                val branch = Path().apply {
                    moveTo(px - 56f * s, py)
                    quadraticTo(px - 34f * s, py - 68f * s, px - 18f * s, py - 118f * s)
                    quadraticTo(px + 22f * s, py - 128f * s, px + 68f * s, py - 132f * s)
                    lineTo(px + 68f * s, py - 124f * s)
                    quadraticTo(px + 18f * s, py - 118f * s, px - 10f * s, py - 108f * s)
                    quadraticTo(px - 22f * s, py - 58f * s, px - 38f * s, py)
                    close()
                }
                drawPath(branch, pureBlack)
                // Crow perched silhouette + folded wing + tail feathers
                val crowX = px + 18f * s
                val crowY = py - 134f * s
                val crowTail = Path().apply {
                    moveTo(crowX + 12f * s, crowY - 2f * s)
                    lineTo(crowX + 34f * s, crowY + 12f * s)
                    lineTo(crowX + 26f * s, crowY + 18f * s)
                    lineTo(crowX + 8f * s, crowY + 8f * s)
                    close()
                }
                drawPath(crowTail, pureBlack)
                drawOval(pureBlack, Offset(crowX - 20f * s, crowY - 14f * s), Size(38f * s, 26f * s))
                drawCircle(pureBlack, radius = 11f * s, center = Offset(crowX - 16f * s, crowY - 16f * s))
                val beak = Path().apply {
                    moveTo(crowX - 24f * s, crowY - 19f * s)
                    lineTo(crowX - 39f * s, crowY - 13f * s)
                    lineTo(crowX - 23f * s, crowY - 10f * s)
                    close()
                }
                drawPath(beak, pureBlack)
                drawCircle(Color.White, radius = 2.2f * s, center = Offset(crowX - 20f * s, crowY - 17f * s))
                val candleX = crowX - 26f * s
                val candleY = crowY + 8f * s
                val flicker = 1f + 0.14f * sin(timeSec * 14f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xBBFFF5D6), Color(0x44FFE0A3), Color.Transparent),
                        center = Offset(candleX, candleY - 14f * s),
                        radius = 75f * s * flicker
                    ),
                    radius = 75f * s * flicker,
                    center = Offset(candleX, candleY - 14f * s)
                )
                drawRect(Color(0xFFEAECEF), Offset(candleX - 3f * s, candleY - 10f * s), Size(6f * s, 16f * s))
                drawCircle(Color.White, radius = 3.5f * s * flicker, center = Offset(candleX, candleY - 14f * s))
            }
            PropKind.HOLLOW_BELL -> {
                drawLine(pureBlack, Offset(px, 0f), Offset(px, py + 15f * s), strokeWidth = 8f * s)
                val bellPath = Path().apply {
                    moveTo(px - 36f * s, py + 15f * s)
                    lineTo(px + 36f * s, py + 15f * s)
                    quadraticTo(px + 40f * s, py + 62f * s, px + 56f * s, py + 95f * s)
                    lineTo(px - 56f * s, py + 95f * s)
                    quadraticTo(px - 40f * s, py + 62f * s, px - 36f * s, py + 15f * s)
                    close()
                }
                drawPath(bellPath, pureBlack)
                drawCircle(pureBlack, radius = 10f * s, center = Offset(px, py + 98f * s))
            }
            PropKind.GEAR_SILHOUETTE -> {
                rotate(degrees = (timeSec * 12f) % 360f, pivot = Offset(px, py)) {
                    drawCircle(Color(0xFF14161B), radius = 68f * s, center = Offset(px, py), style = Stroke(18f * s))
                    for (i in 0 until 8) {
                        val a = i * (PI / 4.0)
                        val tx = px + cos(a).toFloat() * 76f * s
                        val ty = py + sin(a).toFloat() * 76f * s
                        drawCircle(Color(0xFF14161B), radius = 10f * s, center = Offset(tx, ty))
                    }
                }
            }
        }
    }

    private fun hashInt(n: Int): Int {
        var x = n xor 0x27d4eb2d
        x = (x xor (x ushr 15)) * 0x85ebca6b.toInt()
        x = (x xor (x ushr 13)) * 0xc2b2ae35.toInt()
        return abs(x xor (x ushr 16))
    }

    private fun DrawScope.drawGroundPlatform(
        px: Float,
        py: Float,
        pw: Float,
        ph: Float,
        seed: Int,
        timeSec: Float,
        scale: Float
    ) {
        val segStep = (26f * scale).coerceAtLeast(10f)
        val path = Path().apply {
            moveTo(px + 2f * scale, py + 2f * scale)
            // Undulating earthy top walking contour (tightly tracks py for accurate physics)
            var tx = px + segStep
            var idx = 1
            while (tx < px + pw - 6f * scale) {
                val h = hashInt(seed + idx * 17)
                val bump = ((h % 9) - 4) * 0.42f * scale
                lineTo(tx, py + bump)
                tx += segStep
                idx++
            }
            lineTo(px + pw - 2f * scale, py + 1.5f * scale)

            // Jagged rocky right cliff edge
            val rightStep = (ph / 5f).coerceAtLeast(12f * scale)
            var ry = py + rightStep * 0.6f
            var rIdx = 1
            while (ry < py + ph - 6f * scale) {
                val jag = ((hashInt(seed + rIdx * 31) % 11) - 4) * 1.15f * scale
                lineTo(px + pw + jag, ry)
                ry += rightStep
                rIdx++
            }
            lineTo(px + pw + 3f * scale, py + ph)
            lineTo(px - 3f * scale, py + ph)

            // Jagged rocky left cliff edge
            var ly = py + ph - rightStep * 0.6f
            var lIdx = 1
            while (ly > py + 6f * scale) {
                val jag = ((hashInt(seed + lIdx * 53) % 11) - 6) * 1.15f * scale
                lineTo(px + jag, ly)
                ly -= rightStep
                lIdx++
            }
            close()
        }
        drawPath(path, pureBlack)

        // Protruding edge roots near top cliff corners
        if (pw > 80f * scale) {
            drawLine(pureBlack, Offset(px + 3f * scale, py + 10f * scale), Offset(px - 10f * scale, py + 18f * scale), strokeWidth = 3f * scale, cap = StrokeCap.Round)
            drawLine(pureBlack, Offset(px + pw - 3f * scale, py + 12f * scale), Offset(px + pw + 11f * scale, py + 22f * scale), strokeWidth = 3f * scale, cap = StrokeCap.Round)
        }

        // Subtle stone strata fissures inside the earth
        if (pw > 90f * scale && ph > 36f * scale) {
            var sx = px + 34f * scale
            var sIdx = 0
            while (sx < px + pw - 42f * scale) {
                val sy = py + (18f + (hashInt(seed + sIdx * 23) % 24)) * scale
                if (sy < py + ph - 12f * scale) {
                    drawLine(
                        color = Color(0xFF13161D),
                        start = Offset(sx, sy),
                        end = Offset(sx + 24f * scale, sy + 5f * scale),
                        strokeWidth = 1.6f * scale,
                        cap = StrokeCap.Round
                    )
                }
                sx += 88f * scale
                sIdx++
            }
        }

        drawGrassTufts(px, py, pw, seed, timeSec, scale)
    }

    private fun DrawScope.drawWoodIsland(
        px: Float,
        py: Float,
        pw: Float,
        ph: Float,
        seed: Int,
        timeSec: Float,
        scale: Float
    ) {
        // Organic floating mossy earth-and-rock island belly with dangling gnarled roots
        val bellyDepth = max(ph * 2.1f, 34f * scale)
        val islandPath = Path().apply {
            moveTo(px + 2f * scale, py)
            // Rustic top plank edge with slight natural contour
            val topSeg = max(3, (pw / (34f * scale)).toInt())
            for (i in 1 until topSeg) {
                val fx = px + pw * (i.toFloat() / topSeg)
                val bump = ((hashInt(seed + i * 19) % 5) - 2) * 0.45f * scale
                lineTo(fx, py + bump)
            }
            lineTo(px + pw - 2f * scale, py + 1.5f * scale)
            // Craggy rocky underside tapering down into natural stone spurs
            lineTo(px + pw + 3f * scale, py + 8f * scale)
            lineTo(px + pw * 0.88f, py + bellyDepth * 0.68f)
            lineTo(px + pw * 0.72f, py + bellyDepth * 0.92f)
            lineTo(px + pw * 0.56f, py + bellyDepth * 0.72f)
            lineTo(px + pw * 0.44f, py + bellyDepth * 1.05f)
            lineTo(px + pw * 0.25f, py + bellyDepth * 0.82f)
            lineTo(px + pw * 0.11f, py + bellyDepth * 0.56f)
            lineTo(px - 3f * scale, py + 9f * scale)
            close()
        }
        drawPath(islandPath, pureBlack)

        // Top driftwood plank trim & faint seam notches
        drawLine(Color(0xFF1B1E26), Offset(px + 3f * scale, py + 4.5f * scale), Offset(px + pw - 3f * scale, py + 4.5f * scale), strokeWidth = 1.6f * scale)

        // Dangling gnarled roots & trailing vines beneath the floating island
        val rootCount = (pw / (46f * scale)).toInt().coerceIn(2, 6)
        for (i in 0 until rootCount) {
            val h = hashInt(seed + i * 71)
            val rx = px + pw * (0.14f + 0.72f * (i.toFloat() / max(1, rootCount - 1)))
            val ryStart = py + bellyDepth * (0.58f + (h % 3) * 0.10f)
            val rootLen = (18f + (h % 26)) * scale
            val sway = sin(timeSec * 1.8f + i * 1.1f + seed) * 2.5f * scale
            val rootPath = Path().apply {
                moveTo(rx, ryStart)
                quadraticTo(
                    rx + ((h % 9) - 4) * 1.6f * scale,
                    ryStart + rootLen * 0.5f,
                    rx + sway + ((h % 7) - 3) * 2.2f * scale,
                    ryStart + rootLen
                )
            }
            drawPath(rootPath, pureBlack, style = Stroke((2.6f - (i % 2) * 0.6f) * scale, cap = StrokeCap.Round))
        }

        // Small mossy grass tufts on left/right corners of the island
        drawGrassTufts(px + 4f * scale, py, min(pw * 0.34f, 44f * scale), seed + 11, timeSec, scale * 0.85f)
        if (pw > 90f * scale) {
            drawGrassTufts(px + pw - min(pw * 0.32f, 42f * scale), py, min(pw * 0.30f, 38f * scale), seed + 97, timeSec, scale * 0.85f)
        }
    }

    private fun DrawScope.drawCrumblingIsland(
        px: Float,
        py: Float,
        pw: Float,
        ph: Float,
        seed: Int,
        isShaking: Boolean,
        timeSec: Float,
        scale: Float
    ) {
        val belly = max(ph * 2.0f, 32f * scale)
        val stonePath = Path().apply {
            moveTo(px + 1f * scale, py + 1f * scale)
            lineTo(px + pw * 0.32f, py - 0.8f * scale)
            lineTo(px + pw * 0.66f, py + 0.6f * scale)
            lineTo(px + pw - 1f * scale, py + 1.2f * scale)
            lineTo(px + pw + 2f * scale, py + 10f * scale)
            lineTo(px + pw * 0.84f, py + belly * 0.62f)
            lineTo(px + pw * 0.70f, py + belly * 0.98f)
            lineTo(px + pw * 0.54f, py + belly * 0.66f)
            lineTo(px + pw * 0.38f, py + belly * 1.08f)
            lineTo(px + pw * 0.20f, py + belly * 0.72f)
            lineTo(px - 2f * scale, py + 11f * scale)
            close()
        }
        drawPath(stonePath, pureBlack)

        // Deep jagged fracture cracks across the floating stone
        val crackAlpha = if (isShaking) 0.95f else 0.62f
        val crackColor = Color(if (isShaking) 0xFF5A6170 else 0xFF282C36).copy(alpha = crackAlpha)
        val c1 = Path().apply {
            moveTo(px + pw * 0.36f, py + 1f * scale)
            lineTo(px + pw * 0.42f, py + belly * 0.38f)
            lineTo(px + pw * 0.35f, py + belly * 0.78f)
        }
        val c2 = Path().apply {
            moveTo(px + pw * 0.68f, py + 2f * scale)
            lineTo(px + pw * 0.62f, py + belly * 0.44f)
            lineTo(px + pw * 0.69f, py + belly * 0.86f)
        }
        drawPath(c1, crackColor, style = Stroke(1.9f * scale, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(c2, crackColor, style = Stroke(1.7f * scale, cap = StrokeCap.Round, join = StrokeJoin.Round))

        // Falling loose pebbles when crumbling
        if (isShaking) {
            for (i in 0..2) {
                val drop = ((timeSec * 90f + i * 17f) % 24f) * scale
                drawCircle(pureBlack, radius = (2.2f + (i % 2)) * scale, center = Offset(px + pw * (0.25f + i * 0.25f), py + belly * 0.85f + drop))
            }
        }
    }

    private fun DrawScope.drawMovingRaftIsland(
        px: Float,
        py: Float,
        pw: Float,
        ph: Float,
        seed: Int,
        timeSec: Float,
        scale: Float
    ) {
        // Lashed driftwood ferry island with uneven protruding log ends, mossy stone underside & rope coils
        val depth = max(ph * 1.45f, 24f * scale)
        val base = Path().apply {
            moveTo(px - 4f * scale, py + 2f * scale)
            lineTo(px + pw + 5f * scale, py + 1.5f * scale)
            lineTo(px + pw + 2f * scale, py + 9f * scale)
            lineTo(px + pw * 0.85f, py + depth * 0.88f)
            lineTo(px + pw * 0.60f, py + depth)
            lineTo(px + pw * 0.35f, py + depth * 0.82f)
            lineTo(px + pw * 0.14f, py + depth * 0.94f)
            lineTo(px - 3f * scale, py + 9f * scale)
            close()
        }
        drawPath(base, pureBlack)

        // Protruding uneven log ends on left and right
        drawLine(pureBlack, Offset(px - 7f * scale, py + 5f * scale), Offset(px + 8f * scale, py + 5f * scale), strokeWidth = 5f * scale, cap = StrokeCap.Round)
        drawLine(pureBlack, Offset(px + pw - 8f * scale, py + 5f * scale), Offset(px + pw + 8f * scale, py + 5f * scale), strokeWidth = 5f * scale, cap = StrokeCap.Round)

        // Rope lashings binding the timber logs
        val ropeX1 = px + pw * 0.20f
        val ropeX2 = px + pw * 0.80f
        drawLine(Color(0xFF282C36), Offset(ropeX1, py), Offset(ropeX1, py + depth * 0.8f), strokeWidth = 2.6f * scale)
        drawLine(Color(0xFF282C36), Offset(ropeX2, py), Offset(ropeX2, py + depth * 0.8f), strokeWidth = 2.6f * scale)

        // Trailing moss tendrils swaying beneath as raft glides
        val sway = sin(timeSec * 3.0f + seed) * 4.5f * scale
        drawLine(pureBlack, Offset(px + pw * 0.32f, py + depth * 0.75f), Offset(px + pw * 0.32f + sway, py + depth + 16f * scale), strokeWidth = 2.2f * scale, cap = StrokeCap.Round)
        drawLine(pureBlack, Offset(px + pw * 0.66f, py + depth * 0.80f), Offset(px + pw * 0.66f + sway * 0.8f, py + depth + 13f * scale), strokeWidth = 2.0f * scale, cap = StrokeCap.Round)
    }

    private fun DrawScope.drawGrassTufts(
        px: Float,
        py: Float,
        pw: Float,
        seed: Int,
        timeSec: Float,
        scale: Float
    ) {
        if (pw < 18f * scale) return
        var gx = px + 8f * scale
        var clusterIdx = 0
        while (gx < px + pw - 8f * scale) {
            val h = hashInt(seed + clusterIdx * 37)
            val clusterGap = (13f + (h % 14)) * scale
            // Occasional mossy earth bump under cluster
            if (h % 3 != 0) {
                drawOval(
                    color = pureBlack,
                    topLeft = Offset(gx - 7f * scale, py - 2.6f * scale),
                    size = Size(14f * scale, 5.2f * scale)
                )
            }

            // Wind wave rolling smoothly across the terrain
            val wind = (sin(timeSec * 2.4f - gx * 0.015f) * 0.72f + sin(timeSec * 5.1f + gx * 0.032f) * 0.28f)
            val bladeCount = 4 + (h % 4)
            for (b in 0 until bladeCount) {
                val bh = hashInt(h + b * 59)
                val baseOffset = ((b.toFloat() / max(1, bladeCount - 1)) - 0.5f) * 8.5f * scale
                val bx = gx + baseOffset
                val bladeH = (7.5f + (bh % 15)) * scale
                val lean = ((bh % 11) - 5) * 1.15f * scale + wind * (bladeH * 0.26f)
                val baseW = (0.9f + (bh % 3) * 0.45f) * scale

                val blade = Path().apply {
                    moveTo(bx - baseW, py + 1f * scale)
                    quadraticTo(bx + lean * 0.42f, py - bladeH * 0.54f, bx + lean, py - bladeH)
                    quadraticTo(bx + lean * 0.42f + baseW * 0.9f, py - bladeH * 0.48f, bx + baseW, py + 1f * scale)
                    close()
                }
                drawPath(blade, pureBlack)

                // Occasional tall wild reed / grass seed head
                if (bh % 9 == 0 && bladeH > 14f * scale) {
                    drawOval(
                        color = pureBlack,
                        topLeft = Offset(bx + lean - 1.5f * scale, py - bladeH - 3.5f * scale),
                        size = Size(2.8f * scale, 5.2f * scale)
                    )
                }
            }

            gx += clusterGap
            clusterIdx++
        }
    }

    private fun DrawScope.drawCrate(x: Float, y: Float, sizePx: Float, scale: Float) {
        drawRect(pureBlack, Offset(x, y), Size(sizePx, sizePx))
        drawRect(Color(0xFF282B34), Offset(x + 3f * scale, y + 3f * scale), Size(sizePx - 6f * scale, sizePx - 6f * scale), style = Stroke(2.2f * scale))
        drawLine(Color(0xFF282B34), Offset(x + 4f * scale, y + 4f * scale), Offset(x + sizePx - 4f * scale, y + sizePx - 4f * scale), strokeWidth = 2f * scale)
    }

    private fun DrawScope.drawTrap(trap: RuntimeTrap, engine: GameEngine, scale: Float) {
        val timeSec = engine.timeSec
        val def = trap.def
        val tx = def.x * scale
        val ty = def.y * scale
        when (def.kind) {
            TrapKind.BEAR_TRAP -> {
                val jawAngle = if (trap.triggered) 0.15f else 0.75f
                val w = def.width * scale
                val h = def.height * scale
                drawRect(pureBlack, Offset(tx, ty + h - 6f * scale), Size(w, 6f * scale))
                drawLine(pureBlack, Offset(tx + w * 0.5f, ty + h - 4f * scale), Offset(tx + w * 0.5f - cos(jawAngle) * w * 0.48f, ty + h - sin(jawAngle) * h), strokeWidth = 4f * scale)
                drawLine(pureBlack, Offset(tx + w * 0.5f, ty + h - 4f * scale), Offset(tx + w * 0.5f + cos(jawAngle) * w * 0.48f, ty + h - sin(jawAngle) * h), strokeWidth = 4f * scale)
            }
            TrapKind.SPIKE_PIT -> {
                val w = def.width * scale
                val h = def.height * scale
                val count = 5
                val step = w / count
                for (i in 0 until count) {
                    val sx = tx + i * step
                    val spike = Path().apply {
                        moveTo(sx, ty + h)
                        lineTo(sx + step * 0.5f, ty)
                        lineTo(sx + step, ty + h)
                        close()
                    }
                    drawPath(spike, pureBlack)
                }
            }
            TrapKind.SAW_BLADE -> {
                val r = def.radius * scale
                rotate(degrees = (timeSec * 360f * def.speed * 0.25f) % 360f, pivot = Offset(tx, ty)) {
                    drawCircle(pureBlack, radius = r, center = Offset(tx, ty))
                    for (i in 0 until 10) {
                        val a = i * (2.0 * PI / 10.0)
                        val tipX = tx + cos(a).toFloat() * (r + 8f * scale)
                        val tipY = ty + sin(a).toFloat() * (r + 8f * scale)
                        drawLine(pureBlack, Offset(tx, ty), Offset(tipX, tipY), strokeWidth = 5f * scale)
                    }
                    drawCircle(Color(0xFF424752), radius = r * 0.25f, center = Offset(tx, ty))
                }
            }
            TrapKind.PENDULUM_SCYTHE -> {
                val angle = sin(timeSec * def.speed + def.phaseOffset) * 0.92f
                val bx = (def.x + sin(angle) * def.swingLength) * scale
                val by = (def.y + cos(angle) * def.swingLength) * scale
                drawLine(pureBlack, Offset(tx, ty), Offset(bx, by), strokeWidth = 3.5f * scale)
                rotate(degrees = -angle * 57.3f, pivot = Offset(bx, by)) {
                    val scytheBlade = Path().apply {
                        moveTo(bx - 34f * scale, by - 4f * scale)
                        quadraticTo(bx, by - 16f * scale, bx + 34f * scale, by - 4f * scale)
                        quadraticTo(bx, by + 16f * scale, bx - 34f * scale, by - 4f * scale)
                        close()
                    }
                    drawPath(scytheBlade, pureBlack)
                }
            }
            TrapKind.EMBER_STREAM -> {
                val cycle = (timeSec * def.speed + def.phaseOffset) % 3.2f
                val w = def.width * scale
                if (cycle < 1.35f) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0xCCFFFFFF), Color(0x88CCCCCC), Color(0x22000000)),
                            startY = ty - 260f * scale,
                            endY = ty + 20f * scale
                        ),
                        topLeft = Offset(tx, ty - 260f * scale),
                        size = Size(w, 280f * scale)
                    )
                } else if (cycle < 1.9f) {
                    drawRect(Color.White.copy(alpha = 0.22f), Offset(tx + w * 0.3f, ty - 260f * scale), Size(w * 0.4f, 260f * scale))
                }
            }
            TrapKind.CAGE_SPEAR_TRAP -> {
                val w = def.width * scale
                val h = def.height * scale
                val centerX = tx + w * 0.5f
                val floorY = ty + h
                val sink = if (trap.triggered) 4f * scale else 0f

                // Trigger pressure stone slab on the ground
                val stonePath = Path().apply {
                    moveTo(tx - 4f * scale, floorY)
                    lineTo(tx + 3f * scale, ty + sink)
                    lineTo(tx + w - 3f * scale, ty + sink)
                    lineTo(tx + w + 4f * scale, floorY)
                    close()
                }
                drawPath(stonePath, pureBlack)
                drawLine(Color(0xFF393E4A), Offset(tx + 5f * scale, ty + sink + 2f * scale), Offset(tx + w - 5f * scale, ty + sink + 2f * scale), strokeWidth = 1.8f * scale)

                // Suspended or fallen iron cage
                val hangHeight = 154f * scale * (1f - trap.stateProgress)
                val cageW = 86f * scale
                val cageH = 92f * scale
                val cageBottom = floorY - hangHeight
                val cageTop = cageBottom - cageH
                val cageLeft = centerX - cageW * 0.5f

                // Overhead iron chain + taut side trigger wire
                drawLine(pureBlack, Offset(centerX, 0f), Offset(centerX, cageTop), strokeWidth = 3.2f * scale)
                if (!trap.triggered) {
                    drawLine(Color(0xFF282C34), Offset(tx + 2f * scale, ty), Offset(cageLeft + 4f * scale, cageTop), strokeWidth = 1.2f * scale)
                }

                // Back cage frame & bars
                drawRect(pureBlack, Offset(cageLeft, cageTop), Size(cageW, 8f * scale))
                drawRect(pureBlack, Offset(cageLeft, cageBottom - 7f * scale), Size(cageW, 7f * scale))
                drawLine(pureBlack, Offset(cageLeft + 3f * scale, cageTop), Offset(cageLeft + 3f * scale, cageBottom), strokeWidth = 5f * scale)
                drawLine(pureBlack, Offset(cageLeft + cageW - 3f * scale, cageTop), Offset(cageLeft + cageW - 3f * scale, cageBottom), strokeWidth = 5f * scale)
                if (!trap.didHitPlayer) {
                    // Inner vertical bars when empty
                    for (b in 1..3) {
                        val bx = cageLeft + cageW * (b / 4f)
                        drawLine(pureBlack, Offset(bx, cageTop), Offset(bx, cageBottom), strokeWidth = 3.2f * scale)
                    }
                }

                // Silhouetted gaunt Executioner in a Conical Chinese Hat perched atop the cage!
                val lunging = if (trap.didHitPlayer && engine.dead && engine.deathCause == DeathCause.CAGE_SPEAR) {
                    ((engine.deathTimeElapsed - 0.08f) / 0.16f).coerceIn(0f, 1f)
                } else 0f
                val crouchBob = sin(timeSec * 2.1f + def.x * 0.02f) * 1.4f * scale * (1f - lunging)
                val spearOffset = lunging * 52f * scale

                // Perched legs gripping top cage rail
                val eHip = Offset(centerX + 10f * scale, cageTop - 11f * scale + crouchBob)
                drawArticulatedLimb(eHip, Offset(centerX - 10f * scale, cageTop - 8f * scale), Offset(centerX - 16f * scale, cageTop + 2f * scale), 4.6f * scale, 3.6f * scale)
                drawArticulatedLimb(eHip, Offset(centerX + 18f * scale, cageTop - 9f * scale), Offset(centerX + 14f * scale, cageTop + 2f * scale), 4.6f * scale, 3.6f * scale)

                // Hunched upper torso & tattered shoulder cloak
                val eShoulder = Offset(centerX + 2f * scale, cageTop - 27f * scale + lunging * 5f * scale + crouchBob)
                drawLine(pureBlack, eHip, eShoulder, strokeWidth = 10.5f * scale, cap = StrokeCap.Round)
                val cloakTip = Path().apply {
                    moveTo(eShoulder.x, eShoulder.y)
                    lineTo(eShoulder.x + 22f * scale, eShoulder.y + 15f * scale)
                    lineTo(eHip.x + 6f * scale, eHip.y + 4f * scale)
                    close()
                }
                drawPath(cloakTip, pureBlack)

                // Head + unmistakable Wide Conical Chinese Bamboo Hat (کلاه چینی)
                val headCenter = Offset(eShoulder.x - 4f * scale, eShoulder.y - 7f * scale)
                drawCircle(pureBlack, radius = 7.5f * scale, center = headCenter)
                val bambooHat = Path().apply {
                    moveTo(headCenter.x - 24f * scale, headCenter.y - 1f * scale)
                    lineTo(headCenter.x + 1f * scale, headCenter.y - 18f * scale)
                    lineTo(headCenter.x + 24f * scale, headCenter.y - 1f * scale)
                    quadraticTo(headCenter.x, headCenter.y + 3f * scale, headCenter.x - 24f * scale, headCenter.y - 1f * scale)
                    close()
                }
                drawPath(bambooHat, pureBlack)
                drawLine(Color(0xFF343944), Offset(headCenter.x - 20f * scale, headCenter.y - 1f * scale), Offset(headCenter.x + 20f * scale, headCenter.y - 1f * scale), strokeWidth = 1.4f * scale)
                // Cold glowing eye peering down into the cage
                drawCircle(Color.White, radius = 2.1f * scale, center = Offset(headCenter.x - 3.5f * scale, headCenter.y + 1.5f * scale))

                // Long execution spear gripped in hands and plunged straight down!
                val spearX = centerX - 1f * scale
                val spearTopY = eShoulder.y - 18f * scale + spearOffset
                val spearTipY = cageTop + 14f * scale + spearOffset
                drawLine(pureBlack, Offset(spearX, spearTopY), Offset(spearX, spearTipY), strokeWidth = 3.4f * scale, cap = StrokeCap.Round)
                // Sharp barbed spearhead
                val spearHead = Path().apply {
                    moveTo(spearX, spearTipY + 14f * scale)
                    lineTo(spearX - 5.5f * scale, spearTipY - 2f * scale)
                    lineTo(spearX + 5.5f * scale, spearTipY - 2f * scale)
                    close()
                }
                drawPath(spearHead, pureBlack)
                // Arms thrusting the spear shaft
                val handUpper = Offset(spearX, spearTopY + 14f * scale)
                val handLower = Offset(spearX, spearTopY + 28f * scale)
                drawArticulatedLimb(eShoulder, Offset(eShoulder.x - 8f * scale, eShoulder.y + 2f * scale), handUpper, 3.6f * scale, 3.0f * scale)
                drawArticulatedLimb(eShoulder, Offset(eShoulder.x - 7f * scale, eShoulder.y + 11f * scale), handLower, 3.6f * scale, 3.0f * scale)
            }
            TrapKind.SPRING_SPIKE_FLOOR -> {
                val w = def.width * scale
                val h = def.height * scale
                val rattle = if (trap.triggered && trap.cycleTimer < 0.30f) sin(timeSec * 85f) * 2.2f * scale else 0f
                val count = 5
                val step = w / count
                val spikeH = (4f + 46f * trap.stateProgress) * scale
                for (i in 0 until count) {
                    val sx = tx + i * step + rattle * 0.5f
                    val spike = Path().apply {
                        moveTo(sx + 2f * scale, ty + 4f * scale)
                        lineTo(sx + step * 0.5f, ty - spikeH)
                        lineTo(sx + step - 2f * scale, ty + 4f * scale)
                        close()
                    }
                    drawPath(spike, pureBlack)
                }
                // Slotted iron floor grate plate
                drawRect(pureBlack, Offset(tx + rattle, ty), Size(w, h))
                drawLine(Color(0xFF3E4452), Offset(tx + 4f * scale + rattle, ty + 2f * scale), Offset(tx + w - 4f * scale + rattle, ty + 2f * scale), strokeWidth = 2f * scale)
            }
            TrapKind.CEILING_CRUSHER -> {
                val bw = def.width * scale
                val bh = def.height * scale
                val blockTop = ty + trap.stateProgress * def.swingLength * scale
                val blockLeft = tx - bw * 0.5f
                // Heavy iron chain from ceiling to crusher monolith
                drawLine(pureBlack, Offset(tx, 0f), Offset(tx, blockTop), strokeWidth = 5.5f * scale)
                // Jagged stone crusher block
                drawRect(pureBlack, Offset(blockLeft, blockTop), Size(bw, bh))
                drawRect(Color(0xFF282C36), Offset(blockLeft + 5f * scale, blockTop + 5f * scale), Size(bw - 10f * scale, bh - 12f * scale), style = Stroke(2.2f * scale))
                // Crushing teeth along underside
                val teethCount = 4
                val toothW = bw / teethCount
                for (i in 0 until teethCount) {
                    val sx = blockLeft + i * toothW
                    val tooth = Path().apply {
                        moveTo(sx, blockTop + bh)
                        lineTo(sx + toothW * 0.5f, blockTop + bh + 12f * scale)
                        lineTo(sx + toothW, blockTop + bh)
                        close()
                    }
                    drawPath(tooth, pureBlack)
                }
            }
            TrapKind.HANGING_SNARE -> {
                val angle = sin(timeSec * def.speed + def.phaseOffset) * 0.42f
                val loopX = (def.x + sin(angle) * def.swingLength) * scale
                val loopY = (def.y + cos(angle) * def.swingLength) * scale
                drawLine(pureBlack, Offset(tx, 0f), Offset(loopX, loopY - 14f * scale), strokeWidth = 2.8f * scale, cap = StrokeCap.Round)
                drawCircle(pureBlack, radius = 4.5f * scale, center = Offset(loopX, loopY - 14f * scale))
                drawCircle(pureBlack, radius = 14f * scale, center = Offset(loopX, loopY), style = Stroke(3.2f * scale))
            }
        }
    }

    private fun DrawScope.drawMob(mob: RuntimeMob, timeSec: Float, scale: Float) {
        if (!mob.alive || !mob.woken) return
        val mx = mob.x * scale
        val my = mob.y * scale
        val f = mob.dir.toFloat()
        when (mob.def.kind) {
            MobKind.WEAVER -> {
                val bodyY = my - 46f * scale + sin(mob.animPhase * 0.7f) * 3.2f * scale
                // 8 three-segment articulated spider legs (back layer slightly darker/thinner, front sharp tapered needles)
                for (i in 0 until 8) {
                    val side = if (i < 4) -1f else 1f
                    val rank = i % 4 // 0=inner, 3=outer
                    val phase = mob.animPhase + i * 1.15f
                    val lift = max(0f, sin(phase)) * 12f * scale
                    val stride = cos(phase) * 7f * scale

                    val hipX = mx + side * (8f + rank * 3f) * scale
                    val hipY = bodyY + 2f * scale
                    val spreadBase = (24f + rank * 15f) * side * scale
                    val kneeX = mx + spreadBase * 0.92f + stride * 0.45f
                    val kneeY = bodyY - (34f - rank * 4f) * scale - lift * 0.65f
                    val footX = mx + spreadBase * 1.48f + stride
                    val footY = my - lift

                    drawLine(pureBlack, Offset(hipX, hipY), Offset(kneeX, kneeY), strokeWidth = 5.0f * scale, cap = StrokeCap.Round)
                    drawLine(pureBlack, Offset(kneeX, kneeY), Offset(footX, footY), strokeWidth = 3.2f * scale, cap = StrokeCap.Round)
                    drawLine(pureBlack, Offset(footX, footY), Offset(footX + side * 4f * scale, footY + 3f * scale), strokeWidth = 1.8f * scale, cap = StrokeCap.Round)
                }

                // Bulbous abdomen + cephalothorax + snapping fangs
                val abdomen = Path().apply {
                    moveTo(mx - f * 8f * scale, bodyY + 4f * scale)
                    cubicTo(
                        mx - f * 38f * scale, bodyY - 26f * scale,
                        mx - f * 44f * scale, bodyY + 12f * scale,
                        mx - f * 10f * scale, bodyY + 16f * scale
                    )
                    close()
                }
                drawPath(abdomen, pureBlack)
                drawOval(pureBlack, Offset(mx - 16f * scale, bodyY - 12f * scale), Size(32f * scale, 24f * scale))
                // Curved mandibles
                val fangSnap = sin(mob.animPhase * 1.5f) * 3f * scale
                drawLine(pureBlack, Offset(mx + f * 14f * scale, bodyY + 4f * scale), Offset(mx + f * 24f * scale, bodyY + 12f * scale + fangSnap), strokeWidth = 3f * scale, cap = StrokeCap.Round)
                drawLine(pureBlack, Offset(mx + f * 12f * scale, bodyY + 7f * scale), Offset(mx + f * 20f * scale, bodyY + 15f * scale - fangSnap), strokeWidth = 2.6f * scale, cap = StrokeCap.Round)

                // Clustered arachnid eyes
                val eyeBase = mx + f * 11f * scale
                drawCircle(Color.White, radius = 2.4f * scale, center = Offset(eyeBase, bodyY - 3f * scale))
                drawCircle(Color.White, radius = 1.7f * scale, center = Offset(eyeBase + f * 4.5f * scale, bodyY - 0.5f * scale))
                drawCircle(Color.White, radius = 1.5f * scale, center = Offset(eyeBase - f * 3.5f * scale, bodyY + 1.5f * scale))
            }

            MobKind.HOUND -> {
                val strideCycle = mob.animPhase
                val bounce = abs(sin(strideCycle)) * 4f * scale
                val bodyY = my - 30f * scale - bounce
                val tailWag = sin(timeSec * 6f + mob.animPhase) * 8f * scale

                // Curved whip tail
                val tail = Path().apply {
                    moveTo(mx - f * 26f * scale, bodyY - 4f * scale)
                    quadraticTo(mx - f * 44f * scale, bodyY - 20f * scale + tailWag, mx - f * 52f * scale, bodyY - 10f * scale + tailWag)
                }
                drawPath(tail, pureBlack, style = Stroke(4.5f * scale, cap = StrokeCap.Round))

                // 4 articulated quadruped legs (2 back, 2 front)
                for (legIdx in 0..3) {
                    val isFront = legIdx >= 2
                    val offsetSign = if (legIdx % 2 == 0) 1f else -1f
                    val phase = strideCycle + (if (isFront) 0f else 1.8f) + (if (offsetSign > 0f) 0f else PI.toFloat())
                    val swing = sin(phase) * 14f * scale
                    val lift = max(0f, -cos(phase)) * 10f * scale

                    val hipX = mx + f * (if (isFront) 16f else -18f) * scale
                    val hipY = bodyY + 4f * scale
                    val kneeX = hipX + swing * 0.55f + f * (if (isFront) 3f else -4f) * scale
                    val kneeY = (hipY + my) * 0.5f - lift * 0.6f
                    val pawX = hipX + swing
                    val pawY = my - lift

                    drawLine(pureBlack, Offset(hipX, hipY), Offset(kneeX, kneeY), strokeWidth = 5.5f * scale, cap = StrokeCap.Round)
                    drawLine(pureBlack, Offset(kneeX, kneeY), Offset(pawX, pawY), strokeWidth = 4.0f * scale, cap = StrokeCap.Round)
                }

                // Muscular wolf torso + arched spine
                val torso = Path().apply {
                    moveTo(mx - f * 28f * scale, bodyY - 6f * scale)
                    cubicTo(
                        mx - f * 12f * scale, bodyY - 20f * scale,
                        mx + f * 14f * scale, bodyY - 22f * scale,
                        mx + f * 24f * scale, bodyY - 8f * scale
                    )
                    cubicTo(
                        mx + f * 18f * scale, bodyY + 12f * scale,
                        mx - f * 12f * scale, bodyY + 8f * scale,
                        mx - f * 28f * scale, bodyY + 4f * scale
                    )
                    close()
                }
                drawPath(torso, pureBlack)

                // Wolf head, pointed ears & snarling jaw
                val headX = mx + f * 26f * scale
                val headY = bodyY - 14f * scale
                val head = Path().apply {
                    // Ears
                    moveTo(headX - f * 4f * scale, headY - 8f * scale)
                    lineTo(headX - f * 10f * scale, headY - 23f * scale)
                    lineTo(headX + f * 2f * scale, headY - 11f * scale)
                    // Upper snout
                    lineTo(headX + f * 21f * scale, headY - 3f * scale)
                    lineTo(headX + f * 8f * scale, headY + 2f * scale)
                    // Open lower jaw if alerted
                    val jawOpen = if (mob.alerted) 7f * scale else 3f * scale
                    lineTo(headX + f * 17f * scale, headY + 5f * scale + jawOpen)
                    lineTo(headX - f * 6f * scale, headY + 9f * scale)
                    close()
                }
                drawPath(head, pureBlack)
                drawCircle(Color.White, radius = 2.5f * scale, center = Offset(headX + f * 6f * scale, headY - 5f * scale))
            }

            MobKind.WATCHER -> {
                val floatY = my + sin(timeSec * 2.5f) * 8f * scale
                val coneColor = if (mob.alerted) Color(0x52FFFFFF) else Color(0x28FFFFFF)
                val cone = Path().apply {
                    moveTo(mx, floatY + 12f * scale)
                    lineTo(mx - 78f * scale, floatY + 230f * scale)
                    lineTo(mx + 78f * scale, floatY + 230f * scale)
                    close()
                }
                drawPath(cone, coneColor)

                // Flowing tattered cloak silhouette
                val robeFlutter = sin(timeSec * 4.5f + mx * 0.02f) * 6f * scale
                val cloak = Path().apply {
                    moveTo(mx, floatY - 40f * scale)
                    cubicTo(
                        mx + 18f * scale, floatY - 36f * scale,
                        mx + 22f * scale, floatY - 4f * scale,
                        mx + 24f * scale + robeFlutter, floatY + 28f * scale
                    )
                    lineTo(mx + 10f * scale, floatY + 18f * scale)
                    lineTo(mx + 2f * scale + robeFlutter * 0.5f, floatY + 32f * scale)
                    lineTo(mx - 8f * scale, floatY + 19f * scale)
                    lineTo(mx - 22f * scale + robeFlutter, floatY + 29f * scale)
                    cubicTo(
                        mx - 20f * scale, floatY - 4f * scale,
                        mx - 18f * scale, floatY - 36f * scale,
                        mx, floatY - 40f * scale
                    )
                    close()
                }
                drawPath(cloak, pureBlack)
                // Pointed hood + single intense eye slit
                val hood = Path().apply {
                    moveTo(mx - 14f * scale, floatY - 26f * scale)
                    quadraticTo(mx - f * 6f * scale, floatY - 52f * scale, mx + 14f * scale, floatY - 26f * scale)
                    close()
                }
                drawPath(hood, pureBlack)
                drawCircle(Color.White, radius = 3.8f * scale, center = Offset(mx + f * 3f * scale, floatY - 24f * scale))
            }

            MobKind.COLOSSUS -> {
                val stride = mob.animPhase * 0.45f
                val bob = abs(sin(stride)) * 9f * scale
                val legSwing = sin(stride) * 24f * scale

                // Massive articulated stomping legs
                val lHip = Offset(mx - 18f * scale, my - 56f * scale - bob)
                val lKnee = Offset(mx - 20f * scale + legSwing * 0.5f, my - 28f * scale - bob * 0.5f)
                val lFoot = Offset(mx - 24f * scale + legSwing, my)
                drawLine(pureBlack, lHip, lKnee, strokeWidth = 17f * scale, cap = StrokeCap.Round)
                drawLine(pureBlack, lKnee, lFoot, strokeWidth = 14f * scale, cap = StrokeCap.Round)

                val rHip = Offset(mx + 18f * scale, my - 56f * scale - bob)
                val rKnee = Offset(mx + 20f * scale - legSwing * 0.5f, my - 28f * scale - bob * 0.5f)
                val rFoot = Offset(mx + 24f * scale - legSwing, my)
                drawLine(pureBlack, rHip, rKnee, strokeWidth = 17f * scale, cap = StrokeCap.Round)
                drawLine(pureBlack, rKnee, rFoot, strokeWidth = 14f * scale, cap = StrokeCap.Round)

                // Hulking asymmetrical giant torso & ragged mantle
                val hulk = Path().apply {
                    moveTo(mx - 44f * scale, my - 165f * scale - bob)
                    cubicTo(
                        mx - 10f * scale, my - 180f * scale - bob,
                        mx + 28f * scale, my - 175f * scale - bob,
                        mx + 46f * scale, my - 155f * scale - bob
                    )
                    lineTo(mx + 34f * scale, my - 46f * scale - bob)
                    lineTo(mx + 14f * scale, my - 56f * scale - bob)
                    lineTo(mx, my - 42f * scale - bob)
                    lineTo(mx - 16f * scale, my - 56f * scale - bob)
                    lineTo(mx - 36f * scale, my - 48f * scale - bob)
                    close()
                }
                drawPath(hulk, pureBlack)

                // Horned / bell-shaped helm
                val headY = my - 182f * scale - bob
                drawCircle(pureBlack, radius = 30f * scale, center = Offset(mx, headY))
                drawLine(pureBlack, Offset(mx - 18f * scale, headY - 20f * scale), Offset(mx - 32f * scale, headY - 46f * scale), strokeWidth = 8f * scale, cap = StrokeCap.Round)
                drawLine(pureBlack, Offset(mx + 18f * scale, headY - 20f * scale), Offset(mx + 32f * scale, headY - 46f * scale), strokeWidth = 8f * scale, cap = StrokeCap.Round)

                // Heavy reaching claw arm toward Reza
                val armWave = sin(stride + 0.6f) * 14f * scale
                val shoulder = Offset(mx + f * 32f * scale, my - 146f * scale - bob)
                val elbow = Offset(mx + f * 58f * scale, my - 108f * scale - bob + armWave * 0.4f)
                val hand = Offset(mx + f * 76f * scale, my - 72f * scale - bob + armWave)
                drawLine(pureBlack, shoulder, elbow, strokeWidth = 13f * scale, cap = StrokeCap.Round)
                drawLine(pureBlack, elbow, hand, strokeWidth = 10f * scale, cap = StrokeCap.Round)
                // Claws
                drawLine(pureBlack, hand, Offset(hand.x + f * 12f * scale, hand.y + 10f * scale), strokeWidth = 3.5f * scale, cap = StrokeCap.Round)
                drawLine(pureBlack, hand, Offset(hand.x + f * 8f * scale, hand.y + 14f * scale), strokeWidth = 3.5f * scale, cap = StrokeCap.Round)

                drawCircle(Color.White, radius = 4.6f * scale, center = Offset(mx + f * 14f * scale, headY - 2f * scale))
                drawCircle(Color.White, radius = 3.2f * scale, center = Offset(mx + f * 24f * scale, headY + 1f * scale))
            }

            MobKind.BAT -> {
                val flap = sin(mob.animPhase * 2.4f)
                val wingDrop = flap * 16f * scale
                val hoverBob = sin(mob.animPhase * 1.1f) * 3.5f * scale
                val bx = mx
                val by = my + hoverBob

                // Scalloped bat wings (left & right)
                val leftWing = Path().apply {
                    moveTo(bx - 5f * scale, by - 2f * scale)
                    quadraticTo(bx - 18f * scale, by - 18f * scale + wingDrop * 0.6f, bx - 32f * scale, by - 8f * scale + wingDrop)
                    quadraticTo(bx - 24f * scale, by + 4f * scale + wingDrop * 0.5f, bx - 18f * scale, by + 2f * scale + wingDrop * 0.35f)
                    quadraticTo(bx - 12f * scale, by + 6f * scale + wingDrop * 0.25f, bx - 4f * scale, by + 5f * scale)
                    close()
                }
                val rightWing = Path().apply {
                    moveTo(bx + 5f * scale, by - 2f * scale)
                    quadraticTo(bx + 18f * scale, by - 18f * scale + wingDrop * 0.6f, bx + 32f * scale, by - 8f * scale + wingDrop)
                    quadraticTo(bx + 24f * scale, by + 4f * scale + wingDrop * 0.5f, bx + 18f * scale, by + 2f * scale + wingDrop * 0.35f)
                    quadraticTo(bx + 12f * scale, by + 6f * scale + wingDrop * 0.25f, bx + 4f * scale, by + 5f * scale)
                    close()
                }
                drawPath(leftWing, pureBlack)
                drawPath(rightWing, pureBlack)

                // Bat furry torso + pointed ears
                drawOval(pureBlack, Offset(bx - 8f * scale, by - 9f * scale), Size(16f * scale, 18f * scale))
                val leftEar = Path().apply {
                    moveTo(bx - 6f * scale, by - 7f * scale)
                    lineTo(bx - 9f * scale, by - 18f * scale)
                    lineTo(bx - 2f * scale, by - 9f * scale)
                    close()
                }
                val rightEar = Path().apply {
                    moveTo(bx + 2f * scale, by - 9f * scale)
                    lineTo(bx + 9f * scale, by - 18f * scale)
                    lineTo(bx + 6f * scale, by - 7f * scale)
                    close()
                }
                drawPath(leftEar, pureBlack)
                drawPath(rightEar, pureBlack)

                // Glowing crimson-red bat eyes
                val eyeCrimson = Color(0xFFFF1E28)
                val eyeShift = f * 2.2f * scale
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(eyeCrimson.copy(alpha = 0.65f), Color.Transparent),
                        center = Offset(bx + eyeShift, by - 2f * scale),
                        radius = 12f * scale
                    ),
                    radius = 12f * scale,
                    center = Offset(bx + eyeShift, by - 2f * scale)
                )
                drawCircle(eyeCrimson, radius = 2.3f * scale, center = Offset(bx + eyeShift - 2.8f * scale, by - 2.2f * scale))
                drawCircle(eyeCrimson, radius = 2.3f * scale, center = Offset(bx + eyeShift + 2.8f * scale, by - 2.2f * scale))

                // Scorching ash glow when hit by Reza's Flashlight beam
                if (mob.burnProgress > 0.04f) {
                    val glowR = (16f + mob.burnProgress * 22f) * scale
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xEEFFF9DF).copy(alpha = (0.55f + mob.burnProgress * 0.45f).coerceIn(0f, 1f)),
                                Color(0x66FFD88A),
                                Color.Transparent
                            ),
                            center = Offset(bx, by),
                            radius = glowR
                        ),
                        radius = glowR,
                        center = Offset(bx, by)
                    )
                }
            }
        }
    }

    private fun DrawScope.drawReza(p: PlayerState, timeSec: Float, scale: Float) {
        val cx = (p.x + p.width * 0.5f) * scale
        val bottomY = (p.y + p.height) * scale
        val f = p.facing.toFloat()

        // 1. Swinging on rope pose: body tilts slightly with ropeAngle, both arms reach straight UP!
        if (p.attachedRopeId != null) {
            rotate(degrees = (-p.attachedRopeAngle * 28f).coerceIn(-22f, 22f), pivot = Offset(cx, bottomY - 56f * scale)) {
                val hip = Offset(cx, bottomY - 24f * scale)
                val shoulder = Offset(cx, bottomY - 46f * scale)
                // Dangling bent legs
                drawArticulatedLimb(hip, Offset(cx - f * 7f * scale, bottomY - 12f * scale), Offset(cx - f * 12f * scale, bottomY), 4.6f * scale, 3.6f * scale)
                drawArticulatedLimb(hip, Offset(cx + f * 5f * scale, bottomY - 13f * scale), Offset(cx - f * 2f * scale, bottomY - 1f * scale), 4.2f * scale, 3.3f * scale)
                // Tapered tunic torso
                drawTaperedTorso(cx, bottomY - 47f * scale, bottomY - 21f * scale, 0f, scale)
                drawRezaSatchel(cx, bottomY - 45f * scale, bottomY - 23f * scale, f, scale)
                // Both arms raised overhead holding rope
                drawArticulatedLimb(shoulder, Offset(cx - f * 6f * scale, bottomY - 58f * scale), Offset(cx, bottomY - 70f * scale), 3.6f * scale, 3.0f * scale)
                drawArticulatedLimb(shoulder, Offset(cx + f * 6f * scale, bottomY - 58f * scale), Offset(cx, bottomY - 70f * scale), 3.6f * scale, 3.0f * scale)
                drawRezaHead(cx + f * 2f * scale, bottomY - 56f * scale, f, p.blinkTimer > 0f, scale)
            }
            return
        }

        // 2. Crouch & Slide pose
        if (p.isCrouching) {
            val isSliding = p.slideTimer > 0f
            val lean = if (isSliding) -f * 7f * scale else f * 5f * scale
            val crouchStride = if (p.grounded && !isSliding) sin(p.walkCycle) * 5f * scale * p.walkBlend else 0f

            val hip = Offset(cx + lean * 0.25f, bottomY - 13f * scale)
            val kneeFront = Offset(cx + f * 10f * scale + crouchStride * 0.5f, bottomY - 8f * scale)
            val footFront = Offset(cx + f * 12f * scale + crouchStride, bottomY)
            val kneeBack = Offset(cx - f * 6f * scale - crouchStride * 0.5f, bottomY - 6f * scale)
            val footBack = Offset(cx - f * 11f * scale - crouchStride, bottomY)

            drawArticulatedLimb(hip, kneeBack, footBack, 4.4f * scale, 3.6f * scale)
            drawArticulatedLimb(hip, kneeFront, footFront, 4.8f * scale, 3.8f * scale)

            // Hunched coat torso
            val torso = Path().apply {
                moveTo(cx - 8f * scale + lean * 0.5f, bottomY - 25f * scale)
                lineTo(cx + 8f * scale + lean * 0.6f, bottomY - 25f * scale)
                lineTo(cx + 10f * scale, bottomY - 10f * scale)
                lineTo(cx - 10f * scale, bottomY - 10f * scale)
                close()
            }
            drawPath(torso, pureBlack)
            drawRezaSatchel(cx + lean * 0.4f, bottomY - 24f * scale, bottomY - 11f * scale, f, scale * 0.9f)

            val shoulder = Offset(cx + lean * 0.6f, bottomY - 23f * scale)
            val handX = cx + lean + f * 13f * scale
            val handY = bottomY - 13f * scale
            drawArticulatedLimb(shoulder, Offset(cx + lean + f * 6f * scale, bottomY - 15f * scale), Offset(handX, handY), 3.4f * scale, 2.8f * scale)

            drawRezaHead(cx + lean, bottomY - 30f * scale, f, p.blinkTimer > 0f, scale * 0.94f)
            if (p.flashlightOn) {
                drawFlashlightAndBeam(handX, handY, f, p.flashlightBattery, scale)
            } else if (p.canUseCandle) {
                drawHandCandle(handX, handY, p.candleLit, timeSec, scale)
            }
            return
        }

        // 3. Standing / Walking / Jumping / Near-or-Pushing-Crate pose
        val reach = p.nearCrateReach.coerceIn(0f, 1f)
        val crateDir = if (p.nearCrateSide != 0) p.nearCrateSide.toFloat() else f
        val animDir = if (reach > 0.25f) crateDir else f
        val idleBreath = sin(timeSec * 2.2f) * 1.1f * scale * (1f - p.walkBlend)
        val runBob = abs(sin(p.walkCycle)) * 2.6f * scale * p.walkBlend
        val forwardLean = (p.walkBlend * 4.2f * f + reach * 7.5f * animDir) * scale

        val hipX = cx + forwardLean * 0.25f
        val hipY = bottomY - 24f * scale - runBob + idleBreath * 0.5f
        val shoulderX = cx + forwardLean * 0.9f
        val shoulderY = bottomY - 46f * scale - runBob + idleBreath

        // 3a. Articulated 2-segment legs (hip -> knee -> ankle/foot)
        if (!p.grounded) {
            val tuck = if (p.vy < 0f) 5f * scale else -2f * scale
            // Back air leg
            drawArticulatedLimb(
                Offset(hipX, hipY),
                Offset(hipX - f * 5f * scale, hipY + 12f * scale - tuck),
                Offset(hipX - f * 10f * scale, bottomY - 4f * scale - tuck),
                4.5f * scale, 3.4f * scale
            )
            // Front air leg
            drawArticulatedLimb(
                Offset(hipX, hipY),
                Offset(hipX + f * 9f * scale, hipY + 11f * scale - tuck * 1.2f),
                Offset(hipX + f * 6f * scale, bottomY - 3f * scale - tuck * 0.8f),
                4.8f * scale, 3.6f * scale
            )
        } else {
            val strideAmp = if (reach > 0.4f) 8.5f * scale else 12.5f * scale
            val blend = p.walkBlend

            // Back leg
            val phaseB = p.walkCycle + PI.toFloat()
            val swingB = sin(phaseB) * strideAmp * blend - animDir * 3.5f * scale * (1f - blend)
            val liftB = max(0f, -cos(phaseB)) * 6.5f * scale * blend
            val footBX = cx + swingB
            val footBY = bottomY - liftB
            val kneeBX = (hipX + footBX) * 0.5f + animDir * (2.5f + liftB * 0.45f) * scale
            val kneeBY = (hipY + footBY) * 0.5f - liftB * 0.3f
            drawArticulatedLimb(Offset(hipX, hipY), Offset(kneeBX, kneeBY), Offset(footBX, footBY), 4.5f * scale, 3.5f * scale)
            drawLine(pureBlack, Offset(footBX, footBY), Offset(footBX + animDir * 4.5f * scale, footBY), strokeWidth = 3.2f * scale, cap = StrokeCap.Round)

            // Front leg
            val phaseF = p.walkCycle
            val swingF = sin(phaseF) * strideAmp * blend + animDir * 3.5f * scale * (1f - blend)
            val liftF = max(0f, -cos(phaseF)) * 6.5f * scale * blend
            val footFX = cx + swingF
            val footFY = bottomY - liftF
            val kneeFX = (hipX + footFX) * 0.5f + animDir * (2.5f + liftF * 0.45f) * scale
            val kneeFY = (hipY + footFY) * 0.5f - liftF * 0.3f
            drawArticulatedLimb(Offset(hipX, hipY), Offset(kneeFX, kneeFY), Offset(footFX, footFY), 4.8f * scale, 3.7f * scale)
            drawLine(pureBlack, Offset(footFX, footFY), Offset(footFX + animDir * 5f * scale, footFY), strokeWidth = 3.4f * scale, cap = StrokeCap.Round)
        }

        // 3b. Back Arm (reaches onto crate when nearCrateReach > 0.25, otherwise counter-swings naturally)
        if (reach > 0.15f) {
            val reachLen = (6f + reach * 13.5f) * scale
            val bElbow = Offset(shoulderX + animDir * reachLen * 0.52f, shoulderY + 7f * scale)
            val bHand = Offset(shoulderX + animDir * reachLen, shoulderY + 4f * scale)
            drawArticulatedLimb(Offset(shoulderX, shoulderY + 2f * scale), bElbow, bHand, 3.4f * scale, 2.8f * scale)
        } else {
            val backArmSwing = if (p.grounded) sin(p.walkCycle) * 10f * scale * p.walkBlend else -6f * f * scale
            val bElbow = Offset(shoulderX + backArmSwing * 0.5f - f * 2f * scale, shoulderY + 11f * scale)
            val bHand = Offset(shoulderX + backArmSwing, shoulderY + 21f * scale)
            drawArticulatedLimb(Offset(shoulderX, shoulderY + 2f * scale), bElbow, bHand, 3.3f * scale, 2.7f * scale)
        }

        // 3c. Tapered boy coat/tunic torso + worn Satchel bag
        val hemFlutter = -p.vx.coerceIn(-250f, 250f) * 0.018f * scale
        drawTaperedTorso(shoulderX, shoulderY, hipY + 3f * scale, hemFlutter, scale)
        drawRezaSatchel(shoulderX, shoulderY + 2f * scale, hipY + 1f * scale, f, scale)

        // 3d. Head + expressive messy LIMBO hair + eyes
        drawRezaHead(
            headX = shoulderX + forwardLean * 0.35f,
            headY = shoulderY - 9.5f * scale,
            facing = animDir,
            eyesOpen = p.blinkTimer > 0f,
            scale = scale
        )

        // 3e. Front Arm (presses firmly on crate, aims flashlight, holds candle, or swings naturally)
        if (reach > 0.15f) {
            val reachLen = (7f + reach * 14.5f) * scale
            val fElbow = Offset(shoulderX + animDir * reachLen * 0.50f, shoulderY + 10f * scale)
            val fHand = Offset(shoulderX + animDir * reachLen, shoulderY + 8f * scale)
            drawArticulatedLimb(Offset(shoulderX, shoulderY + 3f * scale), fElbow, fHand, 3.6f * scale, 3.0f * scale)
            drawCircle(pureBlack, radius = 2.6f * scale, center = fHand)
        } else if (p.flashlightOn) {
            val fElbow = Offset(shoulderX + f * 7.5f * scale, shoulderY + 9.5f * scale)
            val fHand = Offset(shoulderX + f * 15f * scale, shoulderY + 7.5f * scale)
            drawArticulatedLimb(Offset(shoulderX, shoulderY + 3f * scale), fElbow, fHand, 3.6f * scale, 3.0f * scale)
            drawFlashlightAndBeam(fHand.x, fHand.y, f, p.flashlightBattery, scale)
        } else if (p.canUseCandle) {
            val fElbow = Offset(shoulderX + f * 7f * scale, shoulderY + 10f * scale)
            val fHand = Offset(shoulderX + f * 14.5f * scale, shoulderY + 8f * scale + sin(timeSec * 3.5f) * 0.8f * scale)
            drawArticulatedLimb(Offset(shoulderX, shoulderY + 3f * scale), fElbow, fHand, 3.6f * scale, 3.0f * scale)
            drawHandCandle(fHand.x, fHand.y, p.candleLit, timeSec, scale)
        } else {
            val frontArmSwing = if (p.grounded) -sin(p.walkCycle) * 10f * scale * p.walkBlend else 8f * f * scale
            val fElbow = Offset(shoulderX + frontArmSwing * 0.5f + f * 2f * scale, shoulderY + 11f * scale)
            val fHand = Offset(shoulderX + frontArmSwing, shoulderY + 21f * scale)
            drawArticulatedLimb(Offset(shoulderX, shoulderY + 3f * scale), fElbow, fHand, 3.5f * scale, 2.8f * scale)
        }
    }

    private fun DrawScope.drawRezaDying(engine: GameEngine, scale: Float) {
        val p = engine.player
        val elapsed = engine.deathTimeElapsed
        val dir = engine.deathImpactDir.toFloat()
        val facing = p.facing.toFloat()
        val cx = (p.x + p.width * 0.5f) * scale
        val bottomY = (p.y + p.height) * scale

        when (engine.deathCause) {
            DeathCause.BEAR_TRAP -> {
                // Trapped ankle stays clamped in the bear trap jaws at (deathOriginX, deathOriginY)
                // while Reza buckles backward onto the floor screaming & clutching his wounded leg!
                val t = (elapsed / 0.38f).coerceIn(0f, 1f)
                val collapse = 1f - (1f - t) * (1f - t)
                val trapX = engine.deathOriginX * scale
                val trapY = engine.deathOriginY * scale
                val fallDir = if (dir != 0f) dir else -facing

                // Blood spurting glint right at the clamped ankle
                val spurtPulse = 0.7f + 0.3f * sin(elapsed * 26f)
                drawOval(
                    color = bloodBright.copy(alpha = 0.92f),
                    topLeft = Offset(trapX - 6f * scale * spurtPulse, trapY - 7f * scale),
                    size = Size(12f * scale * spurtPulse, 8f * scale)
                )

                val hip = Offset(
                    trapX + fallDir * (8f + collapse * 20f) * scale,
                    trapY - (22f - collapse * 16f) * scale
                )
                val trappedKnee = Offset(
                    trapX + fallDir * (4f + collapse * 7f) * scale,
                    trapY - (11f - collapse * 5f) * scale
                )
                // Trapped leg anchored inside bear trap
                drawArticulatedLimb(hip, trappedKnee, Offset(trapX, trapY - 1f * scale), 4.8f * scale, 3.8f * scale)

                // Free leg buckling/flailing onto the floor
                val freeKick = sin(elapsed * 16f) * (1f - collapse * 0.65f) * 5f * scale
                val freeKnee = Offset(hip.x + fallDir * 11f * scale, hip.y - 7f * scale + collapse * 3f * scale)
                val freeFoot = Offset(hip.x + fallDir * (20f + collapse * 6f) * scale, trapY - 2f * scale - freeKick.coerceAtLeast(0f))
                drawArticulatedLimb(hip, freeKnee, freeFoot, 4.5f * scale, 3.6f * scale)

                // Collapsing torso rotating from upright down to sprawling back on the dirt
                val shoulder = Offset(
                    hip.x + fallDir * (4f + collapse * 21f) * scale,
                    hip.y - (22f - collapse * 16f) * scale
                )
                drawLine(pureBlack, shoulder, hip, strokeWidth = 11.5f * scale, cap = StrokeCap.Round)

                // One arm clutching toward trapped leg, other arm bracing on the ground
                val armReach = Offset(trapX + fallDir * 6f * scale, trapY - 12f * scale)
                drawArticulatedLimb(shoulder, Offset((shoulder.x + armReach.x) * 0.5f, shoulder.y + 4f * scale), armReach, 3.5f * scale, 2.9f * scale)
                val braceHand = Offset(shoulder.x + fallDir * (10f + collapse * 4f) * scale, trapY - 1f * scale)
                drawArticulatedLimb(shoulder, Offset(shoulder.x + fallDir * 6f * scale, (shoulder.y + braceHand.y) * 0.5f), braceHand, 3.3f * scale, 2.7f * scale)

                // Head thrown back screaming in pain during first ~0.55s, eyes shutting as shock hits
                val headX = shoulder.x + fallDir * (4f + collapse * 6f) * scale
                val headY = (shoulder.y - (8.5f - collapse * 3.5f) * scale).coerceAtMost(trapY - 6.5f * scale)
                rotate(degrees = fallDir * (14f + collapse * 48f), pivot = Offset(headX, headY)) {
                    drawRezaHead(headX, headY, -fallDir, eyesOpen = collapse < 0.72f, scale = scale)
                }
            }

            DeathCause.CAGE_SPEAR -> {
                // Trapped inside the iron cage while the conical-hat spearman thrusts spear into Reza's chest!
                val spearHit = ((elapsed - 0.16f) / 0.22f).coerceIn(0f, 1f)
                val slump = ((elapsed - 0.22f) / 0.50f).coerceIn(0f, 1f)
                val cageLeft = cx - 43f * scale
                val cageTop = bottomY - 92f * scale

                val hip = Offset(cx - slump * 5f * scale, bottomY - (20f - slump * 9f) * scale)
                val shoulder = Offset(cx - slump * 8f * scale, bottomY - (42f - slump * 16f) * scale)
                // Kneeling/buckling legs inside cage
                drawArticulatedLimb(hip, Offset(cx + 8f * scale, bottomY - 8f * scale), Offset(cx + 12f * scale, bottomY), 4.6f * scale, 3.6f * scale)
                drawArticulatedLimb(hip, Offset(cx - 10f * scale, bottomY - 7f * scale), Offset(cx - 14f * scale, bottomY), 4.5f * scale, 3.5f * scale)
                drawLine(pureBlack, shoulder, hip, strokeWidth = 11.5f * scale, cap = StrokeCap.Round)

                // Hands gripping desperately at chest/spear shaft
                val chestCenter = Offset(cx - 1f * scale, bottomY - 38f * scale + slump * 8f * scale)
                drawArticulatedLimb(shoulder, Offset(shoulder.x + 8f * scale, shoulder.y + 8f * scale), chestCenter, 3.5f * scale, 2.9f * scale)
                drawArticulatedLimb(shoulder, Offset(shoulder.x - 8f * scale, shoulder.y + 7f * scale), chestCenter, 3.4f * scale, 2.8f * scale)

                // Head tilting back in agony
                val headX = shoulder.x - slump * 5f * scale
                val headY = shoulder.y - 9f * scale
                rotate(degrees = -(10f + slump * 32f), pivot = Offset(headX, headY)) {
                    drawRezaHead(headX, headY, facing, eyesOpen = elapsed < 0.65f, scale = scale)
                }

                // Chest arterial wound glow when spear pierces
                if (spearHit > 0.1f) {
                    val pulse = 0.75f + 0.25f * sin(elapsed * 24f)
                    drawCircle(
                        color = bloodBright.copy(alpha = 0.92f),
                        radius = (5.5f * spearHit * pulse) * scale,
                        center = chestCenter
                    )
                }

                // Foreground cage bars framing Reza inside
                for (b in 1..3) {
                    val bx = cageLeft + (86f * scale) * (b / 4f)
                    drawLine(pureBlack.copy(alpha = 0.85f), Offset(bx, cageTop), Offset(bx, bottomY), strokeWidth = 3.0f * scale)
                }
            }

            DeathCause.CRUSHER -> {
                // Flattened sprawled legs and hands protruding from beneath stone crusher
                val spread = (elapsed / 0.25f).coerceIn(0f, 1f)
                drawLine(pureBlack, Offset(cx - 16f * scale, bottomY - 4f * scale), Offset(cx - (28f + spread * 14f) * scale, bottomY - 2f * scale), strokeWidth = 4.6f * scale, cap = StrokeCap.Round)
                drawLine(pureBlack, Offset(cx + 16f * scale, bottomY - 4f * scale), Offset(cx + (28f + spread * 14f) * scale, bottomY - 2f * scale), strokeWidth = 4.6f * scale, cap = StrokeCap.Round)
                drawLine(pureBlack, Offset(cx - 12f * scale, bottomY - 9f * scale), Offset(cx - (26f + spread * 8f) * scale, bottomY - 7f * scale), strokeWidth = 3.2f * scale, cap = StrokeCap.Round)
            }

            DeathCause.SNARE -> {
                // Dangling limp body swinging from overhead rope snare
                val swing = sin(elapsed * 5.2f) * (7f * (1f - (elapsed / 1.4f).coerceIn(0f, 0.7f)))
                val twitch = sin(elapsed * 22f) * (1f - (elapsed / 0.55f).coerceIn(0f, 1f)) * 5f * scale
                rotate(degrees = swing, pivot = Offset(cx, bottomY - 56f * scale)) {
                    val hip = Offset(cx, bottomY - 24f * scale)
                    val shoulder = Offset(cx, bottomY - 46f * scale)
                    drawArticulatedLimb(hip, Offset(cx - 5f * scale + twitch * 0.4f, bottomY - 12f * scale), Offset(cx - 7f * scale + twitch, bottomY), 4.5f * scale, 3.5f * scale)
                    drawArticulatedLimb(hip, Offset(cx + 5f * scale - twitch * 0.4f, bottomY - 11f * scale), Offset(cx + 6f * scale - twitch, bottomY + 1f * scale), 4.5f * scale, 3.5f * scale)
                    drawTaperedTorso(cx, bottomY - 47f * scale, bottomY - 21f * scale, 0f, scale)
                    drawArticulatedLimb(shoulder, Offset(cx - 5f * scale, bottomY - 35f * scale), Offset(cx - 3f * scale, bottomY - 52f * scale), 3.3f * scale, 2.7f * scale)
                    drawArticulatedLimb(shoulder, Offset(cx + 5f * scale, bottomY - 35f * scale), Offset(cx + 3f * scale, bottomY - 52f * scale), 3.3f * scale, 2.7f * scale)
                    drawRezaHead(cx, bottomY - 54f * scale, facing, eyesOpen = elapsed < 0.45f, scale = scale)
                }
            }

            DeathCause.FALL -> {
                // Flailing & tumbling into the abyss
                rotate(degrees = elapsed * 240f * (if (facing > 0) 1f else -1f), pivot = Offset(cx, bottomY - 34f * scale)) {
                    val hip = Offset(cx, bottomY - 24f * scale)
                    val shoulder = Offset(cx, bottomY - 46f * scale)
                    drawArticulatedLimb(hip, Offset(cx - 8f * scale, bottomY - 10f * scale), Offset(cx - 14f * scale, bottomY + 2f * scale), 4.5f * scale, 3.4f * scale)
                    drawArticulatedLimb(hip, Offset(cx + 8f * scale, bottomY - 11f * scale), Offset(cx + 12f * scale, bottomY), 4.5f * scale, 3.4f * scale)
                    drawTaperedTorso(cx, bottomY - 47f * scale, bottomY - 21f * scale, 0f, scale)
                    drawArticulatedLimb(shoulder, Offset(cx - 11f * scale, bottomY - 58f * scale), Offset(cx - 16f * scale, bottomY - 68f * scale), 3.4f * scale, 2.8f * scale)
                    drawArticulatedLimb(shoulder, Offset(cx + 11f * scale, bottomY - 57f * scale), Offset(cx + 17f * scale, bottomY - 67f * scale), 3.4f * scale, 2.8f * scale)
                    drawRezaHead(cx, bottomY - 56f * scale, facing, eyesOpen = true, scale = scale)
                }
            }

            DeathCause.EMBER_STREAM -> {
                // Curled forward hunched collapse while scorching embers rise
                val t = (elapsed / 0.35f).coerceIn(0f, 1f)
                val collapse = 1f - (1f - t) * (1f - t)
                val hip = Offset(cx, bottomY - (18f - collapse * 8f) * scale)
                val shoulder = Offset(cx + facing * (6f + collapse * 10f) * scale, bottomY - (36f - collapse * 22f) * scale)
                drawArticulatedLimb(hip, Offset(cx + facing * 8f * scale, bottomY - 6f * scale), Offset(cx - facing * 4f * scale, bottomY), 4.6f * scale, 3.6f * scale)
                drawLine(pureBlack, shoulder, hip, strokeWidth = 11.5f * scale, cap = StrokeCap.Round)
                drawArticulatedLimb(shoulder, Offset(shoulder.x + facing * 6f * scale, shoulder.y + 4f * scale), Offset(shoulder.x + facing * 3f * scale, shoulder.y - 4f * scale), 3.5f * scale, 2.9f * scale)
                val headX = shoulder.x + facing * 6f * scale
                val headY = shoulder.y - 4f * scale
                drawRezaHead(headX, headY, facing, eyesOpen = collapse < 0.55f, scale = scale * 0.94f)
            }

            DeathCause.WATCHER -> {
                // Drops to knees clutching head while turning pale & dissolving into ash
                val t = (elapsed / 0.45f).coerceIn(0f, 1f)
                val alphaFade = (1f - elapsed / 1.45f).coerceIn(0.18f, 1f)
                val hip = Offset(cx, bottomY - (20f - t * 8f) * scale)
                val shoulder = Offset(cx + facing * t * 5f * scale, bottomY - (40f - t * 18f) * scale)
                drawArticulatedLimb(hip, Offset(cx + facing * 7f * scale, bottomY - 5f * scale), Offset(cx - facing * 6f * scale, bottomY), 4.6f * scale * alphaFade, 3.6f * scale)
                drawLine(pureBlack.copy(alpha = alphaFade), shoulder, hip, strokeWidth = 11f * scale, cap = StrokeCap.Round)
                val headX = shoulder.x + facing * 3f * scale
                val headY = shoulder.y - 8f * scale
                drawRezaHead(headX, headY, facing, eyesOpen = t < 0.65f, scale = scale)
            }

            else -> {
                // SAW_BLADE, PENDULUM_SCYTHE, SPIKE_PIT, HOUND, WEAVER, COLOSSUS:
                // Violent impact knockdown & sprawling collapse on the ground
                val t = (elapsed / 0.30f).coerceIn(0f, 1f)
                val collapse = 1f - (1f - t) * (1f - t)
                val fallDir = if (dir != 0f) dir else -facing
                val pivotY = bottomY - 4f * scale
                rotate(degrees = fallDir * (collapse * 84f), pivot = Offset(cx, pivotY)) {
                    val hip = Offset(cx, bottomY - 24f * scale)
                    val shoulder = Offset(cx, bottomY - 46f * scale)
                    drawArticulatedLimb(hip, Offset(cx - fallDir * 5f * scale, bottomY - 12f * scale), Offset(cx - fallDir * 10f * scale, bottomY), 4.6f * scale, 3.6f * scale)
                    drawArticulatedLimb(hip, Offset(cx + fallDir * 6f * scale, bottomY - 12f * scale), Offset(cx + fallDir * 9f * scale, bottomY), 4.8f * scale, 3.7f * scale)
                    drawTaperedTorso(cx, bottomY - 47f * scale, bottomY - 21f * scale, 0f, scale)
                    drawArticulatedLimb(shoulder, Offset(cx - fallDir * 8f * scale, bottomY - 36f * scale), Offset(cx - fallDir * 12f * scale, bottomY - 26f * scale), 3.4f * scale, 2.8f * scale)
                    drawArticulatedLimb(shoulder, Offset(cx + fallDir * 9f * scale, bottomY - 37f * scale), Offset(cx + fallDir * 14f * scale, bottomY - 29f * scale), 3.4f * scale, 2.8f * scale)
                    drawRezaHead(cx, bottomY - 56f * scale, facing, eyesOpen = collapse < 0.45f, scale = scale)
                }
            }
        }
    }

    private fun DrawScope.drawArticulatedLimb(
        start: Offset,
        joint: Offset,
        end: Offset,
        upperWidth: Float,
        lowerWidth: Float
    ) {
        drawLine(pureBlack, start, joint, strokeWidth = upperWidth, cap = StrokeCap.Round)
        drawLine(pureBlack, joint, end, strokeWidth = lowerWidth, cap = StrokeCap.Round)
    }

    private fun DrawScope.drawTaperedTorso(
        shoulderX: Float,
        shoulderY: Float,
        hemY: Float,
        hemFlutter: Float,
        scale: Float
    ) {
        val coat = Path().apply {
            moveTo(shoulderX - 6.5f * scale, shoulderY)
            cubicTo(
                shoulderX - 3f * scale, shoulderY - 2.5f * scale,
                shoulderX + 3f * scale, shoulderY - 2.5f * scale,
                shoulderX + 6.5f * scale, shoulderY
            )
            lineTo(shoulderX + 9.2f * scale + hemFlutter, hemY)
            quadraticTo(shoulderX + hemFlutter, hemY + 2.2f * scale, shoulderX - 9.2f * scale + hemFlutter, hemY)
            close()
        }
        drawPath(coat, pureBlack)
    }

    private fun DrawScope.drawRezaHead(
        headX: Float,
        headY: Float,
        facing: Float,
        eyesOpen: Boolean,
        scale: Float
    ) {
        // Neck taper
        drawLine(pureBlack, Offset(headX, headY + 6f * scale), Offset(headX, headY + 13f * scale), strokeWidth = 5.2f * scale, cap = StrokeCap.Round)

        // Organic head profile + tousled LIMBO hair locks
        val headPath = Path().apply {
            // Start at front chin
            moveTo(headX + facing * 6.5f * scale, headY + 8.5f * scale)
            // Jaw & face curve
            cubicTo(
                headX + facing * 11.2f * scale, headY + 5f * scale,
                headX + facing * 11.5f * scale, headY - 4f * scale,
                headX + facing * 8.2f * scale, headY - 9.5f * scale
            )
            // Front hair tuft
            lineTo(headX + facing * 11.5f * scale, headY - 12.0f * scale)
            lineTo(headX + facing * 4.5f * scale, headY - 13.5f * scale)
            // Crown messy tuft
            lineTo(headX + facing * 2.5f * scale, headY - 16.5f * scale)
            lineTo(headX - facing * 2.5f * scale, headY - 14.2f * scale)
            // Back spiky hair silhouette
            lineTo(headX - facing * 8.5f * scale, headY - 15.8f * scale)
            lineTo(headX - facing * 7.8f * scale, headY - 10.2f * scale)
            lineTo(headX - facing * 12.2f * scale, headY - 8.5f * scale)
            lineTo(headX - facing * 9.8f * scale, headY - 3.5f * scale)
            // Back of skull down to nape
            cubicTo(
                headX - facing * 10.5f * scale, headY + 4.5f * scale,
                headX - facing * 5.5f * scale, headY + 9.2f * scale,
                headX + facing * 6.5f * scale, headY + 8.5f * scale
            )
            close()
        }
        drawPath(headPath, pureBlack)

        // Stark white glowing LIMBO eyes
        if (eyesOpen) {
            val eyeShift = facing * 4.6f * scale
            drawOval(
                color = Color.White,
                topLeft = Offset(headX + eyeShift - 4.0f * scale, headY - 2.6f * scale),
                size = Size(3.8f * scale, 4.4f * scale)
            )
            drawOval(
                color = Color.White,
                topLeft = Offset(headX + eyeShift + 1.2f * scale, headY - 2.4f * scale),
                size = Size(3.6f * scale, 4.2f * scale)
            )
        }
    }

    private fun DrawScope.drawHandCandle(handX: Float, handY: Float, lit: Boolean, timeSec: Float, scale: Float) {
        drawRect(Color(0xFFD9DCE3), Offset(handX - 2f * scale, handY - 10f * scale), Size(4f * scale, 11f * scale))
        if (lit) {
            val flicker = 1f + 0.16f * sin(timeSec * 16f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xAAFFF0C2), Color(0x33FFD58A), Color.Transparent),
                    center = Offset(handX, handY - 14f * scale),
                    radius = 48f * scale * flicker
                ),
                radius = 48f * scale * flicker,
                center = Offset(handX, handY - 14f * scale)
            )
            drawCircle(Color(0xFFFFF7DC), radius = 3.2f * scale * flicker, center = Offset(handX, handY - 14f * scale))
        }
    }

    private fun DrawScope.drawMemoryShard(x: Float, y: Float, timeSec: Float, scale: Float) {
        val bob = sin(timeSec * 3.4f) * 6f * scale
        val sy = y + bob
        val pulse = 1f + 0.18f * sin(timeSec * 5f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xBBFFFFFF), Color(0x33E6ECF5), Color.Transparent),
                center = Offset(x, sy),
                radius = 34f * scale * pulse
            ),
            radius = 34f * scale * pulse,
            center = Offset(x, sy)
        )
        rotate(degrees = (timeSec * 38f) % 360f, pivot = Offset(x, sy)) {
            val diamond = Path().apply {
                moveTo(x, sy - 11f * scale)
                lineTo(x + 8f * scale, sy)
                lineTo(x, sy + 11f * scale)
                lineTo(x - 8f * scale, sy)
                close()
            }
            drawPath(diamond, Color.White)
            drawPath(diamond, pureBlack, style = Stroke(1.6f * scale))
        }
    }

    private fun DrawScope.drawBurnableRope(rope: RuntimeBurnableRope, timeSec: Float, scale: Float) {
        val rx = rope.def.x * scale
        val ry = rope.def.y * scale
        val rh = rope.def.height * scale
        val remaining = (1f - rope.burnProgress).coerceIn(0.08f, 1f)
        val curTop = ry + rh * (1f - remaining) * 0.45f
        val sway = sin(timeSec * 2.8f + rope.def.x * 0.02f) * 3f * scale

        drawLine(pureBlack, Offset(rx - 3f * scale, curTop), Offset(rx - 3f * scale + sway, ry + rh), strokeWidth = 5.5f * scale, cap = StrokeCap.Round)
        drawLine(pureBlack, Offset(rx + 4f * scale, curTop), Offset(rx + 4f * scale - sway, ry + rh), strokeWidth = 4.5f * scale, cap = StrokeCap.Round)
        drawCircle(pureBlack, radius = 7f * scale, center = Offset(rx, (curTop + ry + rh) * 0.5f))
        if (rope.burnProgress > 0.02f) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xEEFFCE7A), Color(0x55FF8C3B), Color.Transparent),
                    center = Offset(rx, (curTop + ry + rh) * 0.5f),
                    radius = 28f * scale
                ),
                radius = 28f * scale,
                center = Offset(rx, (curTop + ry + rh) * 0.5f)
            )
        }
    }

    private fun DrawScope.drawRezaSatchel(
        shoulderX: Float,
        shoulderY: Float,
        hipY: Float,
        facing: Float,
        scale: Float
    ) {
        // Crossbody strap from front shoulder down to hip pouch behind Reza
        val strapStart = Offset(shoulderX + facing * 4.5f * scale, shoulderY + 1f * scale)
        val pouchX = shoulderX - facing * 8.5f * scale
        val pouchY = hipY - 3f * scale
        drawLine(
            color = Color(0xFF282D38),
            start = strapStart,
            end = Offset(pouchX + facing * 2f * scale, pouchY),
            strokeWidth = 2.0f * scale,
            cap = StrokeCap.Round
        )
        // Small hip leather satchel pouch silhouette + brass buckle glint
        drawRoundRect(
            color = pureBlack,
            topLeft = Offset(pouchX - 5.5f * scale, pouchY - 4.5f * scale),
            size = Size(11f * scale, 12f * scale),
            cornerRadius = CornerRadius(3f * scale, 3f * scale)
        )
        drawRoundRect(
            color = Color(0xFF424958),
            topLeft = Offset(pouchX - 5.5f * scale, pouchY - 4.5f * scale),
            size = Size(11f * scale, 6.2f * scale),
            cornerRadius = CornerRadius(2.5f * scale, 2.5f * scale),
            style = Stroke(1.3f * scale)
        )
        drawCircle(
            color = Color(0xFF9EA6B8),
            radius = 1.3f * scale,
            center = Offset(pouchX, pouchY + 1.5f * scale)
        )
    }

    private fun DrawScope.drawFlashlightAndBeam(
        handX: Float,
        handY: Float,
        facing: Float,
        battery: Float,
        scale: Float
    ) {
        val muzzleX = handX + facing * 10f * scale
        val muzzleY = handY - 1f * scale
        val beamLen = 290f * scale * (0.65f + 0.35f * battery)
        val beamPath = Path().apply {
            moveTo(muzzleX, muzzleY - 4.5f * scale)
            lineTo(muzzleX + facing * beamLen, muzzleY - 102f * scale)
            lineTo(muzzleX + facing * beamLen, muzzleY + 102f * scale)
            lineTo(muzzleX, muzzleY + 4.5f * scale)
            close()
        }
        drawPath(
            path = beamPath,
            brush = Brush.horizontalGradient(
                colors = if (facing > 0f) {
                    listOf(Color(0x88FFF9E2), Color(0x36FFF1C4), Color.Transparent)
                } else {
                    listOf(Color.Transparent, Color(0x36FFF1C4), Color(0x88FFF9E2))
                },
                startX = if (facing > 0f) muzzleX else muzzleX - beamLen,
                endX = if (facing > 0f) muzzleX + beamLen else muzzleX
            )
        )
        // Metallic flashlight barrel + flared bezel head
        val barStart = handX - facing * 2f * scale
        drawLine(Color(0xFF20242E), Offset(barStart, handY), Offset(muzzleX, muzzleY), strokeWidth = 5.2f * scale, cap = StrokeCap.Round)
        drawLine(Color(0xFFDDE4F0), Offset(muzzleX, muzzleY - 3.6f * scale), Offset(muzzleX, muzzleY + 3.6f * scale), strokeWidth = 2.5f * scale, cap = StrokeCap.Round)
    }

    private fun DrawScope.drawLockedDoor(
        px: Float,
        py: Float,
        pw: Float,
        ph: Float,
        unlocked: Boolean,
        scale: Float
    ) {
        drawRect(pureBlack, Offset(px, py), Size(pw, ph))
        drawRect(
            color = Color(0xFF3E4554),
            topLeft = Offset(px + 3f * scale, py + 5f * scale),
            size = Size(pw - 6f * scale, ph - 10f * scale),
            style = Stroke(2.2f * scale)
        )
        // Iron crossbars & padlock keyhole emblem
        val midX = px + pw * 0.5f
        val midY = py + ph * 0.54f
        drawLine(Color(0xFF2F3440), Offset(px + 4f * scale, midY - 26f * scale), Offset(px + pw - 4f * scale, midY - 26f * scale), strokeWidth = 3f * scale)
        drawLine(Color(0xFF2F3440), Offset(px + 4f * scale, midY + 26f * scale), Offset(px + pw - 4f * scale, midY + 26f * scale), strokeWidth = 3f * scale)
        if (!unlocked) {
            drawRoundRect(
                color = Color(0xFF6B7385),
                topLeft = Offset(midX - 8f * scale, midY - 10f * scale),
                size = Size(16f * scale, 20f * scale),
                cornerRadius = CornerRadius(3f * scale, 3f * scale),
                style = Stroke(1.8f * scale)
            )
            drawCircle(Color(0xFFD5DCE8), radius = 2.8f * scale, center = Offset(midX, midY - 3f * scale))
            drawLine(Color(0xFFD5DCE8), Offset(midX, midY - 2f * scale), Offset(midX, midY + 5f * scale), strokeWidth = 2.2f * scale, cap = StrokeCap.Round)
        }
    }

    private fun DrawScope.drawWorldItem(item: RuntimeWorldItem, timeSec: Float, scale: Float) {
        val ix = item.x * scale
        val bob = sin(timeSec * 3.4f + item.x * 0.03f) * 3.5f * scale
        val iy = item.y * scale + bob
        val pulse = 1f + 0.14f * sin(timeSec * 4.5f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x88E4EAF5), Color(0x22CFD6E3), Color.Transparent),
                center = Offset(ix, iy),
                radius = 24f * scale * pulse
            ),
            radius = 24f * scale * pulse,
            center = Offset(ix, iy)
        )
        when (item.def.kind) {
            WorldItemKind.FLASHLIGHT -> {
                drawLine(pureBlack, Offset(ix - 10f * scale, iy + 2f * scale), Offset(ix + 7f * scale, iy - 4f * scale), strokeWidth = 6f * scale, cap = StrokeCap.Round)
                drawLine(Color(0xFFD8E0EE), Offset(ix + 5f * scale, iy - 8f * scale), Offset(ix + 9f * scale, iy - 1f * scale), strokeWidth = 3.2f * scale, cap = StrokeCap.Round)
            }
            WorldItemKind.KEY -> {
                drawCircle(Color(0xFFDDE3EF), radius = 5.2f * scale, center = Offset(ix - 7f * scale, iy), style = Stroke(2.2f * scale))
                drawLine(Color(0xFFDDE3EF), Offset(ix - 2f * scale, iy), Offset(ix + 10f * scale, iy), strokeWidth = 2.4f * scale, cap = StrokeCap.Round)
                drawLine(Color(0xFFDDE3EF), Offset(ix + 6f * scale, iy), Offset(ix + 6f * scale, iy + 4.5f * scale), strokeWidth = 2.2f * scale)
                drawLine(Color(0xFFDDE3EF), Offset(ix + 9.5f * scale, iy), Offset(ix + 9.5f * scale, iy + 4.5f * scale), strokeWidth = 2.2f * scale)
            }
            WorldItemKind.DECOY_STONE -> {
                val rock = Path().apply {
                    moveTo(ix - 7f * scale, iy + 3f * scale)
                    lineTo(ix - 5f * scale, iy - 5f * scale)
                    lineTo(ix + 3f * scale, iy - 6f * scale)
                    lineTo(ix + 8f * scale, iy + 1f * scale)
                    lineTo(ix + 2f * scale, iy + 5f * scale)
                    close()
                }
                drawPath(rock, pureBlack)
                drawPath(rock, Color(0xFFB4BDCE), style = Stroke(1.4f * scale))
            }
        }
    }

    private fun DrawScope.drawDarknessOverlay(
        cx: Float,
        cy: Float,
        candleLit: Boolean,
        flashlightOn: Boolean,
        flashlightBattery: Float,
        facing: Int,
        fx: Float,
        fy: Float,
        darknessAlpha: Float,
        lightningFlash: Float,
        timeSec: Float,
        scale: Float
    ) {
        val effectiveAlpha = (darknessAlpha * (1f - lightningFlash * 0.8f)).coerceIn(0f, 0.78f)
        if (effectiveAlpha <= 0.02f) return
        val flicker = 1f + 0.06f * sin(timeSec * 14f)
        val clearRadius = if (candleLit) 225f * scale * flicker else 68f * scale

        drawIntoCanvas { canvas ->
            canvas.saveLayer(Rect(0f, 0f, size.width, size.height), Paint())
            drawRect(Color.Black.copy(alpha = effectiveAlpha))
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color.Black,
                        0.42f to Color.Black.copy(alpha = 0.78f),
                        1.0f to Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = clearRadius
                ),
                radius = clearRadius,
                center = Offset(cx, cy),
                blendMode = BlendMode.DstOut
            )
            if (flashlightOn && flashlightBattery > 0.02f) {
                val beamLen = 305f * scale * (0.65f + 0.35f * flashlightBattery)
                val f = facing.toFloat()
                val beamPath = Path().apply {
                    moveTo(fx, fy - 7f * scale)
                    lineTo(fx + f * beamLen, fy - 118f * scale)
                    lineTo(fx + f * beamLen, fy + 118f * scale)
                    lineTo(fx, fy + 7f * scale)
                    close()
                }
                drawPath(
                    path = beamPath,
                    brush = Brush.horizontalGradient(
                        colors = if (f > 0f) {
                            listOf(Color.Black, Color.Black.copy(alpha = 0.86f), Color.Transparent)
                        } else {
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.86f), Color.Black)
                        },
                        startX = if (f > 0f) fx else fx - beamLen,
                        endX = if (f > 0f) fx + beamLen else fx
                    ),
                    blendMode = BlendMode.DstOut
                )
            }
            canvas.restore()
        }
    }

    private fun DrawScope.drawCheckpointLantern(x: Float, y: Float, lit: Boolean, timeSec: Float, scale: Float) {
        drawLine(pureBlack, Offset(x, y), Offset(x, y - 52f * scale), strokeWidth = 3f * scale)
        if (lit) {
            val pulse = 1f + 0.12f * sin(timeSec * 8f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xAAFFFFFF), Color(0x22FFFFFF), Color.Transparent),
                    center = Offset(x, y - 54f * scale),
                    radius = 36f * scale * pulse
                ),
                radius = 36f * scale * pulse,
                center = Offset(x, y - 54f * scale)
            )
        }
        drawCircle(if (lit) Color.White else Color(0xFF454954), radius = 3.5f * scale, center = Offset(x, y - 54f * scale))
    }

    private fun DrawScope.drawExitPortal(x: Float, y: Float, timeSec: Float, scale: Float) {
        val pulse = 0.85f + 0.15f * sin(timeSec * 3.2f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xCCFFFFFF), Color(0x44CFD5DF), Color.Transparent),
                center = Offset(x, y),
                radius = 95f * scale * pulse
            ),
            radius = 95f * scale * pulse,
            center = Offset(x, y)
        )
        drawOval(
            color = pureBlack,
            topLeft = Offset(x - 28f * scale, y - 60f * scale),
            size = Size(56f * scale, 118f * scale),
            style = Stroke(6f * scale)
        )
    }

    private fun DrawScope.drawWeather(
        engine: GameEngine,
        level: LevelDef,
        quality: GraphicsQuality,
        scale: Float,
        w: Float,
        h: Float
    ) {
        val timeSec = engine.timeSec
        val count = quality.particleCount
        when (level.weatherKind) {
            WeatherKind.LASHING_RAIN -> {
                // Dark shimmering marsh reflection sheet at bottom edge + expanding water ripples
                val rippleTint = if (level.moonKind == MoonKind.BLOOD_MOON) Color(0x38D4404A) else Color(0x36CDD7E6)
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color(0x55090B0E), Color(0xAA050608)),
                        startY = h * 0.82f,
                        endY = h
                    )
                )

                val rainDrops = (count * 2.4f).toInt().coerceAtLeast(36)
                val windTilt = -0.26f
                for (i in 0 until rainDrops) {
                    val speed = 640f + (i % 5) * 95f
                    val seed = i * 97.3f
                    val dropLen = 18f + (i % 4) * 7f
                    val ry = (seed * 5.7f + timeSec * speed) % (h + 60f) - 30f
                    val rx = ((seed * 3.1f - timeSec * speed * 0.26f) % (w + 80f) + (w + 80f)) % (w + 80f) - 40f
                    val alpha = if (i % 3 == 0) 0.34f else 0.16f
                    drawLine(
                        color = Color(0xFFDCE4F0).copy(alpha = alpha),
                        start = Offset(rx, ry),
                        end = Offset(rx + dropLen * windTilt, ry + dropLen),
                        strokeWidth = if (i % 3 == 0) 1.5f else 1.0f,
                        cap = StrokeCap.Round
                    )
                }

                // Surface raindrop splashes & ripples on visible platforms
                val splashCount = (count / 3).coerceIn(6, 18)
                for (plat in engine.platforms) {
                    if (plat.fallen || plat.def.kind == PlatformKind.GATE_DOOR || plat.def.kind == PlatformKind.LOCKED_DOOR) continue
                    val sx0 = (plat.x - engine.cameraX) * scale
                    val sx1 = sx0 + plat.def.width * scale
                    val sy = (plat.y - engine.cameraY) * scale
                    if (sx1 < 0f || sx0 > w || sy < 0f || sy > h) continue
                    val span = (sx1 - sx0).coerceAtLeast(24f)
                    val localSplashes = max(2, (splashCount * (span / w)).toInt())
                    for (s in 0 until localSplashes) {
                        val phase = ((timeSec * 3.4f + s * 0.37f + plat.def.x * 0.01f) % 1f)
                        val px = sx0 + (((s * 173f + plat.def.x * 0.7f + (timeSec * 3.4f).toInt() * 41f) % span))
                        if (px !in 0f..w) continue
                        val rippleW = (4f + phase * 18f) * scale
                        val alpha = (1f - phase) * 0.42f
                        drawOval(
                            color = rippleTint.copy(alpha = alpha),
                            topLeft = Offset(px - rippleW * 0.5f, sy - 1.5f * scale),
                            size = Size(rippleW, 3.2f * scale),
                            style = Stroke(1.1f)
                        )
                        if (phase < 0.45f) {
                            val popH = (1f - phase / 0.45f) * 6f * scale
                            drawLine(Color(0xFFDDE5F2).copy(alpha = alpha), Offset(px, sy), Offset(px - 3f * scale, sy - popH), strokeWidth = 1.1f)
                            drawLine(Color(0xFFDDE5F2).copy(alpha = alpha), Offset(px, sy), Offset(px + 3f * scale, sy - popH), strokeWidth = 1.1f)
                        }
                    }
                }
            }
            WeatherKind.ASH_STORM -> {
                // Swirling white ash snowstorm + rising ember sparks
                val flakes = (count * 1.6f).toInt().coerceAtLeast(28)
                for (i in 0 until flakes) {
                    val seed = i * 137.5f
                    val speedX = 48f + (i % 5) * 14f
                    val speedY = if (i % 6 == 0) -34f else 28f + (i % 4) * 10f
                    val px = ((seed + timeSec * speedX + sin(timeSec * 1.4f + i) * 18f) % (w + 40f)) - 20f
                    val py = (((seed * 3.1f + timeSec * speedY) % h) + h) % h
                    val isEmber = i % 9 == 0
                    val color = if (isEmber) Color(0xFFFFB673) else Color.White
                    val alpha = if (isEmber) 0.46f else 0.22f + (i % 4) * 0.08f
                    drawCircle(color.copy(alpha = alpha), radius = 1.3f + (i % 3) * 0.9f, center = Offset(px, py))
                }
            }
            WeatherKind.FOREST_MIST_LEAVES -> {
                // Soft dust motes + occasional wind-tossed leaf silhouettes
                for (i in 0 until count) {
                    val seed = i * 137.5f
                    val px = ((seed + timeSec * (22f + (i % 5) * 7f)) % (w + 40f)) - 20f
                    val py = (((seed * 3.1f + timeSec * 14f + sin(timeSec * 2f + i) * 10f) % h) + h) % h
                    if (i % 5 == 0) {
                        val rot = timeSec * 2.5f + i
                        val lx = cos(rot) * 4.5f
                        val ly = sin(rot) * 2.4f
                        drawLine(
                            color = Color(0xFF14171D).copy(alpha = 0.55f),
                            start = Offset(px - lx, py - ly),
                            end = Offset(px + lx, py + ly),
                            strokeWidth = 2.6f,
                            cap = StrokeCap.Round
                        )
                    } else {
                        val alpha = 0.14f + (i % 4) * 0.07f
                        drawCircle(Color.White.copy(alpha = alpha), radius = 1.1f + (i % 3) * 0.7f, center = Offset(px, py))
                    }
                }
            }
            WeatherKind.FOUNDRY_SOOT -> {
                // Rising warm furnace sparks & soot flecks
                for (i in 0 until count) {
                    val seed = i * 137.5f
                    val px = ((seed + sin(timeSec * 1.2f + i) * 20f) % (w + 40f) + (w + 40f)) % (w + 40f) - 20f
                    val py = (((seed * 3.1f - timeSec * (22f + (i % 4) * 8f)) % h) + h) % h
                    val isSpark = i % 7 == 0
                    val color = if (isSpark) Color(0xFFFFC580) else Color(0xFFD2D8E2)
                    val alpha = if (isSpark) 0.42f else 0.14f + (i % 3) * 0.06f
                    drawCircle(color.copy(alpha = alpha), radius = 1.1f + (i % 3) * 0.7f, center = Offset(px, py))
                }
            }
            WeatherKind.NONE -> {}
        }
    }

    private fun DrawScope.drawFilmGrain(timeSec: Float, w: Float, h: Float) {
        val frameSeed = (timeSec * 24f).toInt()
        for (i in 0 until 40) {
            val gx = ((frameSeed * 73 + i * 197) % w.toInt().coerceAtLeast(1)).toFloat()
            val gy = ((frameSeed * 41 + i * 313) % h.toInt().coerceAtLeast(1)).toFloat()
            drawCircle(Color.White.copy(alpha = 0.05f), radius = 1.1f, center = Offset(gx, gy))
        }
    }

    private fun DrawScope.drawVignetteAndDanger(
        dangerLevel: Float,
        dead: Boolean,
        deathTimer: Float,
        completed: Boolean,
        clearTimer: Float,
        timeSec: Float,
        w: Float,
        h: Float
    ) {
        // Pure monochrome LIMBO dark vignette (never turns red near danger!)
        val pulse = dangerLevel * (0.5f + 0.5f * sin(timeSec * (4.5f + dangerLevel * 6.5f)))
        val edgeAlpha = (0.76f + pulse * 0.14f).coerceIn(0f, 0.92f)

        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color.Transparent, Color.Transparent, Color.Black.copy(alpha = edgeAlpha)),
                center = Offset(w * 0.5f, h * 0.5f),
                radius = maxOf(w, h) * 0.68f
            )
        )

        if (dead) {
            val fade = if (deathTimer < 0.48f) {
                ((0.48f - deathTimer) / 0.48f * 0.85f).coerceIn(0f, 0.85f)
            } else 0f
            if (fade > 0.01f) {
                drawRect(Color.Black.copy(alpha = fade))
            }
        }
        if (completed) {
            val whiteOut = (clearTimer / 1.1f).coerceIn(0f, 1f)
            drawRect(Color.White.copy(alpha = whiteOut * 0.85f))
        }
    }
}

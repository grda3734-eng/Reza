package com.example.game

import com.example.audio.HapticManager
import com.example.audio.HorrorAudioEngine
import com.example.audio.NearbyMobAudioType
import com.example.audio.SfxType
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

data class InputState(
    val left: Boolean = false,
    val right: Boolean = false,
    val jumpHeld: Boolean = false,
    val jumpJustPressed: Boolean = false,
    val grabHeld: Boolean = false,
    val crouchHeld: Boolean = false,
    val candleTogglePressed: Boolean = false,
    val flashlightTogglePressed: Boolean = false
)

data class PlayerState(
    var x: Float,
    var y: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    val width: Float = 28f,
    var height: Float = 68f,
    var facing: Int = 1,
    var grounded: Boolean = false,
    var coyoteTimer: Float = 0f,
    var jumpBufferTimer: Float = 0f,
    var walkCycle: Float = 0f,
    var stepAccumulator: Float = 0f,
    var pushingCrateId: String? = null,
    var attachedRopeId: String? = null,
    var ropeCoolDown: Float = 0f,
    var blinkTimer: Float = 2.5f,
    var isCrouching: Boolean = false,
    var slideTimer: Float = 0f,
    val canUseCandle: Boolean = false,
    var candleLit: Boolean = false,
    var nearCrateReach: Float = 0f,
    var nearCrateSide: Int = 0,
    var attachedRopeAngle: Float = 0f,
    var walkBlend: Float = 0f,
    var hasFlashlight: Boolean = false,
    var flashlightOn: Boolean = false,
    var flashlightBattery: Float = 1f
)

data class RuntimePlatform(
    val def: PlatformDef,
    var x: Float = def.x,
    var y: Float = def.y,
    var prevX: Float = def.x,
    var prevY: Float = def.y,
    var crumbleTimer: Float = -1f,
    var respawnTimer: Float = 0f,
    var fallen: Boolean = false,
    var openAmount: Float = if (def.startsOpen) 1f else 0f,
    var unlocked: Boolean = false
)

data class RuntimeCrate(
    val def: CrateDef,
    var x: Float = def.x,
    var y: Float = def.y,
    var vx: Float = 0f,
    var vy: Float = 0f
)

data class RuntimeTrap(
    val def: TrapDef,
    var triggered: Boolean = false,
    var snapTimer: Float = 0f,
    var stateProgress: Float = 0f,
    var cycleTimer: Float = 0f,
    var didHitPlayer: Boolean = false
)

data class RuntimeRope(
    val def: RopeDef,
    var angle: Float = 0.25f,
    var angularVel: Float = 0f
)

data class RuntimeBurnableRope(
    val def: BurnableRopeDef,
    var burnProgress: Float = 0f,
    var burned: Boolean = false,
    var burnSfxPlayed: Boolean = false
)

data class RuntimeMob(
    val def: MobDef,
    var x: Float = def.startX,
    var y: Float = def.y,
    var dir: Int = 1,
    var animPhase: Float = 0f,
    var alerted: Boolean = false,
    var shriekCooldown: Float = 0f,
    var growlCooldown: Float = 0f,
    var alive: Boolean = true,
    var woken: Boolean = def.kind != MobKind.COLOSSUS,
    var burnProgress: Float = 0f,
    val homeY: Float = def.y
)

enum class DeathCause {
    BEAR_TRAP,
    SPIKE_PIT,
    SAW_BLADE,
    PENDULUM_SCYTHE,
    EMBER_STREAM,
    CAGE_SPEAR,
    CRUSHER,
    SNARE,
    WEAVER,
    HOUND,
    WATCHER,
    COLOSSUS,
    BAT,
    FALL
}

data class SatchelItem(
    val id: String,
    val kind: WorldItemKind,
    val name: String,
    val description: String,
    val keyId: String? = null
)

data class RuntimeWorldItem(
    val def: WorldItemDef,
    var x: Float = def.x,
    var y: Float = def.y,
    var collected: Boolean = false,
    var pickupCooldown: Float = 0f
)

data class RuntimeThrownStone(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var life: Float = 2.6f,
    var settled: Boolean = false
)

enum class ParticleKind {
    DARK_SHARD,
    BRIGHT_DUST,
    BLOOD,
    BLOOD_SPLASH,
    EMBER_SPARK
}

data class BloodPuddle(
    val x: Float,
    val y: Float,
    var width: Float,
    val maxWidth: Float
)

data class Particle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var life: Float,
    var maxLife: Float,
    var size: Float,
    val isBright: Boolean = false,
    val kind: ParticleKind = if (isBright) ParticleKind.BRIGHT_DUST else ParticleKind.DARK_SHARD
)

class GameEngine(
    private val level: LevelDef,
    private val audioEngine: HorrorAudioEngine,
    private val hapticManager: HapticManager? = null,
    initialShardCollected: Boolean = false
) {
    val player = PlayerState(
        x = level.spawnX,
        y = level.spawnY,
        canUseCandle = level.chapter >= 4,
        candleLit = level.chapter >= 4
    )
    val platforms = level.platforms.map { RuntimePlatform(it) }
    val crates = level.crates.map { RuntimeCrate(it) }
    val traps = level.traps.map { RuntimeTrap(it) }
    val ropes = level.ropes.map { RuntimeRope(it) }
    val burnableRopes = level.burnableRopes.map { RuntimeBurnableRope(it) }
    val mobs = level.mobs.map { RuntimeMob(it) }
    val worldItems = level.items.map { RuntimeWorldItem(it) }.toMutableList()
    val thrownStones = mutableListOf<RuntimeThrownStone>()
    val satchel = mutableListOf<SatchelItem>()
    val particles = mutableListOf<Particle>()
    val bloodPuddles = mutableListOf<BloodPuddle>()

    var satchelVersion: Int = 0
    var statusPrompt: String? = null
    var statusPromptTimer: Float = 0f
    private var lockRattleCooldown: Float = 0f

    var checkpointX: Float = level.spawnX
    var checkpointY: Float = level.spawnY
    var activeCheckpointIdx: Int = -1

    var timeSec: Float = 0f
    var elapsedChapterMs: Long = 0L
    var chapterDeaths: Int = 0
    var dead: Boolean = false
    var deathTimer: Float = 0f
    var deathDuration: Float = 1.65f
    var deathTimeElapsed: Float = 0f
    var deathCause: DeathCause = DeathCause.FALL
    var deathOriginX: Float = 0f
    var deathOriginY: Float = 0f
    var deathImpactDir: Int = 1
    private var deathGroundY: Float = 500f
    private var bloodFountainTimer: Float = 0f
    private var bloodSfxTimer: Float = 0f

    var completed: Boolean = false
    var clearTimer: Float = 0f
    var cameraX: Float = 0f
    var cameraY: Float = 0f
    var shakeTrauma: Float = 0f
    var dangerLevel: Float = 0f
    var lightningFlash: Float = 0f
    var shardCollectedThisRun: Boolean = initialShardCollected

    var onDeathCallback: ((Int) -> Unit)? = null
    var onCompletedCallback: ((Long, Int) -> Unit)? = null
    var onShardCollectedCallback: ((MemoryShardDef) -> Unit)? = null

    private val gravity = 1450f
    private val jumpVelocity = -595f
    private val runSpeed = 245f
    private val standHeight = 68f
    private val crouchHeight = 38f

    private var prevCrouchHeld = false
    private var nextLightningTimer = if (level.hasLightning) 4.2f else 999f
    private var heartbeatHapticTimer = 0f

    init {
        if (level.chapter >= 5 && level.items.none { it.kind == WorldItemKind.FLASHLIGHT }) {
            satchel.add(
                SatchelItem(
                    id = "flashlight_std",
                    kind = WorldItemKind.FLASHLIGHT,
                    name = "Brass Flashlight",
                    description = "Cuts deep darkness and turns Red-Eyed Bats into ash."
                )
            )
            player.hasFlashlight = true
            satchelVersion++
        }
    }

    private fun showPrompt(message: String, duration: Float = 3.2f) {
        statusPrompt = message
        statusPromptTimer = duration
    }

    fun toggleFlashlight() {
        if (!player.hasFlashlight) {
            showPrompt("Find the Flashlight first to store it in your satchel.")
            return
        }
        if (!player.flashlightOn && player.flashlightBattery <= 0.06f) {
            audioEngine.playSfx(SfxType.LOCK_RATTLE)
            showPrompt("Flashlight battery low — let it recharge.")
            return
        }
        player.flashlightOn = !player.flashlightOn
        audioEngine.playSfx(SfxType.FLASHLIGHT_CLICK)
    }

    fun useSatchelItem(itemId: String) {
        val item = satchel.firstOrNull { it.id == itemId } ?: return
        when (item.kind) {
            WorldItemKind.FLASHLIGHT -> toggleFlashlight()
            WorldItemKind.KEY -> {
                val px = player.x + player.width * 0.5f
                val door = platforms.firstOrNull { plat ->
                    plat.def.kind == PlatformKind.LOCKED_DOOR &&
                        !plat.unlocked &&
                        abs(px - (plat.x + plat.def.width * 0.5f)) < 115f &&
                        (plat.def.requiredKeyId == null || plat.def.requiredKeyId == item.keyId)
                }
                if (door != null) {
                    door.unlocked = true
                    satchel.removeAll { it.id == itemId }
                    satchelVersion++
                    audioEngine.playSfx(SfxType.LOCK_OPEN)
                    audioEngine.playSfx(SfxType.GATE_OPEN)
                    shakeTrauma = max(shakeTrauma, 0.25f)
                    spawnDustBurst(door.x + door.def.width * 0.5f, door.y + door.def.height * 0.5f, count = 10, upward = true)
                    showPrompt("Unlocked iron door with ${item.name}!")
                } else {
                    audioEngine.playSfx(SfxType.LOCK_RATTLE)
                    showPrompt("Stand near the locked iron door to use ${item.name}.")
                }
            }
            WorldItemKind.DECOY_STONE -> {
                satchel.removeAll { it.id == itemId }
                satchelVersion++
                thrownStones.add(
                    RuntimeThrownStone(
                        x = player.x + player.width * 0.5f + player.facing * 16f,
                        y = player.y + (if (player.isCrouching) 12f else 24f),
                        vx = player.facing * 320f,
                        vy = -210f
                    )
                )
                audioEngine.playSfx(SfxType.STONE_TOSS)
                showPrompt("Tossed ${item.name} ahead!")
            }
        }
    }

    fun dropSatchelItem(itemId: String) {
        val idx = satchel.indexOfFirst { it.id == itemId }
        if (idx < 0) return
        val item = satchel.removeAt(idx)
        satchelVersion++
        if (item.kind == WorldItemKind.FLASHLIGHT && satchel.none { it.kind == WorldItemKind.FLASHLIGHT }) {
            player.hasFlashlight = false
            player.flashlightOn = false
        }
        val candidateX = (player.x + player.width * 0.5f + player.facing * 26f).coerceIn(16f, level.worldWidth - 20f)
        val groundAhead = findGroundBelow(candidateX, player.y + player.height)
        val dropX = if (groundAhead > 680f) (player.x + player.width * 0.5f).coerceIn(16f, level.worldWidth - 20f) else candidateX
        val dropGround = findGroundBelow(dropX, player.y + player.height)
        val dropY = (if (dropGround <= 680f) dropGround - 16f else player.y + player.height - 16f)
        worldItems.add(
            RuntimeWorldItem(
                def = WorldItemDef(
                    id = item.id,
                    kind = item.kind,
                    x = dropX,
                    y = dropY,
                    name = item.name,
                    description = item.description,
                    keyId = item.keyId
                ),
                x = dropX,
                y = dropY,
                collected = false,
                pickupCooldown = 1.6f
            )
        )
        audioEngine.playSfx(SfxType.SLIDE_DUST)
        showPrompt("Took ${item.name} out of satchel.")
    }

    fun step(dtRaw: Float, input: InputState, viewportW: Float, viewportH: Float) {
        val dt = dtRaw.coerceIn(0.001f, 0.045f)
        timeSec += dt
        if (!dead && !completed) {
            elapsedChapterMs += (dt * 1000f).toLong()
        }

        // Update particles (with liquid gravity & ground splash for blood fountains)
        var pIdx = particles.size - 1
        while (pIdx >= 0) {
            val p = particles[pIdx]
            p.x += p.vx * dt
            p.y += p.vy * dt
            val pGrav = when (p.kind) {
                ParticleKind.BLOOD -> 980f
                ParticleKind.BLOOD_SPLASH -> 680f
                ParticleKind.EMBER_SPARK -> -90f
                ParticleKind.BRIGHT_DUST -> 160f
                ParticleKind.DARK_SHARD -> 420f
            }
            p.vy += pGrav * dt
            if (p.kind == ParticleKind.BLOOD && dead && deathCause != DeathCause.FALL && p.y >= deathGroundY && p.vy > 0f) {
                addBloodPuddle(p.x, deathGroundY)
                particles.removeAt(pIdx)
                pIdx--
                continue
            }
            p.life -= dt
            if (p.life <= 0f) particles.removeAt(pIdx)
            pIdx--
        }

        for (puddle in bloodPuddles) {
            if (puddle.width < puddle.maxWidth) {
                puddle.width = (puddle.width + dt * 28f).coerceAtMost(puddle.maxWidth)
            }
        }

        shakeTrauma = (shakeTrauma - dt * 1.9f).coerceAtLeast(0f)

        // Periodic storm lightning
        if (level.hasLightning) {
            lightningFlash = (lightningFlash - dt * 2.4f).coerceAtLeast(0f)
            nextLightningTimer -= dt
            if (nextLightningTimer <= 0f && !dead && !completed) {
                lightningFlash = 1f
                audioEngine.playSfx(SfxType.THUNDER)
                nextLightningTimer = 7.5f + ((timeSec * 3.1f) % 6.5f)
            }
        }

        if (completed) {
            clearTimer += dt
            audioEngine.dangerLevel = 0f
            audioEngine.isPushingCrate = false
            audioEngine.sawProximity = 0f
            return
        }

        if (dead) {
            updateDeadSequence(dt)
            return
        }

        if (statusPromptTimer > 0f) {
            statusPromptTimer -= dt
            if (statusPromptTimer <= 0f) {
                statusPrompt = null
            }
        }
        if (lockRattleCooldown > 0f) lockRattleCooldown -= dt

        if (input.candleTogglePressed && player.canUseCandle) {
            player.candleLit = !player.candleLit
            audioEngine.playSfx(if (player.candleLit) SfxType.CANDLE_IGNITE else SfxType.SLIDE_DUST)
        }
        if (input.flashlightTogglePressed) {
            toggleFlashlight()
        }
        if (player.flashlightOn) {
            player.flashlightBattery = (player.flashlightBattery - dt * 0.045f).coerceAtLeast(0f)
            if (player.flashlightBattery <= 0f) {
                player.flashlightOn = false
                audioEngine.playSfx(SfxType.FLASHLIGHT_CLICK)
                showPrompt("Flashlight battery drained — recharging...")
            }
        } else {
            player.flashlightBattery = (player.flashlightBattery + dt * 0.14f).coerceAtMost(1f)
        }

        updatePlatforms(dt)
        updateBurnableRopes(dt)
        updatePressurePlatesAndGates(dt)
        updateLockedDoors(dt)
        updateRopes(dt)
        updatePlayer(dt, input)
        updateCrates(dt)
        updateWorldItems(dt)
        updateThrownStones(dt)
        updateTraps(dt)
        updateMobs(dt)
        checkMemoryShard()
        checkCheckpointsAndGoal()
        updateAudioAndDanger(dt)

        // Smooth camera tracking
        val targetCamX = (player.x + player.facing * 90f - viewportW * 0.42f)
            .coerceIn(0f, max(0f, level.worldWidth - viewportW))
        val targetCamY = (player.y - viewportH * 0.58f).coerceIn(-120f, 110f)
        cameraX += (targetCamX - cameraX) * min(1f, dt * 6.5f)
        cameraY += (targetCamY - cameraY) * min(1f, dt * 5.0f)
    }

    private fun updatePlatforms(dt: Float) {
        for (plat in platforms) {
            plat.prevX = plat.x
            plat.prevY = plat.y
            when (plat.def.kind) {
                PlatformKind.MOVING_RAFT -> {
                    val wave = sin(timeSec * plat.def.moveSpeed)
                    plat.x = plat.def.x + wave * plat.def.moveRangeX
                    plat.y = plat.def.y + wave * plat.def.moveRangeY
                }
                PlatformKind.CRUMBLING -> {
                    if (plat.fallen) {
                        plat.respawnTimer -= dt
                        if (plat.respawnTimer <= 0f) {
                            plat.fallen = false
                            plat.crumbleTimer = -1f
                        }
                    } else if (plat.crumbleTimer >= 0f) {
                        plat.crumbleTimer -= dt
                        if (plat.crumbleTimer <= 0f) {
                            plat.fallen = true
                            plat.respawnTimer = 3.2f
                            shakeTrauma = max(shakeTrauma, 0.22f)
                            audioEngine.playSfx(SfxType.LAND)
                        }
                    }
                }
                else -> {}
            }
        }
    }

    private fun updateBurnableRopes(dt: Float) {
        val px = player.x + player.width * 0.5f
        val py = player.y + player.height * 0.5f
        for (rope in burnableRopes) {
            if (rope.burned) continue
            val nearHoriz = abs(px - rope.def.x) < 58f
            val nearVert = py >= rope.def.y - 24f && py <= rope.def.y + rope.def.height + 24f
            if (player.candleLit && nearHoriz && nearVert) {
                if (!rope.burnSfxPlayed) {
                    rope.burnSfxPlayed = true
                    audioEngine.playSfx(SfxType.ROPE_BURN)
                }
                rope.burnProgress += dt * 1.55f
                if (particles.size < 120) {
                    particles.add(
                        Particle(
                            x = rope.def.x + ((timeSec * 41f) % 10f) - 5f,
                            y = rope.def.y + rope.def.height * (0.25f + (rope.burnProgress * 0.5f)),
                            vx = ((timeSec * 67f) % 60f) - 30f,
                            vy = -90f,
                            life = 0.35f,
                            maxLife = 0.35f,
                            size = 3.2f,
                            isBright = true
                        )
                    )
                }
                if (rope.burnProgress >= 1f) {
                    rope.burned = true
                    audioEngine.playSfx(SfxType.GATE_OPEN)
                    shakeTrauma = max(shakeTrauma, 0.16f)
                    spawnDustBurst(rope.def.x, rope.def.y + rope.def.height * 0.6f, count = 10, upward = true)
                }
            }
        }
    }

    private fun updatePressurePlatesAndGates(dt: Float) {
        val activeGateIds = mutableSetOf<String>()
        for (plate in level.plates) {
            val pLeft = plate.x
            val pRight = plate.x + plate.width
            val pTop = plate.y - 12f
            val pBot = plate.y + 16f

            val playerOn = player.x + player.width > pLeft && player.x < pRight &&
                player.y + player.height >= pTop && player.y + player.height <= pBot + 14f
            val crateOn = crates.any { c ->
                c.x + c.def.size > pLeft && c.x < pRight &&
                    c.y + c.def.size >= pTop && c.y + c.def.size <= pBot + 14f
            }
            if (playerOn || crateOn) {
                activeGateIds.add(plate.targetGateId)
            }
        }

        for (rope in burnableRopes) {
            if (rope.burned && rope.def.targetGateId != null) {
                activeGateIds.add(rope.def.targetGateId)
            }
        }

        for (plat in platforms) {
            if (plat.def.kind == PlatformKind.GATE_DOOR) {
                val shouldOpen = activeGateIds.contains(plat.def.id)
                val target = if (shouldOpen) 1f else 0f
                val prev = plat.openAmount
                plat.openAmount += (target - plat.openAmount) * min(1f, dt * 4.5f)
                if (prev < 0.1f && plat.openAmount >= 0.1f) {
                    audioEngine.playSfx(SfxType.GATE_OPEN)
                    shakeTrauma = max(shakeTrauma, 0.18f)
                }
                plat.y = plat.def.y - plat.openAmount * (plat.def.height - 8f)
            }
        }
    }

    private fun updateRopes(dt: Float) {
        for (rope in ropes) {
            val gravAcc = -(9.8f * 4.2f / max(60f, rope.def.length)) * sin(rope.angle)
            rope.angularVel += gravAcc * dt * 60f
            rope.angularVel *= 0.992f
            rope.angle += rope.angularVel * dt
        }
    }

    private fun hasHeadroomToStand(): Boolean {
        val diff = standHeight - crouchHeight
        val testY = player.y - diff
        for (plat in platforms) {
            if (plat.fallen) continue
            if (plat.def.kind == PlatformKind.GATE_DOOR || plat.def.kind == PlatformKind.LOCKED_DOOR) {
                if (plat.openAmount > 0.72f) continue
            }
            if (overlaps(player.x + 2f, testY, player.width - 4f, diff, plat.x, plat.y, plat.def.width, plat.def.height)) {
                return false
            }
        }
        return true
    }

    private fun updatePlayer(dt: Float, input: InputState) {
        player.blinkTimer -= dt
        if (player.blinkTimer < -0.14f) player.blinkTimer = 2.2f + (timeSec % 2.4f)
        if (player.ropeCoolDown > 0f) player.ropeCoolDown -= dt
        if (player.slideTimer > 0f) player.slideTimer = (player.slideTimer - dt).coerceAtLeast(0f)

        if (input.jumpJustPressed) {
            player.jumpBufferTimer = 0.12f
        } else {
            player.jumpBufferTimer = (player.jumpBufferTimer - dt).coerceAtLeast(0f)
        }

        // Rope swinging state
        val ropeId = player.attachedRopeId
        if (ropeId != null) {
            if (player.isCrouching) {
                player.isCrouching = false
                player.height = standHeight
            }
            val rope = ropes.firstOrNull { it.def.id == ropeId }
            if (rope != null) {
                val pump = if (input.right) 1.6f else if (input.left) -1.6f else 0f
                rope.angularVel += pump * dt
                val tipX = rope.def.anchorX + sin(rope.angle) * rope.def.length
                val tipY = rope.def.anchorY + cos(rope.angle) * rope.def.length
                player.x = tipX - player.width * 0.5f
                player.y = tipY - 12f
                player.vx = cos(rope.angle) * rope.angularVel * rope.def.length
                player.vy = -sin(rope.angle) * rope.angularVel * rope.def.length
                player.attachedRopeAngle = rope.angle
                player.nearCrateReach = 0f
                if (input.right) player.facing = 1 else if (input.left) player.facing = -1

                if (player.jumpBufferTimer > 0f) {
                    player.attachedRopeId = null
                    player.ropeCoolDown = 0.35f
                    player.jumpBufferTimer = 0f
                    player.vy = jumpVelocity * 0.92f
                    player.vx = player.vx.coerceIn(-310f, 310f) + player.facing * 85f
                    audioEngine.playSfx(SfxType.JUMP)
                }
                prevCrouchHeld = input.crouchHeld
                return
            } else {
                player.attachedRopeId = null
            }
        }

        // Check rope grab
        if (player.ropeCoolDown <= 0f && !player.grounded) {
            val px = player.x + player.width * 0.5f
            val py = player.y + player.height * 0.3f
            for (rope in ropes) {
                val tipX = rope.def.anchorX + sin(rope.angle) * rope.def.length
                val tipY = rope.def.anchorY + cos(rope.angle) * rope.def.length
                if (hypot(px - tipX, py - tipY) < 42f) {
                    player.attachedRopeId = rope.def.id
                    rope.angularVel += (player.vx / max(80f, rope.def.length)) * 0.5f
                    prevCrouchHeld = input.crouchHeld
                    return
                }
            }
        }

        // Crouch & Slide handling
        val wantsCrouch = input.crouchHeld && player.grounded && player.pushingCrateId == null
        if (wantsCrouch) {
            if (!player.isCrouching) {
                player.isCrouching = true
                player.height = crouchHeight
                player.y += (standHeight - crouchHeight)
                if (!prevCrouchHeld && abs(player.vx) > 155f) {
                    player.slideTimer = 0.36f
                    player.vx = player.facing * 335f
                    audioEngine.playSfx(SfxType.SLIDE_DUST)
                    spawnDustBurst(player.x + player.width * 0.5f, player.y + player.height, count = 6, upward = false)
                }
            }
        } else if (player.isCrouching) {
            if (hasHeadroomToStand()) {
                player.isCrouching = false
                player.y -= (standHeight - crouchHeight)
                player.height = standHeight
                player.slideTimer = 0f
            }
        }
        prevCrouchHeld = input.crouchHeld

        val moveDir = (if (input.right) 1 else 0) - (if (input.left) 1 else 0)
        if (moveDir != 0 && player.slideTimer <= 0f) player.facing = moveDir

        if (player.slideTimer > 0f) {
            player.vx *= (1f - min(0.8f, dt * 2.2f))
            if (particles.size < 120 && ((timeSec * 60f).toInt() % 3 == 0)) {
                spawnDustBurst(player.x + player.width * 0.5f, player.y + player.height, count = 1, upward = false)
            }
        } else {
            val speedFactor = when {
                player.pushingCrateId != null -> 0.60f
                player.isCrouching -> 0.50f
                else -> 1f
            }
            val targetSpeed = moveDir * runSpeed * speedFactor
            val accel = if (player.grounded) 18f else 10f
            player.vx += (targetSpeed - player.vx) * min(1f, dt * accel)
        }

        if (player.grounded) {
            player.coyoteTimer = 0.10f
        } else {
            player.coyoteTimer = (player.coyoteTimer - dt).coerceAtLeast(0f)
        }

        if (player.jumpBufferTimer > 0f && player.coyoteTimer > 0f) {
            val canJump = !player.isCrouching || hasHeadroomToStand()
            if (canJump) {
                if (player.isCrouching) {
                    player.isCrouching = false
                    player.y -= (standHeight - crouchHeight)
                    player.height = standHeight
                    player.slideTimer = 0f
                }
                player.vy = jumpVelocity
                player.grounded = false
                player.coyoteTimer = 0f
                player.jumpBufferTimer = 0f
                audioEngine.playSfx(SfxType.JUMP)
            }
        }

        // Variable jump height cut
        if (!input.jumpHeld && player.vy < -220f) {
            player.vy *= 0.90f
        }

        player.vy = (player.vy + gravity * dt).coerceAtMost(980f)

        // Horizontal movement + platform collision
        player.x += player.vx * dt
        player.x = player.x.coerceIn(0f, level.worldWidth - player.width)
        resolveHorizontalPlatforms()

        // Crate interaction (reach, push, pull)
        player.pushingCrateId = null
        player.nearCrateSide = 0
        var targetCrateReach = 0f
        if (!player.isCrouching) {
            targetCrateReach = handlePlayerCrateInteraction(input, moveDir)
        }
        player.nearCrateReach += (targetCrateReach - player.nearCrateReach) * min(1f, dt * 12f)

        // Vertical movement + platform collision
        val wasGrounded = player.grounded
        val prevVy = player.vy
        player.y += player.vy * dt
        player.grounded = false
        resolveVerticalPlatforms(wasGrounded, prevVy)

        val targetWalkBlend = if (player.grounded && player.slideTimer <= 0f) {
            (abs(player.vx) / 145f).coerceIn(0f, 1f)
        } else 0f
        player.walkBlend += (targetWalkBlend - player.walkBlend) * min(1f, dt * 14f)

        // Walk cycle & footstep audio + dust
        if (player.grounded && abs(player.vx) > 25f && player.slideTimer <= 0f) {
            val stepRate = abs(player.vx) / 36f
            player.walkCycle += stepRate * dt
            player.stepAccumulator += abs(player.vx) * dt
            if (player.stepAccumulator >= 78f) {
                player.stepAccumulator = 0f
                audioEngine.playSfx(SfxType.FOOTSTEP)
                spawnDustBurst(player.x + player.width * 0.5f, player.y + player.height, count = 2, upward = false)
            }
        } else {
            player.stepAccumulator = 50f
        }

        if (player.y > 760f) {
            killPlayer(DeathCause.FALL, player.x + player.width * 0.5f, player.y, 0)
        }
    }

    private fun resolveHorizontalPlatforms() {
        for (plat in platforms) {
            if (plat.fallen) continue
            if ((plat.def.kind == PlatformKind.GATE_DOOR || plat.def.kind == PlatformKind.LOCKED_DOOR) && plat.openAmount > 0.72f) continue
            if (overlaps(player.x, player.y + 4f, player.width, player.height - 8f, plat.x, plat.y, plat.def.width, plat.def.height)) {
                if (player.vx > 0f) {
                    player.x = plat.x - player.width
                    player.vx = 0f
                } else if (player.vx < 0f) {
                    player.x = plat.x + plat.def.width
                    player.vx = 0f
                }
            }
        }

        // Unburned vine/rope curtains block passage until burned with the candle
        for (rope in burnableRopes) {
            if (rope.burned || rope.def.targetGateId != null) continue
            val rx = rope.def.x - 7f
            val rw = 14f
            if (overlaps(player.x, player.y + 4f, player.width, player.height - 8f, rx, rope.def.y, rw, rope.def.height)) {
                if (player.vx > 0f) {
                    player.x = rx - player.width
                    player.vx = 0f
                } else if (player.vx < 0f) {
                    player.x = rx + rw
                    player.vx = 0f
                }
            }
        }
    }

    private fun resolveVerticalPlatforms(wasGrounded: Boolean, prevVy: Float) {
        for (plat in platforms) {
            if (plat.fallen) continue
            if ((plat.def.kind == PlatformKind.GATE_DOOR || plat.def.kind == PlatformKind.LOCKED_DOOR) && plat.openAmount > 0.72f) continue
            if (overlaps(player.x + 2f, player.y, player.width - 4f, player.height, plat.x, plat.y, plat.def.width, plat.def.height)) {
                if (player.vy >= 0f && player.y + player.height - player.vy * 0.05f <= plat.y + 22f) {
                    player.y = plat.y - player.height
                    player.vy = 0f
                    player.grounded = true
                    player.x += (plat.x - plat.prevX)
                    if (plat.def.kind == PlatformKind.CRUMBLING && plat.crumbleTimer < 0f) {
                        plat.crumbleTimer = 0.65f
                    }
                    if (!wasGrounded && prevVy > 340f) {
                        audioEngine.playSfx(SfxType.LAND)
                        hapticManager?.pulseLandHeavy()
                        shakeTrauma = max(shakeTrauma, 0.14f)
                        spawnDustBurst(player.x + player.width * 0.5f, player.y + player.height, count = 6, upward = false)
                    }
                } else if (player.vy < 0f) {
                    player.y = plat.y + plat.def.height
                    player.vy = 0f
                }
            }
        }

        // Also allow standing on top of crates
        for (crate in crates) {
            val s = crate.def.size
            if (overlaps(player.x + 2f, player.y, player.width - 4f, player.height, crate.x, crate.y, s, s)) {
                if (player.vy >= 0f && player.y + player.height - player.vy * 0.05f <= crate.y + 20f) {
                    player.y = crate.y - player.height
                    player.vy = 0f
                    player.grounded = true
                }
            }
        }
    }

    private fun handlePlayerCrateInteraction(input: InputState, moveDir: Int): Float {
        var reach = 0f
        for (crate in crates) {
            val s = crate.def.size
            val verticalOverlap = player.y + player.height > crate.y + 10f && player.y < crate.y + s - 4f
            if (!verticalOverlap) continue

            val distRight = abs((player.x + player.width) - crate.x)
            val distLeft = abs(player.x - (crate.x + s))
            val crateOnRight = (player.x + player.width * 0.5f) < (crate.x + s * 0.5f)
            val sideDist = if (crateOnRight) distRight else distLeft
            val facingCrate = (crateOnRight && player.facing == 1) || (!crateOnRight && player.facing == -1)

            // Reach hands out automatically when approaching or touching the crate while facing it (or grabbing)
            if (sideDist < 28f && (facingCrate || input.grabHeld)) {
                val closeness = (1f - sideDist / 28f).coerceIn(0.45f, 1f)
                if (closeness > reach) {
                    reach = closeness
                    player.nearCrateSide = if (crateOnRight) 1 else -1
                }
            }

            if (input.grabHeld && moveDir != 0) {
                if (distRight < 18f && moveDir < 0) {
                    crate.vx = moveDir * runSpeed * 0.56f
                    player.pushingCrateId = crate.def.id
                    player.nearCrateSide = 1
                    reach = 1f
                    continue
                } else if (distLeft < 18f && moveDir > 0) {
                    crate.vx = moveDir * runSpeed * 0.56f
                    player.pushingCrateId = crate.def.id
                    player.nearCrateSide = -1
                    reach = 1f
                    continue
                }
            }

            if (overlaps(player.x, player.y + 10f, player.width, player.height - 14f, crate.x, crate.y, s, s)) {
                if (crateOnRight) {
                    player.x = crate.x - player.width
                    player.nearCrateSide = 1
                    reach = 1f
                    if (moveDir > 0) {
                        crate.vx = runSpeed * 0.58f
                        player.pushingCrateId = crate.def.id
                    }
                } else {
                    player.x = crate.x + s
                    player.nearCrateSide = -1
                    reach = 1f
                    if (moveDir < 0) {
                        crate.vx = -runSpeed * 0.58f
                        player.pushingCrateId = crate.def.id
                    }
                }
            }
        }
        return reach
    }

    private fun updateCrates(dt: Float) {
        for (crate in crates) {
            val s = crate.def.size
            crate.vy = (crate.vy + gravity * dt).coerceAtMost(900f)
            crate.x += crate.vx * dt
            crate.vx *= 0.80f
            crate.x = crate.x.coerceIn(0f, level.worldWidth - s)

            for (plat in platforms) {
                if (plat.fallen) continue
                if ((plat.def.kind == PlatformKind.GATE_DOOR || plat.def.kind == PlatformKind.LOCKED_DOOR) && plat.openAmount > 0.72f) continue
                if (overlaps(crate.x, crate.y + 4f, s, s - 8f, plat.x, plat.y, plat.def.width, plat.def.height)) {
                    if (crate.x + s * 0.5f < plat.x + plat.def.width * 0.5f) {
                        crate.x = plat.x - s
                    } else {
                        crate.x = plat.x + plat.def.width
                    }
                    crate.vx = 0f
                }
            }

            crate.y += crate.vy * dt
            for (plat in platforms) {
                if (plat.fallen) continue
                if ((plat.def.kind == PlatformKind.GATE_DOOR || plat.def.kind == PlatformKind.LOCKED_DOOR) && plat.openAmount > 0.72f) continue
                if (overlaps(crate.x + 2f, crate.y, s - 4f, s, plat.x, plat.y, plat.def.width, plat.def.height)) {
                    if (crate.vy >= 0f) {
                        crate.y = plat.y - s
                        crate.vy = 0f
                        crate.x += (plat.x - plat.prevX)
                    }
                }
            }
            if (crate.y > 760f) {
                crate.x = crate.def.x
                crate.y = crate.def.y
                crate.vx = 0f
                crate.vy = 0f
            }
        }
    }

    private fun updateLockedDoors(dt: Float) {
        val px = player.x + player.width * 0.5f
        for (plat in platforms) {
            if (plat.def.kind != PlatformKind.LOCKED_DOOR) continue
            if (!plat.unlocked) {
                val nearHoriz = abs(px - (plat.x + plat.def.width * 0.5f)) < plat.def.width * 0.5f + player.width * 0.5f + 22f
                val nearVert = player.y + player.height > plat.y && player.y < plat.y + plat.def.height
                if (nearHoriz && nearVert) {
                    val key = satchel.firstOrNull {
                        it.kind == WorldItemKind.KEY &&
                            (plat.def.requiredKeyId == null || it.keyId == plat.def.requiredKeyId)
                    }
                    if (key != null) {
                        plat.unlocked = true
                        satchel.removeAll { it.id == key.id }
                        satchelVersion++
                        audioEngine.playSfx(SfxType.LOCK_OPEN)
                        audioEngine.playSfx(SfxType.GATE_OPEN)
                        shakeTrauma = max(shakeTrauma, 0.24f)
                        spawnDustBurst(plat.x + plat.def.width * 0.5f, plat.y + plat.def.height * 0.5f, count = 10, upward = true)
                        showPrompt("Unlocked with ${key.name}!")
                    } else if (lockRattleCooldown <= 0f) {
                        lockRattleCooldown = 1.6f
                        audioEngine.playSfx(SfxType.LOCK_RATTLE)
                        showPrompt("Locked Iron Door — find the key for your satchel.")
                    }
                }
            } else {
                plat.openAmount += (1f - plat.openAmount) * min(1f, dt * 4.5f)
                plat.y = plat.def.y - plat.openAmount * (plat.def.height - 8f)
            }
        }
    }

    private fun updateWorldItems(dt: Float) {
        val px = player.x + player.width * 0.5f
        val py = player.y + player.height * 0.5f
        for (item in worldItems) {
            if (item.pickupCooldown > 0f) item.pickupCooldown -= dt
            if (item.collected || item.pickupCooldown > 0f) continue
            if (hypot(px - item.x, py - item.y) < 42f) {
                if (satchel.size >= 6) {
                    if (statusPromptTimer <= 0.2f) {
                        showPrompt("Satchel full (6/6) — open Satchel to drop an item.")
                    }
                    continue
                }
                item.collected = true
                satchel.add(
                    SatchelItem(
                        id = item.def.id,
                        kind = item.def.kind,
                        name = item.def.name,
                        description = item.def.description,
                        keyId = item.def.keyId
                    )
                )
                satchelVersion++
                audioEngine.playSfx(SfxType.ITEM_PICKUP)
                spawnDustBurst(item.x, item.y, count = 8, upward = true)
                when (item.def.kind) {
                    WorldItemKind.FLASHLIGHT -> {
                        player.hasFlashlight = true
                        showPrompt("Found ${item.def.name}! Shine LIGHT to turn Black Bats to ash.", 4.2f)
                    }
                    WorldItemKind.KEY -> {
                        showPrompt("Stored ${item.def.name} in satchel.")
                    }
                    WorldItemKind.DECOY_STONE -> {
                        showPrompt("Stored ${item.def.name} in satchel — throw from Satchel to spring traps.")
                    }
                }
            }
        }
    }

    private fun updateThrownStones(dt: Float) {
        var idx = thrownStones.size - 1
        while (idx >= 0) {
            val stone = thrownStones[idx]
            stone.life -= dt
            if (stone.life <= 0f) {
                thrownStones.removeAt(idx)
                idx--
                continue
            }
            if (!stone.settled) {
                stone.vy += 980f * dt
                stone.x += stone.vx * dt
                stone.y += stone.vy * dt

                // Trigger ground traps when stone strikes them
                for (trap in traps) {
                    if (trap.triggered) continue
                    val def = trap.def
                    when (def.kind) {
                        TrapKind.BEAR_TRAP -> {
                            if (overlaps(stone.x - 6f, stone.y - 6f, 12f, 12f, def.x - 4f, def.y - 6f, def.width + 8f, def.height + 10f)) {
                                trap.triggered = true
                                trap.snapTimer = 0.4f
                                audioEngine.playSfx(SfxType.BEAR_TRAP)
                                shakeTrauma = max(shakeTrauma, 0.18f)
                                stone.settled = true
                                stone.life = min(stone.life, 0.55f)
                            }
                        }
                        TrapKind.CAGE_SPEAR_TRAP, TrapKind.SPRING_SPIKE_FLOOR -> {
                            if (overlaps(stone.x - 6f, stone.y - 6f, 12f, 12f, def.x - 4f, def.y - 8f, def.width + 8f, def.height + 12f)) {
                                trap.triggered = true
                                trap.cycleTimer = 0f
                                trap.stateProgress = 0f
                                audioEngine.playSfx(SfxType.STONE_CLICK)
                                stone.settled = true
                                stone.life = min(stone.life, 0.55f)
                            }
                        }
                        else -> {}
                    }
                }

                // Bounce & roll along platforms
                for (plat in platforms) {
                    if (plat.fallen) continue
                    if ((plat.def.kind == PlatformKind.GATE_DOOR || plat.def.kind == PlatformKind.LOCKED_DOOR) && plat.openAmount > 0.72f) continue
                    if (stone.x >= plat.x && stone.x <= plat.x + plat.def.width &&
                        stone.y + 5f >= plat.y && stone.y - 5f <= plat.y + plat.def.height &&
                        stone.vy > 0f
                    ) {
                        stone.y = plat.y - 5f
                        if (abs(stone.vy) > 95f) {
                            stone.vy = -abs(stone.vy) * 0.36f
                            stone.vx *= 0.68f
                            audioEngine.playSfx(SfxType.STONE_CLICK)
                        } else {
                            stone.vy = 0f
                            stone.vx *= 0.86f
                            if (abs(stone.vx) < 12f) {
                                stone.vx = 0f
                                stone.settled = true
                            }
                        }
                    }
                }
            }
            idx--
        }
    }

    private fun updateTraps(dt: Float) {
        val px = player.x + player.width * 0.5f
        val py = player.y + player.height * 0.5f
        for (trap in traps) {
            if (trap.snapTimer > 0f) trap.snapTimer -= dt
            val def = trap.def
            when (def.kind) {
                TrapKind.BEAR_TRAP -> {
                    if (!trap.triggered) {
                        val crateHit = crates.any { c ->
                            overlaps(c.x, c.y, c.def.size, c.def.size, def.x, def.y, def.width, def.height)
                        }
                        if (crateHit) {
                            trap.triggered = true
                            trap.snapTimer = 0.4f
                            audioEngine.playSfx(SfxType.BEAR_TRAP)
                            shakeTrauma = max(shakeTrauma, 0.2f)
                        } else if (overlaps(player.x + 4f, player.y + 8f, player.width - 8f, player.height - 8f, def.x + 4f, def.y + 4f, def.width - 8f, def.height - 4f)) {
                            trap.triggered = true
                            trap.snapTimer = 0.5f
                            audioEngine.playSfx(SfxType.BEAR_TRAP)
                            killPlayer(DeathCause.BEAR_TRAP, def.x + def.width * 0.5f, def.y + def.height * 0.72f, -player.facing)
                            return
                        }
                    }
                }
                TrapKind.SPIKE_PIT -> {
                    if (overlaps(player.x + 5f, player.y + 10f, player.width - 10f, player.height - 10f, def.x + 4f, def.y + 6f, def.width - 8f, def.height - 6f)) {
                        killPlayer(DeathCause.SPIKE_PIT, player.x + player.width * 0.5f, def.y + 8f, -player.facing)
                        return
                    }
                }
                TrapKind.SAW_BLADE -> {
                    if (hypot(px - def.x, py - def.y) < def.radius + 14f) {
                        killPlayer(DeathCause.SAW_BLADE, def.x, def.y, if (px >= def.x) 1 else -1)
                        return
                    }
                }
                TrapKind.PENDULUM_SCYTHE -> {
                    val angle = sin(timeSec * def.speed + def.phaseOffset) * 0.92f
                    val bladeX = def.x + sin(angle) * def.swingLength
                    val bladeY = def.y + cos(angle) * def.swingLength
                    val hitR = if (player.isCrouching) 24f else 32f
                    if (hypot(px - bladeX, py - bladeY) < hitR) {
                        killPlayer(DeathCause.PENDULUM_SCYTHE, bladeX, bladeY, if (px >= bladeX) 1 else -1)
                        return
                    }
                }
                TrapKind.EMBER_STREAM -> {
                    val cycle = (timeSec * def.speed + def.phaseOffset) % 3.2f
                    if (cycle < 1.35f) {
                        if (player.x + player.width > def.x && player.x < def.x + def.width &&
                            player.y + player.height > def.y - 260f && player.y < def.y + 20f
                        ) {
                            killPlayer(DeathCause.EMBER_STREAM, player.x + player.width * 0.5f, player.y + 18f, -player.facing)
                            return
                        }
                    }
                }
                TrapKind.CAGE_SPEAR_TRAP -> {
                    val centerX = def.x + def.width * 0.5f
                    val floorY = def.y + def.height
                    if (!trap.triggered) {
                        val crateStep = crates.any { c ->
                            overlaps(c.x, c.y, c.def.size, c.def.size, def.x + 4f, def.y - 6f, def.width - 8f, def.height + 6f)
                        }
                        val playerStep = overlaps(
                            player.x + 4f, player.y + player.height - 14f, player.width - 8f, 16f,
                            def.x + 4f, def.y - 4f, def.width - 8f, def.height + 6f
                        )
                        if (crateStep || playerStep) {
                            trap.triggered = true
                            trap.cycleTimer = 0f
                            trap.stateProgress = 0f
                            audioEngine.playSfx(SfxType.STONE_CLICK)
                        }
                    } else if (!trap.didHitPlayer) {
                        trap.cycleTimer += dt
                        val fallStart = 0.09f
                        val fallDur = 0.14f
                        trap.stateProgress = ((trap.cycleTimer - fallStart) / fallDur).coerceIn(0f, 1f)
                        if (trap.cycleTimer >= fallStart + fallDur && trap.snapTimer <= 0f) {
                            trap.snapTimer = 10f
                            audioEngine.playSfx(SfxType.CAGE_SLAM)
                            shakeTrauma = max(shakeTrauma, 0.45f)
                            spawnDustBurst(centerX, floorY, count = 12, upward = false)
                            if (abs(px - centerX) < 42f && player.y + player.height > floorY - 82f && player.y < floorY) {
                                trap.didHitPlayer = true
                                player.x = centerX - player.width * 0.5f
                                player.y = floorY - player.height
                                player.vx = 0f
                                player.vy = 0f
                                killPlayer(DeathCause.CAGE_SPEAR, centerX, floorY - 38f, -player.facing)
                                return
                            }
                        }
                    }
                }
                TrapKind.SPRING_SPIKE_FLOOR -> {
                    if (!trap.triggered) {
                        val stepped = overlaps(
                            player.x + 4f, player.y + player.height - 12f, player.width - 8f, 14f,
                            def.x + 4f, def.y - 6f, def.width - 8f, def.height + 6f
                        )
                        if (stepped) {
                            trap.triggered = true
                            trap.cycleTimer = 0f
                            trap.stateProgress = 0f
                            audioEngine.playSfx(SfxType.STONE_CLICK)
                        }
                    } else {
                        val prevCycle = trap.cycleTimer
                        trap.cycleTimer += dt
                        if (trap.cycleTimer < 0.30f) {
                            trap.stateProgress = 0f
                        } else if (trap.cycleTimer < 0.38f) {
                            if (prevCycle < 0.30f) {
                                audioEngine.playSfx(SfxType.SPIKE_IMPALE)
                                spawnDustBurst(def.x + def.width * 0.5f, def.y + 4f, count = 8, upward = true)
                            }
                            trap.stateProgress = ((trap.cycleTimer - 0.30f) / 0.08f).coerceIn(0f, 1f)
                        } else if (trap.cycleTimer < 1.35f) {
                            trap.stateProgress = 1f
                        } else if (trap.cycleTimer < 1.65f) {
                            trap.stateProgress = (1f - (trap.cycleTimer - 1.35f) / 0.30f).coerceIn(0f, 1f)
                        } else {
                            trap.triggered = false
                            trap.cycleTimer = 0f
                            trap.stateProgress = 0f
                        }
                        if (trap.stateProgress > 0.35f) {
                            val spikeH = 48f * trap.stateProgress
                            if (overlaps(
                                    player.x + 5f, player.y + 8f, player.width - 10f, player.height - 8f,
                                    def.x + 6f, def.y - spikeH, def.width - 12f, spikeH + def.height
                                )
                            ) {
                                killPlayer(DeathCause.SPIKE_PIT, px, def.y - 10f, -player.facing)
                                return
                            }
                        }
                    }
                }
                TrapKind.CEILING_CRUSHER -> {
                    val period = 3.5f
                    val prevMod = trap.cycleTimer
                    val cycle = (timeSec * def.speed + def.phaseOffset) % period
                    trap.cycleTimer = cycle
                    val prog = when {
                        cycle < 1.35f -> 0f
                        cycle < 1.60f -> {
                            val t = (cycle - 1.35f) / 0.25f
                            t * t
                        }
                        cycle < 2.20f -> 1f
                        else -> (1f - (cycle - 2.20f) / 1.30f).coerceIn(0f, 1f)
                    }
                    if (prevMod < 1.60f && cycle >= 1.60f && abs(px - def.x) < 440f) {
                        audioEngine.playSfx(SfxType.CAGE_SLAM)
                        shakeTrauma = max(shakeTrauma, 0.38f)
                        spawnDustBurst(def.x, def.y + def.swingLength + def.height, count = 8, upward = false)
                    } else if (prevMod < 2.30f && cycle >= 2.30f && abs(px - def.x) < 380f) {
                        audioEngine.playSfx(SfxType.CHAIN_RATTLE)
                    }
                    trap.stateProgress = prog
                    val bx = def.x - def.width * 0.5f
                    val by = def.y + prog * def.swingLength
                    if (prog > 0.35f && overlaps(
                            player.x + 4f, player.y + 4f, player.width - 8f, player.height - 4f,
                            bx + 6f, by + def.height - 28f, def.width - 12f, 28f
                        )
                    ) {
                        killPlayer(DeathCause.CRUSHER, px, by + def.height, -player.facing)
                        return
                    }
                }
                TrapKind.HANGING_SNARE -> {
                    val angle = sin(timeSec * def.speed + def.phaseOffset) * 0.42f
                    val loopX = def.x + sin(angle) * def.swingLength
                    val loopY = def.y + cos(angle) * def.swingLength
                    if (!player.isCrouching && hypot(px - loopX, (player.y + 22f) - loopY) < 22f) {
                        trap.triggered = true
                        killPlayer(DeathCause.SNARE, loopX, loopY, 0)
                        return
                    }
                }
            }
        }
    }

    private fun updateMobs(dt: Float) {
        val px = player.x + player.width * 0.5f
        val py = player.y + player.height * 0.5f
        for (mob in mobs) {
            if (!mob.alive) continue
            mob.animPhase += dt * (if (mob.alerted) 11f else 5.5f)
            if (mob.shriekCooldown > 0f) mob.shriekCooldown -= dt
            if (mob.growlCooldown > 0f) mob.growlCooldown -= dt

            val distX = px - mob.x
            val dist = hypot(distX, py - (mob.y - 34f))
            val inZone = px in (mob.def.minX - 180f)..(mob.def.maxX + 180f)

            when (mob.def.kind) {
                MobKind.WEAVER -> {
                    val seesPlayer = inZone && abs(distX) < 340f && abs(py - (mob.y - 32f)) < 160f
                    mob.alerted = seesPlayer
                    val speed = if (seesPlayer) mob.def.speed * 1.18f else mob.def.speed * 0.65f
                    if (seesPlayer) {
                        mob.dir = if (distX >= 0f) 1 else -1
                        if (mob.growlCooldown <= 0f) {
                            audioEngine.playSfx(SfxType.WEAVER_CHITTER)
                            mob.growlCooldown = 1.6f
                        }
                    }
                    mob.x += mob.dir * speed * dt
                    if (mob.x <= mob.def.minX) {
                        mob.x = mob.def.minX; mob.dir = 1
                    } else if (mob.x >= mob.def.maxX) {
                        mob.x = mob.def.maxX; mob.dir = -1
                    }
                    if (dist < (if (player.isCrouching) 36f else 44f)) {
                        killPlayer(DeathCause.WEAVER, mob.x, mob.y - 36f, if (px >= mob.x) 1 else -1); return
                    }
                }
                MobKind.HOUND -> {
                    val seesPlayer = inZone && abs(distX) < 330f && abs(py - (mob.y - 26f)) < 90f
                    if (seesPlayer && !mob.alerted && mob.growlCooldown <= 0f) {
                        audioEngine.playSfx(SfxType.HOUND_GROWL)
                        mob.growlCooldown = 1.8f
                    }
                    mob.alerted = seesPlayer
                    val speed = if (seesPlayer) mob.def.speed * 1.25f else mob.def.speed * 0.55f
                    if (seesPlayer) mob.dir = if (distX >= 0f) 1 else -1
                    mob.x += mob.dir * speed * dt
                    if (mob.x <= mob.def.minX) {
                        mob.x = mob.def.minX; mob.dir = 1
                    } else if (mob.x >= mob.def.maxX) {
                        mob.x = mob.def.maxX; mob.dir = -1
                    }
                    if (abs(px - mob.x) < 34f && abs(py - (mob.y - 24f)) < 34f) {
                        killPlayer(DeathCause.HOUND, mob.x, mob.y - 24f, mob.dir); return
                    }
                }
                MobKind.WATCHER -> {
                    mob.x += mob.dir * mob.def.speed * dt
                    if (mob.x <= mob.def.minX) {
                        mob.x = mob.def.minX; mob.dir = 1
                    } else if (mob.x >= mob.def.maxX) {
                        mob.x = mob.def.maxX; mob.dir = -1
                    }
                    val shieldedByCrate = crates.any { c ->
                        px >= c.x - 10f && px <= c.x + c.def.size + 10f && py >= c.y - 12f
                    }
                    // Lit candle makes Blind Watchers spot Reza from wider radius; snuffing or crouching narrows detection!
                    val detectRange = when {
                        player.candleLit -> 90f
                        player.isCrouching -> 40f
                        else -> 52f
                    }
                    val spotted = !shieldedByCrate && abs(px - mob.x) < detectRange && py > mob.y
                    if (spotted && !mob.alerted && mob.shriekCooldown <= 0f) {
                        audioEngine.playSfx(SfxType.WATCHER_SHRIEK)
                        mob.shriekCooldown = 1.5f
                    }
                    mob.alerted = spotted
                    val killRange = if (player.candleLit) 44f else 32f
                    if (spotted && abs(px - mob.x) < killRange) {
                        killPlayer(DeathCause.WATCHER, player.x + player.width * 0.5f, player.y + 18f, 0); return
                    }
                }
                MobKind.COLOSSUS -> {
                    if (!mob.woken) {
                        if (px >= mob.def.startX + 220f) {
                            mob.woken = true
                            mob.alerted = true
                            mob.x = (px - 330f).coerceIn(mob.def.minX, mob.def.maxX)
                            shakeTrauma = max(shakeTrauma, 0.55f)
                            audioEngine.playSfx(SfxType.COLOSSUS_SLAM)
                        }
                        continue
                    }
                    mob.alerted = true
                    mob.dir = if (px >= mob.x) 1 else -1
                    val colSpeed = if (abs(distX) > 360f) mob.def.speed * 1.18f else mob.def.speed
                    mob.x = (mob.x + mob.dir * colSpeed * dt).coerceIn(mob.def.minX, mob.def.maxX)
                    if (mob.growlCooldown <= 0f && abs(distX) < 360f) {
                        audioEngine.playSfx(SfxType.HOUND_GROWL)
                        mob.growlCooldown = 2.0f
                    }
                    if (abs(px - mob.x) < 52f && abs(py - (mob.y - 68f)) < 90f) {
                        killPlayer(DeathCause.COLOSSUS, mob.x, mob.y - 50f, mob.dir); return
                    }
                }
                MobKind.BAT -> {
                    // Check if Reza's Flashlight beam hits the bat and reduces it to ash/powder!
                    val beamOriginX = player.x + player.width * 0.5f + player.facing * 14f
                    val beamOriginY = player.y + (if (player.isCrouching) 14f else 28f)
                    val dxBeam = (mob.x - beamOriginX) * player.facing
                    val dyBeam = abs(mob.y - beamOriginY)
                    val inBeam = player.flashlightOn && player.flashlightBattery > 0.02f &&
                        dxBeam in -10f..295f && dyBeam <= 44f + max(0f, dxBeam) * 0.42f

                    if (inBeam) {
                        mob.burnProgress += dt * 3.1f
                        mob.x += player.facing * 52f * dt
                        if (particles.size < 200) {
                            particles.add(
                                Particle(
                                    x = mob.x + ((timeSec * 83f) % 14f) - 7f,
                                    y = mob.y + ((timeSec * 57f) % 12f) - 6f,
                                    vx = player.facing * 60f + ((timeSec * 37f) % 40f) - 20f,
                                    vy = -70f,
                                    life = 0.34f,
                                    maxLife = 0.34f,
                                    size = 3.0f,
                                    isBright = true,
                                    kind = ParticleKind.EMBER_SPARK
                                )
                            )
                        }
                        if (mob.burnProgress >= 1f) {
                            mob.alive = false
                            audioEngine.playSfx(SfxType.BAT_POWDER)
                            shakeTrauma = max(shakeTrauma, 0.14f)
                            spawnDustBurst(mob.x, mob.y, count = 16, upward = true)
                            repeat(10) { i ->
                                if (particles.size < 220) {
                                    particles.add(
                                        Particle(
                                            x = mob.x + (i % 5 - 2) * 4f,
                                            y = mob.y + (i % 3 - 1) * 4f,
                                            vx = ((i % 7) - 3) * 32f,
                                            vy = -40f + (i % 4) * 28f,
                                            life = 0.58f,
                                            maxLife = 0.58f,
                                            size = 2.8f,
                                            isBright = false,
                                            kind = ParticleKind.DARK_SHARD
                                        )
                                    )
                                }
                            }
                            continue
                        }
                    } else {
                        mob.burnProgress = (mob.burnProgress - dt * 1.4f).coerceAtLeast(0f)
                    }

                    val targetY = player.y + 22f
                    val batDist = hypot(px - mob.x, targetY - mob.y)
                    val seesPlayer = inZone && batDist < 330f
                    if (seesPlayer && !mob.alerted && mob.shriekCooldown <= 0f) {
                        audioEngine.playSfx(SfxType.BAT_SCREECH)
                        mob.shriekCooldown = 1.6f
                    }
                    mob.alerted = seesPlayer
                    if (seesPlayer) {
                        val swoopSpeed = mob.def.speed * 1.32f
                        val dx = px - mob.x
                        val dy = targetY - mob.y
                        val norm = max(1f, hypot(dx, dy))
                        mob.dir = if (dx >= 0f) 1 else -1
                        mob.x = (mob.x + (dx / norm) * swoopSpeed * dt).coerceIn(mob.def.minX - 90f, mob.def.maxX + 90f)
                        mob.y += (dy / norm) * swoopSpeed * dt
                    } else {
                        mob.x += mob.dir * mob.def.speed * 0.72f * dt
                        if (mob.x <= mob.def.minX) {
                            mob.x = mob.def.minX; mob.dir = 1
                        } else if (mob.x >= mob.def.maxX) {
                            mob.x = mob.def.maxX; mob.dir = -1
                        }
                        val hoverY = mob.homeY + sin(mob.animPhase * 0.7f) * 22f
                        mob.y += (hoverY - mob.y) * min(1f, dt * 4f)
                    }

                    if (hypot(px - mob.x, (player.y + 24f) - mob.y) < 26f) {
                        killPlayer(DeathCause.BAT, mob.x, mob.y, if (px >= mob.x) 1 else -1)
                        return
                    }
                }
            }
        }
    }

    private fun checkMemoryShard() {
        if (shardCollectedThisRun) return
        val shard = level.shard ?: return
        val px = player.x + player.width * 0.5f
        val py = player.y + player.height * 0.5f
        if (hypot(px - shard.x, py - shard.y) < 42f) {
            shardCollectedThisRun = true
            audioEngine.playSfx(SfxType.SHARD_COLLECT)
            hapticManager?.pulseShardCollect()
            spawnDustBurst(shard.x, shard.y, count = 14, upward = true)
            onShardCollectedCallback?.invoke(shard)
        }
    }

    private fun checkCheckpointsAndGoal() {
        level.checkpoints.forEachIndexed { idx, (cx, cy) ->
            if (idx > activeCheckpointIdx && player.x >= cx) {
                activeCheckpointIdx = idx
                checkpointX = cx
                checkpointY = cy
            }
        }
        if (abs((player.x + player.width * 0.5f) - level.goalX) < 48f &&
            abs((player.y + player.height * 0.5f) - level.goalY) < 85f
        ) {
            completed = true
            clearTimer = 0f
            audioEngine.playSfx(SfxType.CHAPTER_CLEAR)
            onCompletedCallback?.invoke(elapsedChapterMs, chapterDeaths)
        }
    }

    private fun updateAudioAndDanger(dt: Float) {
        val px = player.x + player.width * 0.5f
        val py = player.y + player.height * 0.5f
        var maxDanger = 0f
        var closestMobType = NearbyMobAudioType.NONE
        var closestMobInt = 0f

        for (mob in mobs) {
            if (!mob.alive || !mob.woken) continue
            val mobRefY = if (mob.def.kind == MobKind.BAT) mob.y else mob.y - 36f
            val d = hypot(px - mob.x, py - mobRefY)
            val norm = (1f - (d / 440f)).coerceIn(0f, 1f)
            if (norm > closestMobInt) {
                closestMobInt = norm
                closestMobType = when (mob.def.kind) {
                    MobKind.WEAVER -> NearbyMobAudioType.WEAVER
                    MobKind.HOUND -> NearbyMobAudioType.HOUND
                    MobKind.WATCHER -> NearbyMobAudioType.WATCHER
                    MobKind.COLOSSUS -> NearbyMobAudioType.COLOSSUS
                    MobKind.BAT -> NearbyMobAudioType.BAT
                }
            }
            maxDanger = max(maxDanger, norm)
        }

        var maxSawProx = 0f
        for (trap in traps) {
            if (trap.triggered) continue
            val d = hypot(px - trap.def.x, py - trap.def.y)
            val norm = (1f - (d / 230f)).coerceIn(0f, 1f) * 0.72f
            maxDanger = max(maxDanger, norm)
            if (trap.def.kind == TrapKind.SAW_BLADE || trap.def.kind == TrapKind.PENDULUM_SCYTHE) {
                val sawN = (1f - (d / 320f)).coerceIn(0f, 1f)
                maxSawProx = max(maxSawProx, sawN)
            }
        }

        if (player.y > 530f) {
            maxDanger = max(maxDanger, ((player.y - 530f) / 180f).coerceIn(0f, 1f))
        }

        dangerLevel += (maxDanger - dangerLevel) * min(1f, dt * 6f)
        audioEngine.dangerLevel = dangerLevel
        audioEngine.nearbyMobType = closestMobType
        audioEngine.nearbyMobIntensity = closestMobInt
        audioEngine.isPushingCrate = player.pushingCrateId != null
        audioEngine.sawProximity = maxSawProx

        if (dangerLevel > 0.35f) {
            heartbeatHapticTimer -= dt
            if (heartbeatHapticTimer <= 0f) {
                hapticManager?.pulseHeartbeat(dangerLevel)
                heartbeatHapticTimer = (0.95f - dangerLevel * 0.52f).coerceIn(0.38f, 0.95f)
            }
        } else {
            heartbeatHapticTimer = 0.1f
        }
    }

    private fun spawnDustBurst(x: Float, y: Float, count: Int, upward: Boolean) {
        if (particles.size > 160) return
        repeat(count) { i ->
            val angle = (i.toFloat() / max(1, count)) * 3.1416f + (if (upward) 3.1416f else 0f)
            val spd = 28f + (i % 4) * 22f
            particles.add(
                Particle(
                    x = x + ((i % 3) - 1) * 4f,
                    y = y - 2f,
                    vx = cos(angle) * spd,
                    vy = -abs(sin(angle) * spd) - (if (upward) 60f else 18f),
                    life = 0.42f,
                    maxLife = 0.42f,
                    size = 2.2f + (i % 2) * 1.1f,
                    isBright = true,
                    kind = ParticleKind.BRIGHT_DUST
                )
            )
        }
    }

    private fun spawnBloodSpray(originX: Float, originY: Float, count: Int, dirX: Int, speedBoost: Float = 1f) {
        if (particles.size > 240) return
        repeat(count) { i ->
            val spread = ((i % 9) - 4) * 26f
            val jetVx = (dirX * (45f + (i % 5) * 28f) + spread) * speedBoost
            val jetVy = -(170f + (i % 7) * 52f) * speedBoost
            particles.add(
                Particle(
                    x = originX + ((i % 3) - 1) * 3f,
                    y = originY,
                    vx = jetVx,
                    vy = jetVy,
                    life = 1.15f,
                    maxLife = 1.15f,
                    size = 2.6f + (i % 4) * 1.15f,
                    isBright = false,
                    kind = ParticleKind.BLOOD
                )
            )
        }
    }

    private fun addBloodPuddle(x: Float, y: Float) {
        val nearby = bloodPuddles.firstOrNull { abs(it.x - x) < 16f && abs(it.y - y) < 8f }
        if (nearby == null && bloodPuddles.size < 22) {
            bloodPuddles.add(BloodPuddle(x = x, y = y, width = 8f, maxWidth = 28f + (x % 18f)))
        }
    }

    private fun findGroundBelow(x: Float, y: Float): Float {
        var bestY = y + 32f
        var bestDist = 9999f
        for (plat in platforms) {
            if (plat.fallen) continue
            if (x >= plat.x - 10f && x <= plat.x + plat.def.width + 10f && plat.y >= y - 20f) {
                val dist = plat.y - y
                if (dist < bestDist) {
                    bestDist = dist
                    bestY = plat.y
                }
            }
        }
        return bestY
    }

    private fun updateDeadSequence(dt: Float) {
        val prevElapsed = deathTimeElapsed
        deathTimeElapsed += dt
        deathTimer -= dt
        audioEngine.dangerLevel = 0.25f
        audioEngine.isPushingCrate = false
        audioEngine.sawProximity = 0f

        when (deathCause) {
            DeathCause.BEAR_TRAP -> {
                // Ankle stays pinned in trap jaws while body collapses onto floor and blood fountains from foot!
                if (deathTimeElapsed < 1.15f) {
                    bloodFountainTimer -= dt
                    if (bloodFountainTimer <= 0f) {
                        bloodFountainTimer = 0.045f
                        val pulsePower = (1.15f - deathTimeElapsed * 0.55f).coerceIn(0.45f, 1.15f)
                        spawnBloodSpray(deathOriginX, deathOriginY - 4f, count = 4, dirX = deathImpactDir, speedBoost = pulsePower)
                    }
                    bloodSfxTimer -= dt
                    if (bloodSfxTimer <= 0f) {
                        bloodSfxTimer = 0.24f
                        audioEngine.playSfx(SfxType.BLOOD_SPURT)
                    }
                }
            }
            DeathCause.CAGE_SPEAR -> {
                // Bamboo-hat spearman atop the fallen iron cage drives spear into Reza's chest at ~0.18s!
                if (prevElapsed < 0.18f && deathTimeElapsed >= 0.18f) {
                    audioEngine.playSfx(SfxType.SPEAR_THRUST)
                    audioEngine.playSfx(SfxType.SPIKE_IMPALE)
                    audioEngine.playSfx(SfxType.BLOOD_SPURT)
                    audioEngine.playSfx(SfxType.REZA_SCREAM)
                    shakeTrauma = max(shakeTrauma, 0.72f)
                    spawnBloodSpray(deathOriginX, deathOriginY, count = 24, dirX = deathImpactDir, speedBoost = 1.25f)
                    spawnBloodSpray(deathOriginX, deathOriginY, count = 10, dirX = -deathImpactDir, speedBoost = 0.9f)
                }
                if (deathTimeElapsed in 0.18f..1.40f) {
                    bloodFountainTimer -= dt
                    if (bloodFountainTimer <= 0f) {
                        bloodFountainTimer = 0.048f
                        val pwr = (1.25f - deathTimeElapsed * 0.45f).coerceIn(0.55f, 1.2f)
                        spawnBloodSpray(deathOriginX, deathOriginY, count = 4, dirX = deathImpactDir, speedBoost = pwr)
                    }
                    bloodSfxTimer -= dt
                    if (bloodSfxTimer <= 0f) {
                        bloodSfxTimer = 0.26f
                        audioEngine.playSfx(SfxType.BLOOD_SPURT)
                    }
                }
            }
            DeathCause.CRUSHER -> {
                if (deathTimeElapsed < 0.75f) {
                    bloodFountainTimer -= dt
                    if (bloodFountainTimer <= 0f) {
                        bloodFountainTimer = 0.055f
                        spawnBloodSpray(deathOriginX, deathGroundY - 6f, count = 3, dirX = 1, speedBoost = 1.1f)
                        spawnBloodSpray(deathOriginX, deathGroundY - 6f, count = 3, dirX = -1, speedBoost = 1.1f)
                    }
                }
            }
            DeathCause.SNARE -> {
                // Yanks Reza up dangling from the swaying rope snare!
                val targetY = deathOriginY - 12f
                player.y += (targetY - player.y) * min(1f, dt * 10f)
                if (deathTimeElapsed < 0.55f) {
                    bloodFountainTimer -= dt
                    if (bloodFountainTimer <= 0f) {
                        bloodFountainTimer = 0.09f
                        spawnBloodSpray(deathOriginX, deathOriginY + 8f, count = 2, dirX = deathImpactDir, speedBoost = 0.45f)
                    }
                }
            }
            DeathCause.SAW_BLADE, DeathCause.PENDULUM_SCYTHE -> {
                if (deathTimeElapsed < 0.95f) {
                    bloodFountainTimer -= dt
                    if (bloodFountainTimer <= 0f) {
                        bloodFountainTimer = 0.042f
                        spawnBloodSpray(player.x + player.width * 0.5f, player.y + 34f, count = 5, dirX = deathImpactDir, speedBoost = 1.15f)
                    }
                }
                // Knocked back onto ground
                if (player.y + player.height < deathGroundY) {
                    player.vy += gravity * dt
                    player.y = (player.y + player.vy * dt).coerceAtMost(deathGroundY - player.height)
                }
                player.x += deathImpactDir * 60f * dt * (1f - (deathTimeElapsed / 0.6f).coerceIn(0f, 1f))
            }
            DeathCause.SPIKE_PIT -> {
                if (deathTimeElapsed < 0.90f) {
                    bloodFountainTimer -= dt
                    if (bloodFountainTimer <= 0f) {
                        bloodFountainTimer = 0.07f
                        spawnBloodSpray(deathOriginX, deathOriginY, count = 3, dirX = deathImpactDir, speedBoost = 0.72f)
                    }
                }
            }
            DeathCause.HOUND, DeathCause.WEAVER, DeathCause.COLOSSUS, DeathCause.BAT -> {
                if (deathTimeElapsed < 0.85f) {
                    bloodFountainTimer -= dt
                    if (bloodFountainTimer <= 0f) {
                        bloodFountainTimer = 0.055f
                        spawnBloodSpray(player.x + player.width * 0.5f, player.y + 38f, count = 4, dirX = deathImpactDir, speedBoost = 0.95f)
                    }
                }
                if (player.y + player.height < deathGroundY) {
                    player.vy += gravity * dt
                    player.y = (player.y + player.vy * dt).coerceAtMost(deathGroundY - player.height)
                }
            }
            DeathCause.EMBER_STREAM -> {
                if (deathTimeElapsed < 1.0f && particles.size < 220) {
                    bloodFountainTimer -= dt
                    if (bloodFountainTimer <= 0f) {
                        bloodFountainTimer = 0.05f
                        repeat(3) { i ->
                            particles.add(
                                Particle(
                                    x = player.x + 4f + (i * 8f),
                                    y = player.y + 30f,
                                    vx = ((i - 1) * 28f),
                                    vy = -120f - i * 35f,
                                    life = 0.65f,
                                    maxLife = 0.65f,
                                    size = 3.2f,
                                    isBright = true,
                                    kind = ParticleKind.EMBER_SPARK
                                )
                            )
                        }
                    }
                }
            }
            DeathCause.WATCHER -> {
                if (deathTimeElapsed < 1.0f && particles.size < 220) {
                    bloodFountainTimer -= dt
                    if (bloodFountainTimer <= 0f) {
                        bloodFountainTimer = 0.05f
                        repeat(3) { i ->
                            particles.add(
                                Particle(
                                    x = player.x + 6f + i * 6f,
                                    y = player.y + 20f + i * 10f,
                                    vx = (i - 1) * 18f,
                                    vy = -75f - i * 25f,
                                    life = 0.7f,
                                    maxLife = 0.7f,
                                    size = 3.0f,
                                    isBright = true,
                                    kind = ParticleKind.BRIGHT_DUST
                                )
                            )
                        }
                    }
                }
            }
            DeathCause.FALL -> {
                player.vy = (player.vy + gravity * dt).coerceAtMost(1050f)
                player.y += player.vy * dt
            }
        }

        if (deathTimer <= 0f) {
            respawnAtCheckpoint()
        }
    }

    private fun killPlayer(cause: DeathCause, originX: Float, originY: Float, impactDir: Int) {
        if (dead || completed) return
        dead = true
        deathCause = cause
        deathOriginX = originX
        deathOriginY = originY
        deathImpactDir = if (impactDir == 0) -player.facing else impactDir
        deathTimeElapsed = 0f
        deathDuration = when (cause) {
            DeathCause.FALL -> 1.05f
            DeathCause.CAGE_SPEAR -> 1.95f
            else -> 1.70f
        }
        deathTimer = deathDuration
        bloodFountainTimer = 0f
        bloodSfxTimer = 0.12f
        deathGroundY = findGroundBelow(player.x + player.width * 0.5f, player.y + player.height)
        chapterDeaths++
        shakeTrauma = if (cause == DeathCause.COLOSSUS || cause == DeathCause.CRUSHER) 1.0f else 0.80f
        hapticManager?.pulseDeathShock()

        when (cause) {
            DeathCause.BEAR_TRAP -> {
                audioEngine.playSfx(SfxType.REZA_SCREAM)
                audioEngine.playSfx(SfxType.BLOOD_SPURT)
                spawnBloodSpray(originX, originY - 4f, count = 18, dirX = deathImpactDir, speedBoost = 1.25f)
            }
            DeathCause.CAGE_SPEAR -> {
                audioEngine.playSfx(SfxType.CROW_CAW)
                audioEngine.playSfx(SfxType.REZA_SCREAM)
            }
            DeathCause.CRUSHER -> {
                audioEngine.playSfx(SfxType.COLOSSUS_SLAM)
                audioEngine.playSfx(SfxType.REZA_SCREAM)
                spawnBloodSpray(originX, deathGroundY - 6f, count = 16, dirX = 1, speedBoost = 1.3f)
                spawnBloodSpray(originX, deathGroundY - 6f, count = 16, dirX = -1, speedBoost = 1.3f)
            }
            DeathCause.SNARE -> {
                audioEngine.playSfx(SfxType.ROPE_BURN)
                audioEngine.playSfx(SfxType.REZA_SCREAM)
            }
            DeathCause.SAW_BLADE, DeathCause.PENDULUM_SCYTHE -> {
                audioEngine.playSfx(SfxType.SAW_SLICE)
                audioEngine.playSfx(SfxType.REZA_SCREAM)
                audioEngine.playSfx(SfxType.BLOOD_SPURT)
                spawnBloodSpray(player.x + player.width * 0.5f, player.y + 34f, count = 24, dirX = deathImpactDir, speedBoost = 1.35f)
            }
            DeathCause.SPIKE_PIT -> {
                audioEngine.playSfx(SfxType.SPIKE_IMPALE)
                audioEngine.playSfx(SfxType.REZA_SCREAM)
                spawnBloodSpray(originX, originY, count = 16, dirX = deathImpactDir, speedBoost = 0.9f)
            }
            DeathCause.EMBER_STREAM -> {
                audioEngine.playSfx(SfxType.EMBER_BURN)
                audioEngine.playSfx(SfxType.REZA_SCREAM)
            }
            DeathCause.WEAVER -> {
                audioEngine.playSfx(SfxType.WEAVER_CHITTER)
                audioEngine.playSfx(SfxType.REZA_SCREAM)
                spawnBloodSpray(originX, originY, count = 16, dirX = deathImpactDir, speedBoost = 1.0f)
            }
            DeathCause.HOUND -> {
                audioEngine.playSfx(SfxType.HOUND_GROWL)
                audioEngine.playSfx(SfxType.SPIKE_IMPALE)
                audioEngine.playSfx(SfxType.REZA_SCREAM)
                spawnBloodSpray(originX, originY, count = 20, dirX = deathImpactDir, speedBoost = 1.15f)
            }
            DeathCause.WATCHER -> {
                audioEngine.playSfx(SfxType.WATCHER_SHRIEK)
                audioEngine.playSfx(SfxType.REZA_SCREAM)
            }
            DeathCause.COLOSSUS -> {
                audioEngine.playSfx(SfxType.COLOSSUS_SLAM)
                audioEngine.playSfx(SfxType.REZA_SCREAM)
                spawnBloodSpray(player.x + player.width * 0.5f, player.y + 42f, count = 22, dirX = deathImpactDir, speedBoost = 1.25f)
                spawnDustBurst(player.x + player.width * 0.5f, deathGroundY, count = 12, upward = false)
            }
            DeathCause.BAT -> {
                audioEngine.playSfx(SfxType.BAT_SCREECH)
                audioEngine.playSfx(SfxType.REZA_SCREAM)
                spawnBloodSpray(player.x + player.width * 0.5f, player.y + 24f, count = 18, dirX = deathImpactDir, speedBoost = 1.05f)
            }
            DeathCause.FALL -> {
                audioEngine.playSfx(SfxType.REZA_FALL_SCREAM)
            }
        }
        onDeathCallback?.invoke(chapterDeaths)
    }

    private fun respawnAtCheckpoint() {
        dead = false
        deathTimeElapsed = 0f
        bloodPuddles.clear()
        player.isCrouching = false
        player.height = standHeight
        player.slideTimer = 0f
        player.x = checkpointX
        player.y = checkpointY
        player.vx = 0f
        player.vy = 0f
        player.attachedRopeId = null
        player.pushingCrateId = null
        player.nearCrateReach = 0f
        for (plat in platforms) {
            if (plat.def.kind == PlatformKind.CRUMBLING) {
                plat.fallen = false
                plat.crumbleTimer = -1f
            }
        }
        for (trap in traps) {
            if (trap.def.kind == TrapKind.BEAR_TRAP ||
                trap.def.kind == TrapKind.CAGE_SPEAR_TRAP ||
                trap.def.kind == TrapKind.SPRING_SPIKE_FLOOR ||
                trap.def.kind == TrapKind.HANGING_SNARE
            ) {
                trap.triggered = false
                trap.snapTimer = 0f
                trap.stateProgress = 0f
                trap.cycleTimer = 0f
                trap.didHitPlayer = false
            }
        }
        for (crate in crates) {
            if (crate.y > 700f) {
                crate.x = crate.def.x
                crate.y = crate.def.y
                crate.vx = 0f
                crate.vy = 0f
            }
        }
        for (mob in mobs) {
            if (mob.def.kind == MobKind.COLOSSUS) {
                if (checkpointX >= mob.def.startX + 220f && checkpointX <= mob.def.maxX + 120f) {
                    mob.woken = true
                    mob.x = (checkpointX - 340f).coerceIn(mob.def.minX, mob.def.maxX)
                } else if (checkpointX < mob.def.startX + 220f) {
                    mob.woken = false
                    mob.alerted = false
                    mob.x = mob.def.startX
                }
            } else if (mob.def.kind == MobKind.BAT && mob.def.startX >= checkpointX - 180f) {
                mob.alive = true
                mob.burnProgress = 0f
                mob.x = mob.def.startX
                mob.y = mob.homeY
            }
        }
    }

    private fun overlaps(ax: Float, ay: Float, aw: Float, ah: Float, bx: Float, by: Float, bw: Float, bh: Float): Boolean {
        return ax < bx + bw && ax + aw > bx && ay < by + bh && ay + ah > by
    }
}

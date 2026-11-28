package com.example

import com.example.audio.HorrorAudioEngine
import com.example.game.BurnableRopeDef
import com.example.game.CrateDef
import com.example.game.DeathCause
import com.example.game.GameEngine
import com.example.game.InputState
import com.example.game.LevelCatalog
import com.example.game.LevelDef
import com.example.game.MemoryShardDef
import com.example.game.MobDef
import com.example.game.MobKind
import com.example.game.MoonKind
import com.example.game.PlatformDef
import com.example.game.PlatformKind
import com.example.game.PressurePlateDef
import com.example.game.TrapDef
import com.example.game.TrapKind
import com.example.game.WeatherKind
import com.example.game.WorldItemDef
import com.example.game.WorldItemKind
import com.example.story.CrowOracleService
import com.example.story.StoryAct
import com.example.story.StoryScript
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class GameMechanicsAndLevelsTest {

    private fun newSilentAudio(): HorrorAudioEngine = HorrorAudioEngine()

    private fun testLevel(
        chapter: Int = 5,
        worldWidth: Float = 1600f,
        spawnX: Float = 80f,
        spawnY: Float = 432f,
        goalX: Float = 1500f,
        goalY: Float = 460f,
        checkpoints: List<Pair<Float, Float>> = emptyList(),
        platforms: List<PlatformDef> = listOf(
            PlatformDef("ground", 0f, 500f, 1600f, 180f)
        ),
        crates: List<CrateDef> = emptyList(),
        traps: List<TrapDef> = emptyList(),
        plates: List<PressurePlateDef> = emptyList(),
        ropes: List<com.example.game.RopeDef> = emptyList(),
        mobs: List<MobDef> = emptyList(),
        shard: MemoryShardDef? = null,
        burnableRopes: List<BurnableRopeDef> = emptyList(),
        items: List<WorldItemDef> = emptyList()
    ): LevelDef = LevelDef(
        chapter = chapter,
        title = "Audit Test Level",
        act = StoryAct.ACT_I,
        worldWidth = worldWidth,
        spawnX = spawnX,
        spawnY = spawnY,
        goalX = goalX,
        goalY = goalY,
        checkpoints = checkpoints,
        platforms = platforms,
        crates = crates,
        traps = traps,
        plates = plates,
        ropes = ropes,
        mobs = mobs,
        props = emptyList(),
        shard = shard,
        burnableRopes = burnableRopes,
        items = items
    )

    private fun stepSeconds(
        engine: GameEngine,
        seconds: Float,
        inputProvider: (Int) -> InputState = { InputState() }
    ) {
        val dt = 1f / 60f
        val steps = (seconds / dt).toInt().coerceAtLeast(1)
        repeat(steps) { idx ->
            engine.step(dt, inputProvider(idx), 1080f, 660f)
        }
    }

    @Test
    fun all20ChaptersExistAndMatchStoryAndStructuralInvariants() {
        assertEquals(20, StoryScript.chapters.size)
        assertTrue(StoryScript.epilogueSlides.isNotEmpty())

        for (ch in 1..20) {
            val story = StoryScript.getChapter(ch)
            assertEquals(ch, story.number)
            assertTrue(story.title.isNotBlank())
            assertTrue(story.openingWhisper.isNotBlank())
            if (story.hasCutscene) {
                assertTrue("Ch $ch cutscene has no slides", story.cutsceneSlides.isNotEmpty())
            }

            val level = LevelCatalog.getLevel(ch)
            assertEquals(ch, level.chapter)
            assertEquals(story.act, level.act)
            assertTrue("Ch $ch worldWidth invalid", level.worldWidth >= 1800f)

            // Unique IDs across collections
            val platIds = level.platforms.map { it.id }
            assertEquals("Duplicate platform id in Ch $ch", platIds.size, platIds.toSet().size)
            val crateIds = level.crates.map { it.id }
            assertEquals("Duplicate crate id in Ch $ch", crateIds.size, crateIds.toSet().size)
            val trapIds = level.traps.map { it.id }
            assertEquals("Duplicate trap id in Ch $ch", trapIds.size, trapIds.toSet().size)
            val itemIds = level.items.map { it.id }
            assertEquals("Duplicate item id in Ch $ch", itemIds.size, itemIds.toSet().size)

            // Every platform has valid size
            for (p in level.platforms) {
                assertTrue("Platform ${p.id} in Ch $ch has invalid dimensions", p.width > 0f && p.height > 0f)
            }

            // Spawn has solid non-gate floor supporting Reza
            val spawnGround = level.platforms.firstOrNull { plat ->
                plat.kind != PlatformKind.GATE_DOOR &&
                    plat.kind != PlatformKind.LOCKED_DOOR &&
                    level.spawnX + 14f >= plat.x &&
                    level.spawnX <= plat.x + plat.width &&
                    plat.y >= level.spawnY &&
                    plat.y - (level.spawnY + 68f) <= 45f
            }
            assertNotNull("Ch $ch spawn has no supporting ground", spawnGround)

            // Goal is supported and within world bounds
            assertTrue("Ch $ch goal out of world bounds", level.goalX in 100f..(level.worldWidth - 20f))
            val goalGround = level.platforms.firstOrNull { plat ->
                plat.kind != PlatformKind.GATE_DOOR &&
                    plat.kind != PlatformKind.LOCKED_DOOR &&
                    level.goalX >= plat.x - 16f &&
                    level.goalX <= plat.x + plat.width + 16f &&
                    plat.y >= level.goalY &&
                    plat.y - level.goalY <= 95f
            }
            assertNotNull("Ch $ch goal at (${level.goalX}, ${level.goalY}) has no supporting floor", goalGround)

            // Checkpoints are sorted and inside bounds with floor beneath them
            var prevCpX = level.spawnX
            for ((cx, cy) in level.checkpoints) {
                assertTrue("Ch $ch checkpoint X out of order: $cx <= $prevCpX", cx > prevCpX)
                assertTrue("Ch $ch checkpoint X past goal: $cx >= ${level.goalX}", cx < level.goalX)
                prevCpX = cx
                val cpFloor = level.platforms.firstOrNull { plat ->
                    plat.kind != PlatformKind.GATE_DOOR &&
                        plat.kind != PlatformKind.LOCKED_DOOR &&
                        cx >= plat.x && cx <= plat.x + plat.width &&
                        plat.y >= cy && plat.y - (cy + 68f) <= 50f
                }
                assertNotNull("Ch $ch checkpoint ($cx, $cy) missing ground", cpFloor)
            }

            // Every PressurePlate references an existing GATE_DOOR
            val gateIds = level.platforms.filter { it.kind == PlatformKind.GATE_DOOR }.map { it.id }.toSet()
            for (plate in level.plates) {
                assertTrue(
                    "Ch $ch plate ${plate.id} targets missing gate ${plate.targetGateId}",
                    gateIds.contains(plate.targetGateId)
                )
            }

            // Every BurnableRope targetGateId references an existing GATE_DOOR
            for (rope in level.burnableRopes) {
                if (rope.targetGateId != null) {
                    assertTrue(
                        "Ch $ch burnableRope ${rope.id} targets missing gate ${rope.targetGateId}",
                        gateIds.contains(rope.targetGateId)
                    )
                }
            }

            // Every LOCKED_DOOR has a matching KEY item before the door
            val keys = level.items.filter { it.kind == WorldItemKind.KEY }
            val lockedDoors = level.platforms.filter { it.kind == PlatformKind.LOCKED_DOOR }
            for (door in lockedDoors) {
                val matchingKey = keys.firstOrNull { k ->
                    k.x < door.x && (door.requiredKeyId == null || door.requiredKeyId == k.keyId)
                }
                assertNotNull(
                    "Ch $ch locked door ${door.id} (key=${door.requiredKeyId}) lacks an earlier key",
                    matchingKey
                )
            }

            // Shard is defined and above some reachable platform
            val shard = level.shard
            assertNotNull("Ch $ch missing Memory Shard", shard)
            if (shard != null) {
                assertTrue("Ch $ch shard text empty", shard.title.isNotBlank() && shard.memoryLine.isNotBlank())
                val belowShard = level.platforms.any { plat ->
                    shard.x in (plat.x - 100f)..(plat.x + plat.width + 100f) &&
                        plat.y >= shard.y &&
                        (plat.y - shard.y) <= 210f
                }
                assertTrue("Ch $ch shard ${shard.id} at (${shard.x}, ${shard.y}) unreachable", belowShard)
            }

            // Jump height & gap reachability audit for surface platforms (top Y >= 320f)
            val surfacePlatforms = level.platforms
                .filter {
                    it.kind != PlatformKind.GATE_DOOR &&
                        it.kind != PlatformKind.LOCKED_DOOR &&
                        it.y >= 320f &&
                        it.y <= 560f
                }
                .sortedBy { it.x }

            for (i in 1 until surfacePlatforms.size) {
                val cur = surfacePlatforms[i]
                // Previous platforms before cur.x
                val preceding = surfacePlatforms.subList(0, i)
                val bestPrev = preceding.maxByOrNull { it.x + it.width } ?: continue
                val reachStart = bestPrev.x + bestPrev.width + bestPrev.moveRangeX
                val curStart = cur.x - cur.moveRangeX
                val gap = curStart - reachStart

                val bridgedByRopeOrRaft = level.ropes.any { r ->
                    r.anchorX in (reachStart - 80f)..(curStart + 80f)
                } || preceding.any { p ->
                    p.kind == PlatformKind.MOVING_RAFT && p.x + p.width + p.moveRangeX >= curStart - 160f
                } || level.platforms.any { p ->
                    p.kind == PlatformKind.MOVING_RAFT &&
                        p.x - p.moveRangeX <= reachStart + 160f &&
                        p.x + p.width + p.moveRangeX >= curStart - 160f
                }

                if (gap > 0f && !bridgedByRopeOrRaft) {
                    assertTrue(
                        "Ch $ch gap too wide (${gap}px) before ${cur.id} at x=${cur.x}",
                        gap <= 205f
                    )
                }

                // Vertical step-up check when platform isn't overlapping lower bridge/ground
                val overlappingSupports = preceding.filter { p ->
                    p.x + p.width + 145f >= cur.x && p.x - 145f <= cur.x + cur.width
                }
                if (overlappingSupports.isNotEmpty()) {
                    val highestNearbyFloorY = overlappingSupports.minOf { it.y }
                    val stepUp = highestNearbyFloorY - cur.y
                    val crateNearby = level.crates.any { c ->
                        abs(c.x - cur.x) < 340f || c.x in (cur.x - 360f)..(cur.x + cur.width + 300f)
                    }
                    if (stepUp > 114f) {
                        assertTrue(
                            "Ch $ch step-up too high (${stepUp}px) to ${cur.id} without crate assist",
                            crateNearby && stepUp <= 156f
                        )
                    }
                }
            }

            // Traps valid
            for (trap in level.traps) {
                assertTrue("Ch $ch trap ${trap.id} negative size", trap.width > 0f && trap.height > 0f && trap.radius > 0f)
                if (trap.kind == TrapKind.CEILING_CRUSHER) {
                    assertTrue("Ch $ch crusher ${trap.id} speed <= 0", trap.speed > 0f)
                }
            }

            // Colossus cannot spawn-kill Reza at spawnX
            for (mob in level.mobs) {
                assertTrue("Ch $ch mob ${mob.id} invalid bounds", mob.minX <= mob.maxX)
                if (mob.kind == MobKind.COLOSSUS) {
                    assertTrue(
                        "Ch $ch Colossus startX (${mob.startX}) too close to spawn (${level.spawnX})",
                        mob.startX - level.spawnX >= 600f
                    )
                }
            }
        }
    }

    @Test
    fun levelCatalogFlashlightProgressionIsConsistent() {
        val ch4 = LevelCatalog.getLevel(4)
        assertTrue(ch4.items.any { it.kind == WorldItemKind.FLASHLIGHT })

        val ch4Engine = GameEngine(ch4, newSilentAudio())
        assertFalse(ch4Engine.player.hasFlashlight)

        for (ch in 5..20) {
            val lvl = LevelCatalog.getLevel(ch)
            val eng = GameEngine(lvl, newSilentAudio())
            assertTrue("Ch $ch should have flashlight available in satchel", eng.player.hasFlashlight)
            assertTrue(eng.satchel.any { it.kind == WorldItemKind.FLASHLIGHT })
        }
    }

    @Test
    fun playerMovementJumpCrouchSlideAndHeadroomWorkProperly() {
        val level = testLevel(
            platforms = listOf(
                PlatformDef("ground", 0f, 500f, 1600f, 180f),
                PlatformDef("low_ceiling", 520f, 410f, 160f, 42f) // 48px clearance: crouch (38px) fits, standing (68px) blocked
            )
        )
        val engine = GameEngine(level, newSilentAudio())
        // Land first
        stepSeconds(engine, 0.1f)
        assertTrue(engine.player.grounded)

        // Run right
        val startX = engine.player.x
        stepSeconds(engine, 0.5f) { InputState(right = true) }
        assertTrue(engine.player.x > startX + 80f)
        assertEquals(1, engine.player.facing)

        // Slide while moving right
        engine.step(1f / 60f, InputState(right = true, crouchHeld = true), 1080f, 660f)
        assertTrue(engine.player.isCrouching)
        assertEquals(38f, engine.player.height, 0.01f)
        assertTrue(engine.player.slideTimer > 0f)

        // Crouch-walk under low ceiling then release crouch; headroom check prevents standing prematurely
        engine.player.x = 560f
        engine.player.y = 462f
        engine.player.isCrouching = true
        engine.player.height = 38f
        stepSeconds(engine, 0.25f) { InputState(crouchHeld = false) }
        assertTrue("Reza should remain crouched beneath low ceiling", engine.player.isCrouching)
        assertEquals(38f, engine.player.height, 0.01f)

        // Move past low ceiling -> automatically stands back up
        engine.player.x = 720f
        stepSeconds(engine, 0.1f) { InputState(crouchHeld = false) }
        assertFalse(engine.player.isCrouching)
        assertEquals(68f, engine.player.height, 0.01f)

        // Jump apex test
        val groundedY = engine.player.y
        var minY = groundedY
        stepSeconds(engine, 0.55f) { idx ->
            if (engine.player.y < minY) minY = engine.player.y
            InputState(jumpJustPressed = idx == 0, jumpHeld = true)
        }
        val jumpGain = groundedY - minY
        assertTrue("Jump height should be ~115-130px, was $jumpGain", jumpGain in 105f..135f)
    }

    @Test
    fun cratePushPullPlateGateAndPitRespawnWork() {
        val level = testLevel(
            crates = listOf(CrateDef("crate1", 280f, 444f, 56f)),
            plates = listOf(PressurePlateDef("plate1", 430f, 494f, 54f, "gate1")),
            platforms = listOf(
                PlatformDef("ground", 0f, 500f, 1600f, 180f),
                PlatformDef("gate1", 650f, 340f, 24f, 160f, kind = PlatformKind.GATE_DOOR)
            )
        )
        val engine = GameEngine(level, newSilentAudio())
        stepSeconds(engine, 0.1f)

        // Walk right against crate and push it onto plate
        stepSeconds(engine, 1.4f) { InputState(right = true) }
        assertTrue("Reza should have reached out to crate", engine.crates[0].x > 330f)

        // Place crate directly on plate and step to confirm gate opens
        engine.crates[0].x = 432f
        engine.crates[0].y = 444f
        stepSeconds(engine, 1.0f)
        val gate = engine.platforms.first { it.def.id == "gate1" }
        assertTrue("Gate should open above 0.72f", gate.openAmount > 0.85f)

        // Pull crate left with grabHeld
        engine.player.x = engine.crates[0].x - engine.player.width - 4f
        engine.player.y = 432f
        val pulledFromX = engine.crates[0].x
        stepSeconds(engine, 0.4f) { InputState(left = true, grabHeld = true) }
        assertTrue("Grabbing and moving left should pull crate left", engine.crates[0].x < pulledFromX - 10f)

        // Crate falling into pit resets back to initial position
        engine.crates[0].x = 900f
        engine.crates[0].y = 770f
        stepSeconds(engine, 0.05f)
        assertEquals(280f, engine.crates[0].x, 1f)
        assertEquals(444f, engine.crates[0].y, 1f)
    }

    @Test
    fun burnableRopeWithCandleBurnsThroughAndOpensLinkedGate() {
        val level = testLevel(
            chapter = 4,
            platforms = listOf(
                PlatformDef("ground", 0f, 500f, 1600f, 180f),
                PlatformDef("gate_vine", 540f, 340f, 22f, 160f, kind = PlatformKind.GATE_DOOR)
            ),
            burnableRopes = listOf(
                BurnableRopeDef("rope_curtain", x = 300f, y = 340f, height = 160f, targetGateId = null),
                BurnableRopeDef("rope_gate", x = 420f, y = 340f, height = 160f, targetGateId = "gate_vine")
            )
        )
        val engine = GameEngine(level, newSilentAudio())
        assertTrue(engine.player.canUseCandle)
        assertTrue(engine.player.candleLit)

        // Move near curtain rope and wait for burn
        engine.player.x = 250f
        stepSeconds(engine, 0.9f)
        assertTrue("Wall rope curtain should burn", engine.burnableRopes[0].burned)

        // Extinguish candle near second rope -> should NOT burn while unlit
        engine.player.x = 385f
        engine.step(1f / 60f, InputState(candleTogglePressed = true), 1080f, 660f)
        assertFalse(engine.player.candleLit)
        stepSeconds(engine, 0.8f)
        assertFalse("Unlit candle must not burn rope", engine.burnableRopes[1].burned)

        // Re-ignite candle -> burns second rope & opens gate
        engine.step(1f / 60f, InputState(candleTogglePressed = true), 1080f, 660f)
        assertTrue(engine.player.candleLit)
        stepSeconds(engine, 1.4f)
        assertTrue(engine.burnableRopes[1].burned)
        val gate = engine.platforms.first { it.def.id == "gate_vine" }
        assertTrue(gate.openAmount > 0.72f)
    }

    @Test
    fun satchelPickupCapacityDropUseKeyAndThrowDecoyStoneWork() {
        val items = listOf(
            WorldItemDef("i1", WorldItemKind.DECOY_STONE, 200f, 480f, "Stone 1", "Heavy"),
            WorldItemDef("i2", WorldItemKind.DECOY_STONE, 220f, 480f, "Stone 2", "Heavy"),
            WorldItemDef("i3", WorldItemKind.DECOY_STONE, 240f, 480f, "Stone 3", "Heavy"),
            WorldItemDef("i4", WorldItemKind.DECOY_STONE, 260f, 480f, "Stone 4", "Heavy"),
            WorldItemDef("i5", WorldItemKind.DECOY_STONE, 280f, 480f, "Stone 5", "Heavy"),
            WorldItemDef("i6", WorldItemKind.KEY, 300f, 480f, "Iron Key", "Opens gate", keyId = "key_test"),
            WorldItemDef("i7", WorldItemKind.DECOY_STONE, 360f, 480f, "Extra Stone", "Should wait")
        )
        val level = testLevel(
            chapter = 2,
            platforms = listOf(
                PlatformDef("ground", 0f, 500f, 1600f, 180f),
                PlatformDef("door1", 620f, 340f, 24f, 160f, kind = PlatformKind.LOCKED_DOOR, requiredKeyId = "key_test")
            ),
            traps = listOf(
                TrapDef("bt1", 480f, 484f, 44f, 18f, TrapKind.BEAR_TRAP)
            ),
            items = items
        )
        val engine = GameEngine(level, newSilentAudio())
        stepSeconds(engine, 1.5f) { InputState(right = true) }

        // First 6 picked up, 7th rejected when satchel is full (6/6)
        assertEquals(6, engine.satchel.size)
        assertNotNull(engine.statusPrompt)

        // Using KEY far from door rattles lock instead of consuming key
        engine.player.x = 120f
        engine.useSatchelItem("i6")
        assertTrue(engine.satchel.any { it.id == "i6" })
        assertFalse(engine.platforms.first { it.def.id == "door1" }.unlocked)

        // Toss DECOY_STONE from x=280 toward BEAR_TRAP at x=480 -> springs trap!
        engine.player.x = 280f
        engine.player.facing = 1
        engine.useSatchelItem("i1")
        assertEquals(5, engine.satchel.size)
        stepSeconds(engine, 1.2f)
        assertTrue("Thrown decoy stone should spring nearby bear trap", engine.traps[0].triggered)

        // Drop an item while airborne and verify it snaps onto ground floor instead of floating
        engine.player.x = 150f
        engine.player.y = 320f
        engine.dropSatchelItem("i2")
        val dropped = engine.worldItems.last { it.def.id == "i2" }
        assertEquals(484f, dropped.y, 4f)
        assertFalse(dropped.collected)

        // Stand near locked door and unlock with key
        engine.player.x = 580f
        engine.player.y = 432f
        stepSeconds(engine, 0.8f)
        val door = engine.platforms.first { it.def.id == "door1" }
        assertTrue("Door should unlock with key in satchel", door.unlocked)
        assertTrue(door.openAmount > 0.72f)
        assertFalse("Used key removed from satchel", engine.satchel.any { it.id == "i6" })
    }

    @Test
    fun flashlightTurnsRedEyedBatsToAshAndManagesBattery() {
        val level = testLevel(
            chapter = 6,
            mobs = listOf(
                MobDef("bat1", MobKind.BAT, startX = 290f, y = 450f, minX = 260f, maxX = 460f, speed = 70f)
            )
        )
        val engine = GameEngine(level, newSilentAudio())
        assertTrue(engine.player.hasFlashlight)
        assertFalse(engine.player.flashlightOn)

        engine.toggleFlashlight()
        assertTrue(engine.player.flashlightOn)
        engine.player.x = 120f
        engine.player.y = 432f
        engine.player.facing = 1

        stepSeconds(engine, 0.9f)
        assertFalse("Bat caught in flashlight beam should crumble to ash", engine.mobs[0].alive)
        assertTrue("Battery should drain while flashlight is on", engine.player.flashlightBattery < 1f)

        // Drain remaining battery and verify auto-shutoff + recharge
        stepSeconds(engine, 25f)
        assertFalse("Flashlight must turn off when depleted", engine.player.flashlightOn)
        stepSeconds(engine, 2f)
        assertTrue("Battery must recharge when off", engine.player.flashlightBattery > 0.1f)
    }

    @Test
    fun cageSpearTrapBearTrapSnareWatcherAndColossusBehaviorsWork() {
        // 1. Cage Spear trap + Bear Trap blood & respawn
        val trapLvl = testLevel(
            chapter = 4,
            traps = listOf(
                TrapDef("cage1", 260f, 480f, 54f, 20f, TrapKind.CAGE_SPEAR_TRAP),
                TrapDef("bear1", 460f, 482f, 46f, 18f, TrapKind.BEAR_TRAP),
                TrapDef("snare1", 650f, 260f, 24f, 24f, TrapKind.HANGING_SNARE, swingLength = 200f, speed = 0.01f)
            )
        )
        val engine = GameEngine(trapLvl, newSilentAudio())
        var deathCallbacks = 0
        engine.onDeathCallback = { deathCallbacks++ }

        // Step on Cage Spear trap
        engine.player.x = 270f
        stepSeconds(engine, 0.35f)
        assertTrue(engine.dead)
        assertEquals(DeathCause.CAGE_SPEAR, engine.deathCause)
        assertEquals(1, deathCallbacks)

        // Advance past cage death duration (1.95s) -> respawns safely
        stepSeconds(engine, 2.0f)
        assertFalse(engine.dead)
        assertFalse(engine.traps[0].triggered)

        // Step into Bear Trap -> death with blood particles, then respawn resets
        engine.player.x = 468f
        stepSeconds(engine, 0.25f)
        assertTrue(engine.dead)
        assertEquals(DeathCause.BEAR_TRAP, engine.deathCause)
        assertTrue("Bear trap should spray blood particles", engine.particles.isNotEmpty())
        stepSeconds(engine, 2.0f)
        assertFalse(engine.dead)

        // Crouching avoids Hanging Snare
        engine.player.x = 636f
        engine.player.isCrouching = true
        engine.player.height = 38f
        engine.player.y = 462f
        stepSeconds(engine, 0.2f) { InputState(crouchHeld = true) }
        assertFalse("Crouching should dodge hanging snare", engine.dead)

        // Colossus starts dormant and wakes behind Reza without spawn-killing
        val colossusLvl = testLevel(
            chapter = 19,
            worldWidth = 3800f,
            platforms = listOf(PlatformDef("g", 0f, 500f, 3800f, 180f)),
            mobs = listOf(
                MobDef("col", MobKind.COLOSSUS, startX = 900f, y = 500f, minX = 850f, maxX = 3600f, speed = 150f)
            )
        )
        val colEng = GameEngine(colossusLvl, newSilentAudio())
        assertFalse("Colossus must start dormant", colEng.mobs[0].woken)
        colEng.player.x = 1200f
        stepSeconds(colEng, 0.1f)
        assertTrue("Colossus must wake once Reza advances past startX+220", colEng.mobs[0].woken)
        assertTrue("Colossus must emerge behind Reza", colEng.mobs[0].x < colEng.player.x)
        assertFalse("Colossus must not kill Reza instantaneously upon waking", colEng.dead)
    }

    @Test
    fun checkpointsShardAndGoalCallbacksFireCorrectly() {
        var collectedShardTitle: String? = null
        var completedTimeMs = -1L
        var completedDeaths = -1

        val lvl = testLevel(
            chapter = 10,
            checkpoints = listOf(420f to 432f),
            shard = MemoryShardDef("s10", 300f, 440f, "Broken Locket", "You chose the bell."),
            goalX = 760f,
            goalY = 460f
        )
        val engine = GameEngine(lvl, newSilentAudio())
        engine.onShardCollectedCallback = { collectedShardTitle = it.title }
        engine.onCompletedCallback = { t, d ->
            completedTimeMs = t
            completedDeaths = d
        }

        stepSeconds(engine, 3.5f) { InputState(right = true) }
        assertEquals("Broken Locket", collectedShardTitle)
        assertTrue(engine.shardCollectedThisRun)
        assertEquals(0, engine.activeCheckpointIdx)
        assertEquals(420f, engine.checkpointX, 1f)
        assertTrue("Reza should reach the chapter goal", engine.completed)
        assertTrue(completedTimeMs > 0L)
        assertEquals(0, completedDeaths)
    }

    @Test
    fun crowOracleProvidesOfflineOmensForAll20Chapters() {
        val oracle = CrowOracleService()
        for (ch in 1..20) {
            val omen0 = oracle.requestOfflineOmen(ch, 0L)
            val omenManyDeaths = oracle.requestOfflineOmen(ch, 12L)
            assertTrue("Omen blank for ch $ch", omen0.isNotBlank())
            assertTrue("Omen blank with deaths for ch $ch", omenManyDeaths.isNotBlank())
        }
    }

    @Test
    fun moonAndWeatherConfigCoversAllActsAndBloodMoonChapters() {
        assertEquals(WeatherKind.FOREST_MIST_LEAVES, LevelCatalog.getLevel(1).weatherKind)
        assertEquals(MoonKind.PALE_CRESCENT, LevelCatalog.getLevel(1).moonKind)
        assertEquals(WeatherKind.LASHING_RAIN, LevelCatalog.getLevel(7).weatherKind)
        assertEquals(WeatherKind.LASHING_RAIN, LevelCatalog.getLevel(10).weatherKind)
        assertEquals(MoonKind.BLOOD_MOON, LevelCatalog.getLevel(10).moonKind)
        assertEquals(WeatherKind.FOUNDRY_SOOT, LevelCatalog.getLevel(12).weatherKind)
        assertEquals(MoonKind.NONE, LevelCatalog.getLevel(12).moonKind)
        assertEquals(WeatherKind.ASH_STORM, LevelCatalog.getLevel(17).weatherKind)
        assertEquals(MoonKind.BLOOD_MOON, LevelCatalog.getLevel(17).moonKind)
        assertEquals(MoonKind.BLOOD_MOON, LevelCatalog.getLevel(20).moonKind)
        assertEquals(MoonKind.FULL_HARVEST, LevelCatalog.getLevel(18).moonKind)
    }
}

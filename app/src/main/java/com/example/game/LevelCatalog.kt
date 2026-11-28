package com.example.game

import com.example.story.StoryAct
import com.example.story.StoryScript

object LevelCatalog {

    private val levels: Map<Int, LevelDef> by lazy {
        (1..20).associateWith { ch -> buildChapter(ch) }
    }

    fun getLevel(chapter: Int): LevelDef =
        levels[chapter.coerceIn(1, 20)] ?: levels.getValue(1)

    private fun buildChapter(chapter: Int): LevelDef {
        val story = StoryScript.getChapter(chapter)
        val act = story.act
        return when (chapter) {
            1 -> ch1WakingInAsh(story.title, act)
            2 -> ch2IronTeeth(story.title, act)
            3 -> ch3HangingOrchard(story.title, act)
            4 -> ch4CandleBearer(story.title, act)
            5 -> ch5EightLegsInMist(story.title, act)
            6 -> ch6DrownedLanterns(story.title, act)
            7 -> ch7MireStalker(story.title, act)
            8 -> ch8BridgeOfBones(story.title, act)
            9 -> ch9SecondOmen(story.title, act)
            10 -> ch10Floodgate(story.title, act)
            11 -> ch11TeethOfBrass(story.title, act)
            12 -> ch12LanternWardens(story.title, act)
            13 -> ch13GravityPendulum(story.title, act)
            14 -> ch14TruthInWax(story.title, act)
            15 -> ch15HeartOfGears(story.title, act)
            16 -> ch16AshRain(story.title, act)
            17 -> ch17ChoirOfShadows(story.title, act)
            18 -> ch18BellTowerAscent(story.title, act)
            19 -> ch19FinalCandle(story.title, act)
            else -> ch20BeyondTheVeil(story.title, act)
        }
    }

    // Ch 1: Mist Forest Awakening — introduces chasms, bear traps, crates, spike pit, and hidden spring floor
    private fun ch1WakingInAsh(title: String, act: StoryAct) = LevelDef(
        chapter = 1, title = title, act = act, worldWidth = 3150f,
        spawnX = 110f, spawnY = 430f, goalX = 2980f, goalY = 420f,
        checkpoints = listOf(1080f to 430f, 2050f to 410f),
        platforms = listOf(
            PlatformDef("g1", 0f, 500f, 540f, 300f),
            PlatformDef("g2", 650f, 470f, 340f, 330f),
            PlatformDef("g3", 1070f, 500f, 520f, 300f),
            PlatformDef("g4", 1700f, 455f, 230f, 345f),
            PlatformDef("g5", 2030f, 480f, 520f, 320f),
            PlatformDef("cr1", 2635f, 480f, 160f, 26f, PlatformKind.CRUMBLING),
            PlatformDef("g6", 2870f, 490f, 320f, 310f)
        ),
        crates = listOf(CrateDef("c1", 1230f, 444f)),
        traps = listOf(
            TrapDef("t1", 815f, 448f, kind = TrapKind.BEAR_TRAP),
            TrapDef("t2", 1420f, 476f, width = 70f, height = 24f, kind = TrapKind.SPIKE_PIT),
            TrapDef("t3", 2290f, 470f, width = 76f, height = 14f, kind = TrapKind.SPRING_SPIKE_FLOOR)
        ),
        plates = emptyList(), ropes = emptyList(), mobs = emptyList(),
        props = listOf(
            PropDef(190f, 500f, 1.2f, PropKind.DEAD_TREE),
            PropDef(420f, 210f, 1.0f, PropKind.HANGING_CAGE),
            PropDef(900f, 195f, 1.15f, PropKind.HANGING_CAGE),
            PropDef(1810f, 455f, 1.3f, PropKind.DEAD_TREE),
            PropDef(2450f, 480f, 1.15f, PropKind.DEAD_TREE)
        ),
        hintText = "Move through the mist. Leap across chasms, push crates with GRAB, and sprint past rattling iron plates.",
        shard = MemoryShardDef("s1", 1810f, 360f, "Brass Whistle", "Your father's brass whistle, cold and silent in the ash.")
    )

    // Ch 2: Iron Teeth — bear traps, crate plate gate, catwalk, and first hanging snare noose
    private fun ch2IronTeeth(title: String, act: StoryAct) = LevelDef(
        chapter = 2, title = title, act = act, worldWidth = 3350f,
        spawnX = 100f, spawnY = 430f, goalX = 3180f, goalY = 415f,
        checkpoints = listOf(1180f to 430f, 2240f to 410f),
        platforms = listOf(
            PlatformDef("g1", 0f, 500f, 700f, 300f),
            PlatformDef("g2", 810f, 500f, 580f, 300f),
            PlatformDef("ledge1", 1060f, 398f, 180f, 26f, PlatformKind.WOOD_BRIDGE),
            PlatformDef("g3", 1490f, 500f, 490f, 300f),
            PlatformDef("gate1", 1900f, 340f, 32f, 160f, PlatformKind.GATE_DOOR),
            PlatformDef("g4", 1980f, 480f, 650f, 320f),
            PlatformDef("bridge1", 2720f, 470f, 180f, 26f, PlatformKind.WOOD_BRIDGE),
            PlatformDef("g5", 2985f, 485f, 400f, 315f)
        ),
        crates = listOf(
            CrateDef("c1", 260f, 444f),
            CrateDef("c2", 1570f, 444f)
        ),
        traps = listOf(
            TrapDef("bt1", 480f, 478f, kind = TrapKind.BEAR_TRAP),
            TrapDef("bt2", 950f, 478f, kind = TrapKind.BEAR_TRAP),
            TrapDef("sn1", 2180f, 300f, swingLength = 134f, kind = TrapKind.HANGING_SNARE, speed = 1.9f),
            TrapDef("bt3", 2440f, 458f, kind = TrapKind.BEAR_TRAP),
            TrapDef("sp1", 3060f, 461f, width = 76f, height = 24f, kind = TrapKind.SPIKE_PIT)
        ),
        plates = listOf(PressurePlateDef("p1", 1760f, 492f, targetGateId = "gate1")),
        ropes = emptyList(), mobs = emptyList(),
        props = listOf(
            PropDef(320f, 500f, 1.1f, PropKind.DEAD_TREE),
            PropDef(1680f, 500f, 1.0f, PropKind.WOOD_TOWER),
            PropDef(2180f, 185f, 1.0f, PropKind.HANGING_CAGE),
            PropDef(2530f, 480f, 1.25f, PropKind.DEAD_TREE)
        ),
        hintText = "Push crates onto traps or open your SATCHEL to toss decoy stones. Hold CROUCH to duck beneath snares.",
        shard = MemoryShardDef("s2", 1145f, 338f, "Torn Apron Ribbon", "Your mother tied this ribbon around your wrist before the mist came."),
        items = listOf(
            WorldItemDef("stone2", WorldItemKind.DECOY_STONE, 390f, 484f, "Decoy Stone", "Toss from your satchel to snap bear traps from afar.")
        )
    )

    // Ch 3: Hanging Orchard — introduces the Conical-Hat Spearman Cage Trap (step-stone ambush!)
    private fun ch3HangingOrchard(title: String, act: StoryAct) = LevelDef(
        chapter = 3, title = title, act = act, worldWidth = 3550f,
        spawnX = 90f, spawnY = 430f, goalX = 3380f, goalY = 410f,
        checkpoints = listOf(1300f to 415f, 2400f to 405f),
        platforms = listOf(
            PlatformDef("g1", 0f, 500f, 520f, 300f),
            PlatformDef("g2", 790f, 480f, 340f, 320f),
            PlatformDef("c1", 1200f, 490f, 240f, 28f, PlatformKind.CRUMBLING),
            PlatformDef("g3", 1530f, 480f, 520f, 320f),
            PlatformDef("g4", 2260f, 475f, 620f, 325f),
            PlatformDef("bridge1", 2965f, 465f, 175f, 26f, PlatformKind.WOOD_BRIDGE),
            PlatformDef("g5", 3225f, 480f, 360f, 320f)
        ),
        crates = listOf(CrateDef("c_log", 1620f, 424f)),
        traps = listOf(
            TrapDef("sp1", 910f, 456f, width = 76f, height = 24f, kind = TrapKind.SPIKE_PIT),
            TrapDef("sc1", 1820f, 245f, swingLength = 180f, kind = TrapKind.PENDULUM_SCYTHE, speed = 2.1f),
            TrapDef("cage1", 2520f, 463f, width = 58f, height = 14f, kind = TrapKind.CAGE_SPEAR_TRAP),
            TrapDef("sn1", 2750f, 295f, swingLength = 134f, kind = TrapKind.HANGING_SNARE, speed = 2.0f)
        ),
        plates = emptyList(),
        ropes = listOf(
            RopeDef("r1", 650f, 190f, 210f),
            RopeDef("r2", 2150f, 180f, 210f)
        ),
        mobs = emptyList(),
        props = listOf(
            PropDef(230f, 500f, 1.25f, PropKind.DEAD_TREE),
            PropDef(640f, 185f, 1.1f, PropKind.HANGING_CAGE),
            PropDef(1560f, 480f, 1.2f, PropKind.DEAD_TREE),
            PropDef(2350f, 475f, 1.15f, PropKind.DEAD_TREE)
        ),
        hintText = "Watch for rigged trigger stones beneath suspended cages—leap over or toss a decoy stone from your SATCHEL!",
        shard = MemoryShardDef("s3", 1620f, 365f, "Charred Lullaby Page", "Sheet music burned at the edges, hummed beneath the orchard trees."),
        hasLightning = true,
        items = listOf(
            WorldItemDef("stone3", WorldItemKind.DECOY_STONE, 2380f, 459f, "Decoy Stone", "Toss ahead to spring the cage ambush safely.")
        )
    )

    // Ch 4: Candle Bearer — Wise Crow Shrine, darkness, burnable ropes, cage spear trap & spring floor
    private fun ch4CandleBearer(title: String, act: StoryAct) = LevelDef(
        chapter = 4, title = title, act = act, worldWidth = 3650f,
        spawnX = 95f, spawnY = 430f, goalX = 3480f, goalY = 415f,
        checkpoints = listOf(1220f to 420f, 2450f to 405f),
        platforms = listOf(
            PlatformDef("g1", 0f, 500f, 680f, 300f),
            PlatformDef("shrine", 770f, 470f, 580f, 330f),
            PlatformDef("g2", 1450f, 490f, 540f, 310f),
            PlatformDef("gate_crow", 1900f, 330f, 34f, 160f, PlatformKind.GATE_DOOR),
            PlatformDef("g3", 1960f, 475f, 700f, 325f),
            PlatformDef("c1", 2750f, 475f, 200f, 26f, PlatformKind.CRUMBLING),
            PlatformDef("g4", 3040f, 480f, 640f, 320f)
        ),
        crates = listOf(CrateDef("c1", 1560f, 434f), CrateDef("c2", 2140f, 419f)),
        traps = listOf(
            TrapDef("bt1", 490f, 478f, kind = TrapKind.BEAR_TRAP),
            TrapDef("cage1", 2320f, 463f, width = 58f, height = 14f, kind = TrapKind.CAGE_SPEAR_TRAP),
            TrapDef("sp1", 2560f, 451f, width = 84f, height = 24f, kind = TrapKind.SPIKE_PIT),
            TrapDef("sf1", 3220f, 470f, width = 76f, height = 14f, kind = TrapKind.SPRING_SPIKE_FLOOR)
        ),
        plates = listOf(PressurePlateDef("p1", 1760f, 482f, targetGateId = "gate_crow")),
        ropes = emptyList(),
        mobs = listOf(
            MobDef("bat4", MobKind.BAT, 2240f, 360f, 2040f, 2480f, 135f)
        ),
        props = listOf(
            PropDef(1050f, 470f, 1.15f, PropKind.WISE_CROW_SHRINE),
            PropDef(320f, 500f, 1.1f, PropKind.DEAD_TREE),
            PropDef(2050f, 200f, 1.0f, PropKind.HANGING_CAGE),
            PropDef(3350f, 480f, 1.2f, PropKind.DEAD_TREE)
        ),
        hintText = "Take the Flashlight from the shrine! Tap LIGHT to pierce darkness and turn Red-Eyed Bats to ash.",
        shard = MemoryShardDef("s4", 1120f, 375f, "Crow's Wax Seal", "Black wax stamped with three rings—the mark of the Bell-Keepers."),
        burnableRopes = listOf(BurnableRopeDef("br4", 1310f, 320f, 150f)),
        darknessAlpha = 0.42f,
        items = listOf(
            WorldItemDef("flashlight4", WorldItemKind.FLASHLIGHT, 1140f, 454f, "Brass Flashlight", "Cuts deep darkness and disintegrates Red-Eyed Bats into ash.")
        )
    )

    // Ch 5: Eight Legs in Mist — Weavers, hanging snares, crumbling span, cage spear trap
    private fun ch5EightLegsInMist(title: String, act: StoryAct) = LevelDef(
        chapter = 5, title = title, act = act, worldWidth = 3850f,
        spawnX = 110f, spawnY = 430f, goalX = 3680f, goalY = 415f,
        checkpoints = listOf(1450f to 420f, 2600f to 410f),
        platforms = listOf(
            PlatformDef("g1", 0f, 500f, 880f, 300f),
            PlatformDef("c1", 965f, 500f, 220f, 28f, PlatformKind.CRUMBLING),
            PlatformDef("g2", 1270f, 490f, 700f, 310f),
            PlatformDef("g3", 2160f, 480f, 740f, 320f),
            PlatformDef("lock5", 2790f, 320f, 34f, 160f, PlatformKind.LOCKED_DOOR, requiredKeyId = "k5"),
            PlatformDef("c2", 2990f, 480f, 200f, 26f, PlatformKind.CRUMBLING),
            PlatformDef("g4", 3280f, 485f, 600f, 315f)
        ),
        crates = listOf(CrateDef("c1", 1540f, 434f)),
        traps = listOf(
            TrapDef("bt1", 650f, 478f, kind = TrapKind.BEAR_TRAP),
            TrapDef("sn1", 1740f, 310f, swingLength = 134f, kind = TrapKind.HANGING_SNARE, speed = 2.1f),
            TrapDef("bt2", 1840f, 468f, kind = TrapKind.BEAR_TRAP),
            TrapDef("cage1", 2380f, 468f, width = 58f, height = 14f, kind = TrapKind.CAGE_SPEAR_TRAP),
            TrapDef("sp1", 3460f, 461f, width = 85f, height = 24f, kind = TrapKind.SPIKE_PIT)
        ),
        plates = emptyList(),
        ropes = listOf(RopeDef("r1", 2065f, 190f, 210f)),
        mobs = listOf(
            MobDef("weaver1", MobKind.WEAVER, startX = 480f, y = 500f, minX = 260f, maxX = 830f, speed = 138f),
            MobDef("bat5", MobKind.BAT, startX = 2280f, y = 365f, minX = 2180f, maxX = 2550f, speed = 145f),
            MobDef("weaver2", MobKind.WEAVER, startX = 2640f, y = 480f, minX = 2470f, maxX = 2760f, speed = 152f)
        ),
        props = listOf(
            PropDef(340f, 500f, 1.3f, PropKind.DEAD_TREE),
            PropDef(1420f, 490f, 1.1f, PropKind.WOOD_TOWER),
            PropDef(3360f, 485f, 1.25f, PropKind.DEAD_TREE)
        ),
        hintText = "Find the Iron Key for your satchel to unlock the sealed door. Shine LIGHT on attacking Black Bats!",
        shard = MemoryShardDef("s5", 1545f, 350f, "Silver Pocket Watch", "Its hands stopped at twelve minutes past midnight."),
        hasLightning = true,
        darknessAlpha = 0.36f,
        items = listOf(
            WorldItemDef("key5", WorldItemKind.KEY, 1400f, 474f, "Orchard Iron Key", "Unlocks the iron gate guarding the crumbling crossing.", keyId = "k5")
        )
    )

    // Ch 6: Drowned Lanterns — Moving rafts, ceiling stone crusher, spring spikes, burnable rope & gate
    private fun ch6DrownedLanterns(title: String, act: StoryAct) = LevelDef(
        chapter = 6, title = title, act = act, worldWidth = 3750f,
        spawnX = 90f, spawnY = 430f, goalX = 3580f, goalY = 415f,
        checkpoints = listOf(1320f to 415f, 2520f to 390f),
        platforms = listOf(
            PlatformDef("g1", 0f, 500f, 500f, 300f),
            PlatformDef("raft1", 590f, 490f, 150f, 26f, PlatformKind.MOVING_RAFT, moveRangeX = 180f, moveSpeed = 1.15f),
            PlatformDef("g2", 970f, 490f, 480f, 310f),
            PlatformDef("raft2", 1530f, 470f, 150f, 26f, PlatformKind.MOVING_RAFT, moveRangeY = 95f, moveSpeed = 1.35f),
            PlatformDef("g3", 1770f, 450f, 480f, 350f),
            PlatformDef("gate1", 2160f, 290f, 32f, 160f, PlatformKind.GATE_DOOR),
            PlatformDef("g4", 2300f, 465f, 640f, 335f),
            PlatformDef("raft3", 3020f, 465f, 150f, 26f, PlatformKind.MOVING_RAFT, moveRangeX = 150f, moveSpeed = 1.45f),
            PlatformDef("g5", 3360f, 480f, 420f, 320f)
        ),
        crates = listOf(CrateDef("c1", 1860f, 394f)),
        traps = listOf(
            TrapDef("sp1", 1140f, 466f, width = 76f, height = 24f, kind = TrapKind.SPIKE_PIT),
            TrapDef("crush1", 2620f, 255f, width = 74f, height = 54f, swingLength = 156f, kind = TrapKind.CEILING_CRUSHER, speed = 1.0f),
            TrapDef("sf1", 2800f, 455f, width = 76f, height = 14f, kind = TrapKind.SPRING_SPIKE_FLOOR)
        ),
        plates = listOf(PressurePlateDef("p1", 2040f, 442f, targetGateId = "gate1")),
        ropes = emptyList(),
        mobs = listOf(
            MobDef("bat6", MobKind.BAT, 2520f, 350f, 2360f, 2760f, 148f)
        ),
        props = listOf(
            PropDef(1050f, 490f, 1.15f, PropKind.WOOD_TOWER),
            PropDef(200f, 210f, 1f, PropKind.HANGING_CAGE),
            PropDef(2450f, 465f, 1.1f, PropKind.WOOD_TOWER)
        ),
        shard = MemoryShardDef("s6", 1060f, 385f, "Drowned Lantern Glass", "Saltwater still gleams inside the cracked lantern lens."),
        burnableRopes = listOf(BurnableRopeDef("br6", 1390f, 340f, 150f)),
        darknessAlpha = 0.38f,
        items = listOf(
            WorldItemDef("stone6", WorldItemKind.DECOY_STONE, 2390f, 449f, "Drowned Pebble", "Toss ahead to trigger hidden floor traps.")
        )
    )

    // Ch 7: Mire Stalker — Dual Hounds, elevated catwalks, hanging snare & cage spear trap
    private fun ch7MireStalker(title: String, act: StoryAct) = LevelDef(
        chapter = 7, title = title, act = act, worldWidth = 3850f,
        spawnX = 95f, spawnY = 430f, goalX = 3680f, goalY = 415f,
        checkpoints = listOf(1370f to 420f, 2720f to 410f),
        platforms = listOf(
            PlatformDef("g1", 0f, 500f, 920f, 300f),
            PlatformDef("high1", 430f, 396f, 190f, 24f, PlatformKind.WOOD_BRIDGE),
            PlatformDef("g2", 1040f, 490f, 750f, 310f),
            PlatformDef("high2", 1320f, 386f, 220f, 24f, PlatformKind.WOOD_BRIDGE),
            PlatformDef("g3", 1910f, 485f, 980f, 315f),
            PlatformDef("lock7", 2620f, 325f, 34f, 160f, PlatformKind.LOCKED_DOOR, requiredKeyId = "k7"),
            PlatformDef("cr1", 2980f, 480f, 200f, 26f, PlatformKind.CRUMBLING),
            PlatformDef("g4", 3270f, 480f, 610f, 320f)
        ),
        crates = listOf(CrateDef("c1", 330f, 444f), CrateDef("c2", 1220f, 434f)),
        traps = listOf(
            TrapDef("bt1", 1620f, 468f, kind = TrapKind.BEAR_TRAP),
            TrapDef("sp1", 2290f, 461f, width = 82f, height = 24f, kind = TrapKind.SPIKE_PIT),
            TrapDef("cage1", 2790f, 473f, width = 58f, height = 14f, kind = TrapKind.CAGE_SPEAR_TRAP),
            TrapDef("sn1", 3440f, 300f, swingLength = 134f, kind = TrapKind.HANGING_SNARE, speed = 2.2f)
        ),
        plates = emptyList(), ropes = emptyList(),
        mobs = listOf(
            MobDef("hound1", MobKind.HOUND, startX = 760f, y = 500f, minX = 480f, maxX = 880f, speed = 185f),
            MobDef("bat7", MobKind.BAT, startX = 2000f, y = 365f, minX = 1920f, maxX = 2220f, speed = 152f),
            MobDef("hound2", MobKind.HOUND, startX = 2120f, y = 485f, minX = 1940f, maxX = 2250f, speed = 205f)
        ),
        props = listOf(
            PropDef(250f, 500f, 1.2f, PropKind.DEAD_TREE),
            PropDef(1420f, 490f, 1.1f, PropKind.WOOD_TOWER),
            PropDef(3380f, 480f, 1.2f, PropKind.DEAD_TREE)
        ),
        hintText = "Climb onto the wooden catwalks for the Mire Key, then burn away Bats with your Flashlight.",
        shard = MemoryShardDef("s7", 1430f, 326f, "Carved Wooden Bird", "You carved this sparrow with your father on a winter evening."),
        hasLightning = true,
        darknessAlpha = 0.36f,
        items = listOf(
            WorldItemDef("key7", WorldItemKind.KEY, 1490f, 370f, "Mire Brass Key", "Unlocks the iron gate past the mire.", keyId = "k7")
        )
    )

    // Ch 8: Bridge of Bones — Crumbling chasm bridges, scythes, saw, crusher & spring spikes
    private fun ch8BridgeOfBones(title: String, act: StoryAct) = LevelDef(
        chapter = 8, title = title, act = act, worldWidth = 3950f,
        spawnX = 90f, spawnY = 430f, goalX = 3780f, goalY = 415f,
        checkpoints = listOf(1340f to 415f, 2650f to 415f),
        platforms = listOf(
            PlatformDef("g1", 0f, 500f, 480f, 300f),
            PlatformDef("cr1", 570f, 490f, 210f, 26f, PlatformKind.CRUMBLING),
            PlatformDef("cr2", 870f, 470f, 210f, 26f, PlatformKind.CRUMBLING),
            PlatformDef("g2", 1180f, 485f, 540f, 315f),
            PlatformDef("cr3", 1810f, 485f, 210f, 26f, PlatformKind.CRUMBLING),
            PlatformDef("g3", 2110f, 485f, 820f, 315f),
            PlatformDef("cr4", 3020f, 475f, 210f, 26f, PlatformKind.CRUMBLING),
            PlatformDef("g4", 3320f, 480f, 660f, 320f)
        ),
        crates = listOf(CrateDef("c1", 2180f, 429f)),
        traps = listOf(
            TrapDef("sc1", 675f, 220f, swingLength = 185f, kind = TrapKind.PENDULUM_SCYTHE, speed = 2.3f),
            TrapDef("sc2", 1460f, 210f, swingLength = 195f, kind = TrapKind.PENDULUM_SCYTHE, phaseOffset = 1.2f, speed = 2.4f),
            TrapDef("saw1", 2430f, 470f, radius = 34f, kind = TrapKind.SAW_BLADE, speed = 3.2f),
            TrapDef("crush1", 2730f, 275f, width = 74f, height = 54f, swingLength = 156f, kind = TrapKind.CEILING_CRUSHER, speed = 1.1f),
            TrapDef("sf1", 3520f, 470f, width = 76f, height = 14f, kind = TrapKind.SPRING_SPIKE_FLOOR)
        ),
        plates = emptyList(), ropes = emptyList(),
        mobs = listOf(
            MobDef("bat8a", MobKind.BAT, 1540f, 360f, 1360f, 1680f, 155f),
            MobDef("bat8b", MobKind.BAT, 2820f, 365f, 2560f, 2900f, 160f)
        ),
        props = listOf(
            PropDef(1240f, 485f, 1.2f, PropKind.WOOD_TOWER),
            PropDef(220f, 190f, 1f, PropKind.HANGING_CAGE),
            PropDef(3440f, 210f, 1.1f, PropKind.HANGING_CAGE)
        ),
        hintText = "Crouch beneath low scythe arcs across the crumbling bridge.",
        shard = MemoryShardDef("s8", 1265f, 395f, "Shattered Bell Clapper", "Iron from the first village bell that cracked during the storm."),
        hasLightning = true,
        darknessAlpha = 0.38f,
        items = listOf(
            WorldItemDef("stone8", WorldItemKind.DECOY_STONE, 3400f, 464f, "Bone Pebble", "Toss onto rattling floor plates before crossing.")
        )
    )

    // Ch 9: Second Omen — Crow Shrine #2, raft, burnable tether, cage trap, snare & Hound
    private fun ch9SecondOmen(title: String, act: StoryAct) = LevelDef(
        chapter = 9, title = title, act = act, worldWidth = 3900f,
        spawnX = 95f, spawnY = 430f, goalX = 3730f, goalY = 415f,
        checkpoints = listOf(1380f to 420f, 2500f to 415f),
        platforms = listOf(
            PlatformDef("g1", 0f, 500f, 650f, 300f),
            PlatformDef("shrine", 760f, 480f, 520f, 320f),
            PlatformDef("g2", 1360f, 490f, 540f, 310f),
            PlatformDef("raft", 1980f, 475f, 160f, 26f, PlatformKind.MOVING_RAFT, moveRangeX = 210f, moveSpeed = 1.4f),
            PlatformDef("g3", 2420f, 485f, 700f, 315f),
            PlatformDef("lock9", 3060f, 325f, 34f, 160f, PlatformKind.LOCKED_DOOR, requiredKeyId = "k9"),
            PlatformDef("g4", 3220f, 480f, 710f, 320f)
        ),
        crates = listOf(CrateDef("c1", 1460f, 434f)),
        traps = listOf(
            TrapDef("bt1", 430f, 478f, kind = TrapKind.BEAR_TRAP),
            TrapDef("sc1", 1680f, 220f, swingLength = 190f, kind = TrapKind.PENDULUM_SCYTHE, speed = 2.4f),
            TrapDef("cage1", 2950f, 473f, width = 58f, height = 14f, kind = TrapKind.CAGE_SPEAR_TRAP),
            TrapDef("sn1", 3420f, 300f, swingLength = 134f, kind = TrapKind.HANGING_SNARE, speed = 2.3f)
        ),
        plates = emptyList(), ropes = emptyList(),
        mobs = listOf(
            MobDef("hound1", MobKind.HOUND, 2660f, 485f, 2460f, 2860f, 195f),
            MobDef("bat9", MobKind.BAT, 2760f, 365f, 2520f, 2940f, 160f)
        ),
        props = listOf(
            PropDef(1020f, 480f, 1.2f, PropKind.WISE_CROW_SHRINE),
            PropDef(220f, 500f, 1.2f, PropKind.DEAD_TREE),
            PropDef(3320f, 480f, 1.2f, PropKind.DEAD_TREE)
        ),
        shard = MemoryShardDef("s9", 1020f, 375f, "Omen Feather", "A pale crow feather that never gathers dust or ash."),
        burnableRopes = listOf(BurnableRopeDef("br9", 1830f, 340f, 150f)),
        darknessAlpha = 0.40f,
        items = listOf(
            WorldItemDef("key9", WorldItemKind.KEY, 1540f, 474f, "Omen Gate Key", "Opens the locked gate beyond the Hound.", keyId = "k9")
        )
    )

    // Ch 10: Floodgate — Weaver + Hound + rafts + gate + ceiling crusher + cage spear trap
    private fun ch10Floodgate(title: String, act: StoryAct) = LevelDef(
        chapter = 10, title = title, act = act, worldWidth = 4100f,
        spawnX = 95f, spawnY = 430f, goalX = 3930f, goalY = 415f,
        checkpoints = listOf(1450f to 415f, 2760f to 415f),
        platforms = listOf(
            PlatformDef("g1", 0f, 500f, 700f, 300f),
            PlatformDef("raft1", 790f, 490f, 150f, 26f, PlatformKind.MOVING_RAFT, moveRangeX = 160f, moveSpeed = 1.5f),
            PlatformDef("g2", 1180f, 490f, 740f, 310f),
            PlatformDef("gate1", 1830f, 330f, 34f, 160f, PlatformKind.GATE_DOOR),
            PlatformDef("cr1", 2010f, 485f, 220f, 26f, PlatformKind.CRUMBLING),
            PlatformDef("g3", 2320f, 485f, 820f, 315f),
            PlatformDef("g4", 3240f, 480f, 890f, 320f)
        ),
        crates = listOf(CrateDef("c1", 1280f, 434f)),
        traps = listOf(
            TrapDef("sp1", 430f, 476f, width = 80f, height = 24f, kind = TrapKind.SPIKE_PIT),
            TrapDef("saw1", 2560f, 470f, radius = 34f, kind = TrapKind.SAW_BLADE, speed = 3.5f),
            TrapDef("crush1", 2960f, 275f, width = 74f, height = 54f, swingLength = 156f, kind = TrapKind.CEILING_CRUSHER, speed = 1.15f),
            TrapDef("cage1", 3460f, 468f, width = 58f, height = 14f, kind = TrapKind.CAGE_SPEAR_TRAP)
        ),
        plates = listOf(PressurePlateDef("p1", 1680f, 482f, targetGateId = "gate1")),
        ropes = emptyList(),
        mobs = listOf(
            MobDef("weaver", MobKind.WEAVER, 560f, 500f, 240f, 660f, 155f),
            MobDef("bat10a", MobKind.BAT, 1560f, 365f, 1380f, 1780f, 162f),
            MobDef("bat10b", MobKind.BAT, 2720f, 365f, 2480f, 2920f, 165f),
            MobDef("hound", MobKind.HOUND, 3680f, 480f, 3550f, 3860f, 215f)
        ),
        props = listOf(
            PropDef(1380f, 490f, 1.25f, PropKind.WOOD_TOWER),
            PropDef(220f, 200f, 1f, PropKind.HANGING_CAGE),
            PropDef(3340f, 480f, 1.2f, PropKind.WOOD_TOWER)
        ),
        shard = MemoryShardDef("s10", 1460f, 365f, "Floodgate Ledger", "Thirty-two village names crossed out in wet black ink."),
        hasLightning = true,
        darknessAlpha = 0.40f,
        items = listOf(
            WorldItemDef("stone10", WorldItemKind.DECOY_STONE, 3340f, 464f, "River Stone", "Springs traps ahead before the Hound's lair.")
        )
    )

    // Ch 11: Teeth of Brass — Clockwork Act III begins: saws, crushers, vertical raft, spring floor
    private fun ch11TeethOfBrass(title: String, act: StoryAct) = LevelDef(
        chapter = 11, title = title, act = act, worldWidth = 4150f,
        spawnX = 95f, spawnY = 430f, goalX = 3980f, goalY = 400f,
        checkpoints = listOf(1450f to 415f, 2850f to 390f),
        platforms = listOf(
            PlatformDef("g1", 0f, 500f, 880f, 300f),
            PlatformDef("high1", 400f, 398f, 210f, 26f, PlatformKind.WOOD_BRIDGE),
            PlatformDef("g2", 1000f, 490f, 860f, 310f),
            PlatformDef("raft1", 1950f, 470f, 160f, 26f, PlatformKind.MOVING_RAFT, moveRangeY = 110f, moveSpeed = 1.6f),
            PlatformDef("g3", 2200f, 460f, 860f, 340f),
            PlatformDef("lock11", 2980f, 300f, 34f, 160f, PlatformKind.LOCKED_DOOR, requiredKeyId = "k11"),
            PlatformDef("g4", 3160f, 465f, 1020f, 335f)
        ),
        crates = listOf(CrateDef("c1", 280f, 444f), CrateDef("c2", 1120f, 434f)),
        traps = listOf(
            TrapDef("saw1", 510f, 485f, radius = 36f, kind = TrapKind.SAW_BLADE, speed = 3.8f),
            TrapDef("saw2", 1360f, 475f, radius = 38f, kind = TrapKind.SAW_BLADE, speed = 4.0f),
            TrapDef("sc1", 1620f, 200f, swingLength = 200f, kind = TrapKind.PENDULUM_SCYTHE, speed = 2.6f),
            TrapDef("crush1", 2440f, 250f, width = 74f, height = 54f, swingLength = 156f, kind = TrapKind.CEILING_CRUSHER, speed = 1.2f),
            TrapDef("saw3", 2680f, 445f, radius = 36f, kind = TrapKind.SAW_BLADE, speed = 4.2f),
            TrapDef("sf1", 3420f, 455f, width = 76f, height = 14f, kind = TrapKind.SPRING_SPIKE_FLOOR),
            TrapDef("crush2", 3690f, 255f, width = 74f, height = 54f, swingLength = 156f, phaseOffset = 1.4f, kind = TrapKind.CEILING_CRUSHER, speed = 1.25f)
        ),
        plates = emptyList(), ropes = emptyList(),
        mobs = listOf(
            MobDef("bat11", MobKind.BAT, 2520f, 340f, 2300f, 2820f, 168f)
        ),
        props = listOf(
            PropDef(350f, 280f, 1.3f, PropKind.GEAR_SILHOUETTE),
            PropDef(1450f, 250f, 1.5f, PropKind.GEAR_SILHOUETTE),
            PropDef(3300f, 240f, 1.4f, PropKind.GEAR_SILHOUETTE)
        ),
        shard = MemoryShardDef("s11", 505f, 338f, "Brass Gear Tooth", "Stamped with the blueprint serial of the Bell-Keepers' engine."),
        darknessAlpha = 0.40f,
        items = listOf(
            WorldItemDef("key11", WorldItemKind.KEY, 560f, 382f, "Clockwork Brass Key", "Unlocks the vault door past the third saw blade.", keyId = "k11")
        )
    )

    // Ch 12: Lantern Wardens — Blind Watchers + crates + snare + cage spear ambush
    private fun ch12LanternWardens(title: String, act: StoryAct) = LevelDef(
        chapter = 12, title = title, act = act, worldWidth = 4200f,
        spawnX = 95f, spawnY = 430f, goalX = 4030f, goalY = 415f,
        checkpoints = listOf(1490f to 420f, 2880f to 410f),
        platforms = listOf(
            PlatformDef("g1", 0f, 500f, 1080f, 300f),
            PlatformDef("g2", 1200f, 490f, 840f, 310f),
            PlatformDef("gate1", 1960f, 330f, 32f, 160f, PlatformKind.GATE_DOOR),
            PlatformDef("g3", 2060f, 485f, 940f, 315f),
            PlatformDef("g4", 3100f, 480f, 1130f, 320f)
        ),
        crates = listOf(CrateDef("c1", 360f, 444f), CrateDef("c2", 1360f, 434f), CrateDef("c3", 3220f, 424f)),
        traps = listOf(
            TrapDef("bt1", 890f, 478f, kind = TrapKind.BEAR_TRAP),
            TrapDef("sp1", 2520f, 461f, width = 85f, height = 24f, kind = TrapKind.SPIKE_PIT),
            TrapDef("sn1", 2740f, 305f, swingLength = 134f, kind = TrapKind.HANGING_SNARE, speed = 2.35f),
            TrapDef("cage1", 3580f, 468f, width = 58f, height = 14f, kind = TrapKind.CAGE_SPEAR_TRAP)
        ),
        plates = listOf(PressurePlateDef("p1", 1830f, 482f, targetGateId = "gate1")),
        ropes = emptyList(),
        mobs = listOf(
            MobDef("w1", MobKind.WATCHER, 690f, 340f, 450f, 950f, 95f),
            MobDef("bat12a", MobKind.BAT, 1560f, 365f, 1360f, 1840f, 170f),
            MobDef("w2", MobKind.WATCHER, 2320f, 330f, 2100f, 2680f, 115f),
            MobDef("bat12b", MobKind.BAT, 3450f, 355f, 3260f, 3660f, 172f),
            MobDef("w3", MobKind.WATCHER, 3760f, 325f, 3380f, 3920f, 120f)
        ),
        props = listOf(
            PropDef(520f, 260f, 1.4f, PropKind.GEAR_SILHOUETTE),
            PropDef(1650f, 240f, 1.2f, PropKind.GEAR_SILHOUETTE),
            PropDef(3400f, 240f, 1.5f, PropKind.GEAR_SILHOUETTE)
        ),
        hintText = "Snuff your CANDLE around Watchers—and sweep your Flashlight over swooping Black Bats!",
        shard = MemoryShardDef("s12", 980f, 415f, "Blindfold Linen", "Worn by the Watchers so they only hunt candlelight and motion."),
        darknessAlpha = 0.44f
    )

    // Ch 13: Gravity Pendulum — Scythe gauntlets, crumbling spans, crushers, rope swing & burnable tether
    private fun ch13GravityPendulum(title: String, act: StoryAct) = LevelDef(
        chapter = 13, title = title, act = act, worldWidth = 4300f,
        spawnX = 95f, spawnY = 430f, goalX = 4130f, goalY = 410f,
        checkpoints = listOf(1520f to 415f, 2900f to 410f),
        platforms = listOf(
            PlatformDef("g1", 0f, 500f, 640f, 300f),
            PlatformDef("cr1", 730f, 485f, 210f, 26f, PlatformKind.CRUMBLING),
            PlatformDef("g2", 1040f, 485f, 660f, 315f),
            PlatformDef("raft1", 1790f, 485f, 150f, 26f, PlatformKind.MOVING_RAFT, moveRangeX = 210f, moveSpeed = 1.65f),
            PlatformDef("g3", 2220f, 480f, 820f, 320f),
            PlatformDef("cr2", 3130f, 475f, 200f, 26f, PlatformKind.CRUMBLING),
            PlatformDef("g4", 3420f, 480f, 910f, 320f),
            PlatformDef("lock13", 3510f, 320f, 34f, 160f, PlatformKind.LOCKED_DOOR, requiredKeyId = "k13")
        ),
        crates = listOf(CrateDef("c1", 1180f, 429f)),
        traps = listOf(
            TrapDef("sc1", 430f, 210f, swingLength = 200f, kind = TrapKind.PENDULUM_SCYTHE, speed = 2.65f),
            TrapDef("sc2", 830f, 200f, swingLength = 200f, kind = TrapKind.PENDULUM_SCYTHE, phaseOffset = 1.5f, speed = 2.75f),
            TrapDef("saw1", 1430f, 470f, radius = 36f, kind = TrapKind.SAW_BLADE, speed = 4.2f),
            TrapDef("sc3", 2620f, 200f, swingLength = 205f, kind = TrapKind.PENDULUM_SCYTHE, speed = 2.9f),
            TrapDef("crush1", 3680f, 270f, width = 74f, height = 54f, swingLength = 156f, kind = TrapKind.CEILING_CRUSHER, speed = 1.25f),
            TrapDef("sf1", 3900f, 470f, width = 76f, height = 14f, kind = TrapKind.SPRING_SPIKE_FLOOR)
        ),
        plates = emptyList(),
        ropes = listOf(RopeDef("r1", 2380f, 180f, 200f)),
        mobs = listOf(
            MobDef("bat13", MobKind.BAT, 2520f, 350f, 2320f, 2860f, 175f)
        ),
        props = listOf(
            PropDef(1240f, 240f, 1.5f, PropKind.GEAR_SILHOUETTE),
            PropDef(2550f, 250f, 1.3f, PropKind.GEAR_SILHOUETTE),
            PropDef(3750f, 240f, 1.4f, PropKind.GEAR_SILHOUETTE)
        ),
        shard = MemoryShardDef("s13", 1210f, 370f, "Pendulum Blueprint", "Your father's handwriting warns: never let the bell strike thirteen."),
        burnableRopes = listOf(BurnableRopeDef("br13", 1640f, 335f, 150f)),
        darknessAlpha = 0.42f,
        items = listOf(
            WorldItemDef("key13", WorldItemKind.KEY, 1290f, 469f, "Pendulum Chamber Key", "Unlocks the final clockwork gate.", keyId = "k13")
        )
    )

    // Ch 14: Truth in Wax — Wise Crow Shrine #3, Watcher, gate puzzle, cage spear ambush & saw
    private fun ch14TruthInWax(title: String, act: StoryAct) = LevelDef(
        chapter = 14, title = title, act = act, worldWidth = 4200f,
        spawnX = 95f, spawnY = 430f, goalX = 4030f, goalY = 415f,
        checkpoints = listOf(1480f to 415f, 2860f to 410f),
        platforms = listOf(
            PlatformDef("g1", 0f, 500f, 650f, 300f),
            PlatformDef("shrine", 750f, 480f, 520f, 320f),
            PlatformDef("g2", 1370f, 485f, 700f, 315f),
            PlatformDef("gate1", 1980f, 325f, 32f, 160f, PlatformKind.GATE_DOOR),
            PlatformDef("g3", 2120f, 480f, 900f, 320f),
            PlatformDef("cr1", 3110f, 475f, 200f, 26f, PlatformKind.CRUMBLING),
            PlatformDef("g4", 3400f, 480f, 830f, 320f)
        ),
        crates = listOf(CrateDef("c1", 1510f, 429f)),
        traps = listOf(
            TrapDef("saw1", 430f, 485f, radius = 34f, kind = TrapKind.SAW_BLADE, speed = 3.8f),
            TrapDef("bt1", 1740f, 463f, kind = TrapKind.BEAR_TRAP),
            TrapDef("sc1", 2440f, 205f, swingLength = 200f, kind = TrapKind.PENDULUM_SCYTHE, speed = 2.8f),
            TrapDef("cage1", 3580f, 468f, width = 58f, height = 14f, kind = TrapKind.CAGE_SPEAR_TRAP),
            TrapDef("sn1", 3810f, 300f, swingLength = 134f, kind = TrapKind.HANGING_SNARE, speed = 2.4f)
        ),
        plates = listOf(PressurePlateDef("p1", 1880f, 477f, targetGateId = "gate1")),
        ropes = emptyList(),
        mobs = listOf(
            MobDef("bat14a", MobKind.BAT, 2300f, 355f, 2150f, 2540f, 175f),
            MobDef("w1", MobKind.WATCHER, 2660f, 330f, 2240f, 2860f, 120f),
            MobDef("bat14b", MobKind.BAT, 3680f, 355f, 3500f, 3880f, 178f)
        ),
        props = listOf(
            PropDef(1000f, 480f, 1.2f, PropKind.WISE_CROW_SHRINE),
            PropDef(1700f, 230f, 1.5f, PropKind.GEAR_SILHOUETTE),
            PropDef(3520f, 250f, 1.4f, PropKind.GEAR_SILHOUETTE)
        ),
        shard = MemoryShardDef("s14", 1000f, 375f, "Silver Locket Half", "Half of a silver locket—your reflection stares back in the wax."),
        darknessAlpha = 0.44f,
        items = listOf(
            WorldItemDef("stone14", WorldItemKind.DECOY_STONE, 3470f, 464f, "Waxed Pebble", "Springs the spearman cage ambush ahead.")
        )
    )

    // Ch 15: Heart of Gears — Weaver + Watcher, high catwalks, burnable rope, crusher & cage trap
    private fun ch15HeartOfGears(title: String, act: StoryAct) = LevelDef(
        chapter = 15, title = title, act = act, worldWidth = 4450f,
        spawnX = 95f, spawnY = 430f, goalX = 4280f, goalY = 405f,
        checkpoints = listOf(1550f to 415f, 3020f to 405f),
        platforms = listOf(
            PlatformDef("g1", 0f, 500f, 880f, 300f),
            PlatformDef("cr1", 980f, 480f, 200f, 26f, PlatformKind.CRUMBLING),
            PlatformDef("g2", 1280f, 480f, 840f, 320f),
            PlatformDef("high1", 1500f, 380f, 220f, 24f, PlatformKind.WOOD_BRIDGE),
            PlatformDef("g3", 2240f, 475f, 940f, 325f),
            PlatformDef("lock15", 3110f, 315f, 34f, 160f, PlatformKind.LOCKED_DOOR, requiredKeyId = "k15"),
            PlatformDef("raft1", 3270f, 470f, 160f, 26f, PlatformKind.MOVING_RAFT, moveRangeX = 180f, moveSpeed = 1.6f),
            PlatformDef("g4", 3640f, 475f, 840f, 325f)
        ),
        crates = listOf(CrateDef("c1", 1420f, 424f)),
        traps = listOf(
            TrapDef("saw1", 520f, 485f, radius = 36f, kind = TrapKind.SAW_BLADE, speed = 4.3f),
            TrapDef("sp1", 1860f, 456f, width = 85f, height = 24f, kind = TrapKind.SPIKE_PIT),
            TrapDef("sc1", 2590f, 195f, swingLength = 205f, kind = TrapKind.PENDULUM_SCYTHE, speed = 3.0f),
            TrapDef("crush1", 2880f, 265f, width = 74f, height = 54f, swingLength = 156f, kind = TrapKind.CEILING_CRUSHER, speed = 1.3f),
            TrapDef("cage1", 3860f, 463f, width = 58f, height = 14f, kind = TrapKind.CAGE_SPEAR_TRAP),
            TrapDef("saw2", 4080f, 460f, radius = 36f, kind = TrapKind.SAW_BLADE, speed = 4.5f)
        ),
        plates = emptyList(), ropes = emptyList(),
        mobs = listOf(
            MobDef("weaver", MobKind.WEAVER, 660f, 500f, 300f, 840f, 175f),
            MobDef("watcher", MobKind.WATCHER, 2450f, 320f, 2260f, 2760f, 130f),
            MobDef("bat15", MobKind.BAT, 2680f, 345f, 2460f, 2960f, 180f)
        ),
        props = listOf(
            PropDef(420f, 230f, 1.5f, PropKind.GEAR_SILHOUETTE),
            PropDef(1900f, 230f, 1.6f, PropKind.GEAR_SILHOUETTE),
            PropDef(3800f, 240f, 1.5f, PropKind.GEAR_SILHOUETTE)
        ),
        shard = MemoryShardDef("s15", 1610f, 320f, "Engine Master Key", "The bell tower was built to trap souls, not keep time."),
        burnableRopes = listOf(BurnableRopeDef("br15", 2040f, 330f, 150f)),
        darknessAlpha = 0.46f,
        items = listOf(
            WorldItemDef("key15", WorldItemKind.KEY, 1670f, 364f, "Heart-Gear Key", "Unlocks the iron vault guarding the raft ferry.", keyId = "k15")
        )
    )

    // Ch 16: Ash Rain — Ember streams, crumbling spans, spring spike floors, cage spear trap
    private fun ch16AshRain(title: String, act: StoryAct) = LevelDef(
        chapter = 16, title = title, act = act, worldWidth = 4400f,
        spawnX = 95f, spawnY = 430f, goalX = 4230f, goalY = 400f,
        checkpoints = listOf(1500f to 415f, 2960f to 400f),
        platforms = listOf(
            PlatformDef("g1", 0f, 500f, 650f, 300f),
            PlatformDef("cr1", 740f, 485f, 200f, 26f, PlatformKind.CRUMBLING),
            PlatformDef("g2", 1040f, 485f, 680f, 315f),
            PlatformDef("cr2", 1810f, 470f, 200f, 26f, PlatformKind.CRUMBLING),
            PlatformDef("g3", 2100f, 470f, 960f, 330f),
            PlatformDef("cr3", 3150f, 465f, 200f, 26f, PlatformKind.CRUMBLING),
            PlatformDef("g4", 3440f, 470f, 990f, 330f)
        ),
        crates = listOf(CrateDef("c1", 2240f, 414f)),
        traps = listOf(
            TrapDef("em1", 430f, 480f, width = 56f, kind = TrapKind.EMBER_STREAM, speed = 1.9f),
            TrapDef("em2", 1290f, 465f, width = 56f, kind = TrapKind.EMBER_STREAM, phaseOffset = 1.1f, speed = 2.2f),
            TrapDef("bt1", 1520f, 463f, kind = TrapKind.BEAR_TRAP),
            TrapDef("em3", 2520f, 450f, width = 60f, kind = TrapKind.EMBER_STREAM, phaseOffset = 0.6f, speed = 2.4f),
            TrapDef("saw1", 2740f, 455f, radius = 36f, kind = TrapKind.SAW_BLADE, speed = 4.4f),
            TrapDef("sf1", 3610f, 460f, width = 76f, height = 14f, kind = TrapKind.SPRING_SPIKE_FLOOR),
            TrapDef("cage1", 3860f, 458f, width = 58f, height = 14f, kind = TrapKind.CAGE_SPEAR_TRAP),
            TrapDef("em4", 4040f, 450f, width = 58f, kind = TrapKind.EMBER_STREAM, phaseOffset = 1.3f, speed = 2.5f)
        ),
        plates = emptyList(), ropes = emptyList(),
        mobs = listOf(
            MobDef("bat16a", MobKind.BAT, 1200f, 360f, 1070f, 1480f, 180f),
            MobDef("bat16b", MobKind.BAT, 3720f, 345f, 3540f, 3960f, 184f)
        ),
        props = listOf(
            PropDef(240f, 500f, 1.3f, PropKind.DEAD_TREE),
            PropDef(1420f, 220f, 1.2f, PropKind.HOLLOW_BELL),
            PropDef(3700f, 205f, 1.3f, PropKind.HOLLOW_BELL)
        ),
        shard = MemoryShardDef("s16", 1420f, 390f, "Ash-Crowned Ring", "Still warm from the night the sky rained cinders."),
        hasLightning = true,
        darknessAlpha = 0.44f,
        items = listOf(
            WorldItemDef("stone16", WorldItemKind.DECOY_STONE, 3520f, 454f, "Cinder Stone", "Triggers spring spike floors from safety.")
        )
    )

    // Ch 17: Choir of Shadows — Hounds, Watcher, high catwalks, crusher, snare & spike pit
    private fun ch17ChoirOfShadows(title: String, act: StoryAct) = LevelDef(
        chapter = 17, title = title, act = act, worldWidth = 4550f,
        spawnX = 95f, spawnY = 430f, goalX = 4380f, goalY = 410f,
        checkpoints = listOf(1600f to 415f, 3100f to 410f),
        platforms = listOf(
            PlatformDef("g1", 0f, 500f, 1040f, 300f),
            PlatformDef("high1", 520f, 396f, 210f, 24f, PlatformKind.WOOD_BRIDGE),
            PlatformDef("g2", 1160f, 485f, 940f, 315f),
            PlatformDef("gate1", 2000f, 325f, 32f, 160f, PlatformKind.GATE_DOOR),
            PlatformDef("g3", 2160f, 480f, 1080f, 320f),
            PlatformDef("lock17", 3160f, 320f, 34f, 160f, PlatformKind.LOCKED_DOOR, requiredKeyId = "k17"),
            PlatformDef("g4", 3340f, 480f, 1240f, 320f)
        ),
        crates = listOf(CrateDef("c1", 400f, 444f), CrateDef("c2", 1320f, 429f)),
        traps = listOf(
            TrapDef("bt1", 890f, 478f, kind = TrapKind.BEAR_TRAP),
            TrapDef("sp1", 2680f, 456f, width = 90f, height = 24f, kind = TrapKind.SPIKE_PIT),
            TrapDef("sn1", 2920f, 300f, swingLength = 134f, kind = TrapKind.HANGING_SNARE, speed = 2.45f),
            TrapDef("crush1", 3640f, 270f, width = 74f, height = 54f, swingLength = 156f, kind = TrapKind.CEILING_CRUSHER, speed = 1.35f),
            TrapDef("cage1", 4080f, 468f, width = 58f, height = 14f, kind = TrapKind.CAGE_SPEAR_TRAP)
        ),
        plates = listOf(PressurePlateDef("p1", 1860f, 477f, targetGateId = "gate1")),
        ropes = emptyList(),
        mobs = listOf(
            MobDef("h1", MobKind.HOUND, 760f, 500f, 520f, 990f, 220f),
            MobDef("w1", MobKind.WATCHER, 1640f, 325f, 1340f, 1920f, 135f),
            MobDef("h2", MobKind.HOUND, 2460f, 480f, 2220f, 2650f, 225f),
            MobDef("bat17a", MobKind.BAT, 2580f, 355f, 2380f, 2860f, 184f),
            MobDef("bat17b", MobKind.BAT, 3820f, 355f, 3620f, 4040f, 188f),
            MobDef("h3", MobKind.HOUND, 3860f, 480f, 3740f, 4020f, 225f)
        ),
        props = listOf(
            PropDef(1680f, 485f, 1.25f, PropKind.WOOD_TOWER),
            PropDef(2800f, 200f, 1.1f, PropKind.HANGING_CAGE),
            PropDef(3900f, 220f, 1.3f, PropKind.HOLLOW_BELL)
        ),
        shard = MemoryShardDef("s17", 625f, 336f, "Choir Tuning Fork", "Its hum vibrates inside your ribs when the Watcher draws near."),
        hasLightning = true,
        darknessAlpha = 0.48f,
        items = listOf(
            WorldItemDef("key17", WorldItemKind.KEY, 680f, 380f, "Choir Iron Key", "Opens the locked gate leading to the outer tower.", keyId = "k17")
        )
    )

    // Ch 18: Bell Tower Ascent — Vertical climb across bridges, crumbling ledges, rafts, scythes, crusher & cage
    private fun ch18BellTowerAscent(title: String, act: StoryAct) = LevelDef(
        chapter = 18, title = title, act = act, worldWidth = 4600f,
        spawnX = 95f, spawnY = 430f, goalX = 4420f, goalY = 300f,
        checkpoints = listOf(1570f to 350f, 3140f to 330f),
        platforms = listOf(
            PlatformDef("g1", 0f, 500f, 580f, 300f),
            PlatformDef("step1", 670f, 440f, 240f, 28f, PlatformKind.WOOD_BRIDGE),
            PlatformDef("step2", 1000f, 385f, 240f, 28f, PlatformKind.CRUMBLING),
            PlatformDef("g2", 1340f, 420f, 580f, 380f),
            PlatformDef("raft1", 2010f, 410f, 160f, 26f, PlatformKind.MOVING_RAFT, moveRangeY = 90f, moveSpeed = 1.75f),
            PlatformDef("step3", 2260f, 370f, 240f, 28f, PlatformKind.CRUMBLING),
            PlatformDef("g3", 2600f, 405f, 700f, 395f),
            PlatformDef("step4", 3390f, 365f, 220f, 26f, PlatformKind.WOOD_BRIDGE),
            PlatformDef("g4", 3700f, 370f, 920f, 430f)
        ),
        crates = listOf(CrateDef("c1", 1480f, 364f)),
        traps = listOf(
            TrapDef("sc1", 800f, 170f, swingLength = 195f, kind = TrapKind.PENDULUM_SCYTHE, speed = 2.9f),
            TrapDef("saw1", 1680f, 405f, radius = 36f, kind = TrapKind.SAW_BLADE, speed = 4.5f),
            TrapDef("em1", 2820f, 385f, width = 60f, kind = TrapKind.EMBER_STREAM, speed = 2.5f),
            TrapDef("crush1", 3040f, 195f, width = 74f, height = 54f, swingLength = 156f, kind = TrapKind.CEILING_CRUSHER, speed = 1.35f),
            TrapDef("cage1", 3920f, 358f, width = 58f, height = 14f, kind = TrapKind.CAGE_SPEAR_TRAP),
            TrapDef("saw2", 4180f, 355f, radius = 36f, kind = TrapKind.SAW_BLADE, speed = 4.6f)
        ),
        plates = emptyList(),
        ropes = listOf(RopeDef("r1", 2535f, 140f, 180f)),
        mobs = listOf(
            MobDef("bat18a", MobKind.BAT, 1520f, 300f, 1360f, 1780f, 185f),
            MobDef("bat18b", MobKind.BAT, 3520f, 250f, 3360f, 3660f, 188f)
        ),
        props = listOf(
            PropDef(1560f, 180f, 1.4f, PropKind.HOLLOW_BELL),
            PropDef(2860f, 175f, 1.5f, PropKind.HOLLOW_BELL),
            PropDef(4250f, 150f, 1.5f, PropKind.HOLLOW_BELL)
        ),
        shard = MemoryShardDef("s18", 1500f, 305f, "Belfry Rope Knot", "Your father cut this cord to keep the tower from ringing."),
        burnableRopes = listOf(BurnableRopeDef("br18", 1870f, 270f, 150f)),
        darknessAlpha = 0.46f,
        items = listOf(
            WorldItemDef("stone18", WorldItemKind.DECOY_STONE, 3780f, 354f, "Belfry Slate", "Toss to bait the belfry cage trap.")
        )
    )

    // Ch 19: Final Candle — Wise Crow Shrine #4, Colossus pursuit across spring spikes, crumbling bridge & cage trap
    private fun ch19FinalCandle(title: String, act: StoryAct) = LevelDef(
        chapter = 19, title = title, act = act, worldWidth = 4700f,
        spawnX = 95f, spawnY = 430f, goalX = 4520f, goalY = 415f,
        checkpoints = listOf(1480f to 420f, 3080f to 415f),
        platforms = listOf(
            PlatformDef("g1", 0f, 500f, 520f, 300f),
            PlatformDef("shrine", 620f, 485f, 480f, 315f),
            PlatformDef("g2", 1200f, 490f, 700f, 310f),
            PlatformDef("cr1", 1990f, 485f, 220f, 26f, PlatformKind.CRUMBLING),
            PlatformDef("g3", 2300f, 485f, 920f, 315f),
            PlatformDef("cr2", 3310f, 480f, 200f, 26f, PlatformKind.CRUMBLING),
            PlatformDef("g4", 3600f, 485f, 1130f, 315f),
            PlatformDef("lock19", 3740f, 325f, 34f, 160f, PlatformKind.LOCKED_DOOR, requiredKeyId = "k19")
        ),
        crates = listOf(CrateDef("c1", 1360f, 434f)),
        traps = listOf(
            TrapDef("bt1", 1690f, 468f, kind = TrapKind.BEAR_TRAP),
            TrapDef("saw1", 2680f, 470f, radius = 36f, kind = TrapKind.SAW_BLADE, speed = 4.6f),
            TrapDef("sf1", 2930f, 475f, width = 76f, height = 14f, kind = TrapKind.SPRING_SPIKE_FLOOR),
            TrapDef("cage1", 3920f, 473f, width = 58f, height = 14f, kind = TrapKind.CAGE_SPEAR_TRAP),
            TrapDef("em1", 4220f, 465f, width = 60f, kind = TrapKind.EMBER_STREAM, speed = 2.6f)
        ),
        plates = emptyList(), ropes = emptyList(),
        mobs = listOf(
            MobDef("colossus1", MobKind.COLOSSUS, 1280f, 485f, 1220f, 3700f, 158f),
            MobDef("bat19a", MobKind.BAT, 2580f, 360f, 2360f, 2860f, 190f),
            MobDef("bat19b", MobKind.BAT, 4080f, 360f, 3840f, 4280f, 194f)
        ),
        props = listOf(
            PropDef(860f, 485f, 1.25f, PropKind.WISE_CROW_SHRINE),
            PropDef(2500f, 200f, 1.5f, PropKind.HOLLOW_BELL),
            PropDef(4350f, 195f, 1.6f, PropKind.HOLLOW_BELL)
        ),
        hintText = "Grab the Spire Key before outrunning the Colossus, and burn Bats away with LIGHT!",
        shard = MemoryShardDef("s19", 860f, 380f, "Last Candle Stub", "The Wise Crow's final flame—it refuses to die in the storm."),
        hasLightning = true,
        darknessAlpha = 0.50f,
        items = listOf(
            WorldItemDef("key19", WorldItemKind.KEY, 1530f, 474f, "Spire Sanctuary Key", "Unlocks the sanctuary barrier before the final shrine.", keyId = "k19")
        )
    )

    // Ch 20: Beyond the Veil — Epic Finale Gauntlet with every horror trap, tether, seal gate & Colossus!
    private fun ch20BeyondTheVeil(title: String, act: StoryAct) = LevelDef(
        chapter = 20, title = title, act = act, worldWidth = 4900f,
        spawnX = 95f, spawnY = 430f, goalX = 4720f, goalY = 410f,
        checkpoints = listOf(1660f to 415f, 3360f to 410f),
        platforms = listOf(
            PlatformDef("g1", 0f, 500f, 720f, 300f),
            PlatformDef("cr1", 810f, 490f, 210f, 26f, PlatformKind.CRUMBLING),
            PlatformDef("g2", 1110f, 485f, 780f, 315f),
            PlatformDef("cr2", 1980f, 475f, 210f, 26f, PlatformKind.CRUMBLING),
            PlatformDef("g3", 2280f, 480f, 940f, 320f),
            PlatformDef("cr3", 3310f, 475f, 200f, 26f, PlatformKind.CRUMBLING),
            PlatformDef("g4", 3600f, 480f, 1340f, 320f),
            PlatformDef("lock20", 3810f, 320f, 34f, 160f, PlatformKind.LOCKED_DOOR, requiredKeyId = "k20"),
            PlatformDef("final_gate", 4420f, 320f, 36f, 160f, PlatformKind.GATE_DOOR)
        ),
        crates = listOf(CrateDef("c_seal", 4040f, 424f)),
        traps = listOf(
            TrapDef("sc1", 530f, 205f, swingLength = 205f, kind = TrapKind.PENDULUM_SCYTHE, speed = 3.1f),
            TrapDef("saw1", 1480f, 470f, radius = 38f, kind = TrapKind.SAW_BLADE, speed = 4.8f),
            TrapDef("em1", 2420f, 460f, width = 60f, kind = TrapKind.EMBER_STREAM, speed = 2.7f),
            TrapDef("crush1", 2740f, 270f, width = 74f, height = 54f, swingLength = 156f, kind = TrapKind.CEILING_CRUSHER, speed = 1.4f),
            TrapDef("bt1", 2980f, 458f, kind = TrapKind.BEAR_TRAP),
            TrapDef("sn1", 3740f, 300f, swingLength = 134f, kind = TrapKind.HANGING_SNARE, speed = 2.5f),
            TrapDef("cage1", 3920f, 468f, width = 58f, height = 14f, kind = TrapKind.CAGE_SPEAR_TRAP),
            TrapDef("sf1", 4550f, 470f, width = 76f, height = 14f, kind = TrapKind.SPRING_SPIKE_FLOOR)
        ),
        plates = listOf(PressurePlateDef("p_seal", 4300f, 472f, targetGateId = "final_gate")),
        ropes = listOf(RopeDef("r1", 1045f, 185f, 190f)),
        mobs = listOf(
            MobDef("colossus_final", MobKind.COLOSSUS, 1140f, 485f, 1120f, 3770f, 165f),
            MobDef("bat20a", MobKind.BAT, 1360f, 360f, 1180f, 1680f, 192f),
            MobDef("bat20b", MobKind.BAT, 4150f, 355f, 3960f, 4340f, 196f)
        ),
        props = listOf(
            PropDef(4620f, 180f, 1.8f, PropKind.HOLLOW_BELL),
            PropDef(1680f, 230f, 1.5f, PropKind.GEAR_SILHOUETTE),
            PropDef(3800f, 220f, 1.5f, PropKind.GEAR_SILHOUETTE)
        ),
        hintText = "Take the Veil Key, burn the tether, powder the Bats with LIGHT, unlock the final gate, and enter the Hollow Bell!",
        shard = MemoryShardDef("s20", 4370f, 375f, "Father's Forgiveness", "You remember now—the bell was a shield, and your father stood inside it for you."),
        burnableRopes = listOf(BurnableRopeDef("br20", 1830f, 335f, 150f)),
        hasLightning = true,
        darknessAlpha = 0.52f,
        items = listOf(
            WorldItemDef("key20", WorldItemKind.KEY, 2580f, 464f, "Hollow Bell Key", "Unlocks the sealed threshold inside the Bell Tower.", keyId = "k20"),
            WorldItemDef("stone20", WorldItemKind.DECOY_STONE, 3680f, 464f, "Belfry Flint", "Springs the final cage ambush ahead.")
        )
    )
}

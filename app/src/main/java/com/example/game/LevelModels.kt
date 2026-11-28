package com.example.game

import com.example.story.StoryAct

enum class PlatformKind {
    GROUND,
    WOOD_BRIDGE,
    CRUMBLING,
    MOVING_RAFT,
    GATE_DOOR,
    LOCKED_DOOR
}

data class PlatformDef(
    val id: String,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val kind: PlatformKind = PlatformKind.GROUND,
    val moveRangeX: Float = 0f,
    val moveRangeY: Float = 0f,
    val moveSpeed: Float = 1.2f,
    val startsOpen: Boolean = false,
    val requiredKeyId: String? = null
)

data class CrateDef(
    val id: String,
    val x: Float,
    val y: Float,
    val size: Float = 56f
)

enum class TrapKind {
    BEAR_TRAP,
    SAW_BLADE,
    SPIKE_PIT,
    PENDULUM_SCYTHE,
    EMBER_STREAM,
    CAGE_SPEAR_TRAP,
    SPRING_SPIKE_FLOOR,
    CEILING_CRUSHER,
    HANGING_SNARE
}

data class TrapDef(
    val id: String,
    val x: Float,
    val y: Float,
    val width: Float = 44f,
    val height: Float = 26f,
    val kind: TrapKind,
    val radius: Float = 30f,
    val swingLength: Float = 150f,
    val phaseOffset: Float = 0f,
    val speed: Float = 2.0f
)

data class PressurePlateDef(
    val id: String,
    val x: Float,
    val y: Float,
    val width: Float = 54f,
    val targetGateId: String
)

data class RopeDef(
    val id: String,
    val anchorX: Float,
    val anchorY: Float,
    val length: Float
)

enum class MobKind {
    WEAVER,
    HOUND,
    WATCHER,
    COLOSSUS,
    BAT
}

enum class WorldItemKind {
    FLASHLIGHT,
    KEY,
    DECOY_STONE
}

data class WorldItemDef(
    val id: String,
    val kind: WorldItemKind,
    val x: Float,
    val y: Float,
    val name: String,
    val description: String,
    val keyId: String? = null
)

data class MobDef(
    val id: String,
    val kind: MobKind,
    val startX: Float,
    val y: Float,
    val minX: Float,
    val maxX: Float,
    val speed: Float
)

enum class PropKind {
    DEAD_TREE,
    HANGING_CAGE,
    WOOD_TOWER,
    WISE_CROW_SHRINE,
    HOLLOW_BELL,
    GEAR_SILHOUETTE
}

data class PropDef(
    val x: Float,
    val y: Float,
    val scale: Float = 1f,
    val kind: PropKind
)

data class MemoryShardDef(
    val id: String,
    val x: Float,
    val y: Float,
    val title: String,
    val memoryLine: String
)

data class BurnableRopeDef(
    val id: String,
    val x: Float,
    val y: Float,
    val height: Float = 150f,
    val targetGateId: String? = null
)

enum class MoonKind {
    NONE,
    PALE_CRESCENT,
    FULL_HARVEST,
    BLOOD_MOON
}

enum class WeatherKind {
    NONE,
    FOREST_MIST_LEAVES,
    LASHING_RAIN,
    FOUNDRY_SOOT,
    ASH_STORM
}

data class LevelDef(
    val chapter: Int,
    val title: String,
    val act: StoryAct,
    val worldWidth: Float,
    val spawnX: Float,
    val spawnY: Float,
    val goalX: Float,
    val goalY: Float,
    val checkpoints: List<Pair<Float, Float>>,
    val platforms: List<PlatformDef>,
    val crates: List<CrateDef>,
    val traps: List<TrapDef>,
    val plates: List<PressurePlateDef>,
    val ropes: List<RopeDef>,
    val mobs: List<MobDef>,
    val props: List<PropDef>,
    val hintText: String? = null,
    val shard: MemoryShardDef? = null,
    val burnableRopes: List<BurnableRopeDef> = emptyList(),
    val hasLightning: Boolean = false,
    val darknessAlpha: Float = 0f,
    val items: List<WorldItemDef> = emptyList(),
    val moonKind: MoonKind = when {
        chapter in listOf(10, 17, 19, 20) -> MoonKind.BLOOD_MOON
        chapter in listOf(3, 6, 8, 16, 18) -> MoonKind.FULL_HARVEST
        chapter in listOf(1, 2, 4, 5, 7, 9) -> MoonKind.PALE_CRESCENT
        else -> MoonKind.NONE
    },
    val weatherKind: WeatherKind = when (act) {
        StoryAct.ACT_I -> WeatherKind.FOREST_MIST_LEAVES
        StoryAct.ACT_II -> WeatherKind.LASHING_RAIN
        StoryAct.ACT_III -> WeatherKind.FOUNDRY_SOOT
        StoryAct.ACT_IV -> WeatherKind.ASH_STORM
    }
)

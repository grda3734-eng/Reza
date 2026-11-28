package com.example.story

sealed interface OracleState {
    data object Idle : OracleState
    data object Loading : OracleState
    data class Ready(val omenText: String) : OracleState
    data class Error(val message: String) : OracleState
}

class CrowOracleService {
    private var omenCycleIndex = 0

    private val actOneOmens = listOf(
        "The iron jaws sleep beneath tall grass, Reza. Feed them timber before your heel.",
        "Every hanging cage swings for someone who stopped listening to the wind.",
        "The Weaver measures your fear by the rhythm of your breath.",
        "Keep my candle's memory close; the forest feeds on hesitation."
    )

    private val actTwoOmens = listOf(
        "Black water remembers every bell-keeper who sank beneath the pier.",
        "The Hollow Hound hunts along the mudbanks—climb high when its snarl rises.",
        "Rotten planks forgive no second step, little shadow.",
        "That brass locket against your ribs grows heavier near the floodgate."
    )

    private val actThreeOmens = listOf(
        "Hide behind heavy timber when the Blind Watcher sweeps its pale lantern.",
        "Your father built these gears to hold back the Hollow Sun, Reza.",
        "Sawblades sing in rhythm; step between their teeth, never against them.",
        "Those monsters in the fog were villagers once, before they forgot their names."
    )

    private val actFourOmens = listOf(
        "White ash falls upward when the Great Bell prepares to toll.",
        "Do not look back at the Colossus; only forward lies the dawn.",
        "The final counterweight awaits your hands at the edge of the abyss.",
        "Strike the Great Seal, Reza, and carry our names out of the Ashveil."
    )

    fun requestOfflineOmen(
        chapterNumber: Int,
        totalDeaths: Long
    ): String {
        val story = StoryScript.getChapter(chapterNumber)
        val pool = when (story.act) {
            StoryAct.ACT_I -> actOneOmens
            StoryAct.ACT_II -> actTwoOmens
            StoryAct.ACT_III -> actThreeOmens
            StoryAct.ACT_IV -> actFourOmens
        }
        val baseOmen = pool[(omenCycleIndex++) % pool.size]
        return if (totalDeaths >= 5L && omenCycleIndex % 2 == 0) {
            "You have fallen $totalDeaths times, yet your white eyes burn brighter. $baseOmen"
        } else {
            baseOmen
        }
    }
}

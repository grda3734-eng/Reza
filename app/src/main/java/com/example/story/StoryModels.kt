package com.example.story

import androidx.annotation.DrawableRes

enum class StoryAct(val number: Int, val title: String, val subtitle: String) {
    ACT_I(1, "Act I: The Whispering Wood", "Where names turn to ash"),
    ACT_II(2, "Act II: The Sunken Causeway", "Beneath drowned lanterns"),
    ACT_III(3, "Act III: The Clockwork Foundry", "Gears fed by silence"),
    ACT_IV(4, "Act IV: The Hollow Bell", "The truth behind the veil")
}

data class CutsceneSlide(
    @DrawableRes val imageRes: Int,
    val speaker: String,
    val spokenLine: String,
    val subtitle: String = spokenLine,
    val isCrowSpeech: Boolean = true
)

data class ChapterStoryInfo(
    val number: Int,
    val title: String,
    val act: StoryAct,
    val openingWhisper: String,
    val hasCutscene: Boolean,
    val cutsceneSlides: List<CutsceneSlide> = emptyList(),
    val droneBaseHz: Float,
    val windIntensity: Float
)

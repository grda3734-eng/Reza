package com.example.story

import com.example.R

object StoryScript {

    val chapters: List<ChapterStoryInfo> = listOf(
        ChapterStoryInfo(
            number = 1,
            title = "Waking in Ash",
            act = StoryAct.ACT_I,
            openingWhisper = "Reza opens his eyes beneath dead pines. A cold wind carries the faint echo of a brass bell.",
            hasCutscene = true,
            cutsceneSlides = listOf(
                CutsceneSlide(
                    imageRes = R.drawable.img_story_awakening,
                    speaker = "The Narrator",
                    spokenLine = "You wake with ash on your tongue, Reza. No road leads back to your village.",
                    isCrowSpeech = false
                ),
                CutsceneSlide(
                    imageRes = R.drawable.img_story_wise_crow,
                    speaker = "A Distant Crow",
                    spokenLine = "Keep walking, little shadow. The woods remember every footstep you try to forget.",
                    isCrowSpeech = true
                )
            ),
            droneBaseHz = 55.0f,
            windIntensity = 0.75f
        ),
        ChapterStoryInfo(
            number = 2,
            title = "Iron Teeth",
            act = StoryAct.ACT_I,
            openingWhisper = "Rusted jaws hide beneath the tall grass. Someone set these traps to keep sleepers from leaving.",
            hasCutscene = false,
            droneBaseHz = 51.9f,
            windIntensity = 0.80f
        ),
        ChapterStoryInfo(
            number = 3,
            title = "The Hanging Orchard",
            act = StoryAct.ACT_I,
            openingWhisper = "Empty wooden cages sway in the fog. Each bears a child's carved initials.",
            hasCutscene = false,
            droneBaseHz = 49.0f,
            windIntensity = 0.85f
        ),
        ChapterStoryInfo(
            number = 4,
            title = "The Candle-Bearer",
            act = StoryAct.ACT_I,
            openingWhisper = "At the crooked oak shrine, an ancient crow waits with a single dripping candle.",
            hasCutscene = true,
            cutsceneSlides = listOf(
                CutsceneSlide(
                    imageRes = R.drawable.img_story_wise_crow,
                    speaker = "The Wise Crow",
                    spokenLine = "Halt, Reza. Do not step past my branch without hearing what the fog hides.",
                    isCrowSpeech = true
                ),
                CutsceneSlide(
                    imageRes = R.drawable.img_story_awakening,
                    speaker = "The Wise Crow",
                    spokenLine = "This forest is not made of soil. It is a memory-prison woven from your people's final night.",
                    isCrowSpeech = true
                ),
                CutsceneSlide(
                    imageRes = R.drawable.img_story_clockwork_secret,
                    speaker = "The Wise Crow",
                    spokenLine = "Beneath the roots, great brass gears still turn. Those who tried to flee became the monsters hunting you.",
                    isCrowSpeech = true
                ),
                CutsceneSlide(
                    imageRes = R.drawable.img_story_wise_crow,
                    speaker = "The Wise Crow",
                    spokenLine = "Take the warmth of my candle in your chest. Ahead waits the Weaver in the mist. Survive, and reach the causeway.",
                    isCrowSpeech = true
                )
            ),
            droneBaseHz = 46.2f,
            windIntensity = 0.65f
        ),
        ChapterStoryInfo(
            number = 5,
            title = "Eight Legs in the Mist",
            act = StoryAct.ACT_I,
            openingWhisper = "Something massive clicks in the fog behind you. The Weaver has caught your scent.",
            hasCutscene = false,
            droneBaseHz = 43.6f,
            windIntensity = 0.90f
        ),
        ChapterStoryInfo(
            number = 6,
            title = "Drowned Lanterns",
            act = StoryAct.ACT_II,
            openingWhisper = "Black water swallows the lower road. Floating timber creaks under forgotten weight.",
            hasCutscene = false,
            droneBaseHz = 48.0f,
            windIntensity = 0.55f
        ),
        ChapterStoryInfo(
            number = 7,
            title = "The Mire Stalker",
            act = StoryAct.ACT_II,
            openingWhisper = "A starving Hollow Hound prowls the marsh banks. Wait for its back to turn, or run.",
            hasCutscene = false,
            droneBaseHz = 45.0f,
            windIntensity = 0.65f
        ),
        ChapterStoryInfo(
            number = 8,
            title = "Bridge of Bones",
            act = StoryAct.ACT_II,
            openingWhisper = "Rotten planks groan above the abyss while iron scythes slice the mist in rhythm.",
            hasCutscene = false,
            droneBaseHz = 42.5f,
            windIntensity = 0.78f
        ),
        ChapterStoryInfo(
            number = 9,
            title = "Second Omen",
            act = StoryAct.ACT_II,
            openingWhisper = "On a broken pier above black water, the Wise Crow's candle burns brighter than before.",
            hasCutscene = true,
            cutsceneSlides = listOf(
                CutsceneSlide(
                    imageRes = R.drawable.img_story_wise_crow,
                    speaker = "The Wise Crow",
                    spokenLine = "You carry mud from the sunken road, Reza. Few reach this pier with their eyes still bright.",
                    isCrowSpeech = true
                ),
                CutsceneSlide(
                    imageRes = R.drawable.img_story_clockwork_secret,
                    speaker = "The Wise Crow",
                    spokenLine = "Look closely at the brass locket in your pocket. The Bell-Keepers forged it for their youngest heir.",
                    isCrowSpeech = true
                ),
                CutsceneSlide(
                    imageRes = R.drawable.img_story_hollow_bell,
                    speaker = "The Wise Crow",
                    spokenLine = "Cross the floodgate, climb into the foundry, and ask yourself why the beasts know your name.",
                    isCrowSpeech = true
                )
            ),
            droneBaseHz = 44.0f,
            windIntensity = 0.60f
        ),
        ChapterStoryInfo(
            number = 10,
            title = "The Floodgate",
            act = StoryAct.ACT_II,
            openingWhisper = "The gate mechanism groans awake—and its noise draws every stalker in the mire.",
            hasCutscene = false,
            droneBaseHz = 41.2f,
            windIntensity = 0.85f
        ),
        ChapterStoryInfo(
            number = 11,
            title = "Teeth of Brass",
            act = StoryAct.ACT_III,
            openingWhisper = "Here the forest ends and cold machinery begins. Spinning saws guard the foundry floor.",
            hasCutscene = false,
            droneBaseHz = 61.7f,
            windIntensity = 0.35f
        ),
        ChapterStoryInfo(
            number = 12,
            title = "The Lantern Wardens",
            act = StoryAct.ACT_III,
            openingWhisper = "Blind Watchers sweep pale beams across the halls. Hide behind heavy crates when their gaze passes.",
            hasCutscene = false,
            droneBaseHz = 58.3f,
            windIntensity = 0.30f
        ),
        ChapterStoryInfo(
            number = 13,
            title = "Gravity's Pendulum",
            act = StoryAct.ACT_III,
            openingWhisper = "Counterweights and iron blades swing in cold perfection. One misstep feeds the gears.",
            hasCutscene = false,
            droneBaseHz = 55.0f,
            windIntensity = 0.40f
        ),
        ChapterStoryInfo(
            number = 14,
            title = "The Truth in Wax",
            act = StoryAct.ACT_III,
            openingWhisper = "Among silent pistons, the Wise Crow lowers its candle to reveal the deepest secret.",
            hasCutscene = true,
            cutsceneSlides = listOf(
                CutsceneSlide(
                    imageRes = R.drawable.img_story_clockwork_secret,
                    speaker = "The Wise Crow",
                    spokenLine = "Now you recognize the foundry, Reza. Your father was the Master Bell-Maker.",
                    isCrowSpeech = true
                ),
                CutsceneSlide(
                    imageRes = R.drawable.img_story_wise_crow,
                    speaker = "The Wise Crow",
                    spokenLine = "To keep the Hollow Sun asleep beneath the mountain, the cult sealed the village inside this endless twilight.",
                    isCrowSpeech = true
                ),
                CutsceneSlide(
                    imageRes = R.drawable.img_story_hollow_bell,
                    speaker = "The Wise Crow",
                    spokenLine = "You were not abandoned here, child. You walked in willingly to ring the final chord and free them all.",
                    isCrowSpeech = true
                )
            ),
            droneBaseHz = 52.0f,
            windIntensity = 0.35f
        ),
        ChapterStoryInfo(
            number = 15,
            title = "Heart of the Gears",
            act = StoryAct.ACT_III,
            openingWhisper = "Wardens and Web-Crawlers converge around the central shaft. Only the upper exit leads to the Bell.",
            hasCutscene = false,
            droneBaseHz = 49.0f,
            windIntensity = 0.45f
        ),
        ChapterStoryInfo(
            number = 16,
            title = "Ash Rain",
            act = StoryAct.ACT_IV,
            openingWhisper = "White cinders fall like snow above the spire stairs. The Hollow Bell hums in your bones.",
            hasCutscene = false,
            droneBaseHz = 46.2f,
            windIntensity = 0.88f
        ),
        ChapterStoryInfo(
            number = 17,
            title = "The Choir of Shadows",
            act = StoryAct.ACT_IV,
            openingWhisper = "Hounds and Watchers guard the ruined nave together. Precision is your only shield.",
            hasCutscene = false,
            droneBaseHz = 43.6f,
            windIntensity = 0.82f
        ),
        ChapterStoryInfo(
            number = 18,
            title = "The Bell-Tower Ascent",
            act = StoryAct.ACT_IV,
            openingWhisper = "High above the mist, narrow scaffolds tremble with every toll from the summit.",
            hasCutscene = false,
            droneBaseHz = 41.2f,
            windIntensity = 0.92f
        ),
        ChapterStoryInfo(
            number = 19,
            title = "The Final Candle",
            act = StoryAct.ACT_IV,
            openingWhisper = "Before the bell chamber, the Wise Crow blows out its flame. Beyond this door, the Colossus wakes.",
            hasCutscene = true,
            cutsceneSlides = listOf(
                CutsceneSlide(
                    imageRes = R.drawable.img_story_wise_crow,
                    speaker = "The Wise Crow",
                    spokenLine = "My wax is spent, Reza. No crow can fly beyond the Great Seal.",
                    isCrowSpeech = true
                ),
                CutsceneSlide(
                    imageRes = R.drawable.img_story_hollow_bell,
                    speaker = "The Wise Crow",
                    spokenLine = "The Bell-Keeper Colossus guards the last bridge. Do not look back when the stones begin to fall.",
                    isCrowSpeech = true
                )
            ),
            droneBaseHz = 38.9f,
            windIntensity = 0.95f
        ),
        ChapterStoryInfo(
            number = 20,
            title = "Beyond the Veil",
            act = StoryAct.ACT_IV,
            openingWhisper = "Run, Reza! Shatter the final counterweight before the Ashveil collapses forever!",
            hasCutscene = true,
            cutsceneSlides = listOf(
                CutsceneSlide(
                    imageRes = R.drawable.img_story_hollow_bell,
                    speaker = "The Narrator",
                    spokenLine = "The Great Seal lies just ahead across the fracturing chasm. One final push will break the curse.",
                    isCrowSpeech = false
                )
            ),
            droneBaseHz = 36.7f,
            windIntensity = 1.0f
        )
    )

    val epilogueSlides: List<CutsceneSlide> = listOf(
        CutsceneSlide(
            imageRes = R.drawable.img_story_hollow_bell,
            speaker = "The Wise Crow",
            spokenLine = "The Great Seal shatters. The brass bell rings once across the silent world.",
            isCrowSpeech = true
        ),
        CutsceneSlide(
            imageRes = R.drawable.img_story_awakening,
            speaker = "The Narrator",
            spokenLine = "Through the parting mist, Reza steps out of shadow—carrying the memory of his village back into dawn.",
            isCrowSpeech = false
        )
    )

    fun getChapter(number: Int): ChapterStoryInfo =
        chapters.getOrElse((number - 1).coerceIn(0, chapters.lastIndex)) { chapters.first() }
}

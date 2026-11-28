package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Process
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

enum class SfxType {
    FOOTSTEP,
    JUMP,
    LAND,
    CRATE_SCRAPE,
    BEAR_TRAP,
    SAW_NEAR,
    GATE_OPEN,
    DEATH_SHATTER,
    CHAPTER_CLEAR,
    CROW_CAW,
    WEAVER_CHITTER,
    HOUND_GROWL,
    WATCHER_SHRIEK,
    SHARD_COLLECT,
    THUNDER,
    CANDLE_IGNITE,
    ROPE_BURN,
    SLIDE_DUST,
    REZA_SCREAM,
    REZA_FALL_SCREAM,
    SAW_SLICE,
    SPIKE_IMPALE,
    BLOOD_SPURT,
    EMBER_BURN,
    COLOSSUS_SLAM,
    STONE_CLICK,
    CAGE_SLAM,
    SPEAR_THRUST,
    CHAIN_RATTLE,
    ITEM_PICKUP,
    FLASHLIGHT_CLICK,
    BAT_SCREECH,
    BAT_POWDER,
    LOCK_RATTLE,
    LOCK_OPEN,
    STONE_TOSS
}

enum class NearbyMobAudioType {
    NONE,
    WEAVER,
    HOUND,
    WATCHER,
    COLOSSUS,
    BAT
}

class HorrorAudioEngine {
    private val sampleRate = 22050
    private val bufferSamples = 512

    @Volatile private var running = false
    private var audioThread: Thread? = null
    private var audioTrack: AudioTrack? = null

    @Volatile var masterVolume = 0.85f
    @Volatile var ambienceVolume = 0.80f
    @Volatile var sfxVolume = 0.90f

    @Volatile var dangerLevel = 0f // 0..1 proximity to death / monster
    @Volatile var droneBaseHz = 55f
    @Volatile var windLevel = 0.7f
    @Volatile var isPushingCrate = false
    @Volatile var nearbyMobType = NearbyMobAudioType.NONE
    @Volatile var nearbyMobIntensity = 0f
    @Volatile var actNumber = 1
    @Volatile var sawProximity = 0f
    @Volatile var isBloodMoon = false

    private data class ActiveTone(
        var ageSamples: Int = 0,
        val durationSamples: Int,
        val type: SfxType,
        val pitchJitter: Double = 1.0
    )

    private val pendingEvents = ConcurrentLinkedQueue<SfxType>()
    private val activeTones = mutableListOf<ActiveTone>()

    fun start() {
        if (running) return
        running = true
        audioThread = Thread({
            Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
            runAudioLoop()
        }, "AshveilAudioThread").apply { start() }
    }

    fun stop() {
        running = false
        try {
            audioThread?.join(400)
        } catch (_: InterruptedException) {
        }
        audioThread = null
        try {
            audioTrack?.pause()
            audioTrack?.flush()
            audioTrack?.release()
        } catch (_: Exception) {
        }
        audioTrack = null
    }

    fun playSfx(type: SfxType) {
        if (!running) return
        if (pendingEvents.size < 24) {
            pendingEvents.offer(type)
        }
    }

    private fun runAudioLoop() {
        val track = try {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(bufferSamples * 4)

            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (_: Exception) {
            running = false
            return
        }

        audioTrack = track
        try {
            track.play()
        } catch (_: Exception) {
            try {
                track.release()
            } catch (_: Exception) {
            }
            audioTrack = null
            running = false
            return
        }

        val pcm = ShortArray(bufferSamples)
        var phaseDrone1 = 0.0
        var phaseDrone2 = 0.0
        var phaseDissonant = 0.0
        var phaseWindLfo = 0.0
        var phaseLeafLfo = 0.0
        var phaseHeart = 0.0
        var phaseMob = 0.0
        var brownNoise = 0.0
        var highPassPrev = 0.0
        var lastNoise = 0.0
        var smoothDanger = 0f
        var actTimerSamples = 0
        var actImpulseAge = -1
        var actImpulseDur = 1
        var actTickToggle = false
        var phaseSaw = 0.0
        var smoothedWindNoise = 0.0
        val rng = Random(42)

        while (running) {
            while (true) {
                val ev = pendingEvents.poll() ?: break
                val dur = when (ev) {
                    SfxType.FOOTSTEP -> (sampleRate * 0.11).toInt()
                    SfxType.JUMP -> (sampleRate * 0.18).toInt()
                    SfxType.LAND -> (sampleRate * 0.22).toInt()
                    SfxType.CRATE_SCRAPE -> (sampleRate * 0.16).toInt()
                    SfxType.BEAR_TRAP -> (sampleRate * 0.38).toInt()
                    SfxType.SAW_NEAR -> (sampleRate * 0.14).toInt()
                    SfxType.GATE_OPEN -> (sampleRate * 0.55).toInt()
                    SfxType.DEATH_SHATTER -> (sampleRate * 0.65).toInt()
                    SfxType.CHAPTER_CLEAR -> (sampleRate * 1.15).toInt()
                    SfxType.CROW_CAW -> (sampleRate * 0.42).toInt()
                    SfxType.WEAVER_CHITTER -> (sampleRate * 0.24).toInt()
                    SfxType.HOUND_GROWL -> (sampleRate * 0.52).toInt()
                    SfxType.WATCHER_SHRIEK -> (sampleRate * 0.58).toInt()
                    SfxType.SHARD_COLLECT -> (sampleRate * 0.95).toInt()
                    SfxType.THUNDER -> (sampleRate * 1.45).toInt()
                    SfxType.CANDLE_IGNITE -> (sampleRate * 0.20).toInt()
                    SfxType.ROPE_BURN -> (sampleRate * 0.36).toInt()
                    SfxType.SLIDE_DUST -> (sampleRate * 0.26).toInt()
                    SfxType.REZA_SCREAM -> (sampleRate * 0.78).toInt()
                    SfxType.REZA_FALL_SCREAM -> (sampleRate * 0.95).toInt()
                    SfxType.SAW_SLICE -> (sampleRate * 0.42).toInt()
                    SfxType.SPIKE_IMPALE -> (sampleRate * 0.34).toInt()
                    SfxType.BLOOD_SPURT -> (sampleRate * 0.22).toInt()
                    SfxType.EMBER_BURN -> (sampleRate * 0.55).toInt()
                    SfxType.COLOSSUS_SLAM -> (sampleRate * 0.55).toInt()
                    SfxType.STONE_CLICK -> (sampleRate * 0.14).toInt()
                    SfxType.CAGE_SLAM -> (sampleRate * 0.48).toInt()
                    SfxType.SPEAR_THRUST -> (sampleRate * 0.30).toInt()
                    SfxType.CHAIN_RATTLE -> (sampleRate * 0.24).toInt()
                    SfxType.ITEM_PICKUP -> (sampleRate * 0.28).toInt()
                    SfxType.FLASHLIGHT_CLICK -> (sampleRate * 0.08).toInt()
                    SfxType.BAT_SCREECH -> (sampleRate * 0.32).toInt()
                    SfxType.BAT_POWDER -> (sampleRate * 0.45).toInt()
                    SfxType.LOCK_RATTLE -> (sampleRate * 0.25).toInt()
                    SfxType.LOCK_OPEN -> (sampleRate * 0.42).toInt()
                    SfxType.STONE_TOSS -> (sampleRate * 0.18).toInt()
                }
                if (activeTones.size < 24) {
                    val jitter = 0.88 + rng.nextDouble() * 0.24
                    activeTones.add(ActiveTone(0, dur, ev, jitter))
                }
            }

            val mVol = masterVolume.coerceIn(0f, 1f)
            val aVol = ambienceVolume.coerceIn(0f, 1f)
            val sVol = sfxVolume.coerceIn(0f, 1f)
            val targetDanger = dangerLevel.coerceIn(0f, 1f)
            val baseHz = droneBaseHz.coerceIn(32f, 110f)
            val wLevel = windLevel.coerceIn(0f, 1f)

            for (i in 0 until bufferSamples) {
                smoothDanger += (targetDanger - smoothDanger) * 0.0008f
                val white = rng.nextDouble() * 2.0 - 1.0
                brownNoise = (brownNoise + 0.024 * white).coerceIn(-1.0, 1.0)
                smoothedWindNoise = smoothedWindNoise * 0.92 + brownNoise * 0.08
                val highNoise = white - lastNoise
                lastNoise = white
                highPassPrev = 0.85 * (highPassPrev + highNoise * 0.32)

                // Wind gusts & rustling leaves
                phaseWindLfo += (2.0 * PI * 0.14) / sampleRate
                phaseLeafLfo += (2.0 * PI * 2.7) / sampleRate
                if (phaseWindLfo > 2.0 * PI) phaseWindLfo -= 2.0 * PI
                if (phaseLeafLfo > 2.0 * PI) phaseLeafLfo -= 2.0 * PI

                val gust = 0.45 + 0.55 * sin(phaseWindLfo)
                val leafFlutter = (0.5 + 0.5 * sin(phaseLeafLfo)) * (0.5 + 0.5 * sin(phaseLeafLfo * 1.7))
                val act = actNumber
                val windScale = when (act) {
                    1 -> 1.0
                    2 -> 0.65
                    3 -> 0.55
                    else -> 1.15
                }
                val windSound = (brownNoise * 0.45 + smoothedWindNoise * 0.55) * (0.28 + 0.42 * gust) * wLevel * windScale
                val leafRustle = if (act == 1) highPassPrev * 0.16 * leafFlutter * wLevel else 0.0

                // Act-specific weather & landscape soundscape
                actTimerSamples++
                var actLayer = 0.0
                when (act) {
                    2 -> {
                        // Lashing rain sheet + micro raindrop splashes + marsh drips
                        val rainBody = (highPassPrev * 0.20 + white * 0.045) * (0.62 + 0.38 * gust)
                        val splashDrop = if (rng.nextInt(95) == 0) white * 0.24 else 0.0
                        if (actTimerSamples >= (sampleRate * 1.9).toInt()) {
                            actTimerSamples = 0
                            actImpulseAge = 0
                            actImpulseDur = (sampleRate * 0.15).toInt()
                        }
                        var drip = 0.0
                        if (actImpulseAge in 0 until actImpulseDur) {
                            val tSec = actImpulseAge.toDouble() / sampleRate
                            val tNorm = actImpulseAge.toDouble() / actImpulseDur
                            val dropFreq = 1080.0 + 520.0 * tNorm
                            drip = sin(2.0 * PI * dropFreq * tSec) * (1.0 - tNorm) * (1.0 - tNorm) * 0.17
                            actImpulseAge++
                        } else {
                            actImpulseAge = -1
                        }
                        actLayer = rainBody + splashDrop + drip
                    }
                    3 -> {
                        // Rhythmic clockwork gear ticks + industrial steam vent hiss
                        if (actTimerSamples >= (sampleRate * 0.52).toInt()) {
                            actTimerSamples = 0
                            actImpulseAge = 0
                            actImpulseDur = (sampleRate * 0.045).toInt()
                            actTickToggle = !actTickToggle
                        }
                        var tick = 0.0
                        if (actImpulseAge in 0 until actImpulseDur) {
                            val tSec = actImpulseAge.toDouble() / sampleRate
                            val tNorm = actImpulseAge.toDouble() / actImpulseDur
                            val tickFreq = if (actTickToggle) 1420.0 else 1080.0
                            tick = sin(2.0 * PI * tickFreq * tSec) * (1.0 - tNorm) * (1.0 - tNorm) * 0.14
                            actImpulseAge++
                        } else {
                            actImpulseAge = -1
                        }
                        val steamHiss = highPassPrev * 0.075 * (0.35 + 0.65 * gust)
                        actLayer = tick + steamHiss
                    }
                    4 -> {
                        // Distant Hollow Bell tolling with harmonic overtones & echo + ash storm crackle
                        if (actTimerSamples >= (sampleRate * 5.8).toInt()) {
                            actTimerSamples = 0
                            actImpulseAge = 0
                            actImpulseDur = (sampleRate * 2.8).toInt()
                        }
                        var bell = 0.0
                        if (actImpulseAge in 0 until actImpulseDur) {
                            val tSec = actImpulseAge.toDouble() / sampleRate
                            val env = (1.0 - actImpulseAge.toDouble() / actImpulseDur)
                            bell = (sin(2.0 * PI * 130.81 * tSec) * 0.50 +
                                sin(2.0 * PI * 196.0 * tSec) * 0.28 +
                                sin(2.0 * PI * 261.63 * tSec) * 0.16 +
                                sin(2.0 * PI * 311.13 * tSec) * 0.10) * env * env * 0.19
                            actImpulseAge++
                        } else {
                            actImpulseAge = -1
                        }
                        val ashWind = highPassPrev * 0.095 * (0.45 + 0.55 * gust)
                        val emberPop = if (rng.nextInt(1400) == 0) white * 0.25 else 0.0
                        actLayer = bell + ashWind + emberPop
                    }
                }

                // Dark horror drone (root + minor second / tritone swell on danger + Blood Moon harmonic shimmer)
                phaseDrone1 += (2.0 * PI * baseHz) / sampleRate
                phaseDrone2 += (2.0 * PI * (baseHz * 1.498)) / sampleRate // eerie fifth
                val dissonantHz = baseHz * (1.06 + 0.03 * smoothDanger) // minor second terror clash
                phaseDissonant += (2.0 * PI * dissonantHz) / sampleRate
                if (phaseDrone1 > 2.0 * PI) phaseDrone1 -= 2.0 * PI
                if (phaseDrone2 > 2.0 * PI) phaseDrone2 -= 2.0 * PI
                if (phaseDissonant > 2.0 * PI) phaseDissonant -= 2.0 * PI

                val bloodShimmer = if (isBloodMoon) sin(phaseDrone2 * 2.0) * 0.06 else 0.0
                val drone = (sin(phaseDrone1) * 0.22 +
                    sin(phaseDrone2) * 0.10 +
                    bloodShimmer +
                    sin(phaseDissonant) * (0.04 + 0.24 * smoothDanger)) * (0.75 + 0.65 * smoothDanger)

                // Proximity Heartbeat (accelerates from 54 BPM to 145 BPM as danger rises)
                val heartHz = 0.9 + smoothDanger * 1.55
                phaseHeart += heartHz / sampleRate
                if (phaseHeart >= 1.0) phaseHeart -= 1.0
                val beatEnv = when {
                    phaseHeart < 0.10 -> sin((phaseHeart / 0.10) * PI)
                    phaseHeart in 0.16..0.25 -> sin(((phaseHeart - 0.16) / 0.09) * PI) * 0.68
                    else -> 0.0
                }
                val heartbeat = if (smoothDanger > 0.08f) {
                    beatEnv * sin(phaseHeart * 2.0 * PI * 52.0) * (smoothDanger * 0.48)
                } else 0.0

                // Continuous mob proximity texture
                var mobTexture = 0.0
                val mInt = nearbyMobIntensity.coerceIn(0f, 1f)
                if (mInt > 0.03f && nearbyMobType != NearbyMobAudioType.NONE) {
                    val mHz = when (nearbyMobType) {
                        NearbyMobAudioType.WEAVER -> 210.0
                        NearbyMobAudioType.HOUND -> 72.0
                        NearbyMobAudioType.WATCHER -> 320.0
                        NearbyMobAudioType.COLOSSUS -> 44.0
                        NearbyMobAudioType.BAT -> 18.0
                        NearbyMobAudioType.NONE -> 0.0
                    }
                    phaseMob += (2.0 * PI * mHz) / sampleRate
                    if (phaseMob > 2.0 * PI) phaseMob -= 2.0 * PI
                    mobTexture = when (nearbyMobType) {
                        NearbyMobAudioType.WEAVER -> highPassPrev * 0.22 * mInt * (0.5 + 0.5 * sin(phaseMob * 0.12))
                        NearbyMobAudioType.HOUND -> sin(phaseMob) * (0.5 + 0.5 * brownNoise) * 0.28 * mInt
                        NearbyMobAudioType.WATCHER -> sin(phaseMob) * 0.18 * mInt
                        NearbyMobAudioType.COLOSSUS -> (sin(phaseMob) + brownNoise * 0.4) * 0.30 * mInt
                        NearbyMobAudioType.BAT -> brownNoise * 0.34 * mInt * (0.4 + 0.6 * sin(phaseMob))
                        NearbyMobAudioType.NONE -> 0.0
                    }
                }

                // Crate scraping texture + mechanical saw buzz
                val scrape = if (isPushingCrate) (brownNoise * 0.24 + sin(2.0 * PI * 112.0 * (i.toDouble() / sampleRate)) * 0.08 + highPassPrev * 0.20) else 0.0
                val sawProx = sawProximity.coerceIn(0f, 1f)
                val sawBuzz = if (sawProx > 0.04f) {
                    phaseSaw += (2.0 * PI * 185.0) / sampleRate
                    if (phaseSaw > 2.0 * PI) phaseSaw -= 2.0 * PI
                    (sin(phaseSaw) * 0.5 + sin(phaseSaw * 2.0) * 0.3 + highPassPrev * 0.25) * 0.22 * sawProx
                } else 0.0

                // Mix active one-shot SFX
                var sfxMix = 0.0
                var idx = activeTones.size - 1
                while (idx >= 0) {
                    val tone = activeTones[idx]
                    val tNorm = tone.ageSamples.toDouble() / tone.durationSamples.toDouble()
                    val env = (1.0 - tNorm).coerceIn(0.0, 1.0)
                    val tSec = tone.ageSamples.toDouble() / sampleRate.toDouble()
                    val pj = tone.pitchJitter
                    val sampleVal = when (tone.type) {
                        SfxType.FOOTSTEP -> {
                            val heelThud = sin(2.0 * PI * (94.0 * pj) * tSec) * (1.0 - (tNorm * 2.5).coerceAtMost(1.0)) * 0.38
                            val grit = (brownNoise * 0.45 + highPassPrev * 0.55) * env * env * 0.48
                            heelThud + grit
                        }
                        SfxType.JUMP -> {
                            val whoosh = sin(2.0 * PI * (135.0 + 190.0 * tNorm) * tSec) * env * 0.22
                            val cloth = highPassPrev * 0.18 * sin(tNorm * PI)
                            whoosh + cloth
                        }
                        SfxType.LAND -> {
                            val thump = sin(2.0 * PI * (64.0 * (1.0 - 0.45 * tNorm)) * tSec) * env * env * 0.58
                            val pebbleScatter = (brownNoise * 0.45 + highPassPrev * 0.45) * env * 0.42
                            thump + pebbleScatter
                        }
                        SfxType.CRATE_SCRAPE -> (brownNoise * 0.45 + highPassPrev * 0.35 + sin(2.0 * PI * 108.0 * tSec) * 0.15) * env * 0.38
                        SfxType.BEAR_TRAP -> {
                            val clang = sin(2.0 * PI * 1380.0 * tSec) * 0.35 + sin(2.0 * PI * 2190.0 * tSec) * 0.25
                            val snap = (sin(2.0 * PI * (540.0 * (1.0 - 0.7 * tNorm)) * tSec) + white * 0.65)
                            (clang * env * env + snap * env * 0.65) * 0.78
                        }
                        SfxType.SAW_NEAR -> sin(2.0 * PI * 390.0 * tSec) * 0.25 * env
                        SfxType.GATE_OPEN -> (sin(2.0 * PI * 64.0 * tSec) * 0.45 + brownNoise * 0.55) * env * 0.55
                        SfxType.DEATH_SHATTER -> (sin(2.0 * PI * (240.0 * (1.0 - 0.75 * tNorm)) * tSec) * 0.45 + white * 0.55) * env * 0.70
                        SfxType.CHAPTER_CLEAR -> (sin(2.0 * PI * 220.0 * tSec) + 0.5 * sin(2.0 * PI * 330.0 * tSec) + 0.35 * sin(2.0 * PI * 440.0 * tSec)) * env * env * 0.32
                        SfxType.CROW_CAW -> {
                            val freq = 520.0 - 160.0 * tNorm + 45.0 * sin(2.0 * PI * 28.0 * tSec)
                            val rasp = sin(2.0 * PI * freq * tSec) * (0.6 + 0.4 * sin(2.0 * PI * 55.0 * tSec))
                            rasp * sin(tNorm * PI) * 0.45
                        }
                        SfxType.WEAVER_CHITTER -> sin(2.0 * PI * (920.0 * pj) * tSec) * sin(2.0 * PI * 28.0 * tSec) * env * 0.38
                        SfxType.HOUND_GROWL -> (sin(2.0 * PI * ((82.0 - 22.0 * tNorm) * pj) * tSec) + brownNoise * 0.65) * sin(tNorm * PI) * 0.60
                        SfxType.WATCHER_SHRIEK -> sin(2.0 * PI * (780.0 + 340.0 * (1.0 - tNorm)) * tSec) * env * 0.50
                        SfxType.SHARD_COLLECT -> (
                            sin(2.0 * PI * 587.33 * tSec) * 0.45 +
                                sin(2.0 * PI * 880.0 * tSec) * 0.35 +
                                sin(2.0 * PI * 1174.66 * tSec) * 0.25
                            ) * env * env * 0.36
                        SfxType.THUNDER -> (
                            brownNoise * 0.72 +
                                sin(2.0 * PI * (46.0 - 14.0 * tNorm) * tSec) * 0.38
                            ) * env * (0.65 + 0.35 * sin(tSec * 14.0)) * 0.80
                        SfxType.CANDLE_IGNITE -> (highPassPrev * 0.65 + sin(2.0 * PI * 420.0 * tSec) * 0.25) * env * 0.42
                        SfxType.ROPE_BURN -> (highPassPrev * 0.55 + white * 0.45) * sin(tNorm * PI) * 0.45
                        SfxType.SLIDE_DUST -> (brownNoise * 0.62 + highPassPrev * 0.38) * env * 0.48
                        SfxType.REZA_SCREAM -> {
                            // Vocal glottal pulse with formant resonances ("AAH/EHH") dropping in pain
                            val f0 = (335.0 - 145.0 * tNorm + 18.0 * sin(2.0 * PI * 26.0 * tSec)) * pj
                            val glottal = (sin(2.0 * PI * f0 * tSec) + 0.55 * sin(2.0 * PI * f0 * 2.0 * tSec) + 0.32 * sin(2.0 * PI * f0 * 3.0 * tSec))
                            val formant1 = sin(2.0 * PI * (730.0 - 120.0 * tNorm) * tSec)
                            val formant2 = sin(2.0 * PI * (1260.0 - 180.0 * tNorm) * tSec) * 0.55
                            val breath = highPassPrev * 0.28
                            val atk = (tNorm * 9.0).coerceAtMost(1.0)
                            ((glottal * (0.5 + 0.5 * formant1) + formant2 * 0.35 + breath) * atk * env * 0.58)
                        }
                        SfxType.REZA_FALL_SCREAM -> {
                            // Descending distant falling cry
                            val f0 = (360.0 - 210.0 * tNorm) * pj
                            val vocal = (sin(2.0 * PI * f0 * tSec) + 0.5 * sin(2.0 * PI * f0 * 2.0 * tSec)) * sin(2.0 * PI * 680.0 * tSec)
                            (vocal * 0.6 + brownNoise * 0.35) * env * env * 0.55
                        }
                        SfxType.SAW_SLICE -> {
                            val blade = sin(2.0 * PI * (1860.0 - 700.0 * tNorm) * tSec) * 0.42
                            val wetShear = (highPassPrev * 0.65 + brownNoise * 0.45) * sin(tNorm * PI)
                            (blade * env + wetShear * 0.72) * 0.68
                        }
                        SfxType.SPIKE_IMPALE -> {
                            val thud = sin(2.0 * PI * (84.0 * (1.0 - 0.5 * tNorm)) * tSec) * 0.55
                            val pierce = (white * 0.45 + sin(2.0 * PI * 920.0 * tSec) * 0.3) * env * env
                            (thud + pierce) * env * 0.72
                        }
                        SfxType.BLOOD_SPURT -> {
                            // Pressurized liquid spray pulse
                            val pulse = 0.55 + 0.45 * sin(2.0 * PI * 14.0 * tSec)
                            (highPassPrev * 0.68 + brownNoise * 0.35) * pulse * env * 0.42
                        }
                        SfxType.EMBER_BURN -> {
                            (brownNoise * 0.65 + highPassPrev * 0.75 + sin(2.0 * PI * 140.0 * tSec) * 0.2) * env * 0.65
                        }
                        SfxType.COLOSSUS_SLAM -> {
                            (sin(2.0 * PI * (48.0 * (1.0 - 0.4 * tNorm)) * tSec) * 0.8 + brownNoise * 0.6) * env * env * 0.85
                        }
                        SfxType.STONE_CLICK -> {
                            val clack = sin(2.0 * PI * (680.0 - 320.0 * tNorm) * tSec) * 0.5 + white * 0.45
                            clack * env * env * 0.65
                        }
                        SfxType.CAGE_SLAM -> {
                            val ironRing = sin(2.0 * PI * 420.0 * tSec) * 0.32 + sin(2.0 * PI * 980.0 * tSec) * 0.24 + sin(2.0 * PI * 1490.0 * tSec) * 0.18
                            val thud = sin(2.0 * PI * (56.0 * (1.0 - 0.4 * tNorm)) * tSec) * 0.65 + brownNoise * 0.55
                            (ironRing * env + thud * env * env) * 0.78
                        }
                        SfxType.SPEAR_THRUST -> {
                            val whistle = sin(2.0 * PI * (980.0 - 540.0 * tNorm) * tSec) * 0.35 * (1.0 - tNorm)
                            val stab = (sin(2.0 * PI * 110.0 * tSec) * 0.45 + highPassPrev * 0.75) * env * env
                            (whistle + stab) * 0.78
                        }
                        SfxType.CHAIN_RATTLE -> {
                            val link = sin(2.0 * PI * (1620.0 * pj) * tSec) * sin(2.0 * PI * 32.0 * tSec)
                            (link * 0.45 + highPassPrev * 0.50) * env * 0.45
                        }
                        SfxType.ITEM_PICKUP -> {
                            val chime = sin(2.0 * PI * 520.0 * tSec) * 0.35 + sin(2.0 * PI * 780.0 * tSec) * 0.28
                            val rustle = brownNoise * 0.35 * (1.0 - tNorm)
                            (chime * env + rustle) * 0.45
                        }
                        SfxType.FLASHLIGHT_CLICK -> {
                            val click = sin(2.0 * PI * 1940.0 * tSec) * 0.45 + white * 0.55
                            click * env * env * 0.65
                        }
                        SfxType.BAT_SCREECH -> {
                            val f = (2400.0 - 950.0 * tNorm) * pj + 140.0 * sin(2.0 * PI * 42.0 * tSec)
                            sin(2.0 * PI * f * tSec) * sin(tNorm * PI) * 0.38
                        }
                        SfxType.BAT_POWDER -> {
                            val sizzle = (highPassPrev * 0.72 + white * 0.45) * (1.0 - tNorm * 0.6)
                            val poof = sin(2.0 * PI * (310.0 - 210.0 * tNorm) * tSec) * 0.32
                            (sizzle + poof) * env * 0.68
                        }
                        SfxType.LOCK_RATTLE -> {
                            val clink = sin(2.0 * PI * 1120.0 * tSec) * sin(2.0 * PI * 24.0 * tSec)
                            (clink * 0.5 + brownNoise * 0.35) * env * 0.55
                        }
                        SfxType.LOCK_OPEN -> {
                            val bolt = sin(2.0 * PI * (480.0 + 360.0 * tNorm) * tSec) * 0.38 + sin(2.0 * PI * 150.0 * tSec) * 0.42
                            (bolt + highPassPrev * 0.3) * env * 0.62
                        }
                        SfxType.STONE_TOSS -> {
                            (sin(2.0 * PI * (240.0 - 110.0 * tNorm) * tSec) * 0.3 + highPassPrev * 0.5) * env * 0.45
                        }
                    }
                    sfxMix += sampleVal
                    tone.ageSamples++
                    if (tone.ageSamples >= tone.durationSamples) {
                        activeTones.removeAt(idx)
                    }
                    idx--
                }

                val combined = ((windSound + leafRustle + actLayer + drone + heartbeat) * aVol +
                    (mobTexture + scrape + sawBuzz + sfxMix) * sVol) * mVol
                val clamped = combined.coerceIn(-0.95, 0.95)
                pcm[i] = (clamped * Short.MAX_VALUE).toInt().toShort()
            }

            try {
                track.write(pcm, 0, bufferSamples)
            } catch (_: Exception) {
                break
            }
        }
    }
}

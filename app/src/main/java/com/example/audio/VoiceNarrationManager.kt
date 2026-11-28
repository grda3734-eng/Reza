package com.example.audio

import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import java.util.Locale
import java.util.UUID

class VoiceNarrationManager(context: Context) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    @Volatile private var ready = false
    @Volatile var voiceVolume: Float = 0.95f
    private var currentUtteranceId: String? = null
    private var onCompleteCallback: (() -> Unit)? = null

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val engine = tts
                if (engine != null) {
                    val res = engine.setLanguage(Locale.US)
                    ready = res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED
                    if (!ready) {
                        engine.setLanguage(Locale.UK)
                        ready = true
                    }
                    engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {}
                        override fun onDone(utteranceId: String?) {
                            if (utteranceId == currentUtteranceId) {
                                val cb = onCompleteCallback
                                onCompleteCallback = null
                                if (cb != null) mainHandler.post { cb.invoke() }
                            }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            if (utteranceId == currentUtteranceId) {
                                val cb = onCompleteCallback
                                onCompleteCallback = null
                                if (cb != null) mainHandler.post { cb.invoke() }
                            }
                        }
                    })
                }
            } else {
                Log.w("VoiceNarration", "TTS initialization failed with status $status")
                ready = false
            }
        }
    }

    fun isReady(): Boolean = ready

    fun speak(
        text: String,
        isCrow: Boolean,
        onFinished: (() -> Unit)? = null
    ): Boolean {
        val engine = tts
        if (!ready || engine == null || voiceVolume <= 0.02f) {
            onCompleteCallback = null
            return false
        }
        val uid = UUID.randomUUID().toString()
        currentUtteranceId = uid
        onCompleteCallback = onFinished
        engine.setPitch(if (isCrow) 0.72f else 0.84f)
        engine.setSpeechRate(if (isCrow) 0.83f else 0.88f)
        val params = Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, voiceVolume.coerceIn(0f, 1f))
        }
        val result = engine.speak(text, TextToSpeech.QUEUE_FLUSH, params, uid)
        return result == TextToSpeech.SUCCESS
    }

    fun stop() {
        currentUtteranceId = null
        onCompleteCallback = null
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
    }

    fun shutdown() {
        stop()
        try {
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null
        ready = false
    }
}

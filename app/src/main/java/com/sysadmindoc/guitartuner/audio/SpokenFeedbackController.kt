package com.sysadmindoc.guitartuner.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.io.Closeable
import java.util.Locale

/** [onSpeakingChanged] says when speech starts and stops, so the tuner can stop listening meanwhile. */
class SpokenFeedbackController(
    context: Context,
    private val onSpeakingChanged: (Boolean) -> Unit = {},
) : Closeable {
    private var tts: TextToSpeech? = null

    @Volatile
    private var speaking = false

    @Volatile
    private var ready = false
    private var lastSpokenText: String? = null
    private var lastSpeakTimeMs = 0L

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            ready = status == TextToSpeech.SUCCESS
            if (ready) {
                tts?.language = Locale.getDefault()
            }
        }
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) = setSpeaking(true)
            override fun onDone(utteranceId: String?) = setSpeaking(false)

            @Deprecated("Replaced by onError(String, Int) on API 21, still abstract here")
            override fun onError(utteranceId: String?) = setSpeaking(false)
            override fun onError(utteranceId: String?, errorCode: Int) = setSpeaking(false)
            override fun onStop(utteranceId: String?, interrupted: Boolean) = setSpeaking(false)
        })
    }

    @Synchronized
    private fun setSpeaking(now: Boolean) {
        if (speaking == now) return
        speaking = now
        onSpeakingChanged(now)
    }

    @Synchronized
    fun speak(text: String) {
        if (!ready || text.isBlank()) return
        val now = System.currentTimeMillis()
        if (text == lastSpokenText && now - lastSpeakTimeMs < MinIntervalMs) return
        lastSpokenText = text
        lastSpeakTimeMs = now
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "tuner_feedback")
    }

    @Synchronized
    fun stop() {
        tts?.stop()
        lastSpokenText = null
    }

    @Synchronized
    override fun close() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        ready = false
        setSpeaking(false)
    }

    private companion object {
        const val MinIntervalMs = 2000L
    }
}

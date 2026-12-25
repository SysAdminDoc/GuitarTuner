package com.sysadmindoc.guitartuner.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.sin

internal fun isPlayableReferenceToneFrequency(frequencyHz: Double): Boolean =
    frequencyHz.isFinite() && frequencyHz in 20.0..5_000.0

/**
 * Two seconds of a decaying reference tone as 16-bit PCM at [ReferenceToneSampleRate].
 *
 * A phone speaker plays almost nothing of a bass or low guitar fundamental, so low tones
 * carry overtones at 1/2, 1/3, 1/4... of the fundamental's level, the way a plucked string
 * does. The overtones fade out between 100 and 250 Hz, and above that the tone is a pure sine.
 */
internal fun referenceToneSamples(frequencyHz: Double): ShortArray {
    val totalSamples = ReferenceToneSampleRate * ToneDurationMs / 1000
    val fadeSamples = ReferenceToneSampleRate * ToneFadeMs / 1000
    val overtoneLevel = ((OvertonesGoneHz - frequencyHz) / (OvertonesGoneHz - OvertonesFullHz)).coerceIn(0.0, 1.0)
    val wave = DoubleArray(totalSamples)
    var peak = 0.0
    for (i in 0 until totalSamples) {
        val phase = 2.0 * PI * frequencyHz * i / ReferenceToneSampleRate
        var value = sin(phase)
        if (overtoneLevel > 0.0) {
            for (partial in 2..TonePartials) {
                value += overtoneLevel / partial * sin(phase * partial)
            }
        }
        wave[i] = value
        peak = max(peak, abs(value))
    }

    // Scaling by the waveform's own peak keeps every tone at the same level and clear of clipping.
    val scale = ToneAmplitude * Short.MAX_VALUE / peak
    return ShortArray(totalSamples) { i ->
        val fade = when {
            i < fadeSamples -> i.toDouble() / fadeSamples
            i > totalSamples - fadeSamples -> (totalSamples - i).toDouble() / fadeSamples
            else -> 1.0
        }
        val decay = exp(-i.toDouble() / ReferenceToneSampleRate / ToneDecaySeconds)
        (wave[i] * fade * decay * scale).toInt().toShort()
    }
}

internal const val ReferenceToneSampleRate = 44_100
private const val ToneDurationMs = 2_000
private const val ToneFadeMs = 50
private const val ToneDecaySeconds = 1.5
private const val ToneAmplitude = 0.4
private const val TonePartials = 8
private const val OvertonesFullHz = 100.0
private const val OvertonesGoneHz = 250.0

class TonePlayer {
    @Volatile
    private var track: AudioTrack? = null

    val isPlaying: Boolean
        get() = track?.playState == AudioTrack.PLAYSTATE_PLAYING

    fun play(frequencyHz: Double) {
        stop()
        if (!isPlayableReferenceToneFrequency(frequencyHz)) return

        val samples = referenceToneSamples(frequencyHz)
        val bufferSize = samples.size * Short.SIZE_BYTES
        val audioTrack = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build(),
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(ReferenceToneSampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                )
                .setBufferSizeInBytes(bufferSize)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
        } catch (_: RuntimeException) {
            return
        }

        if (audioTrack.state != AudioTrack.STATE_INITIALIZED) {
            try { audioTrack.release() } catch (_: RuntimeException) {}
            return
        }

        audioTrack.setPlaybackPositionUpdateListener(object : AudioTrack.OnPlaybackPositionUpdateListener {
            override fun onMarkerReached(t: AudioTrack) {
                try { t.stop() } catch (_: IllegalStateException) {}
                try { t.release() } catch (_: RuntimeException) {}
                if (track === t) track = null
            }
            override fun onPeriodicNotification(t: AudioTrack) {}
        })
        track = audioTrack
        try {
            val written = audioTrack.write(samples, 0, samples.size)
            if (written != samples.size) {
                track = null
                try { audioTrack.release() } catch (_: RuntimeException) {}
                return
            }
            audioTrack.setNotificationMarkerPosition(samples.size)
            audioTrack.play()
        } catch (_: RuntimeException) {
            track = null
            try { audioTrack.release() } catch (_: RuntimeException) {}
        }
    }

    fun stop() {
        val t = track
        track = null
        if (t != null) {
            try {
                if (t.playState == AudioTrack.PLAYSTATE_PLAYING) t.stop()
            } catch (_: IllegalStateException) {}
            try { t.release() } catch (_: RuntimeException) {}
        }
    }

}

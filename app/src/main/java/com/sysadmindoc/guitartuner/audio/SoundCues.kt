package com.sysadmindoc.guitartuner.audio

import com.sysadmindoc.guitartuner.tuning.TuningStatus
import kotlin.math.PI
import kotlin.math.sin

/** Short beeps for tuning without looking: one low for flat, one high for sharp, two for in tune. */
enum class SoundCue { Flat, Sharp, InTune }

fun soundCueFor(status: TuningStatus): SoundCue? = when (status) {
    TuningStatus.TuneUp -> SoundCue.Flat
    TuningStatus.TuneDown, TuningStatus.Overshoot -> SoundCue.Sharp
    TuningStatus.InTune -> SoundCue.InTune
    else -> null
}

/** The pitch of each beep in a cue, in the order they play. */
internal fun soundCueBeeps(cue: SoundCue): List<Double> = when (cue) {
    SoundCue.Flat -> listOf(LowCueHz)
    SoundCue.Sharp -> listOf(HighCueHz)
    SoundCue.InTune -> listOf(InTuneCueHz, InTuneCueHz)
}

/** The cue as 16-bit PCM at [ReferenceToneSampleRate]: short faded beeps with gaps between. */
internal fun soundCueSamples(cue: SoundCue): ShortArray {
    val beepSamples = ReferenceToneSampleRate * CueBeepMs / 1000
    val gapSamples = ReferenceToneSampleRate * CueGapMs / 1000
    val fadeSamples = ReferenceToneSampleRate * CueFadeMs / 1000
    val beeps = soundCueBeeps(cue)
    val samples = ShortArray(beeps.size * beepSamples + (beeps.size - 1) * gapSamples)
    beeps.forEachIndexed { beep, frequencyHz ->
        val start = beep * (beepSamples + gapSamples)
        for (i in 0 until beepSamples) {
            val fade = when {
                i < fadeSamples -> i.toDouble() / fadeSamples
                i > beepSamples - fadeSamples -> (beepSamples - i).toDouble() / fadeSamples
                else -> 1.0
            }
            val value = sin(2.0 * PI * frequencyHz * i / ReferenceToneSampleRate) * fade * CueAmplitude
            samples[start + i] = (value * Short.MAX_VALUE).toInt().toShort()
        }
    }
    return samples
}

private const val LowCueHz = 350.0
private const val HighCueHz = 1_050.0
private const val InTuneCueHz = 700.0
private const val CueBeepMs = 110
private const val CueGapMs = 90
private const val CueFadeMs = 8
private const val CueAmplitude = 0.35

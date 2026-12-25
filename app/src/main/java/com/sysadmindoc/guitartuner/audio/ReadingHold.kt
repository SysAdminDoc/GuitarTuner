package com.sysadmindoc.guitartuner.audio

/**
 * Drops readings while the app's own sound plays (speech or a sound cue) and for a moment
 * after, so the tuner never measures itself through the microphone.
 */
class ReadingHold(private val nowMillis: () -> Long = { System.nanoTime() / 1_000_000 }) {
    private var playing = 0
    private var pausedAt = 0L
    private var quietUntil = 0L

    /** A sound started. Every call is matched by one [resume]. */
    @Synchronized
    fun pause() {
        if (playing == 0) pausedAt = nowMillis()
        playing++
    }

    /** A sound ended. Readings come back [AfterSoundMillis] after the last one stops. */
    @Synchronized
    fun resume() {
        if (playing == 0) return
        playing--
        if (playing == 0) quietUntil = nowMillis() + AfterSoundMillis
    }

    @Synchronized
    fun isHolding(): Boolean {
        val now = nowMillis()
        if (playing > 0) {
            if (now - pausedAt < MaxPauseMillis) return true
            // A player that never reported back doesn't get to silence the tuner for good.
            playing = 0
            quietUntil = 0L
        }
        return now < quietUntil
    }

    companion object {
        const val AfterSoundMillis = 400L
        const val MaxPauseMillis = 15_000L
    }
}

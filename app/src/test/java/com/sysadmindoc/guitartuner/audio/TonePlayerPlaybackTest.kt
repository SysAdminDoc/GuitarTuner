package com.sysadmindoc.guitartuner.audio

import android.media.AudioTrack
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.shadows.ShadowAudioTrack

@RunWith(RobolectricTestRunner::class)
@Config(shadows = [TonePlayerPlaybackTest.AcceptingAudioTrack::class])
class TonePlayerPlaybackTest {
    /** Robolectric's AudioTrack shadow has no 16-bit write; this one takes every sample. */
    @Implements(AudioTrack::class)
    class AcceptingAudioTrack : ShadowAudioTrack() {
        @Implementation
        protected fun native_write_short(
            audioData: ShortArray,
            offsetInShorts: Int,
            sizeInShorts: Int,
            format: Int,
            isBlocking: Boolean,
        ): Int = sizeInShorts
    }

    @Test
    fun aReferenceToneAndACueBothStartPlaying() {
        val player = TonePlayer()

        player.play(329.63)
        assertTrue("reference tone playing", player.isPlaying)

        var cueFinished = false
        player.playCue(SoundCue.InTune) { cueFinished = true }
        assertTrue("cue playing", player.isPlaying)

        player.stop()
        assertTrue("cue callback after stop", cueFinished)
    }
}

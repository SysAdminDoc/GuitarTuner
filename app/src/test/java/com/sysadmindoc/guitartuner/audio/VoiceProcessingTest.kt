package com.sysadmindoc.guitartuner.audio

import android.media.audiofx.AudioEffect
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadow.api.Shadow
import org.robolectric.shadows.ShadowAudioEffect
import org.robolectric.shadows.ShadowAudioRecord

// Robolectric 4.18 records created audio effects only through the native setup call that
// Android 10 and older use (its shadow stops at SDK 29), so this test runs there.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29])
class VoiceProcessingTest {
    private val scope = CoroutineScope(SupervisorJob())
    private val controller = AudioCaptureController(scope = scope, dispatcher = Dispatchers.IO)

    @After
    fun tearDown() {
        controller.close()
        scope.cancel()
        ShadowAudioRecord.clearSource()
        ShadowAudioEffect.reset()
    }

    @Test
    fun aRecorderOnAProcessedSourceGetsItsVoiceEffectsSwitchedOff() {
        // A phone that offers all three effects, and no unprocessed source.
        for (type in listOf(AudioEffect.EFFECT_TYPE_AGC, AudioEffect.EFFECT_TYPE_NS, AudioEffect.EFFECT_TYPE_AEC)) {
            ShadowAudioEffect.addEffect(
                AudioEffect.Descriptor(type.toString(), UUID.randomUUID().toString(), "Pre Processing", "", ""),
            )
        }
        val firstRead = CountDownLatch(1)
        val recorderSession = AtomicInteger(Int.MIN_VALUE)
        ShadowAudioRecord.setSourceProvider { recorder ->
            object : ShadowAudioRecord.AudioRecordSource {
                override fun readInShortArray(
                    audioData: ShortArray,
                    offsetInShorts: Int,
                    sizeInShorts: Int,
                    isBlocking: Boolean,
                ): Int {
                    recorderSession.set(recorder.audioSessionId)
                    firstRead.countDown()
                    Thread.sleep(2)
                    audioData.fill(1_000, offsetInShorts, offsetInShorts + sizeInShorts)
                    return sizeInShorts
                }
            }
        }

        controller.start()
        assertTrue("capture never started", firstRead.await(10, TimeUnit.SECONDS))

        val effects = ShadowAudioEffect.getAudioEffects()
        assertEquals(
            setOf("AutomaticGainControl", "NoiseSuppressor", "AcousticEchoCanceler"),
            effects.map { it.javaClass.simpleName }.toSet(),
        )
        for (effect in effects) {
            val name = effect.javaClass.simpleName
            assertFalse("$name is still on", effect.enabled)
            assertEquals("$name session", recorderSession.get(), Shadow.extract<ShadowAudioEffect>(effect).audioSession)
        }
        assertTrue(controller.state.value.isListening)
    }
}

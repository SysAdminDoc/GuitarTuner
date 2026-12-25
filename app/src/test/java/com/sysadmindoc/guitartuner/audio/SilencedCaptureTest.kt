package com.sysadmindoc.guitartuner.audio

import android.media.AudioManager
import android.media.MediaRecorder
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowAudioRecord
import org.robolectric.util.ReflectionHelpers

@RunWith(RobolectricTestRunner::class)
class SilencedCaptureTest {
    private val app = RuntimeEnvironment.getApplication()
    private val audioManager = app.getSystemService(AudioManager::class.java)
    private val scope = CoroutineScope(SupervisorJob())
    private val controller = AudioCaptureController(
        scope = scope,
        dispatcher = Dispatchers.IO,
        audioManager = audioManager,
    )

    @After
    fun tearDown() {
        controller.close()
        scope.cancel()
        ShadowAudioRecord.clearSource()
    }

    @Test
    fun theMicWarningFollowsWhatAndroidSaysAboutSilencing() {
        // The recorder keeps hearing sound, so the silent-read count alone would never warn.
        val firstRead = CountDownLatch(1)
        val session = AtomicInteger(Int.MIN_VALUE)
        ShadowAudioRecord.setSourceProvider { recorder ->
            object : ShadowAudioRecord.AudioRecordSource {
                override fun readInShortArray(
                    audioData: ShortArray,
                    offsetInShorts: Int,
                    sizeInShorts: Int,
                    isBlocking: Boolean,
                ): Int {
                    session.set(recorder.audioSessionId)
                    firstRead.countDown()
                    Thread.sleep(2)
                    audioData.fill(1_000, offsetInShorts, offsetInShorts + sizeInShorts)
                    return sizeInShorts
                }
            }
        }
        controller.start()
        assertTrue("capture never started", firstRead.await(10, TimeUnit.SECONDS))

        val config = shadowOf(audioManager).createActiveRecordingConfiguration(
            session.get(),
            MediaRecorder.AudioSource.UNPROCESSED,
            app.packageName,
        )
        ReflectionHelpers.setField(config, "mClientSilenced", true)
        shadowOf(audioManager).setActiveRecordingConfigurations(listOf(config), true)
        assertTrue("no warning while Android says we're silenced", waitFor { controller.state.value.micStolen })

        ReflectionHelpers.setField(config, "mClientSilenced", false)
        shadowOf(audioManager).setActiveRecordingConfigurations(listOf(config), true)
        assertTrue("warning stayed after Android gave the mic back", waitFor { !controller.state.value.micStolen })
    }

    private fun waitFor(condition: () -> Boolean): Boolean {
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5)
        while (System.nanoTime() < deadline) {
            if (condition()) return true
            Thread.sleep(10)
        }
        return condition()
    }
}

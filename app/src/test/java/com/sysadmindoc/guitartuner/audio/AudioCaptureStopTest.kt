package com.sysadmindoc.guitartuner.audio

import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.job
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowAudioRecord

@RunWith(RobolectricTestRunner::class)
class AudioCaptureStopTest {
    private val scope = CoroutineScope(SupervisorJob())

    @After
    fun tearDown() {
        scope.cancel()
        ShadowAudioRecord.clearSource()
    }

    @Test
    fun aBufferThatLandsAfterStopLeavesTheSessionStopped() {
        val secondReadStarted = CountDownLatch(1)
        val releaseSecondRead = CountDownLatch(1)
        val reads = AtomicInteger()
        ShadowAudioRecord.setSource(
            object : ShadowAudioRecord.AudioRecordSource {
                override fun readInShortArray(
                    audioData: ShortArray,
                    offsetInShorts: Int,
                    sizeInShorts: Int,
                    isBlocking: Boolean,
                ): Int {
                    if (reads.incrementAndGet() == 2) {
                        secondReadStarted.countDown()
                        releaseSecondRead.await(10, TimeUnit.SECONDS)
                    }
                    audioData.fill(1_000, offsetInShorts, offsetInShorts + sizeInShorts)
                    return sizeInShorts
                }
            },
        )
        val controller = AudioCaptureController(scope = scope, dispatcher = Dispatchers.IO)

        controller.start()
        assertTrue("capture never reached its second read", secondReadStarted.await(10, TimeUnit.SECONDS))
        val captureJobs = scope.coroutineContext.job.children.toList()
        controller.stop()
        releaseSecondRead.countDown()
        runBlocking { withTimeout(10_000) { captureJobs.joinAll() } }

        assertFalse(controller.state.value.isListening)
    }
}

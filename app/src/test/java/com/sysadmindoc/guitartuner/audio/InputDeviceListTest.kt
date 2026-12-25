package com.sysadmindoc.guitartuner.audio

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import com.sysadmindoc.guitartuner.R
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.AudioDeviceInfoBuilder
import org.robolectric.shadows.ShadowAudioRecord
import org.robolectric.util.ReflectionHelpers

@RunWith(RobolectricTestRunner::class)
class InputDeviceListTest {
    private val context: Context = RuntimeEnvironment.getApplication()
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val scope = CoroutineScope(SupervisorJob())
    private val controller = AudioCaptureController(
        scope = scope,
        dispatcher = Dispatchers.IO,
        audioManager = audioManager,
        context = context,
    )

    @After
    fun tearDown() {
        controller.close()
        scope.cancel()
        ShadowAudioRecord.clearSource()
    }

    @Test
    fun aMicrophonePluggedInLaterShowsUpAndGoesWhenItIsUnplugged() {
        val usbLabel = context.getString(R.string.device_usb)
        assertFalse(controller.inputDevices.value.any { it.type == usbLabel })
        val microphone = usbMicrophone(id = 77)

        shadowOf(audioManager).addInputDevice(microphone, true)

        assertEquals(listOf(77), controller.inputDevices.value.filter { it.type == usbLabel }.map { it.id })

        shadowOf(audioManager).removeInputDevice(microphone, true)

        assertFalse(controller.inputDevices.value.any { it.type == usbLabel })
    }

    @Test
    fun pickingAMicrophoneWhileListeningRestartsCaptureOnIt() {
        val devicesRecordedFrom = CopyOnWriteArrayList<Int>()
        ShadowAudioRecord.setSourceProvider { recorder ->
            object : ShadowAudioRecord.AudioRecordSource {
                override fun readInShortArray(
                    audioData: ShortArray,
                    offsetInShorts: Int,
                    sizeInShorts: Int,
                    isBlocking: Boolean,
                ): Int {
                    devicesRecordedFrom += recorder.preferredDevice?.id ?: NoPreferredDevice
                    Thread.sleep(2)
                    audioData.fill(1_000, offsetInShorts, offsetInShorts + sizeInShorts)
                    return sizeInShorts
                }
            }
        }
        shadowOf(audioManager).addInputDevice(usbMicrophone(id = 77), true)

        controller.start()
        waitUntil("capture started") { devicesRecordedFrom.isNotEmpty() }
        assertEquals(NoPreferredDevice, devicesRecordedFrom.first())

        controller.setPreferredDevice(77)

        waitUntil("capture moved to the picked microphone") { 77 in devicesRecordedFrom }
        assertTrue(controller.state.value.isListening)
        assertNull(controller.state.value.audioError)
    }

    /** Robolectric builds a device with id 0 and no direction, so both are set here. */
    private fun usbMicrophone(id: Int): AudioDeviceInfo {
        val device = AudioDeviceInfoBuilder.newBuilder().setType(AudioDeviceInfo.TYPE_USB_DEVICE).build()
        val port = ReflectionHelpers.getField<Any>(device, "mPort")
        ReflectionHelpers.setField(port, "mRole", RoleSource)
        ReflectionHelpers.setField(ReflectionHelpers.getField<Any>(port, "mHandle"), "mId", id)
        return device
    }

    private fun waitUntil(what: String, condition: () -> Boolean) {
        val deadline = System.nanoTime() + 10_000_000_000L
        while (!condition()) {
            assertTrue("timed out waiting until $what", System.nanoTime() < deadline)
            Thread.sleep(10)
        }
    }

    private companion object {
        const val NoPreferredDevice = -1
        const val RoleSource = 1 // AudioPort.ROLE_SOURCE, a device that audio comes in from
    }
}

package com.sysadmindoc.guitartuner.audio

import android.media.AudioDeviceInfo
import com.sysadmindoc.guitartuner.R
import org.junit.Assert.assertEquals
import org.junit.Test

class InputDeviceChoicesTest {
    // What a Galaxy S25 Ultra reports: every input is named after the phone, and only the two
    // built-in mics can hear a guitar.
    private val galaxyInputs = listOf(
        RawInputDevice(id = 22, type = AudioDeviceInfo.TYPE_BUILTIN_MIC, productName = "SM-S938B", address = "bottom"),
        RawInputDevice(id = 26, type = AudioDeviceInfo.TYPE_TELEPHONY, productName = "SM-S938B", address = ""),
        RawInputDevice(id = 23, type = AudioDeviceInfo.TYPE_BUILTIN_MIC, productName = "SM-S938B", address = "back"),
        RawInputDevice(id = 30, type = AudioDeviceInfo.TYPE_REMOTE_SUBMIX, productName = "SM-S938B", address = "0"),
    )

    @Test
    fun phoneInputsBecomeOneButtonPerRealMicWithDistinctNames() {
        val names = mapOf(
            R.string.device_mic_bottom to "Bottom mic",
            R.string.device_mic_back to "Back mic",
            R.string.device_mic_top to "Top mic",
            R.string.device_builtin_mic to "Built-in mic",
        )
        val choices = inputDeviceChoices(
            galaxyInputs,
            label = { names.getValue(builtInMicLabelRes(it.address)) },
            typeLabel = { "type $it" },
        )

        assertEquals(listOf(22, 23), choices.map { it.id })
        assertEquals(listOf("Bottom mic", "Back mic"), choices.map { it.label })
    }

    @Test
    fun inputsThatStillShareANameAreNumbered() {
        val twoUsbMics = listOf(
            RawInputDevice(id = 1, type = AudioDeviceInfo.TYPE_USB_DEVICE, productName = "USB Audio", address = "a"),
            RawInputDevice(id = 2, type = AudioDeviceInfo.TYPE_USB_DEVICE, productName = "USB Audio", address = "b"),
            RawInputDevice(id = 3, type = AudioDeviceInfo.TYPE_WIRED_HEADSET, productName = "", address = ""),
        )
        val choices = inputDeviceChoices(
            twoUsbMics,
            label = { it.productName.ifEmpty { "Wired headset" } },
            typeLabel = { "type $it" },
        )

        assertEquals(listOf("USB Audio 1", "USB Audio 2", "Wired headset"), choices.map { it.label })
    }
}

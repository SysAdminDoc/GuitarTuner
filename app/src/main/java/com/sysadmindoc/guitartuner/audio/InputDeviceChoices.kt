package com.sysadmindoc.guitartuner.audio

import android.media.AudioDeviceInfo
import com.sysadmindoc.guitartuner.R

/** One input as AudioManager reports it, reduced to what the picker needs. */
internal data class RawInputDevice(
    val id: Int,
    val type: Int,
    val productName: String,
    val address: String,
)

/**
 * Inputs a player could tune through. Phones also report telephony, remote submix, FM tuner and
 * echo reference inputs; those never carry an instrument, so the picker leaves them out.
 */
private val UsableInputTypes = setOf(
    AudioDeviceInfo.TYPE_BUILTIN_MIC,
    AudioDeviceInfo.TYPE_WIRED_HEADSET,
    AudioDeviceInfo.TYPE_USB_DEVICE,
    AudioDeviceInfo.TYPE_USB_HEADSET,
    AudioDeviceInfo.TYPE_USB_ACCESSORY,
    AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
    AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
    AudioDeviceInfo.TYPE_LINE_ANALOG,
    AudioDeviceInfo.TYPE_LINE_DIGITAL,
    AudioDeviceInfo.TYPE_DOCK,
    TypeBleHeadset,
)

/** AudioDeviceInfo.TYPE_BLE_HEADSET, added in API 31. */
private const val TypeBleHeadset = 26

/**
 * Built-in mics all report the phone's model as their product name, so a phone with three mics
 * showed three identical buttons. The address says which mic it is ("bottom", "back").
 */
internal fun builtInMicLabelRes(address: String): Int = when (address.trim().lowercase()) {
    "bottom" -> R.string.device_mic_bottom
    "back" -> R.string.device_mic_back
    "top", "front" -> R.string.device_mic_top
    else -> R.string.device_builtin_mic
}

/** Usable inputs with a label each; labels that still collide get a number so every button differs. */
internal fun inputDeviceChoices(
    devices: List<RawInputDevice>,
    label: (RawInputDevice) -> String,
    typeLabel: (Int) -> String,
): List<InputDeviceInfo> {
    val usable = devices.filter { it.type in UsableInputTypes }
    val labels = usable.map(label)
    val counts = labels.groupingBy { it }.eachCount()
    val seen = mutableMapOf<String, Int>()
    return usable.mapIndexed { index, device ->
        val base = labels[index]
        val number = (seen[base] ?: 0) + 1
        seen[base] = number
        InputDeviceInfo(
            id = device.id,
            label = if ((counts[base] ?: 0) > 1) "$base $number" else base,
            type = typeLabel(device.type),
        )
    }
}

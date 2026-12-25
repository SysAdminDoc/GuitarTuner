package com.sysadmindoc.guitartuner.baselineprofile

import android.os.SystemClock
import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

const val TARGET_PACKAGE = "com.sysadmindoc.guitartuner"

private const val UI_TIMEOUT_MS = 10_000L
private const val LISTEN_MS = 3_000L

// English labels: generation runs on a phone set to English.
private const val START_LISTENING = "Start listening"
private const val STOP_LISTENING = "Stop listening"

/**
 * Records what a cold start touches, plus the first seconds of listening
 * (capture, pitch detection, the meter), for app/src/release/generated/baselineProfiles.
 * Run it with `-e androidx.benchmark.enabledRules BaselineProfile` so the startup
 * benchmark in this module is skipped.
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {
    @get:Rule
    val baselineProfileRule = BaselineProfileRule()

    @Test
    fun generateBaselineProfile() {
        baselineProfileRule.collect(
            packageName = TARGET_PACKAGE,
            includeInStartupProfile = true,
        ) {
            grantMicrophone()
            pressHome()
            startActivityAndWait()
            clickText(START_LISTENING)
            awaitText(STOP_LISTENING)
            SystemClock.sleep(LISTEN_MS)
            clickText(STOP_LISTENING)
            awaitText(START_LISTENING)
        }
    }
}

/** A returning user already allowed the mic, so launch opens on the tuner instead of the prompt. */
fun MacrobenchmarkScope.grantMicrophone() {
    device.executeShellCommand("pm grant $packageName android.permission.RECORD_AUDIO")
}

private fun MacrobenchmarkScope.awaitText(text: String) {
    check(device.wait(Until.hasObject(By.text(text)), UI_TIMEOUT_MS) == true) {
        "\"$text\" did not show within ${UI_TIMEOUT_MS / 1000} s"
    }
}

private fun MacrobenchmarkScope.clickText(text: String) {
    val node = device.wait(Until.findObject(By.text(text)), UI_TIMEOUT_MS)
        ?: error("\"$text\" did not show within ${UI_TIMEOUT_MS / 1000} s")
    node.click()
}

package com.sysadmindoc.guitartuner.ui

import com.sysadmindoc.guitartuner.R
import com.sysadmindoc.guitartuner.settings.NoteNaming
import com.sysadmindoc.guitartuner.tuning.GuitarString
import com.sysadmindoc.guitartuner.tuning.TuningMeasurement
import com.sysadmindoc.guitartuner.tuning.TuningStatus
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

data class TuningAccessibilityInfo(
    val contentDescription: String,
    val stateDescription: String,
    val progressCents: Float,
)

private val noArgs = emptyArray<Any>()

fun tuningMeterAccessibility(
    measurement: TuningMeasurement,
    getString: (Int, Array<out Any>) -> String,
    noteNaming: NoteNaming = NoteNaming.Scientific,
): TuningAccessibilityInfo {
    val cents = measurement.cents
    // Bucketed like the spoken state: a raw per-frame value changes the semantics node on every
    // audio frame, which floods screen readers and stalls accessibility services.
    val progress = bucketCents(cents ?: 0.0).coerceIn(-50, 50).toFloat()
    val target = measurement.target
    val stringLabel = target?.let {
        getString(R.string.a11y_string_label, arrayOf<Any>(it.stringNumber, it.localizedName(getString), it.pitchLabel(noteNaming)))
    }

    val stateDescription = when (measurement.status) {
        TuningStatus.WaitingForSignal -> getString(R.string.a11y_state_waiting, noArgs)
        TuningStatus.SignalClipping -> getString(R.string.a11y_state_clipping, noArgs)
        TuningStatus.HighNoise -> getString(R.string.a11y_state_high_noise, noArgs)
        TuningStatus.NoStringDetected -> getString(R.string.a11y_state_no_string, noArgs)
        TuningStatus.InTune -> if (stringLabel == null) {
            getString(R.string.a11y_in_tune, noArgs)
        } else {
            getString(R.string.a11y_string_in_tune, arrayOf<Any>(stringLabel))
        }
        TuningStatus.Overshoot -> if (stringLabel == null) {
            getString(R.string.a11y_tune_down_risk, noArgs)
        } else {
            getString(R.string.a11y_string_tune_down_risk, arrayOf<Any>(stringLabel))
        }
        TuningStatus.TuneUp,
        TuningStatus.TuneDown,
        -> {
            val centsBucket = bucketCents(cents ?: 0.0)
            val direction = if (measurement.status == TuningStatus.TuneUp) {
                getString(R.string.a11y_direction_tune_up, noArgs)
            } else {
                getString(R.string.a11y_direction_tune_down, noArgs)
            }
            val flatSharp = if ((cents ?: 0.0) < 0.0) {
                getString(R.string.a11y_pitch_flat, noArgs)
            } else {
                getString(R.string.a11y_pitch_sharp, noArgs)
            }
            val formattedCents = formatCents(abs(centsBucket.toDouble()))
            if (stringLabel == null) {
                getString(R.string.a11y_tune_direction, arrayOf<Any>(direction, formattedCents, flatSharp))
            } else {
                getString(R.string.a11y_string_tune_direction, arrayOf<Any>(stringLabel, direction, formattedCents, flatSharp))
            }
        }
    }

    return TuningAccessibilityInfo(
        contentDescription = getString(R.string.a11y_meter_description, noArgs),
        stateDescription = stateDescription,
        progressCents = progress,
    )
}

/** What the screen reader says for one string in Auto mode's row, with "in tune" once it held. */
fun autoStringDescription(
    string: GuitarString,
    tuned: Boolean,
    noteNaming: NoteNaming,
    getString: (Int, Array<out Any>) -> String,
): String {
    val label = getString(
        R.string.a11y_string_label,
        arrayOf<Any>(string.stringNumber, string.localizedName(getString), string.pitchLabel(noteNaming)),
    )
    return if (tuned) getString(R.string.a11y_string_in_tune, arrayOf<Any>(label)) else label
}

private fun bucketCents(cents: Double): Int =
    (cents / CentsBucketSize).roundToInt() * CentsBucketSize

private fun formatCents(cents: Double): String =
    String.format(Locale.US, "%.0f", cents)

private const val CentsBucketSize = 5

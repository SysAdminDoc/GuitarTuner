package com.sysadmindoc.guitartuner.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sysadmindoc.guitartuner.R
import com.sysadmindoc.guitartuner.audio.InputDeviceInfo
import com.sysadmindoc.guitartuner.settings.Accidentals
import com.sysadmindoc.guitartuner.settings.MeterStyle
import com.sysadmindoc.guitartuner.settings.NoteNaming
import com.sysadmindoc.guitartuner.settings.StartupTuningMode
import com.sysadmindoc.guitartuner.settings.StoredTunerPreferences
import com.sysadmindoc.guitartuner.settings.ThemeMode

@Composable
internal fun DefaultsSection(
    preferences: StoredTunerPreferences,
    onStartupModeSelected: (StartupTuningMode) -> Unit,
    onSetFavoriteTuning: () -> Unit,
    onThemeModeSelected: (ThemeMode) -> Unit,
    onFreezeAfterDecayChanged: (Boolean) -> Unit,
    onHapticEnabledChanged: (Boolean) -> Unit,
    onAutoAdvanceGuidedChanged: (Boolean) -> Unit,
    onSpokenFeedbackChanged: (Boolean) -> Unit,
    onLeftHandedChanged: (Boolean) -> Unit,
    onCapoFretChanged: (Int) -> Unit,
    onNoteNamingSelected: (NoteNaming) -> Unit,
    onAccidentalsSelected: (Accidentals) -> Unit,
    onMeterStyleSelected: (MeterStyle) -> Unit,
    onShowOverLockScreenChanged: (Boolean) -> Unit = {},
    onSoundCuesChanged: (Boolean) -> Unit = {},
) {
    SettingsSection(
        title = stringResource(R.string.section_defaults),
        helper = stringResource(R.string.section_defaults_helper),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (mode in StartupTuningMode.entries) {
                StartupModeButton(
                    mode = mode,
                    selected = preferences.startupMode == mode,
                    onClick = { onStartupModeSelected(mode) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        OutlinedButton(
            onClick = onSetFavoriteTuning,
            modifier = Modifier.fillMaxWidth(),
            shape = PanelShape,
            contentPadding = CompactButtonPadding,
        ) {
            Text(stringResource(R.string.action_set_favorite))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (mode in ThemeMode.entries) {
                ThemeModeButton(
                    mode = mode,
                    selected = preferences.themeMode == mode,
                    onClick = { onThemeModeSelected(mode) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        ToggleSettingRow(
            label = stringResource(R.string.setting_freeze_last_note),
            helper = stringResource(R.string.setting_freeze_last_note_helper),
            checked = preferences.freezeAfterDecay,
            onCheckedChange = onFreezeAfterDecayChanged,
        )
        ToggleSettingRow(
            label = stringResource(R.string.setting_haptic),
            helper = stringResource(R.string.setting_haptic_helper),
            checked = preferences.hapticEnabled,
            onCheckedChange = onHapticEnabledChanged,
        )
        ToggleSettingRow(
            label = stringResource(R.string.setting_auto_advance),
            helper = stringResource(R.string.setting_auto_advance_helper),
            checked = preferences.autoAdvanceGuided,
            onCheckedChange = onAutoAdvanceGuidedChanged,
        )
        ToggleSettingRow(
            label = stringResource(R.string.setting_spoken_feedback),
            helper = stringResource(R.string.setting_spoken_feedback_helper),
            checked = preferences.spokenFeedback,
            onCheckedChange = onSpokenFeedbackChanged,
        )
        ToggleSettingRow(
            label = stringResource(R.string.setting_sound_cues),
            helper = stringResource(R.string.setting_sound_cues_helper),
            checked = preferences.soundCues,
            onCheckedChange = onSoundCuesChanged,
        )
        ToggleSettingRow(
            label = stringResource(R.string.setting_left_handed),
            helper = stringResource(R.string.setting_left_handed_helper),
            checked = preferences.leftHanded,
            onCheckedChange = onLeftHandedChanged,
        )
        ToggleSettingRow(
            label = stringResource(R.string.setting_lock_screen),
            helper = stringResource(R.string.setting_lock_screen_helper),
            checked = preferences.showOverLockScreen,
            onCheckedChange = onShowOverLockScreenChanged,
        )
        NumericSettingRow(
            label = stringResource(R.string.setting_capo),
            value = if (preferences.capoFret == 0) stringResource(R.string.capo_off) else stringResource(R.string.capo_fret_value, preferences.capoFret),
            decreaseLabel = "-",
            increaseLabel = "+",
            canDecrease = preferences.capoFret > 0,
            canIncrease = preferences.capoFret < 12,
            onDecrease = { onCapoFretChanged(preferences.capoFret - 1) },
            onIncrease = { onCapoFretChanged(preferences.capoFret + 1) },
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (naming in NoteNaming.entries) {
                SelectableOptionButton(
                    label = when (naming) {
                        NoteNaming.Scientific -> stringResource(R.string.note_naming_scientific)
                        NoteNaming.Solfege -> stringResource(R.string.note_naming_solfege)
                    },
                    selected = preferences.noteNaming == naming,
                    onClick = { onNoteNamingSelected(naming) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (spelling in Accidentals.entries) {
                SelectableOptionButton(
                    label = when (spelling) {
                        Accidentals.Sharps -> stringResource(R.string.accidentals_sharps)
                        Accidentals.Flats -> stringResource(R.string.accidentals_flats)
                    },
                    selected = preferences.accidentals == spelling,
                    onClick = { onAccidentalsSelected(spelling) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (style in MeterStyle.entries) {
                SelectableOptionButton(
                    label = when (style) {
                        MeterStyle.Normal -> stringResource(R.string.meter_style_normal)
                        MeterStyle.Strobe -> stringResource(R.string.meter_style_strobe)
                    },
                    selected = preferences.meterStyle == style,
                    onClick = { onMeterStyleSelected(style) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
internal fun PrecisionSection(
    preferences: StoredTunerPreferences,
    onMeasureA4: () -> Unit,
    onA4CalibrationChanged: (Double) -> Unit,
    onCentsToleranceChanged: (Double) -> Unit,
    onNoiseGateChanged: (Double) -> Unit,
) {
    SettingsSection(
        title = stringResource(R.string.section_precision),
        helper = stringResource(R.string.section_precision_helper),
    ) {
        NumericSettingRow(
            label = stringResource(R.string.setting_a4_calibration),
            value = formatA4Hz(preferences.a4Hz),
            decreaseLabel = "-1",
            increaseLabel = "+1",
            canDecrease = preferences.a4Hz > 400.0,
            canIncrease = preferences.a4Hz < 480.0,
            onDecrease = { onA4CalibrationChanged(stepA4Hz(preferences.a4Hz, -10)) },
            onIncrease = { onA4CalibrationChanged(stepA4Hz(preferences.a4Hz, 10)) },
        )
        NumericSettingRow(
            label = stringResource(R.string.setting_a4_fine),
            value = stringResource(R.string.cents_value, formatSignedOneDecimal(centsFrom440(preferences.a4Hz))),
            decreaseLabel = "-0.1",
            increaseLabel = "+0.1",
            canDecrease = preferences.a4Hz > 400.0,
            canIncrease = preferences.a4Hz < 480.0,
            onDecrease = { onA4CalibrationChanged(stepA4Hz(preferences.a4Hz, -1)) },
            onIncrease = { onA4CalibrationChanged(stepA4Hz(preferences.a4Hz, 1)) },
        )
        OutlinedButton(
            onClick = onMeasureA4,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = MinTouchTarget),
            shape = PanelShape,
            contentPadding = CompactButtonPadding,
        ) {
            Text(stringResource(R.string.action_measure_a4))
        }
        NumericSettingRow(
            label = stringResource(R.string.setting_noise_gate),
            value = formatFourDecimals(preferences.noiseGateRms),
            decreaseLabel = "-",
            increaseLabel = "+",
            canDecrease = preferences.noiseGateRms > 0.001,
            canIncrease = preferences.noiseGateRms < 0.030,
            onDecrease = {
                onNoiseGateChanged((preferences.noiseGateRms - 0.0005).coerceAtLeast(0.001))
            },
            onIncrease = {
                onNoiseGateChanged((preferences.noiseGateRms + 0.0005).coerceAtMost(0.030))
            },
        )
        NumericSettingRow(
            label = stringResource(R.string.setting_cents_tolerance),
            value = stringResource(
                R.string.cents_tolerance_value,
                formatWholeNumber(preferences.centsTolerance),
            ),
            decreaseLabel = "-1",
            increaseLabel = "+1",
            canDecrease = preferences.centsTolerance > 1.0,
            canIncrease = preferences.centsTolerance < 25.0,
            onDecrease = {
                onCentsToleranceChanged((preferences.centsTolerance - 1.0).coerceAtLeast(1.0))
            },
            onIncrease = {
                onCentsToleranceChanged((preferences.centsTolerance + 1.0).coerceAtMost(25.0))
            },
        )
    }
}

@Composable
internal fun InputDeviceSection(
    inputDevices: List<InputDeviceInfo>,
    selectedDeviceId: Int?,
    onInputDeviceSelected: (Int?) -> Unit,
) {
    SettingsSection(
        title = stringResource(R.string.section_input_device),
        helper = stringResource(R.string.section_input_device_helper),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SelectableOptionButton(
                label = stringResource(R.string.input_device_auto),
                selected = selectedDeviceId == null,
                onClick = { onInputDeviceSelected(null) },
                modifier = Modifier.weight(1f),
            )
        }
        for (device in inputDevices) {
            SelectableOptionButton(
                label = device.label,
                selected = selectedDeviceId == device.id,
                onClick = { onInputDeviceSelected(device.id) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
internal fun FilesSection(
    hasCustomTunings: Boolean,
    onImportTunings: () -> Unit,
    onExportTunings: () -> Unit,
    tuningFileMessage: TuningFileMessage?,
    onUndoImport: () -> Unit,
) {
    SettingsSection(
        title = stringResource(R.string.section_files),
        helper = stringResource(R.string.section_files_helper),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = onImportTunings,
                modifier = Modifier.weight(1f),
                shape = PanelShape,
                contentPadding = CompactButtonPadding,
            ) {
                Text(stringResource(R.string.action_import))
            }
            OutlinedButton(
                onClick = onExportTunings,
                enabled = hasCustomTunings,
                modifier = Modifier.weight(1f),
                shape = PanelShape,
                contentPadding = CompactButtonPadding,
            ) {
                Text(stringResource(R.string.action_export))
            }
        }
        TuningFileMessageBanner(tuningFileMessage, onUndoImport)
    }
}

internal const val ReleasesUrl = "https://github.com/SysAdminDoc/GuitarTuner/releases/latest"

/** The installed version and a link to the releases page. The app itself never goes online. */
@Composable
internal fun AboutSection() {
    val context = LocalContext.current
    val versionName = remember(context) { context.installedVersionName() }
    SettingsSection(
        title = stringResource(R.string.section_about),
        helper = stringResource(R.string.section_about_helper),
    ) {
        Text(
            text = stringResource(R.string.about_version, versionName),
            style = MaterialTheme.typography.bodyLarge,
        )
        OutlinedButton(
            onClick = {
                try {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(ReleasesUrl)))
                } catch (_: ActivityNotFoundException) {
                    Toast.makeText(context, R.string.about_no_browser, Toast.LENGTH_LONG).show()
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = MinTouchTarget),
            shape = PanelShape,
            contentPadding = CompactButtonPadding,
        ) {
            Text(stringResource(R.string.action_check_updates))
        }
    }
}

private fun Context.installedVersionName(): String {
    val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
    } else {
        @Suppress("DEPRECATION")
        packageManager.getPackageInfo(packageName, 0)
    }
    return info.versionName.orEmpty()
}

@Composable
private fun TuningFileMessageBanner(message: TuningFileMessage?, onUndoImport: () -> Unit) {
    if (message == null) return
    val resources = LocalContext.current.resources
    // LocalConfiguration recomposes the banner when the phone's language changes.
    val locale = LocalConfiguration.current.locales[0]
    val text = when (message) {
        is TuningFileMessage.Imported -> stringResource(R.string.file_imported_tunings, message.count)
        TuningFileMessage.ImportUndone -> stringResource(R.string.file_import_undone)
        is TuningFileMessage.Exported -> stringResource(R.string.file_exported_tunings, message.count)
        TuningFileMessage.NoCustomTunings -> stringResource(R.string.file_no_custom_tunings)
        is TuningFileMessage.ImportFailed -> {
            @Suppress("LocalContextGetResourceValueCall")
            val lines = message.problems.map { problem ->
                describeImportProblem(problem, locale) { id, args -> resources.getString(id, *args) }
            }
            lines.joinToString(separator = "\n")
        }
        TuningFileMessage.FileTooLarge -> stringResource(R.string.file_error_too_large)
        TuningFileMessage.ReadError -> stringResource(R.string.file_error_read)
        TuningFileMessage.WriteError -> stringResource(R.string.file_error_write)
    }
    val isError = message is TuningFileMessage.ImportFailed ||
        message is TuningFileMessage.FileTooLarge ||
        message is TuningFileMessage.ReadError ||
        message is TuningFileMessage.WriteError
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = PanelShape,
        color = if (isError) {
            MaterialTheme.colorScheme.errorContainer
        } else {
            MaterialTheme.colorScheme.secondaryContainer
        },
        contentColor = if (isError) {
            MaterialTheme.colorScheme.onErrorContainer
        } else {
            MaterialTheme.colorScheme.onSecondaryContainer
        },
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = text,
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 10.dp),
                style = MaterialTheme.typography.bodyMedium,
            )
            if (message is TuningFileMessage.Imported) {
                TextButton(onClick = onUndoImport) {
                    Text(stringResource(R.string.action_undo))
                }
            }
        }
    }
}

package com.sysadmindoc.guitartuner.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sysadmindoc.guitartuner.R
import com.sysadmindoc.guitartuner.settings.PegTurnDirection
import com.sysadmindoc.guitartuner.settings.StoredTunerPreferences
import com.sysadmindoc.guitartuner.tuning.TuningDefinition
import com.sysadmindoc.guitartuner.tuning.TuningMode
import com.sysadmindoc.guitartuner.tuning.guidedTuningStep
import com.sysadmindoc.guitartuner.tuning.nextGuidedStringNumber
import com.sysadmindoc.guitartuner.tuning.previousGuidedStringNumber

@Composable
internal fun TuningSection(
    activeTuning: TuningDefinition,
    tunings: List<TuningDefinition>,
    onTuningSelected: (TuningDefinition) -> Unit,
    onCreateTuning: () -> Unit = {},
    onEditTuning: (TuningDefinition) -> Unit = {},
    onCheckIntonation: () -> Unit = {},
    capoFret: Int = 0,
    onCapoFretChanged: (Int) -> Unit = {},
) {
    SettingsSection(
        title = stringResource(R.string.label_tuning),
        helper = stringResource(R.string.section_tuning_helper),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.label_current_tuning),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = activeTuning.localizedName(),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                textAlign = androidx.compose.ui.text.style.TextAlign.End,
            )
        }
        TuningChoiceGrid(
            tunings = tunings,
            activeTuning = activeTuning,
            onTuningSelected = onTuningSelected,
        )
        HorizontalDivider(thickness = PanelBorderWidth, color = MaterialTheme.colorScheme.outlineVariant)
        CapoSettingRow(capoFret = capoFret, onCapoFretChanged = onCapoFretChanged)
        if (!activeTuning.isBuiltIn) {
            SecondaryButton(
                text = stringResource(R.string.action_edit_tuning_named, activeTuning.name),
                onClick = { onEditTuning(activeTuning) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        SecondaryButton(
            text = stringResource(R.string.action_create_tuning),
            onClick = onCreateTuning,
            modifier = Modifier.fillMaxWidth(),
        )
        SecondaryButton(
            text = stringResource(R.string.action_check_intonation),
            onClick = onCheckIntonation,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
internal fun ModeSection(
    activeTuning: TuningDefinition,
    tuningMode: TuningMode,
    guidedStringNumber: Int,
    preferences: StoredTunerPreferences,
    stretchModeActive: Boolean,
    stretchPassNumber: Int,
    stretchMaxDrift: Double?,
    stretchSettled: Boolean,
    onStretchModeToggle: () -> Unit,
    onTuningModeSelected: (TuningMode) -> Unit,
    onGuidedStringSelected: (Int) -> Unit,
    onPegTurnDirectionChanged: (Int, PegTurnDirection) -> Unit,
    onPlayTone: (Double) -> Unit,
) {
    SettingsSection(
        title = stringResource(R.string.label_mode),
        helper = stringResource(R.string.section_mode_helper),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (mode in TuningMode.entries) {
                TuningModeButton(
                    label = mode.label(),
                    selected = tuningMode == mode,
                    onClick = { onTuningModeSelected(mode) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        if (tuningMode == TuningMode.Guided) {
            HorizontalDivider(thickness = PanelBorderWidth, color = MaterialTheme.colorScheme.outlineVariant)
            GuidedModeControls(
                activeTuning = activeTuning,
                guidedStringNumber = guidedStringNumber,
                preferences = preferences,
                stretchModeActive = stretchModeActive,
                stretchPassNumber = stretchPassNumber,
                stretchMaxDrift = stretchMaxDrift,
                stretchSettled = stretchSettled,
                onStretchModeToggle = onStretchModeToggle,
                onGuidedStringSelected = onGuidedStringSelected,
                onPegTurnDirectionChanged = onPegTurnDirectionChanged,
                onPlayTone = onPlayTone,
            )
        }
    }
}

@Composable
private fun GuidedModeControls(
    activeTuning: TuningDefinition,
    guidedStringNumber: Int,
    preferences: StoredTunerPreferences,
    stretchModeActive: Boolean,
    stretchPassNumber: Int,
    stretchMaxDrift: Double?,
    stretchSettled: Boolean,
    onStretchModeToggle: () -> Unit,
    onGuidedStringSelected: (Int) -> Unit,
    onPegTurnDirectionChanged: (Int, PegTurnDirection) -> Unit,
    onPlayTone: (Double) -> Unit,
) {
    val guidedStep = guidedTuningStep(activeTuning.strings, guidedStringNumber) ?: return

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(
                R.string.guided_step,
                guidedStep.stepNumber,
                guidedStep.total,
                guidedStep.string.walkthroughLabel(preferences.noteNaming),
            ),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .weight(1f)
                .semantics { liveRegion = LiveRegionMode.Polite },
        )
        SecondaryButton(
            text = stringResource(R.string.action_play_tone),
            onClick = { onPlayTone(guidedStep.string.targetFrequencyHz) },
            icon = TunerIcons.Speaker,
        )
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SecondaryButton(
            text = stringResource(R.string.action_previous_string),
            onClick = {
                onGuidedStringSelected(
                    previousGuidedStringNumber(activeTuning.strings, guidedStringNumber),
                )
            },
            enabled = guidedStep.index > 0,
            modifier = Modifier.weight(1f),
        )
        SecondaryButton(
            text = stringResource(R.string.action_next_string),
            onClick = {
                onGuidedStringSelected(
                    nextGuidedStringNumber(activeTuning.strings, guidedStringNumber),
                )
            },
            enabled = guidedStep.index < guidedStep.total - 1,
            modifier = Modifier.weight(1f),
        )
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = stringResource(R.string.label_guided_string),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        GuidedStringGrid(
            strings = activeTuning.strings,
            guidedStringNumber = guidedStringNumber,
            noteNaming = preferences.noteNaming,
            onGuidedStringSelected = onGuidedStringSelected,
            reversed = preferences.leftHanded,
        )
    }
    OptionGroup(label = stringResource(R.string.peg_tune_up_turn)) {
        PegDirectionButton(
            label = stringResource(R.string.turn_left),
            selected = preferences.pegTurnDirections[guidedStringNumber] == PegTurnDirection.Left,
            onClick = { onPegTurnDirectionChanged(guidedStringNumber, PegTurnDirection.Left) },
            modifier = Modifier.weight(1f),
        )
        PegDirectionButton(
            label = stringResource(R.string.turn_right),
            selected = preferences.pegTurnDirections[guidedStringNumber] == PegTurnDirection.Right,
            onClick = { onPegTurnDirectionChanged(guidedStringNumber, PegTurnDirection.Right) },
            modifier = Modifier.weight(1f),
        )
    }
    HorizontalDivider(thickness = PanelBorderWidth, color = MaterialTheme.colorScheme.outlineVariant)
    SecondaryButton(
        text = if (stretchModeActive) {
            stringResource(R.string.stretch_mode_stop)
        } else {
            stringResource(R.string.stretch_mode_start)
        },
        onClick = onStretchModeToggle,
        modifier = Modifier.fillMaxWidth(),
    )
    if (stretchModeActive) {
        val passLabel = stringResource(R.string.stretch_pass, stretchPassNumber)
        val statusLabel = when {
            stretchSettled -> stringResource(R.string.stretch_settled)
            stretchMaxDrift != null -> stringResource(
                R.string.stretch_max_drift,
                formatOneDecimal(stretchMaxDrift),
            )
            else -> stringResource(R.string.stretch_prompt)
        }
        Text(
            text = "$passLabel\n$statusLabel",
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            style = MaterialTheme.typography.bodyMedium,
            color = if (stretchSettled) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            fontWeight = if (stretchSettled) FontWeight.SemiBold else FontWeight.Normal,
        )
    } else {
        HelperText(stringResource(R.string.stretch_mode_helper))
    }
}

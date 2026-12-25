package com.sysadmindoc.guitartuner.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.sysadmindoc.guitartuner.R
import com.sysadmindoc.guitartuner.tuning.CustomTuningJsonCodec
import com.sysadmindoc.guitartuner.tuning.GuitarString
import com.sysadmindoc.guitartuner.tuning.GuitarTunings
import com.sysadmindoc.guitartuner.tuning.TuningDefinition

@Composable
internal fun TuningEditorScreen(
    existingTuning: TuningDefinition?,
    onSave: (TuningDefinition) -> Unit,
    onDelete: ((String) -> Unit)?,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val isEditing = existingTuning != null
    var name by remember { mutableStateOf(existingTuning?.name ?: "") }
    var id by remember { mutableStateOf(existingTuning?.id ?: "") }
    var stringCount by remember { mutableIntStateOf(existingTuning?.strings?.size ?: 6) }
    val stringEntries = remember {
        // A new tuning starts from standard, so only the strings that differ need typing.
        val startingStrings = existingTuning?.strings ?: GuitarTunings.standard.strings
        mutableStateListOf<StringEntry>().apply {
            addAll(startingStrings.map {
                StringEntry(it.name, it.scientificPitch, it.frequencyHz.toString(), it.centsOffset.offsetText())
            })
        }
    }
    var error by remember { mutableStateOf<EditorError?>(null) }

    fun adjustStringCount(newCount: Int) {
        val clamped = newCount.coerceIn(1, 12)
        while (stringEntries.size < clamped) stringEntries.add(StringEntry())
        while (stringEntries.size > clamped) stringEntries.removeAt(stringEntries.lastIndex)
        stringCount = clamped
    }

    fun save() {
        val trimmedId = id.trim().lowercase().replace(Regex("[^a-z0-9_-]"), "_")
        if (trimmedId.length < 2) {
            error = EditorError(R.string.editor_error_id_short)
            return
        }
        if (name.isBlank()) {
            error = EditorError(R.string.editor_error_name_required)
            return
        }
        if (GuitarTunings.builtIns.any { it.id == trimmedId }) {
            error = EditorError(R.string.editor_error_builtin_id)
            return
        }
        val strings = stringEntries.mapIndexedNotNull { index, entry ->
            // The cards count down from the top, so the message names the card the player sees.
            val shownNumber = stringEntries.size - index
            // Decimal keypads in German, Spanish, French and Portuguese type a comma.
            val freq = entry.frequency.trim().replace(',', '.').toDoubleOrNull()
            if (entry.note.isBlank() || entry.pitch.isBlank() || freq == null ||
                freq !in CustomTuningJsonCodec.MinFrequencyHz..CustomTuningJsonCodec.MaxFrequencyHz
            ) {
                error = EditorError(R.string.editor_error_string, stringNumber = shownNumber)
                return
            }
            val offsetText = entry.offset.trim().replace(',', '.').replace(MinusSign, "-").removePrefix("+")
            val offset = if (offsetText.isEmpty()) 0.0 else offsetText.toDoubleOrNull()
            if (offset == null || offset !in CustomTuningJsonCodec.MinCentsOffset..CustomTuningJsonCodec.MaxCentsOffset) {
                error = EditorError(R.string.editor_error_offset, stringNumber = shownNumber, offsetField = true)
                return
            }
            GuitarString(
                stringNumber = stringEntries.size - index,
                name = entry.note.trim(),
                scientificPitch = entry.pitch.trim(),
                frequencyHz = freq,
                centsOffset = offset,
            )
        }
        if (strings.size != stringEntries.size) return
        error = null
        onSave(
            TuningDefinition(
                id = trimmedId,
                name = name.trim(),
                strings = strings,
                isBuiltIn = false,
            ),
        )
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 8.dp, end = 20.dp, top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            ScreenHeader(
                title = if (isEditing) {
                    stringResource(R.string.editor_title_edit)
                } else {
                    stringResource(R.string.editor_title_create)
                },
                onBack = onBack,
            )
            Column(
                modifier = Modifier.padding(start = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                val current = error
                val nameError = current?.messageRes == R.string.editor_error_name_required
                val idError = current?.messageRes == R.string.editor_error_id_short ||
                    current?.messageRes == R.string.editor_error_builtin_id
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.editor_name_label)) },
                    singleLine = true,
                    isError = nameError,
                    supportingText = current?.takeIf { nameError }?.let { { Text(it.message()) } },
                    shape = PanelShape,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = id,
                    onValueChange = { if (!isEditing) id = it },
                    label = { Text(stringResource(R.string.editor_id_label)) },
                    singleLine = true,
                    enabled = !isEditing,
                    isError = idError,
                    supportingText = {
                        Text(
                            when {
                                current != null && idError -> current.message()
                                isEditing -> stringResource(R.string.editor_id_locked)
                                else -> stringResource(R.string.editor_id_helper)
                            },
                        )
                    },
                    shape = PanelShape,
                    modifier = Modifier.fillMaxWidth(),
                )
                NumericSettingRow(
                    label = stringResource(R.string.editor_string_count),
                    value = stringCount.toString(),
                    decreaseLabel = MinusSign,
                    increaseLabel = "+",
                    canDecrease = stringCount > 1,
                    canIncrease = stringCount < 12,
                    onDecrease = { adjustStringCount(stringCount - 1) },
                    onIncrease = { adjustStringCount(stringCount + 1) },
                )
                for (i in stringEntries.indices) {
                    val entry = stringEntries[i]
                    val shownNumber = stringEntries.size - i
                    val cardError = current?.takeIf { it.stringNumber == shownNumber }
                    val stringError = cardError != null && !cardError.offsetField
                    val offsetError = cardError?.offsetField == true
                    Surface(
                        shape = PanelShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            PanelBorderWidth,
                            if (cardError != null) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                        ),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.editor_string_number, shownNumber),
                                modifier = Modifier.semantics { heading() },
                                style = MaterialTheme.typography.labelLarge,
                                color = if (cardError != null) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedTextField(
                                    value = entry.note,
                                    onValueChange = { stringEntries[i] = entry.copy(note = it) },
                                    label = { Text(stringResource(R.string.editor_note)) },
                                    singleLine = true,
                                    isError = stringError && entry.note.isBlank(),
                                    shape = PanelShape,
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = entry.pitch,
                                    onValueChange = { stringEntries[i] = entry.copy(pitch = it) },
                                    label = { Text(stringResource(R.string.editor_pitch)) },
                                    singleLine = true,
                                    isError = stringError && entry.pitch.isBlank(),
                                    shape = PanelShape,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedTextField(
                                    value = entry.frequency,
                                    onValueChange = { stringEntries[i] = entry.copy(frequency = it) },
                                    label = { Text(stringResource(R.string.editor_frequency)) },
                                    singleLine = true,
                                    isError = stringError && entry.note.isNotBlank() && entry.pitch.isNotBlank(),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    shape = PanelShape,
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = entry.offset,
                                    onValueChange = { stringEntries[i] = entry.copy(offset = it) },
                                    label = { Text(stringResource(R.string.editor_cents_offset)) },
                                    placeholder = { Text("0") },
                                    singleLine = true,
                                    isError = offsetError,
                                    // Plain text so the minus sign is on every keyboard.
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                                    shape = PanelShape,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (cardError != null) {
                                Text(
                                    text = cardError.message(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                }
                if (current != null) {
                    // The field with the problem may be scrolled out of sight, so a line above
                    // Save points to it, and TalkBack reads the specific message with it.
                    val summary = stringResource(R.string.editor_error_summary)
                    val spoken = "${current.message()} $summary"
                    Text(
                        text = summary,
                        modifier = Modifier.semantics {
                            liveRegion = LiveRegionMode.Polite
                            contentDescription = spoken
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                PrimaryButton(
                    text = stringResource(R.string.editor_save),
                    onClick = ::save,
                    modifier = Modifier.fillMaxWidth(),
                )
                SecondaryButton(
                    text = stringResource(R.string.editor_cancel),
                    onClick = onBack,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (isEditing && onDelete != null) {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 4.dp),
                        thickness = PanelBorderWidth,
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                    SecondaryButton(
                        text = stringResource(R.string.editor_delete),
                        onClick = { onDelete(existingTuning.id) },
                        destructive = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

private data class StringEntry(
    val note: String = "",
    val pitch: String = "",
    val frequency: String = "",
    val offset: String = "",
)

/** An empty field for no offset, and no trailing ".0" on whole cents. */
private fun Double.offsetText(): String = when {
    this == 0.0 -> ""
    this == kotlin.math.floor(this) -> toLong().toString()
    else -> toString()
}

/**
 * A validation message, kept as a resource id so it follows the device language. [stringNumber]
 * is the number on the card, and [offsetField] marks a problem in the offset rather than the pitch.
 */
private data class EditorError(
    @param:StringRes val messageRes: Int,
    val stringNumber: Int? = null,
    val offsetField: Boolean = false,
)

@Composable
private fun EditorError.message(): String =
    if (stringNumber != null) stringResource(messageRes, stringNumber) else stringResource(messageRes)

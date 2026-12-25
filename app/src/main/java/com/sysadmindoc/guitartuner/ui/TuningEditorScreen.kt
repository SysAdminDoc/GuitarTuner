package com.sysadmindoc.guitartuner.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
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
        mutableStateListOf<StringEntry>().apply {
            if (existingTuning != null) {
                addAll(existingTuning.strings.map {
                    StringEntry(it.name, it.scientificPitch, it.frequencyHz.toString(), it.centsOffset.offsetText())
                })
            } else {
                repeat(6) { add(StringEntry()) }
            }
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
            // Decimal keypads in German, Spanish, French and Portuguese type a comma.
            val freq = entry.frequency.trim().replace(',', '.').toDoubleOrNull()
            if (entry.note.isBlank() || entry.pitch.isBlank() || freq == null ||
                freq !in CustomTuningJsonCodec.MinFrequencyHz..CustomTuningJsonCodec.MaxFrequencyHz
            ) {
                error = EditorError(R.string.editor_error_string, stringNumber = index + 1)
                return
            }
            val offsetText = entry.offset.trim().replace(',', '.').removePrefix("+")
            val offset = if (offsetText.isEmpty()) 0.0 else offsetText.toDoubleOrNull()
            if (offset == null || offset !in CustomTuningJsonCodec.MinCentsOffset..CustomTuningJsonCodec.MaxCentsOffset) {
                error = EditorError(R.string.editor_error_offset, stringNumber = index + 1)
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = if (isEditing) stringResource(R.string.editor_title_edit) else stringResource(R.string.editor_title_create),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.editor_name_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = id,
                onValueChange = { if (!isEditing) id = it },
                label = { Text(stringResource(R.string.editor_id_label)) },
                singleLine = true,
                enabled = !isEditing,
                modifier = Modifier.fillMaxWidth(),
            )
            NumericSettingRow(
                label = stringResource(R.string.editor_string_count),
                value = stringCount.toString(),
                decreaseLabel = "-",
                increaseLabel = "+",
                canDecrease = stringCount > 1,
                canIncrease = stringCount < 12,
                onDecrease = { adjustStringCount(stringCount - 1) },
                onIncrease = { adjustStringCount(stringCount + 1) },
            )
            for (i in stringEntries.indices) {
                val entry = stringEntries[i]
                Surface(
                    shape = PanelShape,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    border = BorderStroke(PanelBorderWidth, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.editor_string_number, stringEntries.size - i),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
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
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = entry.pitch,
                                onValueChange = { stringEntries[i] = entry.copy(pitch = it) },
                                label = { Text(stringResource(R.string.editor_pitch)) },
                                singleLine = true,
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
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = entry.offset,
                                onValueChange = { stringEntries[i] = entry.copy(offset = it) },
                                label = { Text(stringResource(R.string.editor_cents_offset)) },
                                placeholder = { Text("0") },
                                singleLine = true,
                                // Plain text so the minus sign is on every keyboard.
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
            error?.let { current ->
                Text(
                    text = if (current.stringNumber != null) {
                        stringResource(current.messageRes, current.stringNumber)
                    } else {
                        stringResource(current.messageRes)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Button(
                onClick = ::save,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = MinTouchTarget),
                shape = PanelShape,
                contentPadding = CompactButtonPadding,
            ) {
                Text(stringResource(R.string.editor_save))
            }
            if (isEditing && onDelete != null) {
                OutlinedButton(
                    onClick = { onDelete(existingTuning!!.id) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = MinTouchTarget),
                    shape = PanelShape,
                    contentPadding = CompactButtonPadding,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                    border = BorderStroke(PanelBorderWidth, MaterialTheme.colorScheme.error),
                ) {
                    Text(stringResource(R.string.editor_delete))
                }
            }
            OutlinedButton(
                onClick = onBack,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = MinTouchTarget),
                shape = PanelShape,
                contentPadding = CompactButtonPadding,
            ) {
                Text(stringResource(R.string.editor_cancel))
            }
            Spacer(modifier = Modifier.size(48.dp))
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

/** A validation message, kept as a resource id so it follows the device language. */
private data class EditorError(
    @param:StringRes val messageRes: Int,
    val stringNumber: Int? = null,
)

package com.sysadmindoc.guitartuner.settings

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.sysadmindoc.guitartuner.tuning.CustomTuningImportResult
import com.sysadmindoc.guitartuner.tuning.CustomTuningJsonCodec
import com.sysadmindoc.guitartuner.tuning.TuningDefinition
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

class CustomTuningRepository(
    private val dataStore: DataStore<Preferences>,
) {
    val customTunings: Flow<List<TuningDefinition>> = dataStore.data
        .catch { exception ->
            if (
                exception is IOException ||
                exception is CorruptionException ||
                exception is kotlinx.serialization.SerializationException
            ) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            preferences[CustomTuningsJsonKey]
                ?.let { CustomTuningJsonCodec.decode(it) }
                ?.tunings
                ?: emptyList()
        }

    suspend fun saveTuning(tuning: TuningDefinition) {
        dataStore.edit { preferences ->
            val existing = preferences[CustomTuningsJsonKey]
                ?.let { CustomTuningJsonCodec.decode(it) }
                ?.tunings
                ?: emptyList()
            val updated = existing.filterNot { it.id == tuning.id } + tuning
            preferences[CustomTuningsJsonKey] = CustomTuningJsonCodec.encode(updated)
        }
    }

    suspend fun deleteTuning(tuningId: String) {
        dataStore.edit { preferences ->
            val existing = preferences[CustomTuningsJsonKey]
                ?.let { CustomTuningJsonCodec.decode(it) }
                ?.tunings
                ?: emptyList()
            preferences.storeTunings(existing.filterNot { it.id == tuningId })
        }
    }

    /** Adds the file's tunings to the saved ones. A saved tuning with the same id is replaced. */
    suspend fun mergeFromJson(source: String): CustomTuningImportResult {
        val result = CustomTuningJsonCodec.decode(source)
        if (result.errors.isNotEmpty()) return result

        dataStore.edit { preferences ->
            val existing = preferences[CustomTuningsJsonKey]
                ?.let { CustomTuningJsonCodec.decode(it) }
                ?.tunings
                ?: emptyList()
            val importedIds = result.tunings.map { it.id }.toSet()
            preferences.storeTunings(existing.filterNot { it.id in importedIds } + result.tunings)
        }
        return result
    }

    /** Puts back a list read before an import, which is what Undo does. */
    suspend fun restoreTunings(tunings: List<TuningDefinition>) {
        dataStore.edit { preferences -> preferences.storeTunings(tunings) }
    }

    private fun MutablePreferences.storeTunings(tunings: List<TuningDefinition>) {
        if (tunings.isEmpty()) {
            remove(CustomTuningsJsonKey)
        } else {
            this[CustomTuningsJsonKey] = CustomTuningJsonCodec.encode(tunings)
        }
    }

    private companion object {
        val CustomTuningsJsonKey = stringPreferencesKey("custom_tunings_json")
    }
}

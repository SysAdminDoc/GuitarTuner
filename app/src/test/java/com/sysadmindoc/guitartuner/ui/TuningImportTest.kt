package com.sysadmindoc.guitartuner.ui

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.sysadmindoc.guitartuner.settings.CustomTuningRepository
import com.sysadmindoc.guitartuner.settings.TunerPreferencesRepository
import com.sysadmindoc.guitartuner.tuning.CustomTuningJsonCodec
import com.sysadmindoc.guitartuner.tuning.StandardGuitarTuning
import com.sysadmindoc.guitartuner.tuning.TuningDefinition
import kotlin.coroutines.EmptyCoroutineContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TuningImportTest {
    private val repository = CustomTuningRepository(InMemoryPreferences())
    private val holder = TunerStateHolder(
        preferencesRepository = TunerPreferencesRepository(InMemoryPreferences()),
        customTuningRepository = repository,
        scope = CoroutineScope(EmptyCoroutineContext),
    )

    @Test
    fun importAddsToTheSavedTuningsAndUndoBringsTheOldListBack() = runBlocking {
        for (id in listOf("mine_a", "mine_b", "mine_c")) repository.saveTuning(tuning(id, "Saved $id"))
        val file = CustomTuningJsonCodec.encode(listOf(tuning("theirs_a", "Theirs A"), tuning("theirs_b", "Theirs B")))

        val message = holder.processImport(file)

        assertTrue("$message", message is TuningFileMessage.Imported)
        assertEquals(
            listOf("mine_a", "mine_b", "mine_c", "theirs_a", "theirs_b"),
            repository.customTunings.first().map { it.id },
        )

        val undone = holder.undoImport(message as TuningFileMessage.Imported)

        assertEquals(TuningFileMessage.ImportUndone, undone)
        assertEquals(listOf("mine_a", "mine_b", "mine_c"), repository.customTunings.first().map { it.id })
    }

    @Test
    fun importReplacesASavedTuningThatHasTheSameId() = runBlocking {
        repository.saveTuning(tuning("mine_a", "Saved A"))
        repository.saveTuning(tuning("shared", "Saved copy"))
        val file = CustomTuningJsonCodec.encode(listOf(tuning("shared", "Copy from the file")))

        holder.processImport(file)

        val saved = repository.customTunings.first()
        assertEquals(listOf("mine_a", "shared"), saved.map { it.id })
        assertEquals("Copy from the file", saved.first { it.id == "shared" }.name)
    }

    private fun tuning(id: String, name: String) = TuningDefinition(
        id = id,
        name = name,
        strings = StandardGuitarTuning.strings,
        isBuiltIn = false,
    )

    private class InMemoryPreferences : DataStore<Preferences> {
        private val stored = MutableStateFlow(emptyPreferences())

        override val data: Flow<Preferences> = stored

        override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
            val updated = transform(stored.value)
            stored.value = updated
            return updated
        }
    }
}

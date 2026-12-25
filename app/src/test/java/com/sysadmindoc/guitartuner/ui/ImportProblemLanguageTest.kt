package com.sysadmindoc.guitartuner.ui

import com.sysadmindoc.guitartuner.tuning.CustomTuningJsonCodec
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "de")
class ImportProblemLanguageTest {

    @Test
    fun aFiveHertzStringGetsAGermanMessageNamingTheTuningAndString() {
        val file = """
            {"schemaVersion": 1, "tunings": [{"id": "meine", "name": "Meine", "strings": [
              {"stringNumber": 6, "name": "E", "note": "E1", "frequencyHz": 5.0}
            ]}]}
        """.trimIndent()
        val resources = RuntimeEnvironment.getApplication().resources

        val result = CustomTuningJsonCodec.decode(file)
        val text = result.problems.map { problem ->
            describeImportProblem(problem, resources.configuration.locales[0]) { id, args ->
                resources.getString(id, *args)
            }
        }

        assertEquals(
            listOf("Stimmung „Meine“, Saite 6: Die Frequenz muss zwischen 20 und 1.400 Hz liegen."),
            text,
        )
    }
}

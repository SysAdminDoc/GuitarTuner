package com.sysadmindoc.guitartuner.tuning

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomTuningJsonCodecTest {
    @Test
    fun decodesValidCustomTuning() {
        val result = CustomTuningJsonCodec.decode(validOpenGJson())

        assertTrue(result.errors.toString(), result.errors.isEmpty())
        assertEquals(1, result.tunings.size)
        val tuning = result.tunings.single()
        assertEquals("custom_open_g", tuning.id)
        assertEquals("Open G", tuning.name)
        assertEquals(false, tuning.isBuiltIn)
        assertEquals(listOf(6, 5, 4, 3, 2, 1), tuning.strings.map { it.stringNumber })
    }

    @Test
    fun rejectsBuiltInIdAndInvalidFrequency() {
        val result = CustomTuningJsonCodec.decode(
            validOpenGJson()
                .replace("\"custom_open_g\"", "\"standard\"")
                .replace("73.42", "10.0"),
        )

        assertTrue(result.tunings.isEmpty())
        assertTrue(result.errors.any { it.contains("cannot replace") })
        assertTrue(result.errors.any { it.contains("frequencyHz") })
    }

    @Test
    fun rejectsAnyBuiltInTuningIdCollision() {
        val result = CustomTuningJsonCodec.decode(
            validOpenGJson().replace("\"custom_open_g\"", "\"drop_d\""),
        )

        assertTrue(result.tunings.isEmpty())
        assertTrue(result.errors.any { it.contains("cannot replace a built-in tuning") })
    }

    @Test
    fun returnsValidTuningsAlongsideErrors() {
        val json = """
            {
              "schemaVersion": 1,
              "tunings": [
                {
                  "id": "custom_valid",
                  "name": "Valid Tuning",
                  "strings": [
                    { "stringNumber": 1, "name": "E", "note": "E4", "frequencyHz": 329.63 }
                  ]
                },
                {
                  "id": "standard",
                  "name": "Collision",
                  "strings": [
                    { "stringNumber": 1, "name": "E", "note": "E4", "frequencyHz": 329.63 }
                  ]
                }
              ]
            }
        """.trimIndent()

        val result = CustomTuningJsonCodec.decode(json)

        assertEquals(1, result.tunings.size)
        assertEquals("custom_valid", result.tunings.single().id)
        assertTrue(result.errors.any { it.contains("cannot replace") })
    }

    @Test
    fun ignoresUnknownJsonFields() {
        val json = """
            {
              "schemaVersion": 1,
              "futureField": "should be ignored",
              "tunings": [
                {
                  "id": "custom_test",
                  "name": "Test",
                  "extraProperty": true,
                  "strings": [
                    { "stringNumber": 1, "name": "E", "note": "E4", "frequencyHz": 329.63, "color": "#ff0000" }
                  ]
                }
              ]
            }
        """.trimIndent()

        val result = CustomTuningJsonCodec.decode(json)

        assertTrue(result.errors.toString(), result.errors.isEmpty())
        assertEquals(1, result.tunings.size)
        assertEquals("custom_test", result.tunings.single().id)
    }

    @Test
    fun decodesCustomFourStringTuning() {
        val json = """
            {
              "schemaVersion": 1,
              "tunings": [
                {
                  "id": "custom_uke_low_g",
                  "name": "Ukulele Low G",
                  "strings": [
                    { "stringNumber": 4, "name": "G", "note": "G3", "frequencyHz": 196.00 },
                    { "stringNumber": 3, "name": "C", "note": "C4", "frequencyHz": 261.63 },
                    { "stringNumber": 2, "name": "E", "note": "E4", "frequencyHz": 329.63 },
                    { "stringNumber": 1, "name": "A", "note": "A4", "frequencyHz": 440.00 }
                  ]
                }
              ]
            }
        """.trimIndent()

        val result = CustomTuningJsonCodec.decode(json)

        assertTrue(result.errors.toString(), result.errors.isEmpty())
        assertEquals(1, result.tunings.size)
        assertEquals(4, result.tunings.single().strings.size)
        assertEquals("Ukulele Low G", result.tunings.single().name)
    }

    @Test
    fun roundTripsCustomTuningFile() {
        val decoded = CustomTuningJsonCodec.decode(validOpenGJson()).tunings
        val encoded = CustomTuningJsonCodec.encode(decoded)
        val roundTripped = CustomTuningJsonCodec.decode(encoded)

        assertTrue(roundTripped.errors.toString(), roundTripped.errors.isEmpty())
        assertEquals(decoded, roundTripped.tunings)
    }

    @Test
    fun centsOffsetIsOptionalRoundTripsAndStaysWithinFiftyCents() {
        val withoutOffsets = CustomTuningJsonCodec.decode(validOpenGJson()).tunings.single()
        assertTrue(withoutOffsets.strings.all { it.centsOffset == 0.0 })

        val sweetened = withoutOffsets.copy(
            strings = withoutOffsets.strings.map {
                if (it.stringNumber == 2) it.copy(centsOffset = -12.0) else it
            },
        )
        val roundTripped = CustomTuningJsonCodec.decode(CustomTuningJsonCodec.encode(listOf(sweetened)))
        assertTrue(roundTripped.errors.toString(), roundTripped.errors.isEmpty())
        assertEquals(listOf(sweetened), roundTripped.tunings)

        val tooFar = CustomTuningJsonCodec.decode(
            validOpenGJson().replace("\"frequencyHz\": 246.94", "\"frequencyHz\": 246.94, \"centsOffset\": 60"),
        )
        assertTrue(tooFar.tunings.isEmpty())
        assertTrue(tooFar.errors.toString(), tooFar.errors.single().contains("centsOffset"))
    }

    private fun validOpenGJson(): String = """
        {
          "schemaVersion": 1,
          "tunings": [
            {
              "id": "custom_open_g",
              "name": "Open G",
              "strings": [
                { "stringNumber": 6, "name": "D", "note": "D2", "frequencyHz": 73.42 },
                { "stringNumber": 5, "name": "G", "note": "G2", "frequencyHz": 98.00 },
                { "stringNumber": 4, "name": "D", "note": "D3", "frequencyHz": 146.83 },
                { "stringNumber": 3, "name": "G", "note": "G3", "frequencyHz": 196.00 },
                { "stringNumber": 2, "name": "B", "note": "B3", "frequencyHz": 246.94 },
                { "stringNumber": 1, "name": "D", "note": "D4", "frequencyHz": 293.66 }
              ]
            }
          ]
        }
    """.trimIndent()
}

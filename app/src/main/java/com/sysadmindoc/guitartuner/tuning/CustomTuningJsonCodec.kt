package com.sysadmindoc.guitartuner.tuning

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

object CustomTuningJsonCodec {
    private val json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
        prettyPrint = true
    }

    fun encode(tunings: List<TuningDefinition>): String {
        val file = CustomTuningFileDto(
            tunings = tunings
                .filterNot { it.isBuiltIn }
                .map { tuning ->
                    CustomTuningDto(
                        id = tuning.id,
                        name = tuning.name,
                        strings = tuning.strings.map { string ->
                            CustomStringDto(
                                stringNumber = string.stringNumber,
                                name = string.name,
                                scientificPitch = string.scientificPitch,
                                frequencyHz = string.frequencyHz,
                                centsOffset = string.centsOffset,
                            )
                        },
                    )
                },
        )
        return json.encodeToString(CustomTuningFileDto.serializer(), file)
    }

    fun decode(source: String): CustomTuningImportResult {
        val file = try {
            json.decodeFromString(CustomTuningFileDto.serializer(), source)
        } catch (exception: SerializationException) {
            return CustomTuningImportResult(
                tunings = emptyList(),
                errors = listOf("Invalid JSON: ${exception.message ?: "could not parse file"}"),
                problems = listOf(ImportProblem.InvalidJson),
            )
        } catch (exception: IllegalArgumentException) {
            return CustomTuningImportResult(
                tunings = emptyList(),
                errors = listOf("Invalid JSON: ${exception.message ?: "could not parse file"}"),
                problems = listOf(ImportProblem.InvalidJson),
            )
        } catch (exception: Exception) {
            return CustomTuningImportResult(
                tunings = emptyList(),
                errors = listOf("Could not read tuning file: ${exception.message ?: "unexpected error"}"),
                problems = listOf(ImportProblem.InvalidJson),
            )
        }

        val findings = Findings()
        if (file.schemaVersion != SupportedSchemaVersion) {
            findings.add(
                "Unsupported schemaVersion ${file.schemaVersion}; expected $SupportedSchemaVersion.",
                ImportProblem.UnsupportedSchema(file.schemaVersion),
            )
        }
        if (file.tunings.isEmpty()) {
            findings.add("File does not contain any custom tunings.", ImportProblem.NoTunings)
        }

        val seenIds = mutableSetOf<String>()
        val tunings = file.tunings.mapIndexedNotNull { tuningIndex, dto ->
            validateTuningDto(dto, tuningIndex, seenIds, findings)
        }

        return CustomTuningImportResult(
            tunings = tunings,
            errors = findings.errors,
            problems = findings.problems,
        )
    }

    private fun validateTuningDto(
        dto: CustomTuningDto,
        tuningIndex: Int,
        seenIds: MutableSet<String>,
        findings: Findings,
    ): TuningDefinition? {
        val prefix = "tunings[$tuningIndex]"
        val id = dto.id.trim()
        val name = dto.name.trim()
        fun report(text: String, issue: ImportIssue) =
            findings.add("$prefix.$text", ImportProblem.InTuning(tuningIndex + 1, name, issue))

        if (!IdPattern.matches(id)) {
            report("id must use lowercase letters, numbers, underscores, or hyphens.", ImportIssue.Id)
        }
        if (GuitarTunings.builtIns.any { it.id == id }) {
            report("id cannot replace a built-in tuning.", ImportIssue.BuiltInId)
        }
        if (!seenIds.add(id)) {
            report("id duplicates another tuning id.", ImportIssue.DuplicateId)
        }
        if (name.isBlank()) {
            report("name is required.", ImportIssue.NameRequired)
        }
        if (dto.strings.size !in MinStringCount..MaxStringCount) {
            report(
                "strings must contain between $MinStringCount and $MaxStringCount strings.",
                ImportIssue.StringCount,
            )
        }

        val seenStringNumbers = mutableSetOf<Int>()
        val strings = dto.strings.mapIndexedNotNull { stringIndex, stringDto ->
            validateStringDto(stringDto, "$prefix.strings[$stringIndex]", seenStringNumbers, findings) { issue ->
                ImportProblem.InString(tuningIndex + 1, name, stringDto.stringNumber, issue)
            }
        }.sortedByDescending { it.stringNumber }

        // The dot keeps tunings[1] from matching an error in tunings[10].
        return if (findings.errors.any { it.startsWith("$prefix.") }) {
            null
        } else {
            TuningDefinition(
                id = id,
                name = name,
                strings = strings,
                isBuiltIn = false,
            )
        }
    }

    private fun validateStringDto(
        dto: CustomStringDto,
        prefix: String,
        seenStringNumbers: MutableSet<Int>,
        findings: Findings,
        problemFor: (ImportIssue) -> ImportProblem,
    ): GuitarString? {
        fun report(text: String, issue: ImportIssue) = findings.add("$prefix.$text", problemFor(issue))

        if (dto.stringNumber !in 1..MaxStringCount) {
            report("stringNumber must be between 1 and $MaxStringCount.", ImportIssue.StringNumber)
        }
        if (!seenStringNumbers.add(dto.stringNumber)) {
            report("stringNumber duplicates another string.", ImportIssue.DuplicateString)
        }
        if (dto.name.isBlank()) {
            report("name is required.", ImportIssue.NameRequired)
        }
        if (dto.scientificPitch.isBlank()) {
            report("scientificPitch is required.", ImportIssue.PitchRequired)
        }
        if (dto.frequencyHz !in MinFrequencyHz..MaxFrequencyHz) {
            report("frequencyHz must be between $MinFrequencyHz and $MaxFrequencyHz.", ImportIssue.Frequency)
        }
        if (dto.centsOffset !in MinCentsOffset..MaxCentsOffset) {
            report("centsOffset must be between $MinCentsOffset and $MaxCentsOffset.", ImportIssue.Offset)
        }

        return if (findings.errors.any { it.startsWith("$prefix.") }) {
            null
        } else {
            GuitarString(
                stringNumber = dto.stringNumber,
                name = dto.name.trim(),
                scientificPitch = dto.scientificPitch.trim(),
                frequencyHz = dto.frequencyHz,
                centsOffset = dto.centsOffset,
            )
        }
    }

    private const val SupportedSchemaVersion = 1
    const val MinStringCount = 1
    const val MaxStringCount = 12
    const val MinFrequencyHz = 20.0

    // High enough for a mandolin or violin E5 (659 Hz) and an octave past it.
    const val MaxFrequencyHz = 1_400.0
    const val MinCentsOffset = -50.0
    const val MaxCentsOffset = 50.0
    private val IdPattern = Regex("[a-z0-9][a-z0-9_-]{1,48}")

    /** English text for logs and tests, plus the same problems in a form the UI can translate. */
    private class Findings {
        val errors = mutableListOf<String>()
        val problems = mutableListOf<ImportProblem>()

        fun add(text: String, problem: ImportProblem) {
            errors += text
            problems += problem
        }
    }
}

data class CustomTuningImportResult(
    val tunings: List<TuningDefinition>,
    val errors: List<String>,
    val problems: List<ImportProblem> = emptyList(),
)

/** What went wrong in an imported file. Tuning numbers count from 1, as a person would. */
sealed interface ImportProblem {
    data object InvalidJson : ImportProblem
    data class UnsupportedSchema(val found: Int) : ImportProblem
    data object NoTunings : ImportProblem
    data class InTuning(val tuningNumber: Int, val tuningName: String, val issue: ImportIssue) : ImportProblem
    data class InString(
        val tuningNumber: Int,
        val tuningName: String,
        val stringNumber: Int,
        val issue: ImportIssue,
    ) : ImportProblem
}

enum class ImportIssue {
    Id,
    BuiltInId,
    DuplicateId,
    NameRequired,
    StringCount,
    StringNumber,
    DuplicateString,
    PitchRequired,
    Frequency,
    Offset,
}

@Serializable
private data class CustomTuningFileDto(
    val schemaVersion: Int = 1,
    val tunings: List<CustomTuningDto>,
)

@Serializable
private data class CustomTuningDto(
    val id: String,
    val name: String,
    val strings: List<CustomStringDto>,
)

@Serializable
private data class CustomStringDto(
    val stringNumber: Int,
    val name: String,
    @SerialName("note")
    val scientificPitch: String,
    val frequencyHz: Double,
    // Optional, so files written before offsets existed import unchanged.
    val centsOffset: Double = 0.0,
)

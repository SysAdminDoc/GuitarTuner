package com.sysadmindoc.guitartuner.ui

import com.sysadmindoc.guitartuner.R
import com.sysadmindoc.guitartuner.tuning.CustomTuningJsonCodec
import com.sysadmindoc.guitartuner.tuning.ImportIssue
import com.sysadmindoc.guitartuner.tuning.ImportProblem
import com.sysadmindoc.guitartuner.tuning.TuningDefinition
import java.text.NumberFormat
import java.util.Locale

sealed interface TuningFileMessage {
    /** [previousTunings] is the saved list from before the import, kept so it can be undone. */
    data class Imported(
        val count: Int,
        val previousTunings: List<TuningDefinition> = emptyList(),
    ) : TuningFileMessage
    data object ImportUndone : TuningFileMessage
    data class Exported(val count: Int) : TuningFileMessage
    data object NoCustomTunings : TuningFileMessage

    /** An import that was refused, kept as problems so the banner can word them in the phone's language. */
    data class ImportFailed(val problems: List<ImportProblem>) : TuningFileMessage
    data object FileTooLarge : TuningFileMessage
    data object ReadError : TuningFileMessage
    data object WriteError : TuningFileMessage
}

internal fun describeImportProblem(
    problem: ImportProblem,
    locale: Locale,
    getString: (Int, Array<out Any>) -> String,
): String {
    fun text(id: Int, vararg args: Any) = getString(id, args)
    fun tuningLabel(number: Int, name: String) = if (name.isBlank()) {
        text(R.string.import_tuning_numbered, number)
    } else {
        text(R.string.import_tuning_named, name)
    }
    fun issueText(issue: ImportIssue): String {
        val numbers = NumberFormat.getIntegerInstance(locale)
        return when (issue) {
            ImportIssue.Id -> text(R.string.import_issue_id)
            ImportIssue.BuiltInId -> text(R.string.import_issue_builtin_id)
            ImportIssue.DuplicateId -> text(R.string.import_issue_duplicate_id)
            ImportIssue.NameRequired -> text(R.string.import_issue_name_required)
            ImportIssue.StringCount -> text(
                R.string.import_issue_string_count,
                CustomTuningJsonCodec.MinStringCount,
                CustomTuningJsonCodec.MaxStringCount,
            )
            ImportIssue.StringNumber -> text(R.string.import_issue_string_number, CustomTuningJsonCodec.MaxStringCount)
            ImportIssue.DuplicateString -> text(R.string.import_issue_duplicate_string)
            ImportIssue.PitchRequired -> text(R.string.import_issue_pitch_required)
            ImportIssue.Frequency -> text(
                R.string.import_issue_frequency,
                numbers.format(CustomTuningJsonCodec.MinFrequencyHz.toLong()),
                numbers.format(CustomTuningJsonCodec.MaxFrequencyHz.toLong()),
            )
            ImportIssue.Offset -> text(R.string.import_issue_offset)
        }
    }
    return when (problem) {
        ImportProblem.InvalidJson -> text(R.string.import_problem_invalid_json)
        is ImportProblem.UnsupportedSchema -> text(R.string.import_problem_schema, problem.found)
        ImportProblem.NoTunings -> text(R.string.import_problem_no_tunings)
        is ImportProblem.InTuning -> text(
            R.string.import_problem_in_tuning,
            tuningLabel(problem.tuningNumber, problem.tuningName),
            issueText(problem.issue),
        )
        is ImportProblem.InString -> text(
            R.string.import_problem_in_string,
            tuningLabel(problem.tuningNumber, problem.tuningName),
            problem.stringNumber,
            issueText(problem.issue),
        )
    }
}

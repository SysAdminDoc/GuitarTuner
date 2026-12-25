package com.sysadmindoc.guitartuner.ui

import com.sysadmindoc.guitartuner.tuning.TuningDefinition

sealed interface TuningFileMessage {
    /** [previousTunings] is the saved list from before the import, kept so it can be undone. */
    data class Imported(
        val count: Int,
        val previousTunings: List<TuningDefinition> = emptyList(),
    ) : TuningFileMessage
    data object ImportUndone : TuningFileMessage
    data class Exported(val count: Int) : TuningFileMessage
    data object NoCustomTunings : TuningFileMessage
    data class Error(val text: String) : TuningFileMessage
    data object FileTooLarge : TuningFileMessage
    data object ReadError : TuningFileMessage
    data object WriteError : TuningFileMessage
}

package com.thekalpeshpawar.myaiskills.core.handover

import com.thekalpeshpawar.myaiskills.core.common.DataError
import kotlinx.coroutines.flow.StateFlow

/** The name of the skill that writes the summaries. */
const val SKILL_NAME = "myaiskills-summarize"

/** What the user types in an AI agent to call the skill. */
const val SKILL_COMMAND = "/$SKILL_NAME"

/** The web page that explains how to install the skill. */
const val SKILL_PAGE = "https://github.com/TheKalpeshPawar/MyAISkills/blob/main/skills/README.md"

/** Why the summaries of an agent could not be used. */
sealed interface ImportProblem {
    /** The file is not in the expected form, or too large. */
    data object Unreadable : ImportProblem

    /** The skill and the app do not fit together. */
    data object OtherVersion : ImportProblem

    /** The app is not allowed to read the file. */
    data object NoPermission : ImportProblem

    /** A summary could not be saved. */
    data class Storage(val error: DataError.Local) : ImportProblem
}

/**
 * The outcome of the latest look at `summaries.json`.
 *
 * @property imported How many new or updated summaries were saved.
 * @property refused How many entries were not used, for each reason.
 * @property problem Why the file could not be used, or null.
 */
data class ImportReport(
    val imported: Int = 0,
    val refused: Map<RefusalReason, Int> = emptyMap(),
    val problem: ImportProblem? = null,
)

/**
 * How the exchange of files with the AI agent works.
 *
 * @property exportProblem Why `library.json` could not be written the last time, or null.
 * @property importReport The latest look at `summaries.json`, or null while there is no such file.
 */
class HandoverStatus(
    val exportProblem: StateFlow<DataError.Local?>,
    val importReport: StateFlow<ImportReport?>,
)

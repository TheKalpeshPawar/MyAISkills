package com.thekalpeshpawar.myaiskills.feature.sources

import com.thekalpeshpawar.myaiskills.core.model.AgentId
import com.thekalpeshpawar.myaiskills.core.model.SourceId
import com.thekalpeshpawar.myaiskills.core.ui.UiText

/**
 * What the Sources screen shows.
 *
 * @property agents The agents that were found in any source.
 * @property notice The result of the last action, or null.
 */
data class SourcesState(
    val isLoading: Boolean = true,
    val agents: List<AgentChoiceUi> = emptyList(),
    val sources: List<SourceUi> = emptyList(),
    val notice: SourcesNotice? = null,
) {
    val directoryCount: Int get() = sources.count { it.id is SourceId.Directory }
}

/** An agent that can be chosen for all sources or for one. */
data class AgentChoiceUi(
    val id: AgentId,
    val name: String,
    val isSelected: Boolean,
)

/**
 * A source as it is shown.
 *
 * @property name The directory's name, or empty for the Global source.
 * @property paths The shortened paths, for example `~/work/app`.
 * @property agents The agents that were found, or null while the search runs.
 * @property hasOwnChoice Whether the source does not follow the choice for all sources.
 * @property problem Why the source cannot be read, or null.
 */
data class SourceUi(
    val id: SourceId,
    val name: String,
    val paths: List<String>,
    val agents: List<AgentChoiceUi>?,
    val hasOwnChoice: Boolean = false,
    val problem: UiText? = null,
)

/** @property canUndo Whether the action can be taken back. */
data class SourcesNotice(
    val text: UiText,
    val isError: Boolean = false,
    val canUndo: Boolean = false,
)

/** What the user can do on the Sources screen. */
sealed interface SourcesAction {
    data class OnAgentToggle(val id: AgentId, val isSelected: Boolean) : SourcesAction

    /** Switches an agent for one source, which then has its own choice. */
    data class OnOwnAgentToggle(val source: SourceId, val id: AgentId, val isSelected: Boolean) : SourcesAction

    data class OnSelectAllClick(val source: SourceId) : SourcesAction

    data class OnDirectoryPick(val path: String) : SourcesAction

    data object OnPickerFailure : SourcesAction

    data class OnRemoveClick(val id: SourceId.Directory) : SourcesAction

    data object OnUndoClick : SourcesAction
}

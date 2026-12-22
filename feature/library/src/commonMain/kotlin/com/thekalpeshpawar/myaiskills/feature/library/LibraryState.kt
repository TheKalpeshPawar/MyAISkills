package com.thekalpeshpawar.myaiskills.feature.library

import com.thekalpeshpawar.myaiskills.core.model.AgentId
import com.thekalpeshpawar.myaiskills.core.model.ItemId
import com.thekalpeshpawar.myaiskills.core.model.ItemType
import com.thekalpeshpawar.myaiskills.core.model.SourceId
import com.thekalpeshpawar.myaiskills.core.ui.UiText

/**
 * What the Library shows.
 *
 * @property isNothingFound Whether a sync has finished and there are no items at all.
 * @property groups The groups with the items that match [filter].
 * @property itemCount The number of all items, matching or not.
 * @property folderCount The number of all sources.
 * @property isSyncing Whether any sync runs.
 * @property progress What the running sync reads, or null.
 * @property result What the latest sync changed, or null when there was none.
 * @property missingSummaries How many of all items have no summary of their current content.
 * @property isSkillInstalled Whether the skill that writes summaries is in the library.
 * @property isCommandCopied Whether the command for the skill was copied just now.
 * @property messages What went wrong with the summaries or the last action.
 * @property selected The item whose details are open, or null.
 */
data class LibraryState(
    val isLoading: Boolean = true,
    val isNothingFound: Boolean = false,
    val groups: List<LibraryGroupUi> = emptyList(),
    val itemCount: Int = groups.sumOf { it.items.size },
    val folderCount: Int = groups.size,
    val filter: LibraryFilter = LibraryFilter(),
    val options: FilterOptionsUi = FilterOptionsUi(),
    val isSyncing: Boolean = false,
    val progress: ProgressUi? = null,
    val result: SyncResultUi? = null,
    val missingSummaries: Int = 0,
    val isSkillInstalled: Boolean = false,
    val isCommandCopied: Boolean = false,
    val messages: List<UiText> = emptyList(),
    val selected: ItemId? = null,
) {
    val matchCount: Int get() = groups.sumOf { it.items.size }
}

/**
 * What the user searches for. A choice that is null allows everything.
 *
 * @property query The typed words. An item must contain all of them.
 */
data class LibraryFilter(
    val query: String = "",
    val type: ItemType? = null,
    val agent: AgentId? = null,
    val source: SourceId? = null,
) {
    val isActive: Boolean get() = query.isNotBlank() || type != null || agent != null || source != null
}

/** The values that occur in the library and can be filtered by. */
data class FilterOptionsUi(
    val types: List<ItemType> = emptyList(),
    val agents: List<AgentOptionUi> = emptyList(),
    val sources: List<SourceOptionUi> = emptyList(),
)

/** @property name The agent's name, for example `Claude Code`. */
data class AgentOptionUi(
    val id: AgentId,
    val name: String,
)

/** @property name The folder's name, for example `weather-app`. */
data class SourceOptionUi(
    val id: SourceId,
    val name: UiText,
)

/**
 * The items of one source.
 *
 * @property path The shortened path, or null for the Global source.
 * @property isCollapsed Whether the items are hidden.
 * @property isSyncing Whether this source is being read.
 * @property failure Why the latest sync kept the earlier items, or null.
 * @property problems The files that the latest sync could not read.
 */
data class LibraryGroupUi(
    val id: SourceId,
    val name: UiText,
    val path: String?,
    val items: List<LibraryItemUi>,
    val isCollapsed: Boolean = false,
    val isSyncing: Boolean = false,
    val failure: UiText? = null,
    val problems: List<ProblemUi> = emptyList(),
)

/**
 * An item as a row.
 *
 * @property text The AI summary, or else the item's own description, the command of a hook, or null.
 * @property overrides Whether the item replaces another one.
 * @property isOverridden Whether another item replaces this one.
 */
data class LibraryItemUi(
    val id: ItemId,
    val name: String,
    val type: ItemType,
    val agent: String,
    val text: String?,
    val overrides: Boolean = false,
    val isOverridden: Boolean = false,
    val isLinked: Boolean = false,
)

/** @property path The shortened path of a file or folder that was skipped. */
data class ProblemUi(
    val path: String,
    val reason: UiText,
)

/** @property position The number of the source that is being read, out of [total]. */
data class ProgressUi(
    val source: UiText,
    val position: Int,
    val total: Int,
)

/** How many items a sync changed. */
data class SyncResultUi(
    val added: Int,
    val changed: Int,
    val removed: Int,
)

/** What the user can do in the Library. */
sealed interface LibraryAction {
    data object OnSyncAllClick : LibraryAction

    data class OnSyncClick(val source: SourceId) : LibraryAction

    data class OnGroupToggle(val source: SourceId, val isCollapsed: Boolean) : LibraryAction

    data class OnQueryChange(val query: String) : LibraryAction

    data class OnTypeSelect(val type: ItemType?) : LibraryAction

    data class OnAgentSelect(val agent: AgentId?) : LibraryAction

    data class OnSourceSelect(val source: SourceId?) : LibraryAction

    data object OnClearFilterClick : LibraryAction

    data object OnCopyCommandClick : LibraryAction

    data object OnGetSkillClick : LibraryAction

    data class OnItemClick(val id: ItemId) : LibraryAction

    data object OnCloseItem : LibraryAction
}

package com.thekalpeshpawar.myaiskills.feature.itemdetail

import com.thekalpeshpawar.myaiskills.core.model.ItemId
import com.thekalpeshpawar.myaiskills.core.model.ItemType
import com.thekalpeshpawar.myaiskills.core.ui.UiText

/**
 * What the detail pane shows.
 *
 * @property item The item, or null when it is not in the library.
 * @property notice Why the last action failed, or null.
 * @property isPathCopied Whether the path was copied just now.
 */
data class ItemDetailState(
    val isLoading: Boolean = true,
    val item: ItemDetailUi? = null,
    val content: ContentUi = ContentUi.Loading,
    val notice: UiText? = null,
    val isPathCopied: Boolean = false,
)

/**
 * An item with everything that is known about it.
 *
 * @property path The full path, which is copied and opened.
 * @property shownPath The shortened path.
 * @property summaryAgent The AI agent that wrote the summary, for example `Claude Code`.
 * @property summaryModel The model that the agent used, or null when it is not known.
 * @property isSummaryOld Whether the item changed after its summary was written.
 * @property contentFile The name of the file whose content is shown, for example `SKILL.md`.
 */
data class ItemDetailUi(
    val id: ItemId,
    val name: String,
    val type: ItemType,
    val agent: String,
    val path: String,
    val shownPath: String,
    val shownOriginalPath: String? = null,
    val description: String? = null,
    val summary: String? = null,
    val summaryAgent: String? = null,
    val summaryModel: String? = null,
    val isSummaryOld: Boolean = false,
    val version: String? = null,
    val hook: HookUi? = null,
    val replaces: List<RelatedItemUi> = emptyList(),
    val replacedBy: List<RelatedItemUi> = emptyList(),
    val contentFile: String,
)

/** The facts of a hook. */
data class HookUi(
    val event: String,
    val matcher: String?,
    val command: String,
    val script: String?,
)

/** Another item with the same name. */
data class RelatedItemUi(
    val id: ItemId,
    val place: UiText,
)

/** The content of the item's main file. */
sealed interface ContentUi {
    data object Loading : ContentUi

    data class Text(val text: String, val isCut: Boolean = false) : ContentUi

    data class Failure(val reason: UiText) : ContentUi
}

/** What the user can do in the detail pane. */
sealed interface ItemDetailAction {
    data object OnCopyPathClick : ItemDetailAction

    data object OnOpenFolderClick : ItemDetailAction
}

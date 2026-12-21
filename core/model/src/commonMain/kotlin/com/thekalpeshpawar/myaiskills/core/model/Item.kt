package com.thekalpeshpawar.myaiskills.core.model

import kotlin.jvm.JvmInline

/** The kinds of items that the app lists. */
enum class ItemType { SKILL, AGENT, COMMAND, PLUGIN, HOOK }

/**
 * Identifies one listed item.
 *
 * @property value The item's path, followed by its position when one file holds several items.
 */
@JvmInline
value class ItemId(val value: String)

/** The facts that only one item type has. */
sealed interface ItemDetails {
    val type: ItemType

    data object Skill : ItemDetails {
        override val type = ItemType.SKILL
    }

    data object Agent : ItemDetails {
        override val type = ItemType.AGENT
    }

    data object Command : ItemDetails {
        override val type = ItemType.COMMAND
    }

    /** @property version The installed version, for example `1.2.0`, or null when it is unknown. */
    data class Plugin(val version: String?) : ItemDetails {
        override val type = ItemType.PLUGIN
    }

    /**
     * @property event The event that starts the hook, for example `PreToolUse`.
     * @property matcher The filter on that event, for example `Bash`, or null when there is none.
     * @property command The command line that runs.
     * @property scriptPath The script that the command runs, or null when there is none.
     */
    data class Hook(
        val event: String,
        val matcher: String?,
        val command: String,
        val scriptPath: String?,
    ) : ItemDetails {
        override val type = ItemType.HOOK
    }
}

/**
 * A skill, agent, command, plugin or hook found in a source.
 *
 * @property name The name the agent uses for the item, for example `code-review`.
 * @property description The item's own description, or null when it has none.
 * @property path Where the item was found.
 * @property originalPath The target when the item is a symlink, or null.
 * @property plugin The plugin that contains the item, or null.
 */
data class Item(
    val id: ItemId,
    val agent: AgentId,
    val source: SourceId,
    val name: String,
    val description: String?,
    val path: String,
    val originalPath: String? = null,
    val plugin: ItemId? = null,
    val details: ItemDetails,
    val fingerprint: ContentFingerprint,
) {
    val type: ItemType get() = details.type

    val isLinked: Boolean get() = originalPath != null
}

/** The items of one source, in display order. */
data class ItemGroup(
    val source: SourceId,
    val items: List<Item>,
)

/** Groups items by source, with Global first, then directories by path. Empty sources are kept. */
fun groupBySource(sources: List<Source>, items: List<Item>): List<ItemGroup> {
    val itemsBySource = items.groupBy { it.source }
    return sources
        .map { it.id }
        .distinct()
        .sortedWith(compareBy({ it != SourceId.Global }, { (it as? SourceId.Directory)?.path?.value }))
        .map { id -> ItemGroup(id, itemsBySource[id].orEmpty().sortedWith(compareBy({ it.type }, { it.name }))) }
}

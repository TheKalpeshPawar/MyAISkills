package com.thekalpeshpawar.myaiskills.core.catalogue

import com.thekalpeshpawar.myaiskills.core.model.Agent
import com.thekalpeshpawar.myaiskills.core.model.ItemType

/**
 * Where one AI agent keeps its items.
 *
 * @property projectFolder The agent's folder inside a project, or null when it has none.
 * @property globalFolder The agent's folder for all projects, or null when it has none.
 */
data class CatalogueEntry(
    val agent: Agent,
    val projectFolder: AgentFolder?,
    val globalFolder: AgentFolder?,
)

/**
 * A folder that holds an agent's items. All paths use `/`.
 *
 * @property path The path inside a project or the home directory, for example `.config/opencode`.
 * @property variable The environment variable that replaces the folder, for example `CODEX_HOME`.
 */
data class AgentFolder(
    val path: String,
    val locations: List<ItemLocation>,
    val variable: String? = null,
)

/**
 * A place inside an agent folder that holds items of one type.
 *
 * @property path The file or folder inside the agent folder, for example `skills`.
 * @property nesting How items in subfolders are named.
 * @property usesFileName Whether the file name is the item's name, even when its header has another.
 */
data class ItemLocation(
    val type: ItemType,
    val path: String,
    val format: ItemFormat,
    val nesting: Nesting = Nesting.NONE,
    val usesFileName: Boolean = false,
)

/** How items are stored at a location. */
enum class ItemFormat {
    /** A folder for each skill, with a `SKILL.md` file. */
    SKILL_FOLDERS,

    /** A Markdown file for each item. */
    MARKDOWN_FILES,

    /** A TOML file for each item. */
    TOML_FILES,

    /** One JSON file with a `hooks` key. Its other keys must not be read. */
    JSON_HOOK_FILE,

    /** A folder of JSON files with a `hooks` key. */
    JSON_HOOK_FOLDER,

    /** One TOML file with a `hooks` table. Its other tables must not be read. */
    TOML_HOOK_FILE,

    /** A folder for each plugin, at any depth. */
    PLUGIN_FOLDERS,

    /** Script files and package folders that are plugins. */
    PLUGIN_SCRIPTS,

    /** One JSON file that lists the installed plugins and their folders. */
    PLUGIN_REGISTRY,
}

/** How an agent treats items in subfolders. */
enum class Nesting {
    /** Subfolders are not read. */
    NONE,

    /** Subfolders are read but do not change an item's name. */
    UNNAMED,

    /** A command `git/commit` is named `git:commit`. */
    COLON,

    /** A command `git/commit` is named `git/commit`. */
    SLASH,
}

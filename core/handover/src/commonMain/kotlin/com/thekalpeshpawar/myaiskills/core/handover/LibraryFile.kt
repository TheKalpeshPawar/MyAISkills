package com.thekalpeshpawar.myaiskills.core.handover

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** The version of both handover files. */
const val HANDOVER_VERSION = 1

/** The content of `library.json`, which the app writes for AI agents. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class LibraryFile(
    val items: List<LibraryEntry>,
    @EncodeDefault val version: Int = HANDOVER_VERSION,
)

/** Whether an item needs a summary. */
@Serializable
enum class SummaryStatus {
    /** The item has no summary. */
    @SerialName("new")
    NEW,

    /** The item has changed since its summary was written. */
    @SerialName("changed")
    CHANGED,

    /** The summary is current. */
    @SerialName("done")
    DONE,
}

/**
 * One item of the library.
 *
 * @property content The key of the item's content, for example `3f2a90c1d4e5b678`. Items with equal content share it.
 * @property type The item type in lowercase, for example `skill`.
 * @property agent The name of the agent that the item belongs to, for example `Claude Code`.
 * @property source `global`, or the path of the user's directory.
 * @property path Where the item is.
 * @property read The full paths of the files to read for the summary. It is empty when the summary is current.
 * @property removed The files that no longer exist since the last summary, relative to [path].
 * @property summary The last summary, or null when there is none.
 */
@Serializable
data class LibraryEntry(
    val content: String,
    val status: SummaryStatus,
    val type: String,
    val name: String,
    val agent: String,
    val source: String,
    val path: String,
    val description: String? = null,
    val hook: HookEntry? = null,
    val read: List<String> = emptyList(),
    val removed: List<String> = emptyList(),
    val summary: String? = null,
)

/** What a hook does. It is part of the file because a hook has no file of its own. */
@Serializable
data class HookEntry(
    val event: String,
    val matcher: String? = null,
    val command: String,
)

@OptIn(ExperimentalSerializationApi::class)
private val libraryJson = Json {
    prettyPrint = true
    prettyPrintIndent = "  "
}

/** Returns the text of `library.json`. */
fun LibraryFile.toJson(): String = libraryJson.encodeToString(this)

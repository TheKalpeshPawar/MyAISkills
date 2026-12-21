package com.thekalpeshpawar.myaiskills.core.scan

import com.thekalpeshpawar.myaiskills.core.catalogue.ItemFormat
import com.thekalpeshpawar.myaiskills.core.catalogue.ItemLocation
import com.thekalpeshpawar.myaiskills.core.common.Error
import com.thekalpeshpawar.myaiskills.core.model.DetectedFolder
import com.thekalpeshpawar.myaiskills.core.model.Item

/** Why a file or folder could not be read. */
enum class ReadFailure : Error { BROKEN_LINK, NO_PERMISSION, UNREADABLE }

/** A file or folder that was skipped. */
data class ReadProblem(
    val path: String,
    val failure: ReadFailure,
)

/** What was found in a folder. Problems never hide the items that could be read. */
data class ReadResult(
    val items: List<Item> = emptyList(),
    val problems: List<ReadProblem> = emptyList(),
) {
    operator fun plus(other: ReadResult): ReadResult =
        ReadResult(items + other.items, problems + other.problems)
}

/** Reads all items of an agent folder. */
interface ItemReader {
    suspend fun read(folder: DetectedFolder): ReadResult
}

/** Reads the items of one location. It may block, so it is called on a background thread. */
interface LocationReader {
    val formats: Set<ItemFormat>

    fun read(folder: DetectedFolder, location: ItemLocation): ReadResult
}

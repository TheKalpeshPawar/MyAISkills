package com.thekalpeshpawar.myaiskills.core.scan

import com.thekalpeshpawar.myaiskills.core.common.Result
import com.thekalpeshpawar.myaiskills.core.model.Item

/** @property isCut Whether the file is longer than the text. */
data class FileText(
    val text: String,
    val isCut: Boolean = false,
)

/** Reads the files that belong to an item. */
interface ItemContentReader {
    /** Returns the text of [file], which is one of the files in the item's fingerprint. */
    suspend fun read(item: Item, file: String): Result<FileText, ReadFailure>
}

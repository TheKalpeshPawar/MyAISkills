package com.thekalpeshpawar.myaiskills.core.handover

import com.thekalpeshpawar.myaiskills.core.catalogue.AgentCatalogue
import com.thekalpeshpawar.myaiskills.core.model.ContentFingerprint
import com.thekalpeshpawar.myaiskills.core.model.Item
import com.thekalpeshpawar.myaiskills.core.model.ItemDetails
import com.thekalpeshpawar.myaiskills.core.model.SourceId
import com.thekalpeshpawar.myaiskills.core.model.Summary
import com.thekalpeshpawar.myaiskills.core.model.SummaryNeed
import com.thekalpeshpawar.myaiskills.core.model.summaryNeed
import java.security.MessageDigest
import kotlin.io.path.Path
import kotlin.io.path.name
import kotlin.io.path.pathString

private const val GLOBAL_SOURCE = "global"
private const val KEY_BYTES = 8

/** Returns a short key that is equal for equal content, for example `3f2a90c1d4e5b678`. */
fun ContentFingerprint.toContentKey(): String {
    val text = (listOf(mainFile) + files.toSortedMap().flatMap { (path, hash) -> listOf(path, hash.value) })
        .joinToString("\u0000")
    return MessageDigest.getInstance("SHA-256").digest(text.encodeToByteArray()).copyOf(KEY_BYTES).toHexString()
}

/**
 * Describes an item for `library.json`.
 *
 * @param lastSummary The latest summary of the item, or a summary of equal content, or null.
 */
fun Item.toLibraryEntry(lastSummary: Summary?): LibraryEntry {
    val need = fingerprint.summaryNeed(lastSummary?.fingerprint)
    val hook = details as? ItemDetails.Hook
    return LibraryEntry(
        content = fingerprint.toContentKey(),
        status = when (need) {
            is SummaryNeed.First -> SummaryStatus.NEW
            is SummaryNeed.Update -> SummaryStatus.CHANGED
            SummaryNeed.None -> SummaryStatus.DONE
        },
        type = type.name.lowercase(),
        name = name,
        agent = AgentCatalogue.nameOf(agent),
        source = when (val id = source) {
            SourceId.Global -> GLOBAL_SOURCE
            is SourceId.Directory -> id.path.value
        },
        path = path,
        description = description,
        hook = hook?.let { HookEntry(it.event, it.matcher, it.command) },
        read = when {
            need == SummaryNeed.None -> emptyList()
            hook != null -> listOfNotNull(hook.scriptPath)
            need is SummaryNeed.Update && need.changedFiles.isNotEmpty() -> need.changedFiles.sorted().map(::fullPathOf)
            else -> listOf(fullPathOf(fingerprint.mainFile))
        },
        removed = if (hook == null && need is SummaryNeed.Update) need.removedFiles.sorted() else emptyList(),
        summary = lastSummary?.text,
    )
}

/** Returns where a file of the item is. An item is either a folder, or a single file with its own name. */
private fun Item.fullPathOf(file: String): String {
    val root = Path(path)
    val isSingleFile = fingerprint.files.keys.singleOrNull() == root.name
    return if (isSingleFile) path else root.resolve(file).pathString
}

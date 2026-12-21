package com.thekalpeshpawar.myaiskills.core.model

import kotlin.jvm.JvmInline
import kotlin.time.Instant

/** @property value The hash of a file's content, as lowercase hexadecimal text. */
@JvmInline
value class ContentHash(val value: String)

/**
 * The content of an item, as one hash for each of its files.
 *
 * @property mainFile The file that describes the item, for example `SKILL.md`.
 * @property files Hashes by path relative to the item, for example `scripts/run.sh`.
 */
data class ContentFingerprint(
    val mainFile: String,
    val files: Map<String, ContentHash>,
)

/**
 * A short AI description of an item's content. Items with equal fingerprints share it.
 *
 * @property writer The AI agent that wrote the summary, for example `Claude Code`.
 * @property model The model that the agent used, or null when it is not known.
 */
data class Summary(
    val fingerprint: ContentFingerprint,
    val text: String,
    val writer: String,
    val model: String?,
    val createdAt: Instant,
)

/** What an agent must read to keep an item's summary current. */
sealed interface SummaryNeed {
    data object None : SummaryNeed

    /** @property mainFile The only file to read for an item without a summary. */
    data class First(val mainFile: String) : SummaryNeed

    /**
     * @property changedFiles The new and changed files to read.
     * @property removedFiles The files that no longer exist.
     */
    data class Update(
        val changedFiles: Set<String>,
        val removedFiles: Set<String>,
    ) : SummaryNeed
}

/** Compares the content with the content that was last summarized, or null when there is none. */
fun ContentFingerprint.summaryNeed(summarized: ContentFingerprint?): SummaryNeed {
    if (summarized == null) return SummaryNeed.First(mainFile)
    val changed = files.filter { (path, hash) -> summarized.files[path] != hash }.keys
    val removed = summarized.files.keys - files.keys
    return if (changed.isEmpty() && removed.isEmpty()) {
        SummaryNeed.None
    } else {
        SummaryNeed.Update(changed, removed)
    }
}

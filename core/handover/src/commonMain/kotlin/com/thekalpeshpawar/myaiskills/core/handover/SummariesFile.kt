package com.thekalpeshpawar.myaiskills.core.handover

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull

/** The longest summary that is accepted, in characters. */
const val MAX_SUMMARY_LENGTH = 1_000

/**
 * A summary that an AI agent wrote.
 *
 * @property content The key of the summarized content, copied from `library.json`.
 * @property agent The agent that wrote it, for example `Claude Code`.
 * @property model The model that the agent used, or null when it is not known.
 */
data class WrittenSummary(
    val content: String,
    val text: String,
    val agent: String,
    val model: String?,
)

/** Why an entry of `summaries.json` is not used. */
enum class RefusalReason {
    /** The key, the summary or the agent is missing. */
    INCOMPLETE,

    /** No item has this content, usually because the item has changed or was removed. */
    OUTDATED,
    TOO_LONG,
}

/** The content of `summaries.json`, which an AI agent writes. */
sealed interface SummariesFile {
    /** The file is not valid JSON, or not in the expected form. It may still be in the process of being written. */
    data object Unreadable : SummariesFile

    /** The file has another version than [HANDOVER_VERSION], so the skill does not fit the app. */
    data object OtherVersion : SummariesFile

    /**
     * @property accepted One summary for each content. The last one in the file wins.
     * @property refused How many entries were not used, for each reason.
     */
    data class Read(
        val accepted: List<WrittenSummary>,
        val refused: Map<RefusalReason, Int>,
    ) : SummariesFile
}

private val whitespace = Regex("""\s+""")

/**
 * Reads the text of `summaries.json`.
 *
 * @param knownContent The keys of all items in the library.
 */
fun readSummaries(text: String, knownContent: Set<String>): SummariesFile {
    val file = parse(text) as? JsonObject ?: return SummariesFile.Unreadable
    val version = (file["version"] as? JsonPrimitive)?.intOrNull ?: return SummariesFile.Unreadable
    if (version != HANDOVER_VERSION) return SummariesFile.OtherVersion
    val entries = file["summaries"] as? JsonArray ?: return SummariesFile.Unreadable

    val accepted = mutableMapOf<String, WrittenSummary>()
    val refused = mutableListOf<RefusalReason>()
    entries.forEach { entry ->
        val summary = entry.toSummary()
        when {
            summary == null -> refused += RefusalReason.INCOMPLETE
            summary.content !in knownContent -> refused += RefusalReason.OUTDATED
            summary.text.length > MAX_SUMMARY_LENGTH -> refused += RefusalReason.TOO_LONG
            else -> accepted[summary.content] = summary
        }
    }
    return SummariesFile.Read(accepted.values.toList(), refused.groupingBy { it }.eachCount())
}

private fun JsonElement.toSummary(): WrittenSummary? {
    val entry = this as? JsonObject ?: return null
    return WrittenSummary(
        content = entry.text("content") ?: return null,
        text = entry.text("summary") ?: return null,
        agent = entry.text("agent") ?: return null,
        model = entry.text("model"),
    )
}

/** Returns a text on one line, or null when it is missing or blank. */
private fun JsonObject.text(key: String): String? =
    (get(key) as? JsonPrimitive)?.takeIf { it.isString }?.content?.replace(whitespace, " ")?.trim()?.ifEmpty { null }

private fun parse(text: String): JsonElement? = try {
    Json.parseToJsonElement(text.removePrefix("\uFEFF"))
} catch (_: SerializationException) {
    null
}

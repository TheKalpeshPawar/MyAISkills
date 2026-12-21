package com.thekalpeshpawar.myaiskills.core.scan

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/**
 * One hook from a settings file.
 *
 * @property key The hook's place in the file, for example `PreToolUse/0/1`.
 * @property command The command, or the address or prompt of a hook that runs no command.
 * @property isCommand Whether the hook runs a command.
 */
internal data class HookEntry(
    val key: String,
    val event: String,
    val matcher: String?,
    val name: String?,
    val description: String?,
    val command: String,
    val isCommand: Boolean = true,
) {
    /** Returns the event with the program that runs, for example `Stop: notify-send`. */
    fun defaultName(): String {
        if (!isCommand) return event
        val program = command.split(spaces).firstOrNull { it.isNotEmpty() && '=' !in it }
            ?.substringAfterLast('/')?.takeIf(programName::matches)
        return if (program == null) event else "$event: $program"
    }

    private companion object {
        val spaces = Regex("""\s+""")
        val programName = Regex("""[\w.+-]+""")
    }
}

private val commandKeys = listOf("command", "bash", "powershell")
private val otherActionKeys = listOf("url", "prompt")

@OptIn(ExperimentalSerializationApi::class)
private val settingsJson = Json {
    allowComments = true
    allowTrailingComma = true
}

/** Returns the object in a JSON file, which may have comments, or null when it is not valid. */
internal fun parseJsonObject(text: String): JsonObject? = try {
    settingsJson.parseToJsonElement(text.removePrefix("\uFEFF")) as? JsonObject
} catch (_: SerializationException) {
    null
}

/** Returns only the hooks of a JSON settings file, or null when the file is not valid JSON. */
internal fun parseJsonHooks(text: String): List<HookEntry>? {
    if (text.removePrefix("\uFEFF").isBlank()) return emptyList()
    val root = parseJsonObject(text) ?: return null
    val events = root["hooks"] as? JsonObject ?: return emptyList()
    return events.flatMap { (event, groups) ->
        (groups as? JsonArray).orEmpty().flatMapIndexed { index, group ->
            (group as? JsonObject)?.entries(event, index).orEmpty()
        }
    }
}

private fun JsonObject.entries(event: String, index: Int): List<HookEntry> {
    val matcher = text("matcher")?.ifEmpty { null }
    val nested = get("hooks") as? JsonArray ?: return listOfNotNull(entry("$event/$index", event, matcher, ::text))
    return nested.mapIndexedNotNull { inner, hook ->
        (hook as? JsonObject)?.let { entry("$event/$index/$inner", event, matcher, it::text) }
    }
}

internal fun JsonObject.text(key: String): String? = (get(key) as? JsonPrimitive)?.contentOrNull

private fun entry(key: String, event: String, matcher: String?, value: (String) -> String?): HookEntry? {
    fun firstOf(keys: List<String>) = keys.firstNotNullOfOrNull { name -> value(name)?.takeIf { it.isNotBlank() } }
    val command = firstOf(commandKeys)
    return HookEntry(
        key = key,
        event = event,
        matcher = matcher,
        name = value("name"),
        description = value("description") ?: value("statusMessage"),
        command = command ?: firstOf(otherActionKeys) ?: return null,
        isCommand = command != null,
    )
}

private val hookTable = Regex("""^\s*\[\[\s*hooks\.([\w-]+)(\.hooks)?\s*]]\s*(#.*)?$""")

/** Returns only the hooks of a TOML settings file. */
internal fun parseTomlHooks(text: String): List<HookEntry> {
    val toml = text.removePrefix("\uFEFF").replace("\r\n", "\n")
    val result = mutableListOf<HookEntry>()
    val groupCounts = mutableMapOf<String, Int>()
    var event: String? = null
    var matcher: String? = null
    var hookIndex = -1
    var values = mutableMapOf<String, String>()

    fun finishHook() {
        val name = event
        if (name != null && hookIndex >= 0) {
            val key = "$name/${groupCounts.getValue(name)}/$hookIndex"
            entry(key, name, matcher, values::get)?.let { result += it }
        }
        values = mutableMapOf()
    }

    var index = 0
    while (index < toml.length) {
        val lineEnd = toml.indexOf('\n', index).let { if (it < 0) toml.length else it }
        val line = toml.substring(index, lineEnd)
        val table = hookTable.find(line)
        val pair = tomlKey.matchAt(toml, index)
        var next = lineEnd
        when {
            line.trimStart().startsWith("#") -> Unit
            table != null && table.groupValues[2].isEmpty() -> {
                finishHook()
                event = table.groupValues[1]
                groupCounts[table.groupValues[1]] = (groupCounts[table.groupValues[1]] ?: -1) + 1
                matcher = null
                hookIndex = -1
            }
            table != null && table.groupValues[1] == event -> {
                finishHook()
                hookIndex++
            }
            line.trimStart().startsWith("[") -> {
                finishHook()
                event = null
                hookIndex = -1
            }
            pair != null -> {
                val (value, end) = tomlValue(toml, pair.range.last + 1)
                next = toml.indexOf('\n', end).let { if (it < 0) toml.length else it }
                val key = pair.groupValues[1].trim('"')
                if (event != null && value != null) {
                    if (hookIndex >= 0) values[key] = value else if (key == "matcher") matcher = value.ifEmpty { null }
                }
            }
        }
        index = next + 1
    }
    finishHook()
    return result
}

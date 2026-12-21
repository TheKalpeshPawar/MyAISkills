package com.thekalpeshpawar.myaiskills.core.scan

private val yamlKey = Regex("""^([A-Za-z_][\w-]*)\s*:(?:\s+(.*)|\s*)$""")
private val blockStart = Regex("""^[|>][+-]?\d?[+-]?\s*(#.*)?$""")
internal val tomlKey = Regex("""[ \t]*([\w-]+|"[^"\n]*")[ \t]*=[ \t]*""")

/**
 * Returns the text values at the start of a Markdown file, between two `---` lines, or null when
 * the file has no such header. Values that are not strictly valid YAML are accepted.
 */
internal fun parseMarkdownHeader(text: String): Map<String, String>? {
    val lines = text.removePrefix("\uFEFF").lineSequence().map { it.trimEnd('\r') }.toList()
    if (lines.firstOrNull()?.trimEnd() != "---") return null
    val end = lines.drop(1).indexOfFirst { it.trimEnd() == "---" }
    if (end < 0) return null
    val header = lines.subList(1, end + 1)

    val values = mutableMapOf<String, String>()
    var index = 0
    while (index < header.size) {
        val match = yamlKey.find(header[index++]) ?: continue
        val start = index
        while (index < header.size && (header[index].isBlank() || header[index].first().isWhitespace())) index++
        val value = yamlValue(match.groupValues[2].trim(), header.subList(start, index))
        if (value.isNotEmpty()) values.getOrPut(match.groupValues[1]) { value }
    }
    return values
}

private fun yamlValue(first: String, rest: List<String>): String = when {
    blockStart.matches(first) -> blockText(rest, isFolded = first.startsWith('>'))
    first.startsWith('"') -> joinLines(first, rest).quotedText('"') { it.unescape() }
    first.startsWith('\'') -> joinLines(first, rest).quotedText('\'') { it.replace("''", "'") }
    else -> joinLines(first.withoutComment(), rest.map { it.withoutComment() })
        .let { if (it == "~" || it == "null") "" else it }
}

private fun joinLines(first: String, rest: List<String>): String =
    (listOf(first) + rest).map { it.trim() }.filter { it.isNotEmpty() }.joinToString(" ")

private fun String.withoutComment(): String =
    if (trimStart().startsWith("#")) "" else substringBefore(" #")

private fun blockText(lines: List<String>, isFolded: Boolean): String {
    val indent = lines.firstOrNull { it.isNotBlank() }?.let { line -> line.indexOfFirst { !it.isWhitespace() } } ?: 0
    val text = lines.map { if (it.isBlank()) "" else it.drop(minOf(indent, it.indexOfFirst { c -> !c.isWhitespace() })) }
    if (!isFolded) return text.joinToString("\n").trim()
    return text.joinToString("\n").trim().split("\n\n").joinToString("\n") { it.replace('\n', ' ') }
}

private fun String.quotedText(quote: Char, clean: (String) -> String): String {
    val end = closingQuote(quote)
    return clean(if (end < 0) drop(1) else substring(1, end))
}

private fun String.closingQuote(quote: Char): Int {
    var index = 1
    while (index < length) {
        when {
            quote == '"' && this[index] == '\\' -> index++
            this[index] == quote && quote == '\'' && getOrNull(index + 1) == quote -> index++
            this[index] == quote -> return index
        }
        index++
    }
    return -1
}

private fun String.unescape(): String {
    if ('\\' !in this) return this
    val result = StringBuilder()
    var index = 0
    while (index < length) {
        val char = this[index++]
        if (char != '\\' || index == length) {
            result.append(char)
            continue
        }
        when (val escaped = this[index++]) {
            'n' -> result.append('\n')
            't' -> result.append('\t')
            'r' -> result.append('\r')
            'u' -> {
                val code = substring(index, minOf(index + 4, length)).toIntOrNull(16)
                if (code == null) result.append("\\u") else result.append(code.toChar()).also { index += 4 }
            }
            else -> result.append(escaped)
        }
    }
    return result.toString()
}

/** Returns the text values of a TOML file that come before its first table. */
internal fun parseTomlHeader(text: String): Map<String, String> {
    val toml = text.removePrefix("\uFEFF").replace("\r\n", "\n")
    val values = mutableMapOf<String, String>()
    var index = 0
    while (index < toml.length) {
        val lineEnd = toml.indexOf('\n', index).let { if (it < 0) toml.length else it }
        val line = toml.substring(index, lineEnd)
        if (line.trimStart().startsWith("[")) break
        val match = tomlKey.matchAt(toml, index)
        if (match == null || line.trimStart().startsWith("#")) {
            index = lineEnd + 1
            continue
        }
        val (value, end) = tomlValue(toml, match.range.last + 1)
        if (value != null) values[match.groupValues[1].trim('"')] = value
        index = toml.indexOf('\n', end).let { if (it < 0) toml.length else it + 1 }
    }
    return values
}

internal fun tomlValue(toml: String, start: Int): Pair<String?, Int> {
    for (quotes in listOf("\"\"\"", "'''")) {
        if (!toml.startsWith(quotes, start)) continue
        val end = toml.indexOf(quotes, start + 3).let { if (it < 0) toml.length else it }
        val text = toml.substring(start + 3, end).trim()
        return (if (quotes == "'''") text else text.unescape()) to end
    }
    val quote = toml.getOrNull(start)
    if (quote != '"' && quote != '\'') return null to start
    val lineEnd = toml.indexOf('\n', start).let { if (it < 0) toml.length else it }
    val rest = toml.substring(start, lineEnd)
    val end = if (quote == '"') rest.closingQuote('"') else rest.indexOf('\'', 1)
    if (end < 0) return null to lineEnd
    val text = rest.substring(1, end)
    return (if (quote == '"') text.unescape() else text) to start + end
}

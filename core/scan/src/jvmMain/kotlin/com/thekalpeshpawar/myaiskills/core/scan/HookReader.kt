package com.thekalpeshpawar.myaiskills.core.scan

import com.thekalpeshpawar.myaiskills.core.catalogue.ItemFormat
import com.thekalpeshpawar.myaiskills.core.catalogue.ItemLocation
import com.thekalpeshpawar.myaiskills.core.model.ContentFingerprint
import com.thekalpeshpawar.myaiskills.core.model.ContentHash
import com.thekalpeshpawar.myaiskills.core.model.DetectedFolder
import com.thekalpeshpawar.myaiskills.core.model.Item
import com.thekalpeshpawar.myaiskills.core.model.ItemDetails
import com.thekalpeshpawar.myaiskills.core.model.ItemId
import com.thekalpeshpawar.myaiskills.core.model.SourceId
import java.nio.file.InvalidPathException
import java.nio.file.Path
import java.security.MessageDigest
import kotlin.io.path.Path
import kotlin.io.path.exists
import kotlin.io.path.extension
import kotlin.io.path.isRegularFile
import kotlin.io.path.name
import kotlin.io.path.nameWithoutExtension
import kotlin.io.path.pathString
import kotlin.io.path.readText

/** The name under which a hook's own entry is part of its fingerprint. */
const val HOOK_ENTRY_FILE = "hook"

private val scriptExtensions =
    setOf("sh", "bash", "zsh", "fish", "py", "js", "mjs", "cjs", "ts", "rb", "pl", "php", "ps1", "cmd", "bat")
private val quotedPart = Regex(""""([^"]*)"|'([^']*)'|(\S+)""")
private val projectVariables = Regex(
    """\$\{?(?:CLAUDE_PROJECT_DIR|GEMINI_PROJECT_DIR|QWEN_PROJECT_DIR)}?|\$\(git rev-parse --show-toplevel\)""",
)
private val pluginVariables = Regex("""\$\{?(?:CLAUDE|GROK|CURSOR)_PLUGIN_ROOT}?|\$\{extensionPath}""")
private val homeVariables = Regex("""\$\{?HOME}?""")

/** Reads the hooks of settings files. Nothing else in those files is used. */
internal class HookReader(private val home: String) : LocationReader {
    override val formats = setOf(ItemFormat.JSON_HOOK_FILE, ItemFormat.JSON_HOOK_FOLDER, ItemFormat.TOML_HOOK_FILE)

    override fun read(folder: DetectedFolder, location: ItemLocation): ReadResult {
        val log = ProblemLog()
        val path = Path(folder.path.value).resolve(location.path)
        if (!path.exists()) return ReadResult()
        val files = when (location.format) {
            ItemFormat.JSON_HOOK_FOLDER -> path.entries(log).filter { it.isRegularFile() && it.extension == "json" }
            else -> listOf(path)
        }
        val items = files.flatMap { file ->
            log.attempt(file) {
                val text = file.readText()
                val hooks = if (location.format == ItemFormat.TOML_HOOK_FILE) parseTomlHooks(text) else parseJsonHooks(text)
                if (hooks == null) log.add(file, ReadFailure.UNREADABLE)
                hooks.orEmpty().map { folder.toItem(file, it, log) }
            }.orEmpty()
        }
        return ReadResult(items, log.toList())
    }

    private fun DetectedFolder.toItem(file: Path, hook: HookEntry, log: ProblemLog): Item {
        val script = findScript(hook.command)
        val entryHash = listOf(hook.event, hook.matcher.orEmpty(), hook.command).joinToString("\u0000").sha256()
        val scriptHash = script?.let { path -> log.attempt(path) { path.name to path.sha256() } }
        return Item(
            id = ItemId("${file.pathString}#${hook.key}"),
            agent = agent,
            source = source,
            name = hook.name ?: script?.nameWithoutExtension ?: hook.defaultName(),
            description = hook.description,
            path = file.pathString,
            originalPath = originalOf(file),
            details = ItemDetails.Hook(hook.event, hook.matcher, hook.command, script?.pathString),
            fingerprint = ContentFingerprint(
                mainFile = HOOK_ENTRY_FILE,
                files = listOfNotNull(HOOK_ENTRY_FILE to entryHash, scriptHash).toMap(),
            ),
        )
    }

    /** Returns the script file that a command runs, or null when it runs something else. */
    private fun DetectedFolder.findScript(command: String): Path? {
        val folder = Path(path.value)
        val project = (source as? SourceId.Directory)?.path?.value
        val expanded = command
            .let { if (project == null) it else projectVariables.replace(it, Regex.escapeReplacement(project)) }
            .let { pluginVariables.replace(it, Regex.escapeReplacement(folder.pathString)) }
            .let { homeVariables.replace(it, Regex.escapeReplacement(home)) }
        return quotedPart.findAll(expanded)
            .map { match -> match.groupValues.drop(1).firstOrNull { it.isNotEmpty() }.orEmpty() }
            .map { it.trimEnd(';', '&', '|', ')') }
            .map { if (it.startsWith("~/")) home + it.drop(1) else it }
            .filter { it.substringAfterLast('.', "").lowercase() in scriptExtensions }
            .flatMap { text -> listOfNotNull(project, folder.pathString).mapNotNull { base -> resolve(base, text) } }
            .firstOrNull { it.isRegularFile() }
    }

    private fun resolve(base: String, text: String): Path? = try {
        Path(base).resolve(text).normalize()
    } catch (_: InvalidPathException) {
        null
    }
}

private fun String.sha256(): ContentHash =
    ContentHash(MessageDigest.getInstance("SHA-256").digest(encodeToByteArray()).toHexString())

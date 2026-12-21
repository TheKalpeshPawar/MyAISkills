package com.thekalpeshpawar.myaiskills.core.scan

import com.thekalpeshpawar.myaiskills.core.catalogue.ItemFormat
import com.thekalpeshpawar.myaiskills.core.catalogue.ItemLocation
import com.thekalpeshpawar.myaiskills.core.catalogue.Nesting
import com.thekalpeshpawar.myaiskills.core.model.ContentFingerprint
import com.thekalpeshpawar.myaiskills.core.model.DetectedFolder
import com.thekalpeshpawar.myaiskills.core.model.DirectoryPath
import com.thekalpeshpawar.myaiskills.core.model.Item
import com.thekalpeshpawar.myaiskills.core.model.ItemDetails
import com.thekalpeshpawar.myaiskills.core.model.ItemId
import com.thekalpeshpawar.myaiskills.core.model.ItemType
import com.thekalpeshpawar.myaiskills.core.model.PathStyle
import java.nio.file.InvalidPathException
import java.nio.file.Path
import kotlin.io.path.Path
import kotlin.io.path.exists
import kotlin.io.path.extension
import kotlin.io.path.isDirectory
import kotlin.io.path.isRegularFile
import kotlin.io.path.name
import kotlin.io.path.nameWithoutExtension
import kotlin.io.path.pathString
import kotlin.io.path.readText
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject

private const val MAX_FOLDER_DEPTH = 3

private val manifestFiles = listOf(
    ".claude-plugin/plugin.json",
    ".cursor-plugin/plugin.json",
    ".github/plugin/plugin.json",
    "plugin.json",
    "gemini-extension.json",
    "qwen-extension.json",
    "package.json",
)

private val contentLocations = listOf(
    ItemLocation(ItemType.SKILL, "skills", ItemFormat.SKILL_FOLDERS),
    ItemLocation(ItemType.AGENT, "agents", ItemFormat.MARKDOWN_FILES, Nesting.UNNAMED),
    ItemLocation(ItemType.COMMAND, "commands", ItemFormat.MARKDOWN_FILES, Nesting.COLON, usesFileName = true),
    ItemLocation(ItemType.COMMAND, "commands", ItemFormat.TOML_FILES, Nesting.COLON, usesFileName = true),
    ItemLocation(ItemType.HOOK, "hooks/hooks.json", ItemFormat.JSON_HOOK_FILE),
)

private val scriptExtensions = setOf("js", "ts")

/** Reads installed plugins, and the items inside them with the given [itemReaders]. */
internal class PluginReader(itemReaders: List<LocationReader>) : LocationReader {
    private val readersByFormat = itemReaders.flatMap { reader -> reader.formats.map { it to reader } }.toMap()

    override val formats = setOf(ItemFormat.PLUGIN_REGISTRY, ItemFormat.PLUGIN_FOLDERS, ItemFormat.PLUGIN_SCRIPTS)

    /** A plugin's folder or script, with what is known about it from elsewhere. */
    private class Installed(val path: Path, val name: String? = null, val version: String? = null)

    override fun read(folder: DetectedFolder, location: ItemLocation): ReadResult {
        val log = ProblemLog()
        val path = Path(folder.path.value).resolve(location.path)
        if (!path.exists()) return ReadResult()
        val installed = when (location.format) {
            ItemFormat.PLUGIN_REGISTRY -> fromRegistry(path, log)
            ItemFormat.PLUGIN_SCRIPTS -> path.entries(log).filter { it.isScriptPlugin() }.map(::Installed)
            else -> pluginFolders(path, MAX_FOLDER_DEPTH, log).map(::Installed)
        }
        val hasContent = location.format != ItemFormat.PLUGIN_SCRIPTS
        return installed.fold(ReadResult()) { result, plugin ->
            val item = log.attempt(plugin.path) { folder.toItem(plugin, log) } ?: return@fold result
            result + ReadResult(listOf(item)) + if (hasContent) contentOf(item, plugin.path) else ReadResult()
        } + ReadResult(problems = log.toList())
    }

    private fun fromRegistry(file: Path, log: ProblemLog): List<Installed> {
        val text = log.attempt(file) { file.readText() } ?: return emptyList()
        val plugins = parseJsonObject(text)?.get("plugins") as? JsonObject
        if (plugins == null) log.add(file, ReadFailure.UNREADABLE)
        return plugins.orEmpty().flatMap { (key, value) ->
            val installs = value as? JsonArray ?: listOf(value)
            installs.filterIsInstance<JsonObject>().mapNotNull { install ->
                val path = install.text("installPath")?.let(::toPath) ?: return@mapNotNull null
                if (!path.isDirectory()) {
                    log.add(path, ReadFailure.BROKEN_LINK)
                    return@mapNotNull null
                }
                Installed(path, name = key.substringBeforeLast('@'), version = install.text("version"))
            }
        }.distinctBy { it.path }
    }

    private fun pluginFolders(parent: Path, depth: Int, log: ProblemLog): List<Path> =
        parent.entries(log).filter { it.isDirectory() }.flatMap { entry ->
            when {
                entry.isPluginFolder() -> listOf(entry)
                depth > 1 -> pluginFolders(entry, depth - 1, log)
                else -> emptyList()
            }
        }

    private fun Path.isPluginFolder(): Boolean =
        manifestFiles.any { resolve(it).isRegularFile() } || contentLocations.any { resolve(it.path).exists() }

    private fun Path.isScriptPlugin(): Boolean =
        if (isDirectory()) {
            resolve("package.json").isRegularFile() || scriptExtensions.any { resolve("index.$it").isRegularFile() }
        } else {
            extension in scriptExtensions
        }

    private fun DetectedFolder.toItem(plugin: Installed, log: ProblemLog): Item {
        val path = plugin.path
        val manifestFile = manifestFiles.firstOrNull { path.resolve(it).isRegularFile() }
        val manifest = manifestFile?.let { file ->
            log.attempt(path.resolve(file)) { parseJsonObject(path.resolve(file).readText()) }
        }
        val files = if (path.isDirectory()) path.filesBelow(log) else listOf(path)
        val base = if (path.isDirectory()) path else path.parent
        val hashes = files.mapNotNull { file -> log.attempt(file) { file.namesFrom(base) to file.sha256() } }.toMap()
        val readme = hashes.keys.firstOrNull { it.equals("README.md", ignoreCase = true) }
        return Item(
            id = ItemId(path.pathString),
            agent = agent,
            source = source,
            name = manifest?.text("name") ?: plugin.name ?: if (path.isDirectory()) path.name else path.nameWithoutExtension,
            description = manifest?.text("description"),
            path = path.pathString,
            originalPath = originalOf(path).takeIf { path.startsWith(Path(this.path.value)) },
            details = ItemDetails.Plugin(manifest?.text("version") ?: plugin.version),
            fingerprint = ContentFingerprint(
                mainFile = readme ?: manifestFile ?: hashes.keys.firstOrNull().orEmpty(),
                files = hashes,
            ),
        )
    }

    private fun contentOf(plugin: Item, path: Path): ReadResult {
        val root = DirectoryPath.parse(path.pathString, pathStyle(path)) ?: return ReadResult()
        val folder = DetectedFolder(plugin.agent, plugin.source, root)
        val content = contentLocations.fold(ReadResult()) { result, location ->
            result + (readersByFormat[location.format]?.read(folder, location) ?: ReadResult())
        }
        return content.copy(
            items = content.items.map { it.copy(name = "${plugin.name}:${it.name}", plugin = plugin.id) },
        )
    }

    private fun pathStyle(path: Path): PathStyle =
        if (path.fileSystem.separator == "\\") PathStyle.WINDOWS else PathStyle.LINUX

    private fun toPath(raw: String): Path? = try {
        Path(raw)
    } catch (_: InvalidPathException) {
        null
    }
}

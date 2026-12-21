package com.thekalpeshpawar.myaiskills.core.scan

import com.thekalpeshpawar.myaiskills.core.catalogue.ItemFormat
import com.thekalpeshpawar.myaiskills.core.catalogue.ItemLocation
import com.thekalpeshpawar.myaiskills.core.catalogue.Nesting
import com.thekalpeshpawar.myaiskills.core.model.ContentFingerprint
import com.thekalpeshpawar.myaiskills.core.model.DetectedFolder
import com.thekalpeshpawar.myaiskills.core.model.Item
import com.thekalpeshpawar.myaiskills.core.model.ItemDetails
import com.thekalpeshpawar.myaiskills.core.model.ItemId
import com.thekalpeshpawar.myaiskills.core.model.ItemType
import java.nio.file.Path
import kotlin.io.path.Path
import kotlin.io.path.exists
import kotlin.io.path.isDirectory
import kotlin.io.path.isRegularFile
import kotlin.io.path.name
import kotlin.io.path.nameWithoutExtension
import kotlin.io.path.pathString

private const val SKILL_FILE = "SKILL.md"
private const val MAX_GROUP_DEPTH = 5

/** Reads skills, each from its own folder with a `SKILL.md` file. */
internal class SkillFolderReader : LocationReader {
    override val formats = setOf(ItemFormat.SKILL_FOLDERS)

    override fun read(folder: DetectedFolder, location: ItemLocation): ReadResult {
        val log = ProblemLog()
        val groupDepth = if (location.nesting == Nesting.NONE) 0 else MAX_GROUP_DEPTH
        val items = skillFolders(Path(folder.path.value).resolve(location.path), groupDepth, log)
            .mapNotNull { skill -> log.attempt(skill) { folder.toSkill(skill, log) } }
        return ReadResult(items, log.toList())
    }

    private fun skillFolders(parent: Path, groupDepth: Int, log: ProblemLog): List<Path> {
        if (!parent.exists()) return emptyList()
        return parent.entries(log).filter { it.isDirectory() }.flatMap { entry ->
            when {
                entry.resolve(SKILL_FILE).isRegularFile() -> listOf(entry)
                groupDepth > 0 -> skillFolders(entry, groupDepth - 1, log)
                else -> emptyList()
            }
        }
    }

    private fun DetectedFolder.toSkill(skill: Path, log: ProblemLog): Item {
        val header = parseMarkdownHeader(skill.resolve(SKILL_FILE).readStart()).orEmpty()
        val hashes = skill.filesBelow(log).mapNotNull { file ->
            log.attempt(file) { file.namesFrom(skill) to file.sha256() }
        }
        return Item(
            id = ItemId(skill.pathString),
            agent = agent,
            source = source,
            name = header["name"] ?: skill.name,
            description = header["description"],
            path = skill.pathString,
            originalPath = originalOf(skill),
            details = ItemDetails.Skill,
            fingerprint = ContentFingerprint(SKILL_FILE, hashes.toMap()),
        )
    }
}

/** Reads agents and commands, each from its own Markdown or TOML file. */
internal class SingleFileReader : LocationReader {
    override val formats = setOf(ItemFormat.MARKDOWN_FILES, ItemFormat.TOML_FILES)

    override fun read(folder: DetectedFolder, location: ItemLocation): ReadResult {
        val log = ProblemLog()
        val root = Path(folder.path.value).resolve(location.path)
        if (!root.exists()) return ReadResult()
        val extension = if (location.format == ItemFormat.TOML_FILES) ".toml" else ".md"
        val files = if (location.nesting == Nesting.NONE) {
            root.entries(log).filter { it.isRegularFile() }
        } else {
            root.filesBelow(log)
        }
        val items = files.filter { it.name.endsWith(extension) }.mapNotNull { file ->
            log.attempt(file) { folder.toItem(file, root, location) }
        }
        return ReadResult(items, log.toList())
    }

    private fun DetectedFolder.toItem(file: Path, root: Path, location: ItemLocation): Item? {
        val text = file.readStart()
        val header = when (location.format) {
            ItemFormat.TOML_FILES -> parseTomlHeader(text)
            else -> parseMarkdownHeader(text)
        }
        if (header == null && location.type == ItemType.AGENT) return null
        val ownName = header?.get("name")?.takeUnless { location.usesFileName }
        return Item(
            id = ItemId(file.pathString),
            agent = agent,
            source = source,
            name = ownName ?: file.nameIn(root, location),
            description = header?.get("description"),
            path = file.pathString,
            originalPath = originalOf(file),
            details = if (location.type == ItemType.AGENT) ItemDetails.Agent else ItemDetails.Command,
            fingerprint = ContentFingerprint(file.name, mapOf(file.name to file.sha256())),
        )
    }

    private fun Path.nameIn(root: Path, location: ItemLocation): String {
        val own = nameWithoutExtension.let { if (location.type == ItemType.AGENT) it.removeSuffix(".agent") else it }
        val groups = parent.namesFrom(root).split("/").filter { it.isNotEmpty() }
        return when (location.nesting) {
            Nesting.NONE, Nesting.UNNAMED -> own
            Nesting.COLON -> (groups + own).joinToString(":")
            Nesting.SLASH -> (groups + own).joinToString("/")
        }
    }
}

package com.thekalpeshpawar.myaiskills.core.scan

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isNotEqualTo
import assertk.assertions.isNull
import com.thekalpeshpawar.myaiskills.core.catalogue.AgentCatalogue
import com.thekalpeshpawar.myaiskills.core.model.AgentId
import com.thekalpeshpawar.myaiskills.core.model.DetectedFolder
import com.thekalpeshpawar.myaiskills.core.model.DirectoryPath
import com.thekalpeshpawar.myaiskills.core.model.Item
import com.thekalpeshpawar.myaiskills.core.model.ItemType
import com.thekalpeshpawar.myaiskills.core.model.pathStyleOf
import com.thekalpeshpawar.myaiskills.core.model.SourceId
import java.nio.file.Path
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.createDirectories
import kotlin.io.path.createParentDirectories
import kotlin.io.path.createSymbolicLinkPointingTo
import kotlin.io.path.createTempDirectory
import kotlin.io.path.deleteRecursively
import kotlin.io.path.pathString
import kotlin.io.path.writeText
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalPathApi::class)
class ItemReaderIntegrationTest {
    private val root: Path = createTempDirectory("items").toRealPath()
    private val app = root.resolve("app").createDirectories()

    private val reader = CatalogueItemReader(
        AgentCatalogue.entries,
        listOf(SkillFolderReader(), SingleFileReader()),
        Dispatchers.IO,
    )

    @AfterTest
    fun tearDown() = root.deleteRecursively()

    private fun file(path: String, text: String = "---\nname: x\n---\n"): Path =
        app.resolve(path).createParentDirectories().apply { writeText(text) }

    private suspend fun read(agent: String, folder: String, isGlobal: Boolean = false): ReadResult {
        val path = checkNotNull(DirectoryPath.parse(app.resolve(folder).pathString, pathStyleOf()))
        val parent = checkNotNull(DirectoryPath.parse(app.pathString, pathStyleOf()))
        val source = if (isGlobal) SourceId.Global else SourceId.Directory(parent)
        return reader.read(DetectedFolder(AgentId(agent), source, path))
    }

    private fun List<Item>.names(type: ItemType) = filter { it.type == type }.map { it.name }

    @Test
    fun `a skill has its header's name and all its files`() = runTest {
        file(".claude/skills/review/SKILL.md", "---\nname: code-review\ndescription: Reviews code.\n---\n")
        file(".claude/skills/review/scripts/run.sh", "echo")
        file(".claude/skills/review/node_modules/lib/index.js", "ignored")

        val skill = read("claude", ".claude").items.single()

        assertThat(skill.name).isEqualTo("code-review")
        assertThat(skill.description).isEqualTo("Reviews code.")
        assertThat(skill.path).isEqualTo(app.resolve(".claude/skills/review").pathString)
        assertThat(skill.fingerprint.mainFile).isEqualTo("SKILL.md")
        assertThat(skill.fingerprint.files.keys.toList()).containsExactly("SKILL.md", "scripts/run.sh")
        assertThat(skill.originalPath).isNull()
    }

    @Test
    fun `a skill without a header is named after its folder and others are skipped`() = runTest {
        file(".claude/skills/plain/SKILL.md", "Just text")
        file(".claude/skills/not-a-skill/README.md")
        file(".claude/skills/loose.md")

        assertThat(read("claude", ".claude").items.map { it.name }).containsExactly("plain")
    }

    @Test
    fun `only agents that allow it find skills in grouping folders`() = runTest {
        file(".claude/skills/team/deep/SKILL.md", "")
        file(".opencode/skills/team/deep/SKILL.md", "")

        assertThat(read("claude", ".claude").items).isEmpty()
        assertThat(read("opencode", ".opencode").items.map { it.name }).containsExactly("deep")
    }

    @Test
    fun `commands are named after their path for each agent`() = runTest {
        file(".claude/commands/git/commit.md")
        file(".opencode/commands/git/commit.md")
        file(".gemini/commands/git/commit.toml", "description = \"Commits.\"")
        file(".grok/commands/git/commit.md")
        file(".grok/commands/plan.md")

        assertThat(read("claude", ".claude").items.map { it.name }).containsExactly("git:commit")
        assertThat(read("opencode", ".opencode").items.map { it.name }).containsExactly("git/commit")
        assertThat(read("gemini", ".gemini").items.map { it.name to it.description })
            .containsExactly("git:commit" to "Commits.")
        assertThat(read("grok", ".grok").items.map { it.name }).containsExactly("plan")
    }

    @Test
    fun `agents use their header or file name and files without a header are not agents`() = runTest {
        file(".claude/agents/team/a.md", "---\nname: reviewer\n---\n")
        file(".claude/agents/README.md", "# Agents")
        file(".opencode/agents/team/b.md", "---\ndescription: B\n---\n")
        file(".github/agents/c.agent.md", "---\nname: Shown name\n---\n")
        file(".codex/agents/d.toml", "name = \"mapper\"\n")

        assertThat(read("claude", ".claude").items.names(ItemType.AGENT)).containsExactly("reviewer")
        assertThat(read("opencode", ".opencode").items.names(ItemType.AGENT)).containsExactly("team/b")
        assertThat(read("copilot", ".github").items.names(ItemType.AGENT)).containsExactly("c")
        assertThat(read("codex", ".codex").items.names(ItemType.AGENT)).containsExactly("mapper")
    }

    @Test
    fun `global locations are used only for the global source`() = runTest {
        file(".codex/prompts/draft.md", "Draft a pull request")

        assertThat(read("codex", ".codex", isGlobal = true).items.names(ItemType.COMMAND)).containsExactly("draft")
        assertThat(read("codex", ".codex").items).isEmpty()
    }

    @Test
    fun `linked items show their original and share its fingerprint`() = runTest {
        val shared = file("shared/review/SKILL.md").parent
        app.resolve(".claude/skills").createDirectories().resolve("review").createSymbolicLinkPointingTo(shared)
        val sharedAgent = file("shared/agent.md")
        app.resolve(".claude/agents").createDirectories().resolve("agent.md").createSymbolicLinkPointingTo(sharedAgent)
        file(".claude/skills/copy/SKILL.md")

        val items = read("claude", ".claude").items

        assertThat(items.map { it.originalPath }).containsExactly(null, shared.pathString, sharedAgent.pathString)
        assertThat(items[0].fingerprint).isEqualTo(items[1].fingerprint)
    }

    @Test
    fun `items of a linked agent folder are linked too`() = runTest {
        file("shared/skills/review/SKILL.md")
        app.resolve(".claude").createSymbolicLinkPointingTo(app.resolve("shared"))

        assertThat(read("claude", ".claude").items.single().originalPath)
            .isEqualTo(app.resolve("shared/skills/review").pathString)
    }

    @Test
    fun `broken links and locked files are reported and the rest is read`() = runTest {
        file(".claude/skills/good/SKILL.md")
        app.resolve(".claude/skills/gone").createSymbolicLinkPointingTo(app.resolve("missing"))
        val locked = file(".claude/commands/locked.md")
        val isLocked = locked.toFile().setReadable(false)

        val result = read("claude", ".claude")
        locked.toFile().setReadable(true)

        assertThat(result.items.map { it.path }).isEqualTo(
            listOfNotNull(app.resolve(".claude/skills/good").pathString, locked.pathString.takeUnless { isLocked }),
        )
        assertThat(result.problems).isEqualTo(
            listOfNotNull(
                ReadProblem(app.resolve(".claude/skills/gone").pathString, ReadFailure.BROKEN_LINK),
                ReadProblem(locked.pathString, ReadFailure.NO_PERMISSION).takeIf { isLocked },
            ),
        )
    }

    @Test
    fun `a link that leads back to its folder does not loop`() = runTest {
        val skill = file(".claude/skills/loop/SKILL.md").parent
        skill.resolve("self").createSymbolicLinkPointingTo(skill)
        val commands = file(".claude/commands/a.md").parent
        commands.resolve("again").createSymbolicLinkPointingTo(commands)

        val items = read("claude", ".claude").items

        assertThat(items.map { it.name }).containsExactly("x", "a")
        assertThat(items.first().fingerprint.files.keys.toList()).containsExactly("SKILL.md")
    }

    @Test
    fun `changing any file changes the fingerprint`() = runTest {
        file(".claude/skills/review/SKILL.md")
        val script = file(".claude/skills/review/run.sh", "one")
        val before = read("claude", ".claude").items.single().fingerprint

        script.writeText("two")

        assertThat(read("claude", ".claude").items.single().fingerprint).isNotEqualTo(before)
    }

    @Test
    fun `a file that is not text does not fail`() = runTest {
        val path = app.resolve(".claude/commands/raw.md").createParentDirectories()
        path.toFile().writeBytes(byteArrayOf(0, -1, -2, 10, 45))

        assertThat(read("claude", ".claude").items.map { it.name }).containsExactly("raw")
    }
}

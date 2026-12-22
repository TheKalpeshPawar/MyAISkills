package com.thekalpeshpawar.myaiskills.core.scan

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import com.thekalpeshpawar.myaiskills.core.catalogue.AgentCatalogue
import com.thekalpeshpawar.myaiskills.core.common.Result
import com.thekalpeshpawar.myaiskills.core.model.DetectedFolder
import com.thekalpeshpawar.myaiskills.core.model.DirectoryPath
import com.thekalpeshpawar.myaiskills.core.model.PathStyle
import com.thekalpeshpawar.myaiskills.core.model.pathStyleOf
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
class AgentDetectorIntegrationTest {
    private val root: Path = createTempDirectory("scan").toRealPath()
    private val home = root.resolve("home").createDirectories()
    private val app = home.resolve("work/app").createDirectories()

    @AfterTest
    fun tearDown() = root.deleteRecursively()

    private fun detector(
        style: PathStyle = pathStyleOf(),
        variables: Map<String, String> = emptyMap(),
    ): AgentDetector =
        FileSystemAgentDetector(AgentCatalogue.entries, style, home.pathString, variables::get, Dispatchers.IO)

    private fun folder(path: Path): Path = path.createDirectories()

    private fun file(path: Path): Path = path.createParentDirectories().apply { writeText("{}") }

    private fun Path.toDirectory(style: PathStyle = pathStyleOf()): DirectoryPath =
        checkNotNull(DirectoryPath.parse(pathString, style))

    private fun List<DetectedFolder>.summary() = map { it.agent.value to it.path.value }

    private suspend fun detect(directory: Path): List<Pair<String, String>> =
        (detector().detect(directory.toDirectory()) as Result.Success).data.summary()

    @Test
    fun `global folders are found on every system`() = runTest {
        folder(home.resolve(".claude/skills"))
        folder(home.resolve(".config/opencode/commands"))
        folder(home.resolve(".copilot/agents"))

        PathStyle.entries.filter { (it == PathStyle.WINDOWS) == (pathStyleOf() == PathStyle.WINDOWS) }.forEach { style ->
            assertThat(detector(style).detectGlobal().summary(), name = style.name).containsExactly(
                "claude" to home.resolve(".claude").pathString,
                "opencode" to home.resolve(".config/opencode").pathString,
                "copilot" to home.resolve(".copilot").pathString,
            )
        }
    }

    @Test
    fun `a project is searched directly and not below`() = runTest {
        file(app.resolve(".claude/settings.json"))
        folder(app.resolve("packages/ui/.claude/skills"))

        assertThat(detect(app)).containsExactly("claude" to app.resolve(".claude").pathString)
    }

    @Test
    fun `a folder without any known location is not an agent folder`() = runTest {
        folder(app.resolve(".github/workflows"))
        folder(app.resolve(".opencode/node_modules"))
        file(app.resolve(".gemini"))

        assertThat(detect(app)).isEmpty()
    }

    @Test
    fun `a repository with Copilot items is found through its GitHub folder`() = runTest {
        folder(app.resolve(".github/agents"))

        assertThat(detect(app)).containsExactly("copilot" to app.resolve(".github").pathString)
    }

    @Test
    fun `the home directory lists only folders that are not global`() = runTest {
        folder(home.resolve(".claude/skills"))
        folder(home.resolve(".opencode/skills"))

        assertThat(detect(home)).containsExactly("opencode" to home.resolve(".opencode").pathString)
    }

    @Test
    fun `a variable moves a global folder unless it is relative`() = runTest {
        folder(home.resolve(".codex/prompts"))
        val moved = folder(root.resolve("moved/prompts")).parent

        assertThat(detector(variables = mapOf("CODEX_HOME" to moved.pathString)).detectGlobal().summary())
            .containsExactly("codex" to moved.pathString)
        assertThat(detector(variables = mapOf("CODEX_HOME" to "moved")).detectGlobal().summary())
            .containsExactly("codex" to home.resolve(".codex").pathString)
    }

    @Test
    fun `linked agent folders are found and broken links are skipped`() = runTest {
        val shared = folder(root.resolve("shared/skills")).parent
        app.resolve(".claude").createSymbolicLinkPointingTo(shared)
        app.resolve(".grok").createSymbolicLinkPointingTo(root.resolve("gone"))

        assertThat(detect(app)).containsExactly("claude" to app.resolve(".claude").pathString)
    }

    @Test
    fun `a directory that cannot be used is explained`() = runTest {
        val file = file(root.resolve("notes.txt"))
        val locked = folder(root.resolve("locked"))
        val isLocked = locked.toFile().setReadable(false)

        listOfNotNull(
            root.resolve("gone") to DirectoryError.NOT_FOUND,
            file to DirectoryError.NOT_A_DIRECTORY,
            (locked to DirectoryError.NO_PERMISSION).takeIf { isLocked },
        ).forEach { (path, error) ->
            assertThat(detector().detect(path.toDirectory()), name = path.pathString).isEqualTo(Result.Error(error))
            assertThat(detector().resolve(path.pathString), name = path.pathString).isEqualTo(Result.Error(error))
        }
        locked.toFile().setReadable(true)
    }

    @Test
    fun `an unusable path text is not found`() = runTest {
        listOf("", "  ", "bad\u0000path").forEach { raw ->
            assertThat(detector().resolve(raw)).isEqualTo(Result.Error(DirectoryError.NOT_FOUND))
        }
    }

    @Test
    fun `picking an agent folder uses the project that holds it`() = runTest {
        val shared = folder(root.resolve("shared/skills")).parent
        app.resolve(".claude").createSymbolicLinkPointingTo(shared)

        assertThat(detector().resolve("$app/.claude/"))
            .isEqualTo(Result.Success(PickedDirectory(app.toDirectory(), repositoryRoot = null)))
    }

    @Test
    fun `a linked or untidy path leads to the real directory`() = runTest {
        val link = root.resolve("link").createSymbolicLinkPointingTo(app)

        listOf(link.pathString, "$app/../app/").forEach { raw ->
            assertThat(detector().resolve(raw), name = raw)
                .isEqualTo(Result.Success(PickedDirectory(app.toDirectory(), repositoryRoot = null)))
        }
    }

    @Test
    fun `the nearest repository root is found for folders and worktrees`() = runTest {
        folder(home.resolve("work/.git"))
        val inner = folder(app.resolve("ui"))

        suspend fun rootOf(path: Path) =
            (detector().resolve(path.pathString) as Result.Success).data.repositoryRoot

        assertThat(rootOf(inner)).isEqualTo(home.resolve("work").toDirectory())
        file(app.resolve(".git"))
        assertThat(rootOf(inner)).isEqualTo(app.toDirectory())
        assertThat(rootOf(app)).isEqualTo(app.toDirectory())
    }
}

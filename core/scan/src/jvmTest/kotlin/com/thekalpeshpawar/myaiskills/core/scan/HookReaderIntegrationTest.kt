package com.thekalpeshpawar.myaiskills.core.scan

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.doesNotContain
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isNotEqualTo
import assertk.assertions.isNull
import com.thekalpeshpawar.myaiskills.core.catalogue.AgentCatalogue
import com.thekalpeshpawar.myaiskills.core.model.AgentId
import com.thekalpeshpawar.myaiskills.core.model.DetectedFolder
import com.thekalpeshpawar.myaiskills.core.model.DirectoryPath
import com.thekalpeshpawar.myaiskills.core.model.ItemDetails
import com.thekalpeshpawar.myaiskills.core.model.pathStyleOf
import com.thekalpeshpawar.myaiskills.core.model.SourceId
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest

class HookReaderIntegrationTest {
    private val root: File = createTempDirectory("hooks").toFile().canonicalFile
    private val home = File(root, "home")
    private val app = File(root, "app")
    private val reader =
        CatalogueItemReader(AgentCatalogue.entries, listOf(HookReader(home.path)), Dispatchers.IO)

    @AfterTest
    fun tearDown() {
        root.deleteRecursively()
    }

    private fun file(parent: File, path: String, text: String): File =
        File(parent, path).apply { parentFile.mkdirs() }.apply { writeText(text) }

    private fun path(file: File) = checkNotNull(DirectoryPath.parse(file.path, pathStyleOf()))

    private suspend fun readProject(agent: String, folder: String) =
        reader.read(DetectedFolder(AgentId(agent), SourceId.Directory(path(app)), path(File(app, folder))))

    private suspend fun readGlobal(agent: String, folder: String) =
        reader.read(DetectedFolder(AgentId(agent), SourceId.Global, path(File(home, folder))))

    private fun claudeHook(command: String) =
        """{"env": {"KEY": "top-secret"}, "permissions": {"allow": ["x"]}, "hooks": {"Stop": [{"hooks": [{"command": "$command"}]}]}}"""

    @Test
    fun `only the hook is taken from a settings file`() = runTest {
        val settings = file(app, ".claude/settings.json", claudeHook("say done"))

        val item = readProject("claude", ".claude").items.single()

        assertThat(item.name).isEqualTo("Stop: say")
        assertThat(item.id.value).isEqualTo("${settings.path}#Stop/0/0")
        assertThat(item.details).isEqualTo(ItemDetails.Hook("Stop", null, "say done", scriptPath = null))
        assertThat(item.toString()).doesNotContain("top-secret")
    }

    @Test
    fun `the script is found however the command names it`() = runTest {
        val project = file(app, ".claude/hooks/format on save.py", "x")
        val global = file(home, ".claude/hooks/notify.sh", "x")

        mapOf(
            "python3 \\\"\$CLAUDE_PROJECT_DIR/.claude/hooks/format on save.py\\\" --all" to project,
            "'\${CLAUDE_PROJECT_DIR}/.claude/hooks/format on save.py'" to project,
            "bash '.claude/hooks/format on save.py'" to project,
            "'hooks/format on save.py'" to project,
            "bash ~/.claude/hooks/notify.sh" to global,
            "\$HOME/.claude/hooks/notify.sh; true" to global,
            "\$HOME/.claude/hooks/notify.sh" to global,
            "./missing.sh" to null,
            "npm run lint" to null,
        ).forEach { (command, script) ->
            file(app, ".claude/settings.json", claudeHook(command))
            val item = readProject("claude", ".claude").items.single()
            assertThat((item.details as ItemDetails.Hook).scriptPath, name = command).isEqualTo(script?.path)
            assertThat(item.name, name = command).isEqualTo(script?.nameWithoutExtension ?: "Stop: ${command.substringBefore(' ').substringAfterLast('/')}")
        }
    }

    @Test
    fun `changing the command or the script changes the fingerprint`() = runTest {
        val script = file(app, ".cursor/hooks/a.sh", "one")
        val settings = file(app, ".cursor/hooks.json", """{"hooks": {"stop": [{"command": ".cursor/hooks/a.sh"}]}}""")
        suspend fun fingerprint() = readProject("cursor", ".cursor").items.single().fingerprint
        val first = fingerprint()

        script.writeText("two")
        val second = fingerprint()
        settings.writeText("""{"hooks": {"stop": [{"command": ".cursor/hooks/a.sh --fast"}]}}""")

        assertThat(second).isNotEqualTo(first)
        assertThat(fingerprint()).isNotEqualTo(second)
        assertThat(first.files.keys).isEqualTo(setOf(HOOK_ENTRY_FILE, "a.sh"))
    }

    @Test
    fun `hook folders, TOML files and global settings are read`() = runTest {
        file(app, ".github/hooks/b.json", """{"hooks": {"preToolUse": [{"bash": "check"}]}}""")
        file(app, ".github/hooks/check.sh", "not a settings file")
        file(home, ".codex/config.toml", "[[hooks.Stop]]\n[[hooks.Stop.hooks]]\ncommand = \"done\"\n")
        file(home, ".codex/hooks.json", """{"hooks": {"Start": [{"hooks": [{"command": "go"}]}]}}""")

        assertThat(readProject("copilot", ".github").items.map { it.name }).containsExactly("preToolUse: check")
        assertThat(readGlobal("codex", ".codex").items.map { it.name }).containsExactly("Start: go", "Stop: done")
    }

    @Test
    fun `a broken settings file is reported`() = runTest {
        val settings = file(app, ".claude/settings.json", "{ \"hooks\": ")

        val result = readProject("claude", ".claude")

        assertThat(result.items).isEmpty()
        assertThat(result.problems).containsExactly(ReadProblem(settings.path, ReadFailure.UNREADABLE))
    }

    @Test
    fun `settings without hooks give nothing`() = runTest {
        file(app, ".claude/settings.json", """{"model": "opus"}""")

        val result = readProject("claude", ".claude")

        assertThat(result).isEqualTo(ReadResult())
        assertThat(result.items.firstOrNull()).isNull()
    }
}

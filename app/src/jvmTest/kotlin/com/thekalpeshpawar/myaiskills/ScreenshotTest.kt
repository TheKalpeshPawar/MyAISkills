package com.thekalpeshpawar.myaiskills

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runSkikoComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.room.Room
import com.thekalpeshpawar.myaiskills.core.data.ItemLocalDataSource
import com.thekalpeshpawar.myaiskills.core.data.SourceLocalDataSource
import com.thekalpeshpawar.myaiskills.core.data.SummaryLocalDataSource
import com.thekalpeshpawar.myaiskills.core.database.AppDatabase
import com.thekalpeshpawar.myaiskills.core.database.open
import com.thekalpeshpawar.myaiskills.core.model.DirectoryPath
import com.thekalpeshpawar.myaiskills.core.model.PathStyle
import com.thekalpeshpawar.myaiskills.core.model.Summary
import com.thekalpeshpawar.myaiskills.core.sync.SyncEngine
import java.io.File
import javax.imageio.ImageIO
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.koin.mp.KoinPlatform.getKoin

/** Draws the app with made-up items to `build/screenshots`, for the README. */
@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
class ScreenshotTest {
    private val realHome = System.getProperty("user.home")
    private val home = createTempDirectory("home").toFile().canonicalFile

    private val summaries = mapOf(
        "code-review" to "Checks staged changes for logic bugs, missed edge cases and unclear names. Useful right before a commit.",
        "git-commit" to "Splits all changes into small commits and writes a clear message for each of them.",
        "test-writer" to "Writes unit tests for a class, starting with the cases that are most likely to break it.",
        "release-notes" to "Turns the commits since the last release into short notes that users understand.",
        "Stop: notify-send" to "Shows a desktop notification when the agent has finished its answer.",
        "api-docs" to "Keeps the documentation of the weather API in step with its routes and answers.",
        "deploy" to "Builds the web shop, runs its checks and deploys it to the test server.",
    )

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        System.setProperty("user.home", home.path)
        startKoin {
            modules(
                appModules + module { single { Room.inMemoryDatabaseBuilder<AppDatabase>().open(Dispatchers.IO) } },
            )
        }
        createItems()
        runBlocking { fillLibrary() }
    }

    @AfterTest
    fun tearDown() {
        getKoin().get<AppDatabase>().close()
        stopKoin()
        System.setProperty("user.home", realHome)
        home.deleteRecursively()
        Dispatchers.resetMain()
    }

    private fun write(path: String, text: String) =
        File(home, path).apply { parentFile.mkdirs() }.writeText(text.trimIndent() + "\n")

    private fun item(name: String, body: String) =
        "---\nname: $name\ndescription: Use this for ${name.replace('-', ' ')} in any project.\n---\n\n${body.trimIndent()}"

    private fun createItems() {
        val review = """
            # Code review

            Review the staged changes before they are committed.

            ## Steps

            1. Run `git diff --cached` and read every hunk.
            2. Look for logic bugs, missing checks and unclear names.
            3. Compare the changes with the rules of the project.
            4. List the findings by severity, with the file and the line.

            ## Rules

            * Report only what can be shown in the code.
            * Suggest the smallest change that fixes the problem.
            * Do not change any file yourself.
        """
        write(".claude/skills/code-review/SKILL.md", item("code-review", review))
        write(".claude/commands/git-commit.md", item("git-commit", "Commit all changes."))
        write(
            ".claude/settings.json",
            """{"hooks":{"Stop":[{"hooks":[{"type":"command","command":"notify-send 'Claude has finished'"}]}]}}""",
        )
        write(".config/opencode/agents/test-writer.md", item("test-writer", "Write tests."))
        write(".config/opencode/skills/release-notes/SKILL.md", item("release-notes", "Write notes."))
        write("projects/weather-app/.claude/skills/code-review/SKILL.md", item("code-review", "Check the forecast."))
        write("projects/weather-app/.claude/skills/api-docs/SKILL.md", item("api-docs", "Update the documentation."))
        write("projects/web-shop/.opencode/commands/deploy.md", item("deploy", "Deploy the shop."))
    }

    private suspend fun fillLibrary() {
        val sources = getKoin().get<SourceLocalDataSource>()
        listOf("weather-app", "web-shop").forEach { name ->
            val path = checkNotNull(DirectoryPath.parse(File(home, "projects/$name").path, PathStyle.LINUX))
            sources.addDirectory(path, repositoryRoot = null)
        }
        getKoin().get<SyncEngine>().scan()
        getKoin().get<ItemLocalDataSource>().items.first().forEach { item ->
            val text = summaries[item.name] ?: return@forEach
            val summary = Summary(item.fingerprint, text, "Claude Code", "claude-haiku-5-5", Instant.fromEpochMilliseconds(0))
            getKoin().get<SummaryLocalDataSource>().saveSummary(item.id, summary)
        }
    }

    private fun screenshot(name: String, darkTheme: Boolean, action: ComposeUiTest.() -> Unit = {}) =
        runSkikoComposeUiTest(size = Size(1_920f, 1_290f), density = Density(1.5f)) {
            setContent { App(darkTheme) }
            waitForText("web-shop")
            action()
            waitForIdle()
            val file = File("build/screenshots/$name.png").apply { parentFile.mkdirs() }
            ImageIO.write(onRoot().captureToImage().toAwtImage(), "png", file)
        }

    private fun ComposeUiTest.waitForText(text: String) =
        waitUntil(timeoutMillis = 10_000) { onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty() }

    private fun ComposeUiTest.click(text: String) =
        onAllNodes(hasText(text) and hasClickAction()).onFirst().performClick()

    @Test
    fun library() = screenshot("library", darkTheme = false)

    @Test
    fun `library in dark`() = screenshot("library-dark", darkTheme = true)

    @Test
    fun details() = screenshot("details", darkTheme = false) {
        click("code-review")
        waitForText("Copy Path")
        waitForText("SKILL.md")
    }
}

package com.thekalpeshpawar.myaiskills

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.room.Room
import assertk.assertThat
import assertk.assertions.isBetween
import com.thekalpeshpawar.myaiskills.core.data.SettingsLocalDataSource
import com.thekalpeshpawar.myaiskills.core.data.SourceLocalDataSource
import com.thekalpeshpawar.myaiskills.core.database.AppDatabase
import com.thekalpeshpawar.myaiskills.core.database.open
import com.thekalpeshpawar.myaiskills.core.handover.HandoverFiles
import com.thekalpeshpawar.myaiskills.core.model.AppScale
import com.thekalpeshpawar.myaiskills.core.model.DirectoryPath
import com.thekalpeshpawar.myaiskills.core.model.PathStyle
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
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

@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
class AppNavigationTest {
    private val realHome = System.getProperty("user.home")
    private val home = createTempDirectory("home").toFile()

    private val files = HandoverFiles(home.resolve("data"))

    private val library = "No items of the chosen agents were found here."
    private val sources = "Choose which AI agents are read in all folders."

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        System.setProperty("user.home", home.path)
        startKoin {
            modules(
                appModules + module {
                    single { Room.inMemoryDatabaseBuilder<AppDatabase>().open(Dispatchers.IO) }
                    single { files }
                },
            )
        }
    }

    @AfterTest
    fun tearDown() {
        getKoin().get<AppDatabase>().close()
        stopKoin()
        System.setProperty("user.home", realHome)
        home.deleteRecursively()
        Dispatchers.resetMain()
    }

    private fun ComposeUiTest.click(text: String) {
        onNode(hasText(text) and hasClickAction()).performClick()
    }

    private fun ComposeUiTest.waitFor(text: String) {
        waitUntil(timeoutMillis = 5_000) { onAllNodes(hasText(text)).fetchSemanticsNodes().size == 1 }
    }

    @Test
    fun `the top bar opens each top level screen`() = runComposeUiTest {
        setContent { App() }
        waitFor(library)

        click("Sources")
        waitFor(sources)
        click("Library")
        waitFor(library)
    }

    @Test
    fun `an empty library leads to the sources`() = runComposeUiTest {
        getKoin().startServices()
        setContent { App() }
        waitFor(library)
        waitFor("Choose Project Folders in Sources")

        click("Choose Project Folders in Sources")

        waitFor(sources)
    }

    @Test
    fun `the start lists a skill from the disk and opens its details`() = runComposeUiTest {
        home.resolve(".claude/skills/tea-maker").mkdirs()
        home.resolve(".claude/skills/tea-maker/SKILL.md")
            .writeText("---\nname: tea-maker\ndescription: Makes tea.\n---\nBoil the water.")
        getKoin().startServices()
        setContent { App() }

        waitFor("Makes tea.")
        onNode(hasText("tea-maker") and hasClickAction()).performClick()
        waitFor("Copy Path")
        onNodeWithContentDescription("Close").performClick()

        waitUntil { onAllNodes(hasText("Copy Path")).fetchSemanticsNodes().isEmpty() }
        waitFor("Makes tea.")
    }

    @Test
    fun `summaries of an agent appear in the list without a click`() = runComposeUiTest {
        home.resolve(".claude/skills/tea-maker").mkdirs()
        home.resolve(".claude/skills/tea-maker/SKILL.md")
            .writeText("---\nname: tea-maker\ndescription: Makes tea.\n---\nBoil the water.")
        getKoin().startServices()
        setContent { App() }
        waitFor("1 item has no current AI summary. Call /myaiskills-summarize in your AI agent, then sync again.")

        waitUntil(timeoutMillis = 5_000) { "\"new\"" in files.library.takeIf { it.exists() }?.readText().orEmpty() }
        val content = files.library.readText().substringAfter("\"content\": \"").substringBefore('"')
        files.summaries.writeText(
            """{"version":1,"summaries":[{"content":"$content","summary":"Helps to brew tea.","agent":"Claude Code"}]}""",
        )

        waitUntil(timeoutMillis = 15_000) { onAllNodes(hasText("Helps to brew tea.", substring = true)).fetchSemanticsNodes().size == 1 }
        onNodeWithText("no current AI summary", substring = true).assertDoesNotExist()
    }

    @Test
    fun `all sources can be synced together once a folder was added`() = runComposeUiTest {
        setContent { App() }
        waitFor(library)
        onNodeWithText("Sync All").assertDoesNotExist()

        val folder = checkNotNull(DirectoryPath.parse(home.path, PathStyle.LINUX))
        runBlocking { getKoin().get<SourceLocalDataSource>().addDirectory(folder, repositoryRoot = null) }

        waitFor("Sync All")
        click("Sources")
        waitFor("Sync All")
    }

    @Test
    fun `a collapsed group stays collapsed on the next visit`() = runComposeUiTest {
        home.resolve(".claude/skills/tea-maker").mkdirs()
        home.resolve(".claude/skills/tea-maker/SKILL.md")
            .writeText("---\nname: tea-maker\ndescription: Makes tea.\n---\nBoil the water.")
        getKoin().startServices()
        setContent { App() }
        waitFor("Makes tea.")

        click("Global")
        waitUntil { onAllNodes(hasText("Makes tea.")).fetchSemanticsNodes().isEmpty() }
        click("Sources")
        waitFor(sources)
        click("Library")
        waitFor("• 1 item")
        onNodeWithText("Makes tea.").assertDoesNotExist()

        click("Global")
        waitFor("Makes tea.")
    }

    @Test
    fun `the size grows on every screen and is saved`() = runComposeUiTest {
        setContent { App() }
        waitFor(library)
        val before = onNodeWithText("Library").fetchSemanticsNode().size.height.toFloat()

        repeat(5) { onNodeWithContentDescription("Make everything bigger").performClick() }
        waitFor("150%")

        assertThat(onNodeWithText("Library").fetchSemanticsNode().size.height.toFloat() / before).isBetween(1.4f, 1.6f)
        click("Sources")
        waitFor("150%")
        waitUntil { runBlocking { getKoin().get<SettingsLocalDataSource>().scale.first() } == AppScale.of(150) }
        click("150%")
        waitFor("100%")
    }
}

package com.thekalpeshpawar.myaiskills.feature.library

import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import com.thekalpeshpawar.myaiskills.core.designsystem.AppTheme
import com.thekalpeshpawar.myaiskills.core.model.ItemId
import com.thekalpeshpawar.myaiskills.core.model.ItemType
import com.thekalpeshpawar.myaiskills.core.model.SourceId
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class LibraryScreenTest {
    private val actions = mutableListOf<LibraryAction>()

    private fun ComposeUiTest.show(start: LibraryState, width: Dp = 1000.dp) = setContent {
        var state by remember { mutableStateOf(start) }
        AppTheme {
            LibraryScreen(
                state = state,
                onAction = { action ->
                    actions += action
                    state = when (action) {
                        is LibraryAction.OnItemClick -> state.copy(selected = action.id)
                        LibraryAction.OnCloseItem -> state.copy(selected = null)
                        is LibraryAction.OnQueryChange -> state.copy(filter = state.filter.copy(query = action.query))
                        is LibraryAction.OnGroupToggle -> state.copy(
                            groups = state.groups.map {
                                if (it.id == action.source) it.copy(isCollapsed = action.isCollapsed) else it
                            },
                        )
                        else -> state
                    }
                },
                itemPane = { id, _, _, modifier -> Text("Pane ${id.value}", modifier) },
                onOpenSources = {},
                modifier = Modifier.requiredWidth(width),
            )
        }
    }

    @Test
    fun `an item opens beside the list and escape closes it`() = runComposeUiTest {
        show(loadedPreviewState)

        onNodeWithText("git-commit", substring = true).performClick()
        onNodeWithText("Pane 2").assertIsDisplayed()
        onNodeWithText("git-commit", substring = true).assertIsDisplayed()
        onRoot().performKeyInput { pressKey(Key.Escape) }

        onNodeWithText("Pane 2").assertDoesNotExist()
    }

    @Test
    fun `an item replaces the list in a narrow window`() = runComposeUiTest {
        show(loadedPreviewState, width = 700.dp)

        onNodeWithText("git-commit", substring = true).performClick()
        onNodeWithText("Pane 2").assertIsDisplayed()
        onNodeWithText("git-commit", substring = true).assertDoesNotExist()
        onRoot().performKeyInput { pressKey(Key.Escape) }

        onNodeWithText("git-commit", substring = true).assertIsDisplayed()
    }

    @Test
    fun `the list scrolls to an item that is opened from the pane`() = runComposeUiTest {
        val many = (1..200).map { LibraryItemUi(ItemId("n$it"), "name $it.", ItemType.SKILL, "Grok", "text") }
        val group = loadedPreviewState.groups.first().copy(items = many)
        show(loadedPreviewState.copy(groups = listOf(group), selected = ItemId("n180")))

        waitForIdle()

        onNodeWithText("name 180.", substring = true).assertIsDisplayed()
    }

    @Test
    fun `a search and a filter are passed on and can be cleared`() = runComposeUiTest {
        show(noResultsPreviewState.copy(filter = LibraryFilter(query = "tea")))

        onNodeWithContentDescription("Search by name or summary").performTextInput("s")
        onNodeWithContentDescription("Type").performClick()
        onNodeWithText("Hook").performClick()
        onNodeWithText("Clear All").performClick()

        runOnIdle {
            assertThat(actions.drop(1)).containsExactly(
                LibraryAction.OnTypeSelect(ItemType.HOOK),
                LibraryAction.OnClearFilterClick,
            )
            assertThat((actions.first() as LibraryAction.OnQueryChange).query.length).isEqualTo(4)
        }
    }

    @Test
    fun `missing summaries are explained quietly and the command can be copied`() = runComposeUiTest {
        show(loadedPreviewState)

        onNodeWithText("3 items have no current AI summary. Call /myaiskills-summarize", substring = true).assertIsDisplayed()
        onNodeWithText("Copy Command").performClick()
        onNodeWithText("Get the Skill").performClick()

        runOnIdle {
            assertThat(actions).containsExactly(LibraryAction.OnCopyCommandClick, LibraryAction.OnGetSkillClick)
        }
    }

    @Test
    fun `an installed skill needs no install page`() = runComposeUiTest {
        show(loadedPreviewState.copy(isSkillInstalled = true))

        onNodeWithText("Copy Command").assertIsDisplayed()
        onNodeWithText("Get the Skill").assertDoesNotExist()
    }

    @Test
    fun `a problem contains its reason and a complete library has no hint`() = runComposeUiTest {
        show(messagesPreviewState.copy(missingSummaries = 0))

        onNodeWithText("The app is not allowed to use its own data folder.", substring = true).assertIsDisplayed()
        onNodeWithText("Copied").assertDoesNotExist()
    }

    @Test
    fun `each group syncs alone and only when no sync runs`() = runComposeUiTest {
        show(loadedPreviewState)
        onNodeWithContentDescription("Sync Global").performClick()
        runOnIdle { assertThat(actions).containsExactly(LibraryAction.OnSyncClick(SourceId.Global)) }
    }

    @Test
    fun `a click on a header hides the items and another one shows them`() = runComposeUiTest {
        show(loadedPreviewState)

        onNodeWithText("Global").performClick()
        onNodeWithText("git-commit", substring = true).assertDoesNotExist()
        onNodeWithText("test-writer", substring = true).assertIsDisplayed()
        onNodeWithText("• 4 items", substring = true).assertIsDisplayed()
        onNodeWithContentDescription("Sync Global").performClick()
        onNodeWithText("Global").performClick()

        onNodeWithText("git-commit", substring = true).assertIsDisplayed()
        runOnIdle {
            assertThat(actions).containsExactly(
                LibraryAction.OnGroupToggle(SourceId.Global, isCollapsed = true),
                LibraryAction.OnSyncClick(SourceId.Global),
                LibraryAction.OnGroupToggle(SourceId.Global, isCollapsed = false),
            )
        }
    }

    @Test
    fun `a disabled sync button does not collapse its group`() = runComposeUiTest {
        show(syncingPreviewState)

        onNodeWithContentDescription("Sync Global").performClick()

        runOnIdle { assertThat(actions).isEmpty() }
    }

    @Test
    fun `groups cannot be collapsed during a search`() = runComposeUiTest {
        show(searchPreviewState)

        onNodeWithText("Global").assertIsNotEnabled()
    }

    @Test
    fun `other groups wait while one is synced`() = runComposeUiTest {
        show(syncingPreviewState)

        onNodeWithContentDescription("Sync Global").assertIsNotEnabled()
        onNodeWithText("Reading weather-app, 2 of 3").assertIsDisplayed()
    }
}

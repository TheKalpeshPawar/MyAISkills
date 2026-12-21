package com.thekalpeshpawar.myaiskills.feature.itemdetail

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import assertk.assertThat
import assertk.assertions.isBetween
import com.thekalpeshpawar.myaiskills.core.designsystem.AppTheme
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class ItemDetailScreenTest {
    private val longText = (1..450).joinToString("\n") { "Line $it of a long file." }

    private fun ComposeUiTest.show(state: ItemDetailState, height: Dp) = setContent {
        AppTheme { ItemDetailScreen(state, {}, {}, {}, Modifier.size(700.dp, height)) }
    }

    private fun ComposeUiTest.contentBox() = onAllNodes(hasScrollAction())[1]

    @Test
    fun `a long file scrolls inside its box while the facts stay`() = runComposeUiTest {
        show(longPreviewState.copy(content = ContentUi.Text(longText)), height = 700.dp)

        contentBox().performScrollToIndex(4)

        onNodeWithText("Line 450 of a long file.", substring = true).assertExists()
        onNodeWithText("Line 1 of a long file.", substring = true).assertDoesNotExist()
        onNodeWithText("Location").assertIsDisplayed()
    }

    @Test
    fun `the box reaches the bottom and grows with the window, for short files too`() = runComposeUiTest {
        val state = skillPreviewState.copy(
            item = skillPreviewState.item?.copy(description = null, replaces = emptyList(), shownOriginalPath = null),
        )
        var height by mutableStateOf(650.dp)
        setContent {
            AppTheme { ItemDetailScreen(state, {}, {}, {}, Modifier.size(700.dp, height)) }
        }
        waitForIdle()
        val before = contentBox().getBoundsInRoot().height
        assertThat(height - contentBox().getBoundsInRoot().bottom).isBetween(0.dp, 32.dp)

        height = 750.dp
        waitForIdle()

        assertThat(contentBox().getBoundsInRoot().height - before).isBetween(99.dp, 101.dp)
    }

    @Test
    fun `a small window keeps a useful box`() = runComposeUiTest {
        show(longPreviewState, height = 300.dp)
        onAllNodes(hasScrollAction())[0].performTouchInput { swipeUp() }
        waitForIdle()

        assertThat(contentBox().fetchSemanticsNode().size.height).isBetween(190, 200)
    }
}

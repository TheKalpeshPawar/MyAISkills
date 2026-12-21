package com.thekalpeshpawar.myaiskills.feature.sources

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import assertk.assertThat
import assertk.assertions.containsExactly
import com.thekalpeshpawar.myaiskills.core.designsystem.AppTheme
import com.thekalpeshpawar.myaiskills.core.model.AgentId
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class SourcesScreenTest {
    @Test
    fun `the advanced part opens and changes only its own place`() = runComposeUiTest {
        val source = loadedPreviewState.sources[2]
        val actions = mutableListOf<SourcesAction>()
        val state = SourcesState(isLoading = false, sources = listOf(source))
        setContent { AppTheme { SourcesScreen(state, actions::add, onAddClick = {}) } }

        onNodeWithText("Grok").assertDoesNotExist()
        onNodeWithText("Advanced: Own agents").performClick()
        onNodeWithText("Grok").performClick()
        onNodeWithText("Follow general choice").performClick()

        runOnIdle {
            assertThat(actions).containsExactly(
                SourcesAction.OnOwnAgentToggle(source.id, AgentId("grok"), isSelected = true),
                SourcesAction.OnFollowClick(source.id),
            )
        }
    }
}

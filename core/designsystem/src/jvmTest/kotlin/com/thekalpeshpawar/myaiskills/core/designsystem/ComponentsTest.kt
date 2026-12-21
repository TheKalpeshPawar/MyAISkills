package com.thekalpeshpawar.myaiskills.core.designsystem

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import assertk.assertThat
import assertk.assertions.isEqualTo
import java.io.File
import kotlin.test.Test
import org.jetbrains.skia.EncodedImageFormat

@OptIn(ExperimentalTestApi::class)
class ComponentsTest {
    @Test
    fun `a loading or disabled button ignores clicks`() = runComposeUiTest {
        var clicks = 0
        setContent {
            AppTheme {
                Column {
                    AppButton("Ready", onClick = { clicks++ })
                    AppButton("Busy", onClick = { clicks++ }, isLoading = true)
                    AppButton("Off", onClick = { clicks++ }, enabled = false)
                }
            }
        }

        listOf("Ready", "Busy", "Off").forEach { onNodeWithText(it).performClick() }

        onNodeWithText("Off").assertIsNotEnabled()
        runOnIdle { assertThat(clicks).isEqualTo(1) }
    }

    @Test
    fun `clicking the text toggles a checkbox and picks a radio button`() = runComposeUiTest {
        setContent {
            var checked by remember { mutableStateOf(false) }
            var picked by remember { mutableStateOf(false) }
            AppTheme {
                Column {
                    AppCheckbox("Grok", checked, { checked = it })
                    AppRadioButton("Default", picked, { picked = true })
                }
            }
        }

        onNodeWithText("Grok").performClick()
        onNodeWithText("Default").performClick()

        onNodeWithText("Grok").assertIsOn()
        onNodeWithText("Default").assertIsSelected()
    }

    @Test
    fun `a search can be typed and cleared`() = runComposeUiTest {
        var current = ""
        setContent {
            var query by remember { mutableStateOf("") }
            current = query
            AppTheme { AppSearchField(query, { query = it }, "Search") }
        }

        onNodeWithContentDescription("Search").performTextInput("👩‍💻 review")
        runOnIdle { assertThat(current).isEqualTo("👩‍💻 review") }
        onNodeWithContentDescription("Clear search").performClick()

        runOnIdle { assertThat(current).isEqualTo("") }
    }

    @Test
    fun `a dropdown opens, picks an option and closes`() = runComposeUiTest {
        setContent {
            var selected by remember { mutableStateOf("All Types") }
            AppTheme { AppDropdown(listOf("All Types", "Hook"), selected, { selected = it }, { it }, "Type") }
        }

        onNodeWithContentDescription("Type").performClick()
        onNode(hasText("Hook") and hasClickAction()).performClick()

        waitUntil { onAllNodes(hasText("Hook")).fetchSemanticsNodes().size == 1 }
    }

    @Test
    fun `every component is drawn in both themes`() {
        listOf("light" to false, "dark" to true).forEach { (name, dark) ->
            val scene = ImageComposeScene(width = 1600, height = 2320, density = Density(2f)) {
                PreviewSheet(darkTheme = dark) {
                    TopBarStates()
                    ButtonStates()
                    LabelStates()
                    FieldStates()
                    ChoiceStates()
                    PanelStates()
                    MessageStates()
                }
            }
            val png = scene.use { checkNotNull(it.render().encodeToData(EncodedImageFormat.PNG)) }
            File("build/previews").apply { mkdirs() }.resolve("components-$name.png").writeBytes(png.bytes)
        }
    }
}

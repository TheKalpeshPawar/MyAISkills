package com.thekalpeshpawar.myaiskills.feature.library

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import com.thekalpeshpawar.myaiskills.core.model.ItemId
import java.io.File
import kotlin.test.Test
import org.jetbrains.skia.EncodedImageFormat

class LibraryDrawingTest {
    @Test
    fun `the screen is drawn in each state`() {
        listOf(
            Triple("light", loadedPreviewState, false),
            Triple("dark", loadedPreviewState, true),
            Triple("selected", loadedPreviewState.copy(selected = ItemId("1")), false),
            Triple("syncing", syncingPreviewState, false),
            Triple("collapsed", collapsedPreviewState, false),
            Triple("messages", messagesPreviewState, false),
            Triple("search", searchPreviewState, false),
            Triple("no-results", noResultsPreviewState, true),
            Triple("nothing-found", nothingFoundPreviewState, false),
        ).forEach { (name, state, dark) ->
            val scene = ImageComposeScene(width = 1920, height = 1290, density = Density(1.5f)) { LibraryPreview(state, dark) }
            val png = scene.use { checkNotNull(it.render().encodeToData(EncodedImageFormat.PNG)) }
            File("build/previews").apply { mkdirs() }.resolve("library-$name.png").writeBytes(png.bytes)
        }
    }
}

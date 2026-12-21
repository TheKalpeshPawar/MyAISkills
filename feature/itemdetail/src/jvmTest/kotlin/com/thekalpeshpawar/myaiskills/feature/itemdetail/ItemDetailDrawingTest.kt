package com.thekalpeshpawar.myaiskills.feature.itemdetail

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import java.io.File
import kotlin.test.Test
import org.jetbrains.skia.EncodedImageFormat

class ItemDetailDrawingTest {
    @Test
    fun `the pane is drawn in each state`() {
        listOf(
            Triple("light", skillPreviewState, false),
            Triple("dark", skillPreviewState, true),
            Triple("long", longPreviewState, false),
            Triple("hook", hookPreviewState, false),
        ).forEach { (name, state, dark) ->
            val scene = ImageComposeScene(width = 1050, height = 1150, density = Density(1.5f)) { ItemDetailPreview(state, dark) }
            val png = scene.use { checkNotNull(it.render().encodeToData(EncodedImageFormat.PNG)) }
            File("build/previews").apply { mkdirs() }.resolve("itemdetail-$name.png").writeBytes(png.bytes)
        }
    }
}

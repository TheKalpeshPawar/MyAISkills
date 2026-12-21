package com.thekalpeshpawar.myaiskills.feature.sources

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import assertk.assertThat
import assertk.assertions.isTrue
import java.io.File
import kotlin.test.Test
import org.jetbrains.skia.EncodedImageFormat

class SourcesDrawingTest {
    @Test
    fun `the screen is drawn in each state`() {
        listOf(
            Triple("light", loadedPreviewState, false),
            Triple("dark", loadedPreviewState, true),
            Triple("empty", emptyPreviewState, false),
        ).forEach { (name, state, dark) ->
            val scene = ImageComposeScene(width = 1650, height = 1320, density = Density(1.5f)) { SourcesPreview(state, dark) }
            val png = scene.use { checkNotNull(it.render().encodeToData(EncodedImageFormat.PNG)) }
            File("build/previews").apply { mkdirs() }.resolve("sources-$name.png").writeBytes(png.bytes)
        }
        assertThat(File("build/previews/sources-dark.png").exists()).isTrue()
    }
}

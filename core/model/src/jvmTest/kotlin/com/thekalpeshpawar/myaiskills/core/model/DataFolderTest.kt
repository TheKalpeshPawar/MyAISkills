package com.thekalpeshpawar.myaiskills.core.model

import assertk.assertThat
import assertk.assertions.isEqualTo
import java.io.File
import kotlin.test.Test

class DataFolderTest {
    private fun folder(style: PathStyle, vararg environment: Pair<String, String>) =
        dataFolder(style, "/home/sam", mapOf(*environment)::get)

    @Test
    fun `each system has its own default folder`() {
        assertThat(folder(PathStyle.LINUX)).isEqualTo(File("/home/sam/.local/share/MyAISkills"))
        assertThat(folder(PathStyle.MACOS))
            .isEqualTo(File("/home/sam/Library/Application Support/MyAISkills"))
        assertThat(folder(PathStyle.WINDOWS)).isEqualTo(File("/home/sam/AppData/Local/MyAISkills"))
    }

    @Test
    fun `a variable moves the folder but a blank one does not`() {
        assertThat(folder(PathStyle.LINUX, "XDG_DATA_HOME" to "/data")).isEqualTo(File("/data/MyAISkills"))
        assertThat(folder(PathStyle.LINUX, "XDG_DATA_HOME" to ""))
            .isEqualTo(File("/home/sam/.local/share/MyAISkills"))
    }
}

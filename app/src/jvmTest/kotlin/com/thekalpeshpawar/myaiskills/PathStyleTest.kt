package com.thekalpeshpawar.myaiskills

import assertk.assertThat
import assertk.assertions.isEqualTo
import com.thekalpeshpawar.myaiskills.core.model.PathStyle
import kotlin.test.Test

class PathStyleTest {
    @Test
    fun `each system gets its own path style`() {
        mapOf(
            "Linux" to PathStyle.LINUX,
            "Mac OS X" to PathStyle.MACOS,
            "Windows 11" to PathStyle.WINDOWS,
        ).forEach { (osName, style) ->
            assertThat(pathStyleOf(osName), name = osName).isEqualTo(style)
        }
    }
}

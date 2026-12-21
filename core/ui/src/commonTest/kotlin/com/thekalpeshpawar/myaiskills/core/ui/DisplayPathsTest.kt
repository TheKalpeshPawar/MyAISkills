package com.thekalpeshpawar.myaiskills.core.ui

import assertk.assertThat
import assertk.assertions.isEqualTo
import kotlin.test.Test

class DisplayPathsTest {
    @Test
    fun `only paths inside the home directory are shortened`() {
        val paths = DisplayPaths("/home/sam/")

        mapOf(
            "/home/sam" to "~",
            "/home/sam/app" to "~/app",
            "/home/samuel/app" to "/home/samuel/app",
            "/srv/home/sam/app" to "/srv/home/sam/app",
        ).forEach { (path, short) -> assertThat(paths.short(path), name = path).isEqualTo(short) }
        assertThat(DisplayPaths("C:\\Users\\Sam").short("C:\\Users\\Sam\\app")).isEqualTo("~\\app")
        assertThat(DisplayPaths("").short("/app")).isEqualTo("/app")
    }

    @Test
    fun `the name is the last part of a path`() {
        val paths = DisplayPaths("/home/sam")

        mapOf("/work/app" to "app", "/work/app/" to "app", "C:\\work\\app" to "app", "/" to "/").forEach { (path, name) ->
            assertThat(paths.name(path), name = path).isEqualTo(name)
        }
    }
}

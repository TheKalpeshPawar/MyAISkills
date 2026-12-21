package com.thekalpeshpawar.myaiskills.core.model

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNotEqualTo
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import assertk.assertions.isTrue
import kotlin.test.Test

class DirectoryPathTest {
    private fun windows(raw: String) = checkNotNull(DirectoryPath.parse(raw, PathStyle.WINDOWS))

    @Test
    fun `a parent contains folders at any depth below it`() {
        assertThat(linuxPath("/work").isAncestorOf(linuxPath("/work/a/b"))).isTrue()
    }

    @Test
    fun `a folder whose name starts the same is not a child`() {
        assertThat(linuxPath("/work/app").isAncestorOf(linuxPath("/work/app2"))).isFalse()
    }

    @Test
    fun `a directory is neither its own parent nor the parent of its parent`() {
        assertThat(linuxPath("/work").isAncestorOf(linuxPath("/work"))).isFalse()
        assertThat(linuxPath("/work/a").isAncestorOf(linuxPath("/work"))).isFalse()
    }

    @Test
    fun `the filesystem root contains every directory`() {
        assertThat(linuxPath("/").isAncestorOf(linuxPath("/work"))).isTrue()
    }

    @Test
    fun `extra slashes do not change the directory`() {
        assertThat(linuxPath("/work//app/")).isEqualTo(linuxPath("/work/app"))
        assertThat(linuxPath("/work//app/").hashCode()).isEqualTo(linuxPath("/work/app").hashCode())
    }

    @Test
    fun `case matters on Linux but not on macOS or Windows`() {
        assertThat(linuxPath("/Work")).isNotEqualTo(linuxPath("/work"))
        assertThat(DirectoryPath.parse("/Work", PathStyle.MACOS))
            .isEqualTo(DirectoryPath.parse("/work", PathStyle.MACOS))
        assertThat(windows("C:\\Work")).isEqualTo(windows("c:/work"))
    }

    @Test
    fun `a backslash is part of a name on Linux`() {
        assertThat(linuxPath("/work").isAncestorOf(linuxPath("/work\\app"))).isFalse()
    }

    @Test
    fun `different drives and shares do not contain each other`() {
        assertThat(windows("C:\\").isAncestorOf(windows("D:\\app"))).isFalse()
        assertThat(windows("\\\\server\\share").isAncestorOf(windows("\\\\server\\share\\app"))).isTrue()
        assertThat(windows("\\\\c:\\app")).isNotEqualTo(windows("c:\\app"))
    }

    @Test
    fun `paths that are not absolute and resolved are rejected`() {
        listOf("", " ", "work", "~/work", "./work", "/work/../other", "/work/.").forEach { raw ->
            assertThat(DirectoryPath.parse(raw, PathStyle.LINUX), name = "raw=\"$raw\"").isNull()
        }
        listOf("C:", "C:work", "\\work", "/work", "\\\\server", "C:\\work\\..").forEach { raw ->
            assertThat(DirectoryPath.parse(raw, PathStyle.WINDOWS), name = "raw=\"$raw\"").isNull()
        }
    }

    @Test
    fun `hidden folders and names with spaces or emoji are accepted`() {
        listOf("/home/.claude", "/my work/👨‍👩‍👧‍👦", "/work/...").forEach { raw ->
            assertThat(DirectoryPath.parse(raw, PathStyle.LINUX), name = "raw=\"$raw\"").isNotNull()
        }
    }
}

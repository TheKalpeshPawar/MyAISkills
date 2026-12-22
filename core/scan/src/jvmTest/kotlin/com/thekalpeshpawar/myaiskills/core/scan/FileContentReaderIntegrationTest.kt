package com.thekalpeshpawar.myaiskills.core.scan

import assertk.assertThat
import assertk.assertions.hasLength
import assertk.assertions.isEqualTo
import assertk.assertions.isTrue
import com.thekalpeshpawar.myaiskills.core.common.Result
import com.thekalpeshpawar.myaiskills.core.model.AgentId
import com.thekalpeshpawar.myaiskills.core.model.ContentFingerprint
import com.thekalpeshpawar.myaiskills.core.model.Item
import com.thekalpeshpawar.myaiskills.core.model.ItemDetails
import com.thekalpeshpawar.myaiskills.core.model.ItemId
import com.thekalpeshpawar.myaiskills.core.model.SourceId
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest

class FileContentReaderIntegrationTest {
    private val root: File = createTempDirectory("content").toFile()
    private val reader = FileContentReader(Dispatchers.IO)

    @AfterTest
    fun tearDown() {
        root.deleteRecursively()
    }

    private fun file(path: String, text: String) = File(root, path).apply { parentFile.mkdirs() }.apply { writeText(text) }

    private fun item(path: String, details: ItemDetails = ItemDetails.Skill) = Item(
        ItemId(path), AgentId("claude"), SourceId.Global, "x", null, File(root, path).path,
        details = details,
        fingerprint = ContentFingerprint("SKILL.md", emptyMap()),
    )

    @Test
    fun `files of folders, single files and hooks are read`() = runTest {
        file("skill/scripts/a.sh", "\uFEFFécho")
        file("command.md", "Go")
        val script = file("bin/done.sh", "beep")
        val hook = item("settings.json", ItemDetails.Hook("Stop", "Bash", "done.sh", script.path))

        assertThat(reader.read(item("skill"), "scripts/a.sh")).isEqualTo(Result.Success(FileText("écho")))
        assertThat(reader.read(item("command.md", ItemDetails.Command), "command.md"))
            .isEqualTo(Result.Success(FileText("Go")))
        assertThat(reader.read(hook, HOOK_ENTRY_FILE))
            .isEqualTo(Result.Success(FileText("Event: Stop\nMatcher: Bash\nCommand: done.sh")))
        assertThat(reader.read(hook, "done.sh")).isEqualTo(Result.Success(FileText("beep")))
    }

    @Test
    fun `files that cannot be shown are explained`() = runTest {
        file("skill/raw.bin", "a\u0000b")
        val locked = file("skill/locked.md", "x")
        val isLocked = locked.setReadable(false)

        assertThat(reader.read(item("skill"), "raw.bin")).isEqualTo(Result.Error(ReadFailure.UNREADABLE))
        assertThat(reader.read(item("skill"), "gone.md")).isEqualTo(Result.Error(ReadFailure.BROKEN_LINK))
        assertThat(reader.read(item("gone"), "SKILL.md")).isEqualTo(Result.Error(ReadFailure.BROKEN_LINK))
        if (isLocked) {
            assertThat(reader.read(item("skill"), "locked.md")).isEqualTo(Result.Error(ReadFailure.NO_PERMISSION))
        }
        locked.setReadable(true)
    }

    @Test
    fun `a very long file is cut`() = runTest {
        file("long.md", "x".repeat(300_000))

        val result = (reader.read(item("long.md"), "long.md") as Result.Success).data

        assertThat(result.text).hasLength(256 * 1024)
        assertThat(result.isCut).isTrue()
    }
}

package com.thekalpeshpawar.myaiskills.core.handover

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.hasLength
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isNotEqualTo
import assertk.assertions.isNull
import com.thekalpeshpawar.myaiskills.core.model.AgentId
import com.thekalpeshpawar.myaiskills.core.model.ContentFingerprint
import com.thekalpeshpawar.myaiskills.core.model.ContentHash
import com.thekalpeshpawar.myaiskills.core.model.Item
import com.thekalpeshpawar.myaiskills.core.model.ItemDetails
import com.thekalpeshpawar.myaiskills.core.model.ItemId
import com.thekalpeshpawar.myaiskills.core.model.SourceId
import com.thekalpeshpawar.myaiskills.core.model.Summary
import java.io.File
import kotlin.test.Test
import kotlin.time.Instant
import kotlinx.serialization.json.Json

class LibraryEntriesTest {
    private fun fingerprint(mainFile: String, vararg files: Pair<String, String>) =
        ContentFingerprint(mainFile, files.associate { (path, hash) -> path to ContentHash(hash) })

    private fun item(path: String, fingerprint: ContentFingerprint, details: ItemDetails = ItemDetails.Skill) = Item(
        id = ItemId(path),
        agent = AgentId("claude"),
        source = SourceId.Global,
        name = "review",
        description = null,
        path = path,
        details = details,
        fingerprint = fingerprint,
    )

    private fun summary(of: ContentFingerprint) =
        Summary(of, "Reviews code.", "Claude Code", model = null, createdAt = Instant.fromEpochMilliseconds(0))

    private val written = fingerprint("SKILL.md", "SKILL.md" to "1", "run.sh" to "2", "old.sh" to "3")

    @Test
    fun `a new item names its main file and a current one nothing`() {
        val skill = item("/home/sam/.claude/skills/review", written)

        val new = skill.toLibraryEntry(lastSummary = null)
        assertThat(new.status).isEqualTo(SummaryStatus.NEW)
        assertThat(new.read).containsExactly(File("/home/sam/.claude/skills/review/SKILL.md").path)
        assertThat(new.summary).isNull()
        assertThat(new.agent).isEqualTo("Claude Code")
        assertThat(new.source).isEqualTo("global")

        val done = skill.toLibraryEntry(summary(written))
        assertThat(done.status).isEqualTo(SummaryStatus.DONE)
        assertThat(done.read).isEmpty()
        assertThat(done.summary).isEqualTo("Reviews code.")
    }

    @Test
    fun `a changed item names its changed and removed files with the last summary`() {
        val now = fingerprint("SKILL.md", "SKILL.md" to "1", "run.sh" to "9", "docs/new.md" to "4")

        val entry = item("/s/review", now).toLibraryEntry(summary(written))

        assertThat(entry.status).isEqualTo(SummaryStatus.CHANGED)
        assertThat(entry.read).containsExactly(File("/s/review/docs/new.md").path, File("/s/review/run.sh").path)
        assertThat(entry.removed).containsExactly("old.sh")
        assertThat(entry.summary).isEqualTo("Reviews code.")
    }

    @Test
    fun `an item that only lost files names its main file`() {
        val now = fingerprint("SKILL.md", "SKILL.md" to "1", "run.sh" to "2")

        assertThat(item("/s/review", now).toLibraryEntry(summary(written)).read).containsExactly(File("/s/review/SKILL.md").path)
    }

    @Test
    fun `an item that is a single file names itself`() {
        val command = item("/c/git/commit.md", fingerprint("commit.md", "commit.md" to "1"), ItemDetails.Command)

        assertThat(command.toLibraryEntry(null).read).containsExactly("/c/git/commit.md")
    }

    @Test
    fun `a hook carries its command and never names the settings file`() {
        val hook = ItemDetails.Hook("Stop", null, "~/notify.sh done", "/home/sam/notify.sh")
        val content = fingerprint("hook", "hook" to "1", "notify.sh" to "2")

        val entry = item("/home/sam/.claude/settings.json", content, hook).toLibraryEntry(null)
        assertThat(entry.hook).isEqualTo(HookEntry("Stop", null, "~/notify.sh done"))
        assertThat(entry.read).containsExactly("/home/sam/notify.sh")

        val bare = item("/home/sam/.claude/settings.json", fingerprint("hook", "hook" to "1"), hook.copy(scriptPath = null))
        assertThat(bare.toLibraryEntry(null).read).isEmpty()
    }

    @Test
    fun `the content key ignores the order of files and notices every change`() {
        val key = written.toContentKey()

        assertThat(key).hasLength(16)
        assertThat(fingerprint("SKILL.md", "run.sh" to "2", "old.sh" to "3", "SKILL.md" to "1").toContentKey()).isEqualTo(key)
        assertThat(fingerprint("SKILL.md", "SKILL.md" to "1", "run.sh" to "2").toContentKey()).isNotEqualTo(key)
        assertThat(fingerprint("run.sh", "SKILL.md" to "1", "run.sh" to "2", "old.sh" to "3").toContentKey()).isNotEqualTo(key)
    }

    @Test
    fun `the examples in the documentation have the real format`() {
        val examples = File("../../docs/handover-format.md").readText().split("```json\n").drop(1).map { it.substringBefore("\n```") }
        val library = Json.decodeFromString<LibraryFile>(examples[0])

        assertThat(library.toJson()).isEqualTo(examples[0])
        val file = readSummaries(examples[1], library.items.map { it.content }.toSet()) as SummariesFile.Read
        assertThat(file.accepted.map { it.content })
            .containsExactly(*library.items.filter { it.status != SummaryStatus.DONE }.map { it.content }.toTypedArray())
        assertThat(file.refused.keys).isEmpty()
    }

    @Test
    fun `the example in the skill has the real format`() {
        val skill = File("../../skills/myaiskills-summarize/SKILL.md").readText()
        val example = skill.substringAfter("```json\n").substringBefore("\n```")

        val file = readSummaries(example, setOf("3f2a90c1d4e5b678")) as SummariesFile.Read
        assertThat(file.accepted.map { it.agent }).containsExactly("Claude Code")
        assertThat(file.refused.keys).isEmpty()
    }
}

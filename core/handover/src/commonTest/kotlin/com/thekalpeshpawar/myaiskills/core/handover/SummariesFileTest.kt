package com.thekalpeshpawar.myaiskills.core.handover

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isInstanceOf
import kotlin.test.Test

class SummariesFileTest {
    private fun read(entries: String, vararg known: String = arrayOf("a", "b")) =
        readSummaries("""{"version":1,"summaries":[$entries]}""", known.toSet())

    private fun entry(content: String, summary: String = "Reviews code.") =
        """{"content":"$content","summary":"$summary","agent":"Claude Code","model":"opus"}"""

    @Test
    fun `valid summaries are kept beside broken and outdated ones`() {
        val file = read(
            listOf(
                entry("a"),
                entry("gone"),
                """{"content":"b","summary":"  ","agent":"Claude Code"}""",
                """{"content":"b","summary":"No agent."}""",
                """{"content":7,"summary":"A number as key.","agent":"x"}""",
                "null",
                entry("b", "x".repeat(MAX_SUMMARY_LENGTH + 1)),
            ).joinToString(","),
        )

        assertThat(file).isEqualTo(
            SummariesFile.Read(
                accepted = listOf(WrittenSummary("a", "Reviews code.", "Claude Code", "opus")),
                refused = mapOf(
                    RefusalReason.OUTDATED to 1,
                    RefusalReason.INCOMPLETE to 4,
                    RefusalReason.TOO_LONG to 1,
                ),
            ),
        )
    }

    @Test
    fun `the last summary of the same content wins and is put on one line`() {
        val file = read(entry("a", "Old.") + "," + entry("a", " Reviews\\n\\tcode 👍. "))

        assertThat(file).isInstanceOf<SummariesFile.Read>()
        assertThat((file as SummariesFile.Read).accepted.map { it.text }).containsExactly("Reviews code 👍.")
        assertThat(file.refused.keys).isEmpty()
    }

    @Test
    fun `the model may be missing and unknown fields are ignored`() {
        val file = read("""{"content":"a","summary":"Reviews.","agent":"OpenCode","model":null,"extra":[1]}""")

        assertThat((file as SummariesFile.Read).accepted)
            .containsExactly(WrittenSummary("a", "Reviews.", "OpenCode", model = null))
    }

    @Test
    fun `a file that is cut off or has another form is unreadable`() {
        val whole = """{"version":1,"summaries":[${entry("a")}]}"""
        listOf("", "[]", "null", "{}", whole.dropLast(5), """{"summaries":[]}""", """{"version":1,"summaries":{}}""", "$whole }")
            .forEach { text ->
                assertThat(readSummaries(text, setOf("a")), name = text).isEqualTo(SummariesFile.Unreadable)
            }
    }

    @Test
    fun `another version is reported and a byte order mark is accepted`() {
        assertThat(readSummaries("""{"version":2,"items":[]}""", emptySet())).isEqualTo(SummariesFile.OtherVersion)
        assertThat(readSummaries("\uFEFF{\"version\":1,\"summaries\":[]}", emptySet()))
            .isEqualTo(SummariesFile.Read(emptyList(), emptyMap()))
    }
}

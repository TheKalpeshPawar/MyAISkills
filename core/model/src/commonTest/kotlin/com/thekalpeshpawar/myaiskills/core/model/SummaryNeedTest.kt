package com.thekalpeshpawar.myaiskills.core.model

import assertk.assertThat
import assertk.assertions.isEqualTo
import kotlin.test.Test

class SummaryNeedTest {
    private val current = fingerprint("SKILL.md" to "1", "run.sh" to "2")

    @Test
    fun `an item without a summary sends its main file only`() {
        assertThat(current.summaryNeed(null)).isEqualTo(SummaryNeed.First("SKILL.md"))
    }

    @Test
    fun `unchanged content sends nothing even when files are listed in another order`() {
        val reordered = fingerprint("run.sh" to "2", "SKILL.md" to "1")

        assertThat(current.summaryNeed(reordered)).isEqualTo(SummaryNeed.None)
    }

    @Test
    fun `an update sends new and changed files but not unchanged ones`() {
        val updated = fingerprint("SKILL.md" to "1", "run.sh" to "9", "new.md" to "3")

        assertThat(updated.summaryNeed(current))
            .isEqualTo(SummaryNeed.Update(setOf("run.sh", "new.md"), emptySet()))
    }

    @Test
    fun `a removed file needs an update without files to send`() {
        assertThat(fingerprint("SKILL.md" to "1").summaryNeed(current))
            .isEqualTo(SummaryNeed.Update(emptySet(), setOf("run.sh")))
    }

    @Test
    fun `a renamed file counts as one new and one removed file`() {
        val renamed = fingerprint("SKILL.md" to "1", "start.sh" to "2")

        assertThat(renamed.summaryNeed(current))
            .isEqualTo(SummaryNeed.Update(setOf("start.sh"), setOf("run.sh")))
    }
}

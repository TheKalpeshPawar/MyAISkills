package com.thekalpeshpawar.myaiskills.core.model

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isTrue
import kotlin.test.Test

class SelectionAndGroupingTest {
    private val app = directory("/work/app")
    private val other = directory("/work/other")

    @Test
    fun `only the source with its own choice stops following the global one`() {
        val selection = AgentSelection(global = setOf(claude)).withChoice(app.id, setOf(openCode))

        assertThat(selection.agentsFor(app.id)).isEqualTo(setOf(openCode))
        assertThat(selection.agentsFor(other.id)).isEqualTo(setOf(claude))
    }

    @Test
    fun `an empty choice switches a source off`() {
        val selection = AgentSelection(global = setOf(claude)).withChoice(SourceId.Global, emptySet())

        assertThat(selection.agentsFor(SourceId.Global)).isEmpty()
        assertThat(selection.followsGlobal(SourceId.Global)).isFalse()
    }

    @Test
    fun `a source that returns to the global choice sees later changes to it`() {
        val selection = AgentSelection(global = setOf(claude))
            .withChoice(app.id, setOf(claude))
            .withGlobalChoice(app.id)
            .copy(global = setOf(openCode))

        assertThat(selection.followsGlobal(app.id)).isTrue()
        assertThat(selection.agentsFor(app.id)).isEqualTo(setOf(openCode))
    }

    @Test
    fun `groups show global first then directories by path and keep empty ones`() {
        val items = listOf(item("o", other), item("g", globalSource))

        val groups = groupBySource(listOf(other, app, globalSource, app), items)

        assertThat(groups.map { it.source }).containsExactly(SourceId.Global, app.id, other.id)
        assertThat(groups.map { it.items.size }).containsExactly(1, 0, 1)
    }

    @Test
    fun `items in a group are ordered by type then name`() {
        val items = listOf(
            item("1", app, name = "a", details = ItemDetails.Command),
            item("2", app, name = "z"),
            item("3", app, name = "b"),
        )

        val group = groupBySource(listOf(app), items).single()

        assertThat(group.items.map { it.id.value }).containsExactly("3", "2", "1")
    }

    @Test
    fun `selecting the home directory does not repeat global folders`() {
        val home = directory("/home/sam")
        val global = DetectedFolder(claude, SourceId.Global, linuxPath("/home/sam/.claude"))
        val repeated = global.copy(source = home.id)
        val own = DetectedFolder(openCode, home.id, linuxPath("/home/sam/.opencode"))

        assertThat(listOf(repeated, global, own).withoutGlobalDuplicates()).containsExactly(global, own)
    }
}

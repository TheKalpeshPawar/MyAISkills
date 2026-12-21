package com.thekalpeshpawar.myaiskills.core.model

import assertk.assertThat
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import kotlin.test.Test

class OverridesTest {
    private val work = directory("/work", repositoryRoot = "/work")
    private val app = directory("/work/app", repositoryRoot = "/work")
    private val sources = listOf(globalSource, work, app)

    private fun agent(
        rule: OverrideRule,
        reach: ParentReach = ParentReach.FILESYSTEM,
        id: AgentId = claude,
    ) = Agent(id, id.value, mapOf(ItemType.SKILL to OverridePolicy(rule, reach)))

    private fun ids(vararg ids: String) = ids.map(::ItemId).toSet()

    @Test
    fun `the nearest item replaces its parents and the global one`() {
        val items = listOf(item("g", globalSource), item("w", work), item("a", app))

        val marks = findOverrides(sources, items, listOf(agent(OverrideRule.NEAREST_WINS)))

        assertThat(marks).isEqualTo(
            mapOf(
                ItemId("a") to OverrideMark(replaces = ids("w", "g")),
                ItemId("w") to OverrideMark(replaces = ids("g"), replacedBy = ids("a")),
                ItemId("g") to OverrideMark(replacedBy = ids("w", "a")),
            ),
        )
    }

    @Test
    fun `a winning global item replaces each directory but directories keep both`() {
        val items = listOf(item("w", work), item("a", app), item("g", globalSource))

        val marks = findOverrides(sources, items, listOf(agent(OverrideRule.GLOBAL_WINS)))

        assertThat(marks).isEqualTo(
            mapOf(
                ItemId("g") to OverrideMark(replaces = ids("w", "a")),
                ItemId("w") to OverrideMark(replacedBy = ids("g")),
                ItemId("a") to OverrideMark(replacedBy = ids("g")),
            ),
        )
    }

    @Test
    fun `a global item that wins first leaves the nearest directory above its parents`() {
        val items = listOf(item("g", globalSource), item("w", work), item("a", app))

        val marks = findOverrides(sources, items, listOf(agent(OverrideRule.GLOBAL_THEN_NEAREST)))

        assertThat(marks).isEqualTo(
            mapOf(
                ItemId("g") to OverrideMark(replaces = ids("w", "a")),
                ItemId("a") to OverrideMark(replaces = ids("w"), replacedBy = ids("g")),
                ItemId("w") to OverrideMark(replacedBy = ids("g", "a")),
            ),
        )
    }

    @Test
    fun `an agent without parent reach compares with global only`() {
        val items = listOf(item("g", globalSource), item("w", work), item("a", app))
        val policy = agent(OverrideRule.NEAREST_WINS, ParentReach.NONE)

        val marks = findOverrides(sources, items, listOf(policy))

        assertThat(marks[ItemId("a")]).isEqualTo(OverrideMark(replaces = ids("g")))
        assertThat(marks[ItemId("w")]).isEqualTo(OverrideMark(replaces = ids("g")))
    }

    @Test
    fun `items that all apply get no marks`() {
        val items = listOf(item("g", globalSource), item("a", app))

        assertThat(findOverrides(sources, items, listOf(agent(OverrideRule.ALL_APPLY)))).isEmpty()
    }

    @Test
    fun `an agent or type without a policy gets no marks`() {
        val hook = ItemDetails.Hook("Stop", null, "run", null)
        val items = listOf(
            item("g", globalSource, details = hook),
            item("a", app, details = hook),
            item("g2", globalSource, agent = openCode),
            item("a2", app, agent = openCode),
        )

        assertThat(findOverrides(sources, items, listOf(agent(OverrideRule.NEAREST_WINS)))).isEmpty()
    }

    @Test
    fun `sibling directories do not replace each other`() {
        val other = directory("/work/app2", repositoryRoot = "/work")
        val items = listOf(item("a", app), item("b", other))

        val marks = findOverrides(listOf(app, other), items, listOf(agent(OverrideRule.NEAREST_WINS)))

        assertThat(marks).isEmpty()
    }

    @Test
    fun `repository reach includes the root and stops above it`() {
        val home = directory("/")
        val items = listOf(item("h", home), item("w", work), item("a", app))
        val policy = agent(OverrideRule.NEAREST_WINS, ParentReach.REPOSITORY)

        val marks = findOverrides(listOf(home, work, app), items, listOf(policy))

        assertThat(marks[ItemId("a")]).isEqualTo(OverrideMark(replaces = ids("w")))
        assertThat(marks[ItemId("h")]).isNull()
    }

    @Test
    fun `repository reach without a repository compares with global only`() {
        val parent = directory("/notes")
        val child = directory("/notes/ai")
        val items = listOf(item("g", globalSource), item("p", parent), item("c", child))
        val policy = agent(OverrideRule.NEAREST_WINS, ParentReach.REPOSITORY)

        val marks = findOverrides(listOf(globalSource, parent, child), items, listOf(policy))

        assertThat(marks[ItemId("c")]).isEqualTo(OverrideMark(replaces = ids("g")))
        assertThat(marks[ItemId("p")]).isEqualTo(OverrideMark(replaces = ids("g")))
    }

    @Test
    fun `name, type and agent must all match`() {
        val command = agent(OverrideRule.NEAREST_WINS).copy(
            overridePolicies = ItemType.entries.associateWith { OverridePolicy(OverrideRule.NEAREST_WINS) },
        )
        val items = listOf(
            item("g", globalSource),
            item("case", app, name = "Review"),
            item("type", app, details = ItemDetails.Command),
            item("agent", app, agent = openCode),
        )

        assertThat(findOverrides(sources, items, listOf(command, command.copy(id = openCode)))).isEmpty()
    }

    @Test
    fun `items inside plugins neither replace nor get replaced`() {
        val items = listOf(item("g", globalSource, plugin = "tools"), item("a", app))

        assertThat(findOverrides(sources, items, listOf(agent(OverrideRule.NEAREST_WINS)))).isEmpty()
    }

    @Test
    fun `items of a source that is no longer selected are ignored`() {
        val items = listOf(item("g", globalSource), item("a", app))
        val policies = listOf(agent(OverrideRule.NEAREST_WINS))

        assertThat(findOverrides(listOf(globalSource), items, policies)).isEmpty()
        assertThat(findOverrides(listOf(app), items, policies)).isEmpty()
    }
}

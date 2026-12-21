package com.thekalpeshpawar.myaiskills.core.model

/** What an agent does with items of one type that share a name. */
enum class OverrideRule {
    /** Every item stays in use. */
    ALL_APPLY,

    /** The global item replaces the one in a directory. Directories do not replace each other. */
    GLOBAL_WINS,

    /** The item nearest to the working directory replaces those above it and the global one. */
    NEAREST_WINS,

    /** The global item replaces every other one. Without it, the nearest item replaces those above it. */
    GLOBAL_THEN_NEAREST,
}

/** How far above a directory an agent looks for more items. */
enum class ParentReach { NONE, REPOSITORY, FILESYSTEM }

/** The override behaviour of one agent for one item type. */
data class OverridePolicy(
    val rule: OverrideRule,
    val parentReach: ParentReach = ParentReach.REPOSITORY,
)

/**
 * How an item relates to others with the same name.
 *
 * @property replaces The items that this one replaces.
 * @property replacedBy The items that replace this one in their own directory.
 */
data class OverrideMark(
    val replaces: Set<ItemId> = emptySet(),
    val replacedBy: Set<ItemId> = emptySet(),
)

/** Returns a mark for every item that replaces another item or is replaced by one. */
fun findOverrides(
    sources: List<Source>,
    items: List<Item>,
    agents: List<Agent>,
): Map<ItemId, OverrideMark> {
    val sourcesById = sources.associateBy { it.id }
    val policies = agents.associate { it.id to it.overridePolicies }
    val replaces = mutableMapOf<ItemId, MutableSet<ItemId>>()
    val replacedBy = mutableMapOf<ItemId, MutableSet<ItemId>>()

    items
        .filter { it.plugin == null }
        .groupBy { Triple(it.agent, it.type, it.name) }
        .forEach { (key, sameName) ->
            val policy = policies[key.first]?.get(key.second) ?: return@forEach
            for (winner in sameName) {
                for (loser in sameName) {
                    val winnerSource = sourcesById[winner.source] ?: continue
                    if (loser.source in sourcesById && policy.replaces(winnerSource, loser.source)) {
                        replaces.getOrPut(winner.id) { mutableSetOf() } += loser.id
                        replacedBy.getOrPut(loser.id) { mutableSetOf() } += winner.id
                    }
                }
            }
        }

    return (replaces.keys + replacedBy.keys).associateWith { id ->
        OverrideMark(replaces[id].orEmpty(), replacedBy[id].orEmpty())
    }
}

private fun OverridePolicy.replaces(winner: Source, loser: SourceId): Boolean = when (rule) {
    OverrideRule.ALL_APPLY -> false
    OverrideRule.GLOBAL_WINS -> globalReplaces(winner, loser)
    OverrideRule.NEAREST_WINS ->
        (winner.id is SourceId.Directory && loser == SourceId.Global) || nearerReplaces(winner, loser)
    OverrideRule.GLOBAL_THEN_NEAREST -> globalReplaces(winner, loser) || nearerReplaces(winner, loser)
}

private fun globalReplaces(winner: Source, loser: SourceId): Boolean =
    winner.id == SourceId.Global && loser is SourceId.Directory

private fun OverridePolicy.nearerReplaces(winner: Source, loser: SourceId): Boolean {
    val nearer = winner.id as? SourceId.Directory ?: return false
    val parent = loser as? SourceId.Directory ?: return false
    return parent.path.isAncestorOf(nearer.path) && reaches(winner.repositoryRoot, parent.path)
}

private fun OverridePolicy.reaches(repositoryRoot: DirectoryPath?, parent: DirectoryPath): Boolean =
    when (parentReach) {
        ParentReach.NONE -> false
        ParentReach.FILESYSTEM -> true
        ParentReach.REPOSITORY ->
            repositoryRoot != null && (repositoryRoot == parent || repositoryRoot.isAncestorOf(parent))
    }

package com.thekalpeshpawar.myaiskills.core.model

/**
 * The agents that the user chose to sync.
 *
 * @property global The agents used by every source without its own choice.
 * @property perSource The sources with their own choice. An empty set switches a source off.
 */
data class AgentSelection(
    val global: Set<AgentId> = emptySet(),
    val perSource: Map<SourceId, Set<AgentId>> = emptyMap(),
) {
    fun agentsFor(source: SourceId): Set<AgentId> = perSource[source] ?: global

    fun followsGlobal(source: SourceId): Boolean = source !in perSource

    fun withChoice(source: SourceId, agents: Set<AgentId>): AgentSelection =
        copy(perSource = perSource + (source to agents))

    fun withGlobalChoice(source: SourceId): AgentSelection =
        copy(perSource = perSource - source)
}

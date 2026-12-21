package com.thekalpeshpawar.myaiskills.core.model

import kotlin.jvm.JvmInline

/**
 * Identifies an AI agent.
 *
 * @property value A stable lowercase key, for example `claude`.
 */
@JvmInline
value class AgentId(val value: String)

/**
 * An AI agent from the catalogue.
 *
 * @property name The name shown to the user, for example `Claude Code`.
 * @property overridePolicies How items that share a name behave, for each item type.
 */
data class Agent(
    val id: AgentId,
    val name: String,
    val overridePolicies: Map<ItemType, OverridePolicy> = emptyMap(),
)

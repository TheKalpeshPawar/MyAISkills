package com.thekalpeshpawar.myaiskills.core.model

/** Identifies a place that items come from. */
sealed interface SourceId {
    /** The known global locations of all agents. */
    data object Global : SourceId

    /** A directory that the user selected. */
    data class Directory(val path: DirectoryPath) : SourceId
}

/**
 * A place that is scanned for agent folders.
 *
 * @property repositoryRoot The root of the Git repository that holds the directory, or null.
 */
data class Source(
    val id: SourceId,
    val repositoryRoot: DirectoryPath? = null,
)

/**
 * An agent's configuration folder that was found in a source.
 *
 * @property path The folder itself, for example `/home/sam/app/.claude`.
 */
data class DetectedFolder(
    val agent: AgentId,
    val source: SourceId,
    val path: DirectoryPath,
)

/** Keeps a folder only in the Global source when a selected directory also contains it. */
fun List<DetectedFolder>.withoutGlobalDuplicates(): List<DetectedFolder> {
    val globalPaths = filter { it.source == SourceId.Global }.map { it.path }.toSet()
    return filter { it.source == SourceId.Global || it.path !in globalPaths }
}

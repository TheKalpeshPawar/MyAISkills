package com.thekalpeshpawar.myaiskills.core.sync

import com.thekalpeshpawar.myaiskills.core.common.DataError
import com.thekalpeshpawar.myaiskills.core.common.Result
import com.thekalpeshpawar.myaiskills.core.data.ItemLocalDataSource
import com.thekalpeshpawar.myaiskills.core.data.SourceLocalDataSource
import com.thekalpeshpawar.myaiskills.core.model.AgentSelection
import com.thekalpeshpawar.myaiskills.core.model.DetectedFolder
import com.thekalpeshpawar.myaiskills.core.model.Item
import com.thekalpeshpawar.myaiskills.core.model.ItemId
import com.thekalpeshpawar.myaiskills.core.model.SourceId
import com.thekalpeshpawar.myaiskills.core.scan.AgentDetector
import com.thekalpeshpawar.myaiskills.core.scan.DirectoryError
import com.thekalpeshpawar.myaiskills.core.scan.ItemReader
import com.thekalpeshpawar.myaiskills.core.scan.ReadFailure
import com.thekalpeshpawar.myaiskills.core.scan.ReadProblem
import com.thekalpeshpawar.myaiskills.core.scan.ReadResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * A running scan.
 *
 * @property current The source that is being read.
 * @property finished How many sources are done, out of [total].
 */
data class ScanProgress(
    val current: SourceId,
    val finished: Int,
    val total: Int,
)

/** Why a source kept its earlier items. */
sealed interface SourceFailure {
    data class Directory(val error: DirectoryError) : SourceFailure

    data class Storage(val error: DataError.Local) : SourceFailure
}

/**
 * What a scan changed in one source.
 *
 * @property problems Files that could not be read.
 * @property failure Why nothing was changed, or null when the scan worked.
 */
data class SourceReport(
    val source: SourceId,
    val added: Set<ItemId> = emptySet(),
    val changed: Set<ItemId> = emptySet(),
    val removed: Set<ItemId> = emptySet(),
    val problems: List<ReadProblem> = emptyList(),
    val failure: SourceFailure? = null,
)

/** Reads the selected agents of the sources and saves what was found. */
class SyncEngine internal constructor(
    private val detector: AgentDetector,
    private val reader: ItemReader,
    private val sources: SourceLocalDataSource,
    private val items: ItemLocalDataSource,
) {
    private val mutex = Mutex()
    private val mutableProgress = MutableStateFlow<ScanProgress?>(null)

    /** The running scan, or null when there is none. */
    val progress: StateFlow<ScanProgress?> = mutableProgress.asStateFlow()

    /** Scans one source, or all of them when [only] is null. Scans never run at the same time. */
    suspend fun scan(only: SourceId? = null): List<SourceReport> = scanAll { only == null || it == only }

    /** Scans several sources. */
    suspend fun scan(only: Set<SourceId>): List<SourceReport> = scanAll { it in only }

    private suspend fun scanAll(isChosen: (SourceId) -> Boolean): List<SourceReport> = mutex.withLock {
        try {
            val chosen = sources.sources.first().map { it.id }.filter(isChosen)
            val selection = sources.selection.first()
            chosen.mapIndexed { index, source ->
                mutableProgress.value = ScanProgress(source, finished = index, total = chosen.size)
                scan(source, selection)
            }
        } finally {
            mutableProgress.value = null
        }
    }

    private suspend fun scan(source: SourceId, selection: AgentSelection): SourceReport {
        val folders = when (val result = detect(source)) {
            is Result.Error -> return SourceReport(source, failure = SourceFailure.Directory(result.error))
            is Result.Success -> result.data.filter { it.agent in selection.agentsFor(source) }
        }
        val found = folders.fold(ReadResult()) { result, folder -> result + reader.read(folder) }
        val before = items.items.first().filter { it.source == source }
        val after = found.items.distinctBy { it.id }
        val all = after + before.hiddenBy(found.problems, after)

        val wasRemoved = sources.sources.first().none { it.id == source }
        if (wasRemoved) return SourceReport(source)
        return when (val saved = items.replaceItems(source, all)) {
            is Result.Error -> SourceReport(
                source = source,
                problems = found.problems,
                failure = SourceFailure.Storage(saved.error),
            )
            is Result.Success -> compare(source, before, all, found.problems)
        }
    }

    private suspend fun detect(source: SourceId): Result<List<DetectedFolder>, DirectoryError> = when (source) {
        SourceId.Global -> Result.Success(detector.detectGlobal())
        is SourceId.Directory -> detector.detect(source.path)
    }

    private fun compare(
        source: SourceId,
        before: List<Item>,
        after: List<Item>,
        problems: List<ReadProblem>,
    ): SourceReport {
        val earlier = before.associateBy { it.id }
        val current = after.associateBy { it.id }
        return SourceReport(
            source = source,
            added = current.keys - earlier.keys,
            changed = current.filter { (id, item) ->
                id in earlier && earlier.getValue(id).fingerprint != item.fingerprint
            }.keys,
            removed = earlier.keys - current.keys,
            problems = problems,
        )
    }
}

/** Returns the earlier items that were not found again because their file or folder cannot be read. */
private fun List<Item>.hiddenBy(problems: List<ReadProblem>, found: List<Item>): List<Item> {
    val foundIds = found.map { it.id }.toSet()
    val unreadable = problems.filter { it.failure != ReadFailure.BROKEN_LINK }.map { it.path }
    return filter { item ->
        item.id !in foundIds && unreadable.any { path ->
            item.path == path || item.path.startsWith("$path/") || item.path.startsWith("$path\\")
        }
    }
}

package com.thekalpeshpawar.myaiskills.core.handover

import com.thekalpeshpawar.myaiskills.core.common.DataError
import com.thekalpeshpawar.myaiskills.core.common.Result
import com.thekalpeshpawar.myaiskills.core.data.ItemLocalDataSource
import com.thekalpeshpawar.myaiskills.core.data.SummaryLocalDataSource
import com.thekalpeshpawar.myaiskills.core.model.Item
import com.thekalpeshpawar.myaiskills.core.model.Summary
import com.thekalpeshpawar.myaiskills.core.sync.SyncRunner
import java.io.IOException
import java.nio.file.AccessDeniedException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch

private const val MAX_FILE_BYTES = 10L * 1024 * 1024

/**
 * Saves the summaries that an AI agent writes to `summaries.json`.
 *
 * @param scope Where the file is read. It must use a dispatcher for blocking work.
 * @param interval How often the app looks for a change. The file is read when it stayed the same for this time.
 */
class SummaryImporter internal constructor(
    private val items: ItemLocalDataSource,
    private val summaries: SummaryLocalDataSource,
    private val runner: SyncRunner,
    private val files: HandoverFiles,
    private val scope: CoroutineScope,
    private val interval: Duration = 2.seconds,
) {
    /** What shows that a file has changed. */
    private data class Stamp(val modifiedAt: Long, val length: Long)

    private val mutableReport = MutableStateFlow<ImportReport?>(null)

    /** The latest report, or null while there is no file. */
    val report: StateFlow<ImportReport?> = mutableReport.asStateFlow()

    /** Imports the file now, after every sync, and whenever the file or the items change. */
    fun start() {
        scope.launch {
            combine(settledStamps(), items.items, runner.state) { stamp, all, sync -> Triple(stamp, all, sync.isRunning) }
                .distinctUntilChanged()
                .conflate()
                .collect { (stamp, all, isSyncing) ->
                    if (!isSyncing) mutableReport.value = stamp?.let { import(it, all) }
                }
        }
    }

    /** Emits the stamp of the file once it has settled, or null when there is no file. */
    private fun settledStamps(): Flow<Stamp?> = flow {
        var last = stampOfFile()
        if (last == null) emit(null)
        while (true) {
            delay(interval)
            val current = stampOfFile()
            if (current == last) emit(current)
            last = current
        }
    }.distinctUntilChanged()

    private fun stampOfFile(): Stamp? =
        files.summaries.takeIf { it.isFile }?.let { Stamp(it.lastModified(), it.length()) }

    private suspend fun import(stamp: Stamp, all: List<Item>): ImportReport {
        if (stamp.length > MAX_FILE_BYTES) return ImportReport(problem = ImportProblem.Unreadable)
        val text = try {
            files.summaries.readText()
        } catch (_: AccessDeniedException) {
            return ImportReport(problem = ImportProblem.NoPermission)
        } catch (_: IOException) {
            val problem = if (files.summaries.canRead()) ImportProblem.Unreadable else ImportProblem.NoPermission
            return ImportReport(problem = problem)
        }
        val byContent = all.groupBy { it.fingerprint.toContentKey() }
        return when (val file = readSummaries(text, byContent.keys)) {
            SummariesFile.Unreadable -> ImportReport(problem = ImportProblem.Unreadable)
            SummariesFile.OtherVersion -> ImportReport(problem = ImportProblem.OtherVersion)
            is SummariesFile.Read -> save(file, byContent, Instant.fromEpochMilliseconds(stamp.modifiedAt))
        }
    }

    private suspend fun save(file: SummariesFile.Read, byContent: Map<String, List<Item>>, writtenAt: Instant): ImportReport {
        var imported = 0
        file.accepted.forEach { written ->
            val same = byContent.getValue(written.content)
            val summary = Summary(same.first().fingerprint, written.text, written.agent, written.model, writtenAt)
            val outdated = same.filterNot { item -> hasSummary(item, summary) }
            outdated.forEach { item ->
                val saved = summaries.saveSummary(item.id, summary)
                if (saved is Result.Error) return ImportReport(imported, file.refused, ImportProblem.Storage(saved.error))
            }
            if (outdated.isNotEmpty()) imported++
        }
        return ImportReport(imported, file.refused)
    }

    /** Whether the item already has this summary, no matter when it was written. */
    private suspend fun hasSummary(item: Item, summary: Summary): Boolean {
        val last = (summaries.getLastSummary(item.id) as? Result.Success)?.data ?: return false
        return last.copy(createdAt = summary.createdAt) == summary
    }
}

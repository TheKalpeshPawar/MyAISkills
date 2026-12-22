package com.thekalpeshpawar.myaiskills.core.handover

import com.thekalpeshpawar.myaiskills.core.common.DataError
import com.thekalpeshpawar.myaiskills.core.common.Result
import com.thekalpeshpawar.myaiskills.core.data.SummaryLocalDataSource
import com.thekalpeshpawar.myaiskills.core.model.Item
import com.thekalpeshpawar.myaiskills.core.model.Summary
import com.thekalpeshpawar.myaiskills.core.sync.Library
import com.thekalpeshpawar.myaiskills.core.sync.LibraryObserver
import com.thekalpeshpawar.myaiskills.core.sync.SyncRunner
import java.io.File
import java.io.IOException
import java.nio.file.AccessDeniedException
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

private const val MOVE_RETRIES = 5
private val MOVE_RETRY_DELAY = 200.milliseconds

/**
 * Keeps `library.json` equal to the saved library.
 *
 * @param scope Where files are written. It must use a dispatcher for blocking work.
 */
class LibraryExporter internal constructor(
    private val library: LibraryObserver,
    private val summaries: SummaryLocalDataSource,
    private val runner: SyncRunner,
    private val files: HandoverFiles,
    private val scope: CoroutineScope,
) {
    private val mutableProblem = MutableStateFlow<DataError.Local?>(null)

    /** Why the file could not be written the last time, or null when it was. */
    val problem: StateFlow<DataError.Local?> = mutableProblem.asStateFlow()

    /** Writes the file now, after every sync, and after every change of the library or its summaries. */
    fun start() {
        scope.launch {
            combine(library.library, summaries.summaries, runner.state) { library, written, sync ->
                if (sync.isRunning) null else library to written
            }.collectLatest { saved ->
                if (saved != null) mutableProblem.value = write(saved.first, saved.second)
            }
        }
    }

    private suspend fun write(library: Library, written: List<Summary>): DataError.Local? {
        val byContent = written.associateBy { it.fingerprint }
        val entries = library.groups.flatMap { it.items }.map { item ->
            item.toLibraryEntry(byContent[item.fingerprint] ?: lastSummaryOf(item))
        }
        return files.library.replaceWith(LibraryFile(entries).toJson())
    }

    private suspend fun lastSummaryOf(item: Item): Summary? =
        (summaries.getLastSummary(item.id) as? Result.Success)?.data
}

/** Replaces a file in one step, so that nobody reads half of it. Returns why it failed, or null. */
private suspend fun File.replaceWith(text: String): DataError.Local? {
    val draft = File(parentFile, "$name.tmp")
    return try {
        Files.createDirectories(parentFile.toPath())
        draft.writeText(text)
        draft.moveTo(this)
        null
    } catch (_: AccessDeniedException) {
        DataError.Local.NO_PERMISSION
    } catch (_: IOException) {
        if (parentFile.exists() && parentFile.usableSpace == 0L) DataError.Local.DISK_FULL else DataError.Local.UNKNOWN
    }
}

/** Moves this file over [target]. It tries again for a moment while another program has the target open. */
private suspend fun File.moveTo(target: File) {
    repeat(MOVE_RETRIES) {
        try {
            return moveOnceTo(target)
        } catch (_: AccessDeniedException) {
            delay(MOVE_RETRY_DELAY)
        }
    }
    moveOnceTo(target)
}

private fun File.moveOnceTo(target: File) {
    try {
        Files.move(toPath(), target.toPath(), ATOMIC_MOVE)
    } catch (_: AtomicMoveNotSupportedException) {
        Files.move(toPath(), target.toPath(), REPLACE_EXISTING)
    }
}

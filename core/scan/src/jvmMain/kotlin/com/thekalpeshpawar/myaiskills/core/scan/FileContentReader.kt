package com.thekalpeshpawar.myaiskills.core.scan

import com.thekalpeshpawar.myaiskills.core.common.Result
import com.thekalpeshpawar.myaiskills.core.model.Item
import com.thekalpeshpawar.myaiskills.core.model.ItemDetails
import java.io.IOException
import java.nio.file.AccessDeniedException
import java.nio.file.NoSuchFileException
import java.nio.file.Path
import kotlin.io.path.Path
import kotlin.io.path.fileSize
import kotlin.io.path.inputStream
import kotlin.io.path.isDirectory
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

private const val MAX_BYTES = 256 * 1024

/** Reads up to 256 KB of a file from the disk. */
internal class FileContentReader(private val ioDispatcher: CoroutineDispatcher) : ItemContentReader {
    override suspend fun read(item: Item, file: String): Result<FileText, ReadFailure> {
        val hook = item.details as? ItemDetails.Hook
        if (hook != null && file == HOOK_ENTRY_FILE) return Result.Success(FileText(hook.asText()))
        return withContext(ioDispatcher) {
            val root = Path(item.path)
            when {
                hook != null -> readText(hook.scriptPath?.let(::Path))
                root.isDirectory() -> readText(root.resolve(file))
                else -> readText(root)
            }
        }
    }

    private fun readText(path: Path?): Result<FileText, ReadFailure> = try {
        if (path == null) throw NoSuchFileException("")
        val bytes = path.inputStream().use { it.readNBytes(MAX_BYTES) }
        when {
            bytes.contains(0) -> Result.Error(ReadFailure.UNREADABLE)
            else -> Result.Success(FileText(bytes.decodeToString().removePrefix("\uFEFF"), path.fileSize() > MAX_BYTES))
        }
    } catch (_: NoSuchFileException) {
        Result.Error(ReadFailure.BROKEN_LINK)
    } catch (_: AccessDeniedException) {
        Result.Error(ReadFailure.NO_PERMISSION)
    } catch (_: IOException) {
        Result.Error(ReadFailure.UNREADABLE)
    }

    private fun ItemDetails.Hook.asText(): String =
        listOfNotNull("Event: $event", matcher?.let { "Matcher: $it" }, "Command: $command").joinToString("\n")
}

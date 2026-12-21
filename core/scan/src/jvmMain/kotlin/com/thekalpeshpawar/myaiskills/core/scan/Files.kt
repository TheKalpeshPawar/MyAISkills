package com.thekalpeshpawar.myaiskills.core.scan

import com.thekalpeshpawar.myaiskills.core.model.ContentHash
import com.thekalpeshpawar.myaiskills.core.model.DetectedFolder
import java.io.IOException
import java.nio.file.AccessDeniedException
import java.nio.file.NoSuchFileException
import java.nio.file.Path
import java.security.MessageDigest
import kotlin.io.path.Path
import kotlin.io.path.exists
import kotlin.io.path.inputStream
import kotlin.io.path.isDirectory
import kotlin.io.path.isRegularFile
import kotlin.io.path.isSymbolicLink
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name
import kotlin.io.path.pathString

private const val HEADER_BYTES = 256 * 1024
private const val MAX_DEPTH = 12

private val ignoredNames = setOf(".git", ".in_use", ".DS_Store", "Thumbs.db", "node_modules", "__pycache__")

/** Collects problems while a location is read. */
internal class ProblemLog {
    private val problems = mutableListOf<ReadProblem>()

    fun toList(): List<ReadProblem> = problems.toList()

    fun add(path: Path, failure: ReadFailure) {
        problems += ReadProblem(path.pathString, failure)
    }

    /** Runs [block], or logs why it failed and returns null. */
    fun <T> attempt(path: Path, block: () -> T): T? = try {
        block()
    } catch (_: AccessDeniedException) {
        null.also { add(path, ReadFailure.NO_PERMISSION) }
    } catch (_: NoSuchFileException) {
        null.also { add(path, ReadFailure.BROKEN_LINK) }
    } catch (_: IOException) {
        null.also { add(path, ReadFailure.UNREADABLE) }
    }
}

/** Returns the entries of a folder by name, without clutter. Broken links are logged. */
internal fun Path.entries(log: ProblemLog): List<Path> =
    log.attempt(this) { listDirectoryEntries() }.orEmpty()
        .filter { it.name !in ignoredNames }
        .filter { entry ->
            val isBroken = entry.isSymbolicLink() && !entry.exists()
            if (isBroken) log.add(entry, ReadFailure.BROKEN_LINK)
            !isBroken
        }
        .sortedBy { it.name }

/** Returns all files below a folder. Links are followed, and each folder is visited once. */
internal fun Path.filesBelow(log: ProblemLog): List<Path> {
    val visited = mutableSetOf<Path>()
    fun visit(folder: Path, depth: Int): List<Path> {
        val real = log.attempt(folder) { folder.toRealPath() } ?: return emptyList()
        if (depth > MAX_DEPTH || !visited.add(real)) return emptyList()
        return folder.entries(log).flatMap { entry ->
            when {
                entry.isDirectory() -> visit(entry, depth + 1)
                entry.isRegularFile() -> listOf(entry)
                else -> emptyList()
            }
        }
    }
    return visit(this, depth = 0)
}

/** Returns the start of a file as text, which is enough for its header. */
internal fun Path.readStart(): String =
    inputStream().use { it.readNBytes(HEADER_BYTES) }.decodeToString()

internal fun Path.sha256(): ContentHash {
    val digest = MessageDigest.getInstance("SHA-256")
    inputStream().use { input ->
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            digest.update(buffer, 0, count)
        }
    }
    return ContentHash(digest.digest().toHexString())
}

/** Returns a path relative to [base] with `/` between its names. */
internal fun Path.namesFrom(base: Path): String = base.relativize(this).joinToString("/") { it.name }

/** Returns where an item of this folder really is, or null when no link leads to it. */
internal fun DetectedFolder.originalOf(item: Path): String? {
    val folder = Path(path.value)
    val expected = (folder.parent ?: folder).toRealPath()
        .resolve((folder.parent ?: folder).relativize(item))
    return item.toRealPath().takeIf { it != expected }?.pathString
}

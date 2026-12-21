package com.thekalpeshpawar.myaiskills.core.scan

import com.thekalpeshpawar.myaiskills.core.catalogue.AgentFolder
import com.thekalpeshpawar.myaiskills.core.catalogue.CatalogueEntry
import com.thekalpeshpawar.myaiskills.core.common.Result
import com.thekalpeshpawar.myaiskills.core.model.DetectedFolder
import com.thekalpeshpawar.myaiskills.core.model.DirectoryPath
import com.thekalpeshpawar.myaiskills.core.model.PathStyle
import com.thekalpeshpawar.myaiskills.core.model.SourceId
import com.thekalpeshpawar.myaiskills.core.model.withoutGlobalDuplicates
import java.io.IOException
import java.nio.file.InvalidPathException
import java.nio.file.Path
import kotlin.io.path.Path
import kotlin.io.path.exists
import kotlin.io.path.isDirectory
import kotlin.io.path.isExecutable
import kotlin.io.path.isReadable
import kotlin.io.path.name
import kotlin.io.path.pathString
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/** Looks for the folders of the [catalogue] on the local disk. */
internal class FileSystemAgentDetector(
    private val catalogue: List<CatalogueEntry>,
    private val style: PathStyle,
    private val home: String,
    private val environment: (String) -> String?,
    private val ioDispatcher: CoroutineDispatcher,
) : AgentDetector {
    private val projectFolderNames = catalogue.mapNotNull { it.projectFolder?.path }.toSet()

    override suspend fun resolve(path: String): Result<PickedDirectory, DirectoryError> =
        withContext(ioDispatcher) {
            val picked = toPath(path) ?: return@withContext Result.Error(DirectoryError.NOT_FOUND)
            picked.problem()?.let { return@withContext Result.Error(it) }

            val parent = picked.toAbsolutePath().normalize()
                .takeIf { it.name in projectFolderNames }?.parent
            val directory = try {
                (parent ?: picked).toRealPath()
            } catch (_: IOException) {
                return@withContext Result.Error(DirectoryError.NO_PERMISSION)
            }
            val resolved = directory.toDirectoryPath()
                ?: return@withContext Result.Error(DirectoryError.NOT_FOUND)
            Result.Success(PickedDirectory(resolved, directory.repositoryRoot()))
        }

    override suspend fun detectGlobal(): List<DetectedFolder> = withContext(ioDispatcher) {
        catalogue.mapNotNull { entry ->
            entry.globalFolder?.let { folder ->
                folder.detectIn(folder.globalPath(), entry, SourceId.Global)
            }
        }
    }

    override suspend fun detect(
        directory: DirectoryPath,
    ): Result<List<DetectedFolder>, DirectoryError> {
        val global = detectGlobal()
        return withContext(ioDispatcher) {
            val root = Path(directory.value)
            root.problem()?.let { return@withContext Result.Error(it) }
            val source = SourceId.Directory(directory)
            val found = catalogue.mapNotNull { entry ->
                entry.projectFolder?.let { it.detectIn(root.resolve(it.path), entry, source) }
            }
            Result.Success((global + found).withoutGlobalDuplicates().filter { it.source == source })
        }
    }

    private fun AgentFolder.globalPath(): Path =
        variable?.let(environment)?.let(::toPath)?.takeIf { it.isAbsolute } ?: Path(home).resolve(path)

    private fun AgentFolder.detectIn(folder: Path, entry: CatalogueEntry, source: SourceId): DetectedFolder? {
        if (!folder.isDirectory() || locations.none { folder.resolve(it.path).exists() }) return null
        return folder.toDirectoryPath()?.let { DetectedFolder(entry.agent.id, source, it) }
    }

    private fun Path.toDirectoryPath(): DirectoryPath? = DirectoryPath.parse(pathString, style)

    private fun Path.repositoryRoot(): DirectoryPath? =
        generateSequence(this) { it.parent }.firstOrNull { it.resolve(".git").exists() }?.toDirectoryPath()

    private fun Path.problem(): DirectoryError? = when {
        !exists() -> DirectoryError.NOT_FOUND
        !isDirectory() -> DirectoryError.NOT_A_DIRECTORY
        !isReadable() || !isExecutable() -> DirectoryError.NO_PERMISSION
        else -> null
    }

    private fun toPath(raw: String): Path? = try {
        raw.takeIf { it.isNotBlank() }?.let(::Path)
    } catch (_: InvalidPathException) {
        null
    }
}

package com.thekalpeshpawar.myaiskills.core.scan

import com.thekalpeshpawar.myaiskills.core.common.Error
import com.thekalpeshpawar.myaiskills.core.common.Result
import com.thekalpeshpawar.myaiskills.core.model.DetectedFolder
import com.thekalpeshpawar.myaiskills.core.model.DirectoryPath

/** Why a directory cannot be used. */
enum class DirectoryError : Error { NOT_FOUND, NOT_A_DIRECTORY, NO_PERMISSION }

/**
 * A directory that the user picked, ready to be added as a source.
 *
 * @property repositoryRoot The root of the Git repository that holds the directory, or null.
 */
data class PickedDirectory(
    val path: DirectoryPath,
    val repositoryRoot: DirectoryPath?,
)

/** Finds the folders where agents keep their items. */
interface AgentDetector {
    /**
     * Prepares the picked [path] for use as a source. Links are followed, and an agent's own folder,
     * such as `.claude`, is replaced by the directory that holds it.
     */
    suspend fun resolve(path: String): Result<PickedDirectory, DirectoryError>

    /** Returns the agent folders in the home directory. */
    suspend fun detectGlobal(): List<DetectedFolder>

    /** Returns the agent folders directly inside [directory], without those that are global. */
    suspend fun detect(directory: DirectoryPath): Result<List<DetectedFolder>, DirectoryError>
}

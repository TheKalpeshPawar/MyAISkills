package com.thekalpeshpawar.myaiskills.core.scan

import com.thekalpeshpawar.myaiskills.core.catalogue.CatalogueEntry
import com.thekalpeshpawar.myaiskills.core.model.DetectedFolder
import com.thekalpeshpawar.myaiskills.core.model.SourceId
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/** Reads every location that the [catalogue] lists for a folder, with the reader for its format. */
internal class CatalogueItemReader(
    private val catalogue: List<CatalogueEntry>,
    readers: List<LocationReader>,
    private val ioDispatcher: CoroutineDispatcher,
) : ItemReader {
    private val readersByFormat = readers.flatMap { reader -> reader.formats.map { it to reader } }.toMap()

    override suspend fun read(folder: DetectedFolder): ReadResult = withContext(ioDispatcher) {
        val entry = catalogue.firstOrNull { it.agent.id == folder.agent }
        val locations = if (folder.source == SourceId.Global) entry?.globalFolder else entry?.projectFolder
        locations?.locations.orEmpty().fold(ReadResult()) { result, location ->
            ensureActive()
            result + (readersByFormat[location.format]?.read(folder, location) ?: ReadResult())
        }
    }
}

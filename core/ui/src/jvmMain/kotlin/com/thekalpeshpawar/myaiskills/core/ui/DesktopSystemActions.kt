package com.thekalpeshpawar.myaiskills.core.ui

import java.awt.Desktop
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.io.File
import java.io.IOException
import java.net.URI
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/** Uses `xdg-open` on Linux and Java's desktop support elsewhere. */
class DesktopSystemActions(private val ioDispatcher: CoroutineDispatcher) : SystemActions {
    override suspend fun openFolder(path: String): Boolean = withContext(ioDispatcher) {
        val file = File(path)
        val folder = if (file.isDirectory) file else file.parentFile
        folder != null && folder.isDirectory && (
            openWithXdg(folder.path) || openWithDesktop(Desktop.Action.OPEN) { it.open(folder) }
        )
    }

    override suspend fun openPage(address: String): Boolean = withContext(ioDispatcher) {
        address.startsWith("https://") &&
            (openWithXdg(address) || openWithDesktop(Desktop.Action.BROWSE) { it.browse(URI(address)) })
    }

    override suspend fun copyText(text: String): Boolean = withContext(ioDispatcher) {
        try {
            Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null)
            true
        } catch (_: IllegalStateException) {
            false
        } catch (_: UnsupportedOperationException) {
            false
        }
    }

    private fun openWithXdg(target: String): Boolean {
        if (!System.getProperty("os.name").startsWith("Linux")) return false
        return try {
            ProcessBuilder("xdg-open", target)
                .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                .redirectError(ProcessBuilder.Redirect.DISCARD)
                .start()
            true
        } catch (_: IOException) {
            false
        }
    }

    private fun openWithDesktop(action: Desktop.Action, open: (Desktop) -> Unit): Boolean = try {
        Desktop.isDesktopSupported() && Desktop.getDesktop().run {
            isSupported(action).also { if (it) open(this) }
        }
    } catch (_: IOException) {
        false
    }
}

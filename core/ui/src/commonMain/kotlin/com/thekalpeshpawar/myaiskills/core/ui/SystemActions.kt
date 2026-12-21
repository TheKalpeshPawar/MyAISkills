package com.thekalpeshpawar.myaiskills.core.ui

/** Things that the app asks the operating system to do. */
interface SystemActions {
    /** Opens a folder in the file manager, or the folder that holds a file. Returns false when it fails. */
    suspend fun openFolder(path: String): Boolean

    /** Opens a web page in the browser. Only secure addresses are opened. Returns false when it fails. */
    suspend fun openPage(address: String): Boolean

    /** Returns false when the clipboard is not available. */
    suspend fun copyText(text: String): Boolean
}

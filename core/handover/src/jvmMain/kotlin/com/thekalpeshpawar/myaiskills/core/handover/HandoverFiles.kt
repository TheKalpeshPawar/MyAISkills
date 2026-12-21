package com.thekalpeshpawar.myaiskills.core.handover

import java.io.File

/**
 * The places of the files that the app and an AI agent exchange.
 *
 * @param dataFolder The folder for the app's data, for example `~/.local/share/MyAISkills`.
 */
class HandoverFiles(dataFolder: File) {
    val folder: File = File(dataFolder, "handover")

    /** Written by the app only. */
    val library: File = File(folder, "library.json")

    /** Written by the agent. */
    val summaries: File = File(folder, "summaries.json")
}

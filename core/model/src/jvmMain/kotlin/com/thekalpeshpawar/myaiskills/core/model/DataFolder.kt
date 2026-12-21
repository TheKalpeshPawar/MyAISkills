package com.thekalpeshpawar.myaiskills.core.model

import java.io.File

private const val FOLDER_NAME = "MyAISkills"

/** Returns the folder for the app's data, for example `~/.local/share/MyAISkills` on Linux. */
fun dataFolder(style: PathStyle, home: String, environment: (String) -> String?): File {
    val parent = when (style) {
        PathStyle.LINUX -> environment("XDG_DATA_HOME").orDefault("$home/.local/share")
        PathStyle.MACOS -> "$home/Library/Application Support"
        PathStyle.WINDOWS -> environment("LOCALAPPDATA").orDefault("$home/AppData/Local")
    }
    return File(parent, FOLDER_NAME)
}

private fun String?.orDefault(default: String): String = if (isNullOrBlank()) default else this

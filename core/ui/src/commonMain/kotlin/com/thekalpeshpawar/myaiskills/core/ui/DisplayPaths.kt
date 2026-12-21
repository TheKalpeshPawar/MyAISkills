package com.thekalpeshpawar.myaiskills.core.ui

/** Shortens paths for reading, for example `/home/sam/app` to `~/app`. */
class DisplayPaths(home: String) {
    private val home = home.trimEnd('/', '\\')

    fun short(path: String): String {
        val rest = path.removePrefix(home)
        val isInHome = home.isNotEmpty() && rest != path && (rest.isEmpty() || rest.first() in separators)
        return if (isInHome) "~$rest" else path
    }

    /** Returns the last name of a path, for example `app`. */
    fun name(path: String): String = path.trimEnd(*separators).substringAfterLast('/').substringAfterLast('\\')
        .ifEmpty { path }

    private companion object {
        val separators = charArrayOf('/', '\\')
    }
}

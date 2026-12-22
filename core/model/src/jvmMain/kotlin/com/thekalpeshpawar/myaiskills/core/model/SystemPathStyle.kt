package com.thekalpeshpawar.myaiskills.core.model

/** Returns the path style for a Java `os.name` value, for example `Windows 11`. */
fun pathStyleOf(osName: String = System.getProperty("os.name")): PathStyle = when {
    osName.startsWith("Windows", ignoreCase = true) -> PathStyle.WINDOWS
    osName.startsWith("Mac", ignoreCase = true) -> PathStyle.MACOS
    else -> PathStyle.LINUX
}

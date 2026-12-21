package com.thekalpeshpawar.myaiskills.core.model

/** How an operating system writes and compares paths. */
enum class PathStyle(internal val ignoresCase: Boolean) {
    LINUX(ignoresCase = false),
    MACOS(ignoresCase = true),
    WINDOWS(ignoresCase = true),
}

/**
 * An absolute directory path that compares by whole folder names.
 *
 * @property value The path as it was given, for example `/home/sam/app`.
 */
class DirectoryPath private constructor(
    val value: String,
    private val segments: List<String>,
) {
    /** Returns true when [other] lies somewhere below this directory. */
    fun isAncestorOf(other: DirectoryPath): Boolean =
        segments.size < other.segments.size &&
            other.segments.subList(0, segments.size) == segments

    override fun equals(other: Any?): Boolean =
        other is DirectoryPath && segments == other.segments

    override fun hashCode(): Int = segments.hashCode()

    override fun toString(): String = value

    companion object {
        private val windowsDrive = Regex("^[A-Za-z]:[\\\\/].*", RegexOption.DOT_MATCHES_ALL)

        /** Returns the path, or null when [raw] is relative or holds `.` or `..` segments. */
        fun parse(raw: String, style: PathStyle): DirectoryPath? {
            val isWindows = style == PathStyle.WINDOWS
            val isNetworkShare = isWindows && raw.startsWith("\\\\")
            val isAbsolute = when {
                isWindows -> isNetworkShare || windowsDrive.matches(raw)
                else -> raw.startsWith("/")
            }
            if (!isAbsolute) return null

            val names = raw
                .split(*if (isWindows) charArrayOf('\\', '/') else charArrayOf('/'))
                .filter { it.isNotEmpty() }
            if (names.any { it == "." || it == ".." }) return null
            if (isNetworkShare && names.size < 2) return null

            val root = if (isNetworkShare) listOf("\\\\") else emptyList()
            val compared = if (style.ignoresCase) names.map { it.lowercase() } else names
            return DirectoryPath(raw, root + compared)
        }
    }
}

package com.thekalpeshpawar.myaiskills.core.ui

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * A text for the user that is chosen outside of the UI.
 *
 * @property arguments The values in the text. A value can be a [UiText] too.
 * @property resource The translated text, or null when [arguments] holds the text itself.
 */
@ConsistentCopyVisibility
data class UiText private constructor(
    val arguments: List<Any>,
    val resource: StringResource?,
) {
    constructor(resource: StringResource, vararg arguments: Any) : this(arguments.toList(), resource)

    @Composable
    fun asString(): String =
        if (resource == null) {
            arguments.first().toString()
        } else {
            stringResource(resource, *arguments.map { if (it is UiText) it.asString() else it }.toTypedArray())
        }

    companion object {
        /** Returns a text that is the same in every language, such as a folder's name. */
        fun plain(text: String): UiText = UiText(arguments = listOf(text), resource = null)
    }
}

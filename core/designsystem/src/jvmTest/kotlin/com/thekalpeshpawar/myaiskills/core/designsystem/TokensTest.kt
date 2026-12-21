package com.thekalpeshpawar.myaiskills.core.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isGreaterThanOrEqualTo
import java.io.File
import kotlin.test.Test
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class TokensTest {
    private val tokens = Json.parseToJsonElement(File("../../docs/design/tokens.json").readText())
        .jsonObject.getValue("color").jsonObject

    private fun token(theme: String, role: String): String =
        tokens.getValue(theme).jsonObject.getValue(role).jsonPrimitive.content

    private fun Color.hex(): String = "#%06x".format(toArgb() and 0xFFFFFF)

    private fun ColorScheme.roles(): Map<String, Color> = mapOf(
        "primary" to primary,
        "on-primary" to onPrimary,
        "primary-container" to primaryContainer,
        "on-primary-container" to onPrimaryContainer,
        "inverse-primary" to inversePrimary,
        "secondary" to secondary,
        "on-secondary" to onSecondary,
        "secondary-container" to secondaryContainer,
        "on-secondary-container" to onSecondaryContainer,
        "tertiary" to tertiary,
        "on-tertiary" to onTertiary,
        "tertiary-container" to tertiaryContainer,
        "on-tertiary-container" to onTertiaryContainer,
        "background" to background,
        "on-background" to onBackground,
        "surface" to surface,
        "on-surface" to onSurface,
        "surface-variant" to surfaceVariant,
        "on-surface-variant" to onSurfaceVariant,
        "surface-tint" to surfaceTint,
        "inverse-surface" to inverseSurface,
        "on-inverse-surface" to inverseOnSurface,
        "error" to error,
        "on-error" to onError,
        "error-container" to errorContainer,
        "on-error-container" to onErrorContainer,
        "outline" to outline,
        "outline-variant" to outlineVariant,
        "scrim" to scrim,
        "surface-bright" to surfaceBright,
        "surface-dim" to surfaceDim,
        "surface-container" to surfaceContainer,
        "surface-container-high" to surfaceContainerHigh,
        "surface-container-highest" to surfaceContainerHighest,
        "surface-container-low" to surfaceContainerLow,
        "surface-container-lowest" to surfaceContainerLowest,
    )

    private fun AppColors.roles(): Map<String, Color> = mapOf(
        "focus-ring" to focusRing,
        "warning-container" to amber.container,
        "on-warning-container" to amber.content,
        "success-container" to teal.container,
        "on-success-container" to teal.content,
        "info-container" to blue.container,
        "on-info-container" to blue.content,
    )

    @Test
    fun `theme colors equal the design tokens`() {
        mapOf(
            "light" to lightColors.roles() + lightAppColors.roles(),
            "dark" to darkColors.roles() + darkAppColors.roles(),
        ).forEach { (theme, roles) ->
            roles.forEach { (role, color) ->
                assertThat(color.hex(), name = "$theme $role").isEqualTo(token(theme, role))
            }
        }
    }

    @Test
    fun `text is readable on every container`() {
        listOf(lightColors to lightAppColors, darkColors to darkAppColors).forEach { (scheme, colors) ->
            val pairs = listOf(colors.neutral, colors.teal, colors.accent, colors.blue, colors.amber, colors.red)
                .map { it.content to it.container } + listOf(
                colors.onAccent to scheme.primaryContainer,
                scheme.onSurface to scheme.surfaceContainer,
                scheme.onSurfaceVariant to scheme.surfaceContainerHighest,
                scheme.onSurfaceVariant to colors.well,
                scheme.onSurfaceVariant to colors.panel,
                scheme.onSurfaceVariant to colors.selectedRow,
                scheme.primary to scheme.surfaceContainer,
                scheme.error to colors.panel,
            )
            pairs.forEach { (text, container) ->
                assertThat(contrast(text, container), name = "${text.hex()} on ${container.hex()}")
                    .isGreaterThanOrEqualTo(4.5f)
            }
        }
    }

    @Test
    fun `frames and the focus ring stand out from their background`() {
        listOf(lightColors to lightAppColors, darkColors to darkAppColors).forEach { (scheme, colors) ->
            listOf(colors.frame, colors.focusRing).forEach { line ->
                assertThat(contrast(line, scheme.surface)).isGreaterThanOrEqualTo(3f)
            }
        }
    }

    private fun contrast(first: Color, second: Color): Float {
        val (dark, light) = listOf(first.luminance(), second.luminance()).sorted()
        return (light + 0.05f) / (dark + 0.05f)
    }
}

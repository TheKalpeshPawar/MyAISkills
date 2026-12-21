package com.thekalpeshpawar.myaiskills.core.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** The colors of a label or message. */
@Immutable
data class ToneColors(
    val container: Color,
    val content: Color,
    val border: Color,
)

/**
 * The app's colors that Material 3 has no role for.
 *
 * @property frame Lines around panels, buttons and fields.
 * @property divider Lines between rows.
 * @property well The background of fields that look pressed in.
 * @property panel The background of a panel's content.
 * @property onAccent Text on the teal main button.
 * @property selectedRow The background of the selected row in a list.
 * @property bevelLight The bright edge of a raised control.
 * @property bevelDark The dark edge of a raised control.
 * @property focusRing The outline of the focused control.
 */
@Immutable
data class AppColors(
    val frame: Color,
    val divider: Color,
    val well: Color,
    val panel: Color,
    val onAccent: Color,
    val selectedRow: Color,
    val bevelLight: Color,
    val bevelDark: Color,
    val focusRing: Color,
    val neutral: ToneColors,
    val teal: ToneColors,
    val accent: ToneColors,
    val blue: ToneColors,
    val amber: ToneColors,
    val red: ToneColors,
)

internal val lightColors: ColorScheme = lightColorScheme(
    primary = Color(0xFF00524B),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF1B6B63),
    onPrimaryContainer = Color(0xFF9FE9DE),
    inversePrimary = Color(0xFF8BD4CA),
    secondary = Color(0xFF8D4F00),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFEA44A),
    onSecondaryContainer = Color(0xFF6F3D00),
    tertiary = Color(0xFF174B73),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFF34638D),
    onTertiaryContainer = Color(0xFFC0DEFF),
    background = Color(0xFFFEF8F3),
    onBackground = Color(0xFF1D1B19),
    surface = Color(0xFFFEF8F3),
    onSurface = Color(0xFF1D1B19),
    surfaceVariant = Color(0xFFE7E1DD),
    onSurfaceVariant = Color(0xFF3F4947),
    surfaceTint = Color(0xFF196961),
    inverseSurface = Color(0xFF32302D),
    inverseOnSurface = Color(0xFFF5F0EB),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF93000A),
    outline = Color(0xFF6F7977),
    outlineVariant = Color(0xFFBEC9C6),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFEF8F3),
    surfaceDim = Color(0xFFDED9D4),
    surfaceContainer = Color(0xFFF3EDE8),
    surfaceContainerHigh = Color(0xFFEDE7E2),
    surfaceContainerHighest = Color(0xFFE7E1DD),
    surfaceContainerLow = Color(0xFFF8F3EE),
    surfaceContainerLowest = Color(0xFFFFFFFF),
)

internal val darkColors: ColorScheme = darkColorScheme(
    primary = Color(0xFF6CD8CB),
    onPrimary = Color(0xFF003732),
    primaryContainer = Color(0xFF35A89C),
    onPrimaryContainer = Color(0xFF003732),
    inversePrimary = Color(0xFF006A62),
    secondary = Color(0xFFFFB866),
    onSecondary = Color(0xFF482900),
    secondaryContainer = Color(0xFFA66600),
    onSecondaryContainer = Color(0xFFFFFBFF),
    tertiary = Color(0xFF97CBFF),
    onTertiary = Color(0xFF003353),
    tertiaryContainer = Color(0xFF629CD1),
    onTertiaryContainer = Color(0xFF003252),
    background = Color(0xFF161311),
    onBackground = Color(0xFFE9E1DD),
    surface = Color(0xFF161311),
    onSurface = Color(0xFFE9E1DD),
    surfaceVariant = Color(0xFF383432),
    onSurfaceVariant = Color(0xFFBCC9C6),
    surfaceTint = Color(0xFF6CD8CB),
    inverseSurface = Color(0xFFE9E1DD),
    inverseOnSurface = Color(0xFF33302D),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF879391),
    outlineVariant = Color(0xFF3D4947),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF3C3836),
    surfaceDim = Color(0xFF161311),
    surfaceContainer = Color(0xFF221F1D),
    surfaceContainerHigh = Color(0xFF2D2927),
    surfaceContainerHighest = Color(0xFF383432),
    surfaceContainerLow = Color(0xFF1E1B19),
    surfaceContainerLowest = Color(0xFF100E0C),
)

internal val lightAppColors = AppColors(
    frame = lightColors.onSurface,
    divider = lightColors.onSurface,
    well = lightColors.surface,
    panel = lightColors.surface,
    onAccent = lightColors.onPrimary,
    selectedRow = Color(0xFFE0F5EC),
    bevelLight = Color.White.copy(alpha = 0.7f),
    bevelDark = lightColors.onSurface.copy(alpha = 0.25f),
    focusRing = lightColors.primary,
    neutral = ToneColors(lightColors.surfaceContainerHighest, lightColors.onSurface, lightColors.onSurface),
    teal = ToneColors(Color(0xFFA7F0E6), Color(0xFF00201D), lightColors.onSurface),
    accent = ToneColors(lightColors.primaryContainer, lightColors.onPrimary, lightColors.onSurface),
    blue = ToneColors(Color(0xFFCFE5FF), Color(0xFF001D33), lightColors.onSurface),
    amber = ToneColors(Color(0xFFFFDCC0), Color(0xFF2D1600), lightColors.onSurface),
    red = ToneColors(lightColors.errorContainer, lightColors.onErrorContainer, lightColors.onSurface),
)

internal val darkAppColors = AppColors(
    frame = darkColors.outline,
    divider = darkColors.outlineVariant,
    well = darkColors.surfaceContainerLowest,
    panel = darkColors.surfaceContainerLow,
    onAccent = darkColors.onPrimaryContainer,
    selectedRow = Color(0xFF12302C),
    bevelLight = Color.White.copy(alpha = 0.14f),
    bevelDark = Color.Black.copy(alpha = 0.55f),
    focusRing = darkColors.primary,
    neutral = ToneColors(darkColors.surfaceContainerHighest, darkColors.onSurface, darkColors.outline),
    teal = ToneColors(Color(0xFF12302C), Color(0xFF8AF5E7), Color(0xFF3D6760)),
    accent = ToneColors(darkColors.primaryContainer, darkColors.onPrimaryContainer, Color(0xFF457A72)),
    blue = ToneColors(Color(0xFF122E3E), Color(0xFFCEE5FF), Color(0xFF4E6175)),
    amber = ToneColors(Color(0xFF473212), Color(0xFFFFB866), Color(0xFF785A38)),
    red = ToneColors(Color(0xFF640B10), darkColors.onErrorContainer, Color(0xFF785853)),
)

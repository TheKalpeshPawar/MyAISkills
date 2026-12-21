package com.thekalpeshpawar.myaiskills.core.designsystem

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.thekalpeshpawar.myaiskills.core.designsystem.resources.Res
import com.thekalpeshpawar.myaiskills.core.designsystem.resources.ibm_plex_sans_bold
import com.thekalpeshpawar.myaiskills.core.designsystem.resources.ibm_plex_sans_regular
import com.thekalpeshpawar.myaiskills.core.designsystem.resources.ibm_plex_sans_semibold
import com.thekalpeshpawar.myaiskills.core.designsystem.resources.jetbrains_mono_medium
import com.thekalpeshpawar.myaiskills.core.designsystem.resources.jetbrains_mono_semibold
import org.jetbrains.compose.resources.Font

/** The app's text styles. Item names and labels use JetBrains Mono, everything else IBM Plex Sans. */
@Composable
internal fun appTypography(): Typography {
    val sans = FontFamily(
        Font(Res.font.ibm_plex_sans_regular, FontWeight.Normal),
        Font(Res.font.ibm_plex_sans_semibold, FontWeight.SemiBold),
        Font(Res.font.ibm_plex_sans_bold, FontWeight.Bold),
    )
    val mono = FontFamily(
        Font(Res.font.jetbrains_mono_medium, FontWeight.Medium),
        Font(Res.font.jetbrains_mono_semibold, FontWeight.SemiBold),
    )
    return Typography(
        displayLarge = style(sans, FontWeight.Bold, 36, 44, -0.72),
        displayMedium = style(sans, FontWeight.Bold, 36, 44, -0.72),
        displaySmall = style(sans, FontWeight.Bold, 36, 44, -0.72),
        headlineLarge = style(sans, FontWeight.Bold, 36, 44, -0.72),
        headlineMedium = style(sans, FontWeight.SemiBold, 24, 32, -0.24),
        headlineSmall = style(sans, FontWeight.SemiBold, 20, 28),
        titleLarge = style(sans, FontWeight.SemiBold, 18, 24),
        titleMedium = style(mono, FontWeight.SemiBold, 16, 22),
        titleSmall = style(mono, FontWeight.SemiBold, 14, 20),
        bodyLarge = style(sans, FontWeight.Normal, 16, 24),
        bodyMedium = style(sans, FontWeight.Normal, 14, 20),
        bodySmall = style(sans, FontWeight.Normal, 12, 18),
        labelLarge = style(mono, FontWeight.Medium, 13, 18, 0.26),
        labelMedium = style(mono, FontWeight.Medium, 12, 16, 0.24),
        labelSmall = style(mono, FontWeight.Medium, 11, 14, 0.33),
    )
}

private fun style(family: FontFamily, weight: FontWeight, size: Int, line: Int, tracking: Double = 0.0) =
    TextStyle(
        fontFamily = family,
        fontWeight = weight,
        fontSize = size.sp,
        lineHeight = line.sp,
        letterSpacing = tracking.sp,
    )
